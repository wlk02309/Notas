package com.notas.wlk.ui

import android.app.Application
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import android.content.Intent
import com.notas.wlk.R
import com.notas.wlk.data.DateUtils
import com.notas.wlk.data.DriveOperationException
import com.notas.wlk.data.GoogleDriveSyncManager
import com.notas.wlk.data.NavSection
import com.notas.wlk.data.Note
import com.notas.wlk.data.NoteColor
import com.notas.wlk.data.NoteRepository
import com.notas.wlk.data.NoteType
import com.notas.wlk.data.NotesDatabase
import com.notas.wlk.data.SortOrder
import com.notas.wlk.data.ThemeMode
import com.notas.wlk.data.TypeFilter
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.encodeToString
import java.io.File
import java.util.UUID

data class SnackbarEvent(
    val message: String,
    val undoAvailable: Boolean = false
)

data class PendingImport(
    val fileName: String,
    val rawJson: String,
    val parsedDatabase: NotesDatabase
)

@Immutable
data class UiState(
    val isLoading: Boolean = true,
    val database: NotesDatabase = NotesDatabase(),
    val jsonFileSizeBytes: Long = 0L,
    val currentSection: NavSection = NavSection.Notes,
    val searchQuery: String = "",
    val filterColor: NoteColor? = null,
    val filterType: TypeFilter = TypeFilter.ALL,
    val isGridView: Boolean = true,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val defaultTextNote: Boolean = false,
    val addNewItemsAtBottom: Boolean = true,
    val moveCheckedToBottom: Boolean = true,
    val showRichLinkPreviews: Boolean = false,
    val autoBackupEnabled: Boolean = false,
    val backupFolderName: String? = null,
    val lastBackupIso: String? = null,
    val driveEmail: String? = null,
    val driveLastBackupIso: String? = null,
    val driveAutoBackupEnabled: Boolean = false,
    val driveBusy: Boolean = false,
    val sortOrder: SortOrder = SortOrder.CUSTOM,
    val selectedNoteIds: Set<String> = emptySet(),
    val editingNote: Note? = null,
    val isEditingNewNote: Boolean = false,
    val pendingImport: PendingImport? = null,
    val activeNotesCount: Int = 0,
    val archivedNotesCount: Int = 0,
    val trashedNotesCount: Int = 0,
    val labelCounts: Map<String, Int> = emptyMap(),
    val filteredNotes: List<Note> = emptyList(),
    val pinnedNotes: List<Note> = emptyList(),
    val otherNotes: List<Note> = emptyList()
) {
    fun labelCount(label: String): Int = labelCounts[label] ?: 0
}

private fun recomputeDerived(state: UiState): UiState {
    val notes = state.database.notes
    var activeCount = 0
    var archivedCount = 0
    var trashedCount = 0
    val countsByLabel = HashMap<String, Int>()
    val section = state.currentSection
    val normalizedQuery = state.searchQuery.trim()
    val filterColor = state.filterColor
    val filterType = state.filterType

    val filtered = ArrayList<Note>()
    for (note in notes) {
        if (note.isTrashed) {
            trashedCount++
        } else if (note.isArchived) {
            archivedCount++
        } else {
            activeCount++
            for (lbl in note.labels) {
                countsByLabel[lbl] = (countsByLabel[lbl] ?: 0) + 1
            }
        }

        val matchesSection = when (section) {
            is NavSection.Notes -> !note.isArchived && !note.isTrashed
            is NavSection.Archive -> note.isArchived && !note.isTrashed
            is NavSection.Trash -> note.isTrashed
            is NavSection.Label -> !note.isTrashed && !note.isArchived && section.name in note.labels
        }
        if (!matchesSection) continue
        if (filterColor != null && note.color != filterColor) continue
        if (filterType == TypeFilter.TEXT && note.type != NoteType.TEXT) continue
        if (filterType == TypeFilter.CHECKLIST && note.type != NoteType.CHECKLIST) continue
        if (normalizedQuery.isNotEmpty() && !note.matchesQueryNormalized(normalizedQuery)) continue
        filtered.add(note)
    }

    when (state.sortOrder) {
        SortOrder.CUSTOM -> { /* preserve custom order from database.notes */ }
        SortOrder.CREATED_AT -> filtered.sortByDescending { DateUtils.parseIsoMillis(it.createdAt) }
        SortOrder.UPDATED_AT -> filtered.sortByDescending { DateUtils.parseIsoMillis(it.updatedAt) }
    }

    val showPinnedSplit = section is NavSection.Notes || section is NavSection.Label
    val pinned = if (showPinnedSplit) filtered.filter { it.isPinned } else emptyList()
    val others = if (showPinnedSplit) filtered.filter { !it.isPinned } else filtered

    return state.copy(
        activeNotesCount = activeCount,
        archivedNotesCount = archivedCount,
        trashedNotesCount = trashedCount,
        labelCounts = countsByLabel,
        filteredNotes = filtered,
        pinnedNotes = pinned,
        otherNotes = others
    )
}

class NotesViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private fun str(@androidx.annotation.StringRes resId: Int, vararg args: Any): String =
        if (args.isEmpty()) appContext.getString(resId) else appContext.getString(resId, *args)

    val repository = NoteRepository(appContext)
    val driveSync = GoogleDriveSyncManager(appContext)

    private val initialDriveAccount = driveSync.getConnectedAccount()

    private val _uiState = MutableStateFlow(
        UiState(
            isGridView = repository.loadIsGridView(),
            themeMode = repository.loadThemeMode(),
            defaultTextNote = repository.loadDefaultTextNote(),
            addNewItemsAtBottom = repository.loadAddNewItemsAtBottom(),
            moveCheckedToBottom = repository.loadMoveCheckedToBottom(),
            showRichLinkPreviews = repository.loadShowRichLinkPreviews(),
            autoBackupEnabled = repository.loadAutoBackupEnabled(),
            backupFolderName = repository.loadBackupFolderName(),
            lastBackupIso = repository.loadLastBackupIso(),
            driveEmail = initialDriveAccount?.email,
            driveLastBackupIso = if (initialDriveAccount != null) repository.loadDriveLastBackupIso() else null,
            driveAutoBackupEnabled = if (initialDriveAccount != null) repository.loadDriveAutoBackupEnabled() else false,
            sortOrder = repository.loadSortOrder()
        )
    )
    val uiState: StateFlow<UiState> = _uiState.asStateFlow()

    private val _snackbarEvents = MutableSharedFlow<SnackbarEvent>()
    val snackbarEvents: SharedFlow<SnackbarEvent> = _snackbarEvents.asSharedFlow()

    private val _driveConsentIntent = MutableSharedFlow<Intent>()
    val driveConsentIntent: SharedFlow<Intent> = _driveConsentIntent.asSharedFlow()

    private val saveMutex = Mutex()
    private var driveAutoBackupJob: Job? = null
    private var undoSnapshot: NotesDatabase? = null

    init {
        viewModelScope.launch {
            val db = repository.loadDatabase()
            val fileSize = repository.getFileSizeBytes()
            _uiState.update {
                recomputeDerived(
                    it.copy(
                        isLoading = false,
                        database = db,
                        jsonFileSizeBytes = fileSize
                    )
                )
            }
        }
    }

    private fun commitDatabase(
        newDb: NotesDatabase,
        undoPrevious: NotesDatabase? = null,
        snackbarMessage: String? = null
    ) {
        if (undoPrevious != null) {
            undoSnapshot = undoPrevious
        }
        // Update UI immediately so interactions feel instant
        _uiState.update { recomputeDerived(it.copy(database = newDb)) }
        viewModelScope.launch {
            // Serialize writes and never overwrite newer in-memory UI state with an older snapshot
            val fileSize = saveMutex.withLock {
                val latestToPersist = _uiState.value.database
                repository.saveDatabase(latestToPersist)
                if (_uiState.value.autoBackupEnabled && repository.loadBackupFolderUri() != null) {
                    repository.writeAutoBackupFromSqlite().onSuccess { ts ->
                        _uiState.update { it.copy(lastBackupIso = ts) }
                    }
                }
                repository.getFileSizeBytes()
            }
            _uiState.update { it.copy(jsonFileSizeBytes = fileSize) }
            scheduleDriveAutoBackupIfEnabled()
            if (snackbarMessage != null) {
                _snackbarEvents.emit(
                    SnackbarEvent(
                        message = snackbarMessage,
                        undoAvailable = undoPrevious != null
                    )
                )
            }
        }
    }

    fun undoLastAction() {
        val snapshot = undoSnapshot ?: return
        undoSnapshot = null
        commitDatabase(
            newDb = snapshot,
            undoPrevious = null,
            snackbarMessage = str(R.string.msg_change_undone)
        )
    }

    fun selectSection(section: NavSection) {
        _uiState.update {
            recomputeDerived(
                it.copy(
                    currentSection = section,
                    selectedNoteIds = emptySet(),
                    searchQuery = "",
                    filterColor = null,
                    filterType = TypeFilter.ALL
                )
            )
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { recomputeDerived(it.copy(searchQuery = query)) }
    }

    fun setColorFilter(color: NoteColor?) {
        _uiState.update {
            recomputeDerived(it.copy(filterColor = if (it.filterColor == color) null else color))
        }
    }

    fun setTypeFilter(typeFilter: TypeFilter) {
        _uiState.update { recomputeDerived(it.copy(filterType = typeFilter)) }
    }

    fun clearFilters() {
        _uiState.update {
            recomputeDerived(it.copy(searchQuery = "", filterColor = null, filterType = TypeFilter.ALL))
        }
    }

    fun toggleGridView() {
        val next = !_uiState.value.isGridView
        repository.saveIsGridView(next)
        _uiState.update { it.copy(isGridView = next) }
    }

    fun setThemeMode(mode: ThemeMode) {
        repository.saveThemeMode(mode)
        _uiState.update { it.copy(themeMode = mode) }
    }

    fun setDefaultTextNote(enabled: Boolean) {
        repository.saveDefaultTextNote(enabled)
        _uiState.update { it.copy(defaultTextNote = enabled) }
    }

    fun setAddNewItemsAtBottom(enabled: Boolean) {
        repository.saveAddNewItemsAtBottom(enabled)
        _uiState.update { it.copy(addNewItemsAtBottom = enabled) }
    }

    fun setMoveCheckedToBottom(enabled: Boolean) {
        repository.saveMoveCheckedToBottom(enabled)
        _uiState.update { it.copy(moveCheckedToBottom = enabled) }
    }

    fun setShowRichLinkPreviews(enabled: Boolean) {
        repository.saveShowRichLinkPreviews(enabled)
        _uiState.update { it.copy(showRichLinkPreviews = enabled) }
    }

    fun setAutoBackupEnabled(enabled: Boolean) {
        repository.saveAutoBackupEnabled(enabled)
        _uiState.update { it.copy(autoBackupEnabled = enabled) }
        if (enabled && repository.loadBackupFolderUri() != null) {
            triggerAutoBackupNow(notify = true)
        }
    }

    fun setBackupFolder(treeUri: Uri) {
        val folderName = repository.saveBackupFolder(treeUri)
        _uiState.update {
            it.copy(
                backupFolderName = folderName,
                autoBackupEnabled = true
            )
        }
        triggerAutoBackupNow(notify = true)
    }

    fun triggerAutoBackupNow(notify: Boolean = false) {
        viewModelScope.launch {
            val result = saveMutex.withLock {
                repository.writeAutoBackupFromSqlite()
            }
            result.fold(
                onSuccess = { ts ->
                    _uiState.update { it.copy(lastBackupIso = ts) }
                    if (notify) {
                        _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_auto_backup_saved)))
                    }
                },
                onFailure = {
                    if (notify) {
                        _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_auto_backup_failed)))
                    }
                }
            )
        }
    }

    fun hasBackupFolder(): Boolean = repository.loadBackupFolderUri() != null

    fun setSortOrder(order: SortOrder) {
        repository.saveSortOrder(order)
        _uiState.update { recomputeDerived(it.copy(sortOrder = order)) }
    }

    /**
     * Moves a note to the position of another note inside database.notes in memory
     * and switches sortOrder to CUSTOM. Call [persistCurrentDatabase] on drag end.
     */
    fun reorderNoteInMemory(fromNoteId: String, toNoteId: String) {
        if (fromNoteId == toNoteId) return
        val currentState = _uiState.value
        val currentDb = currentState.database
        val mutable = currentDb.notes.toMutableList()
        val fromIndex = mutable.indexOfFirst { it.id == fromNoteId }
        val toIndex = mutable.indexOfFirst { it.id == toNoteId }
        if (fromIndex < 0 || toIndex < 0 || fromIndex == toIndex) return

        // If sorting wasn't CUSTOM yet, materialize current visible order first so drag feels natural
        val working = if (currentState.sortOrder != SortOrder.CUSTOM) {
            val orderedVisibleIds = currentState.filteredNotes.map { it.id }.toSet()
            val visibleOrdered = currentState.filteredNotes.toMutableList()
            val nonVisible = currentDb.notes.filterNot { it.id in orderedVisibleIds }
            val vf = visibleOrdered.indexOfFirst { it.id == fromNoteId }
            val vt = visibleOrdered.indexOfFirst { it.id == toNoteId }
            if (vf >= 0 && vt >= 0) {
                val moved = visibleOrdered.removeAt(vf)
                visibleOrdered.add(vt, moved)
            }
            (visibleOrdered + nonVisible).toMutableList()
        } else {
            val moved = mutable.removeAt(fromIndex)
            mutable.add(toIndex, moved)
            mutable
        }

        if (currentState.sortOrder != SortOrder.CUSTOM) {
            repository.saveSortOrder(SortOrder.CUSTOM)
        }
        _uiState.update {
            recomputeDerived(
                it.copy(
                    sortOrder = SortOrder.CUSTOM,
                    database = currentDb.copy(notes = working)
                )
            )
        }
    }

    fun persistCurrentOrder() {
        viewModelScope.launch {
            val fileSize = saveMutex.withLock {
                val latest = _uiState.value.database
                repository.saveDatabase(latest)
                if (_uiState.value.autoBackupEnabled && repository.loadBackupFolderUri() != null) {
                    repository.writeAutoBackupFromSqlite().onSuccess { ts ->
                        _uiState.update { it.copy(lastBackupIso = ts) }
                    }
                }
                repository.getFileSizeBytes()
            }
            _uiState.update { it.copy(jsonFileSizeBytes = fileSize) }
            scheduleDriveAutoBackupIfEnabled()
        }
    }

    // --- Optional Google Drive Sync ---

    fun getGoogleSignInIntent(): Intent = driveSync.getSignInIntent()

    fun onGoogleSignInResult(data: Intent?) {
        val result = driveSync.parseSignInResult(data)
        result.fold(
            onSuccess = { account ->
                val email = account.email
                _uiState.update {
                    it.copy(
                        driveEmail = email,
                        driveLastBackupIso = repository.loadDriveLastBackupIso(),
                        driveAutoBackupEnabled = repository.loadDriveAutoBackupEnabled()
                    )
                }
                viewModelScope.launch {
                    _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_drive_connected, email ?: "Google")))
                }
            },
            onFailure = { error ->
                viewModelScope.launch {
                    _snackbarEvents.emit(
                        SnackbarEvent(error.localizedMessage ?: str(R.string.msg_drive_connect_error))
                    )
                }
            }
        )
    }

    fun disconnectGoogleAccount() {
        driveAutoBackupJob?.cancel()
        driveAutoBackupJob = null
        driveSync.signOut {
            repository.clearDriveState()
            _uiState.update {
                it.copy(
                    driveEmail = null,
                    driveLastBackupIso = null,
                    driveAutoBackupEnabled = false,
                    driveBusy = false
                )
            }
            viewModelScope.launch {
                _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_drive_disconnected)))
            }
        }
    }

    fun setDriveAutoBackupEnabled(enabled: Boolean) {
        if (_uiState.value.driveEmail == null) return
        repository.saveDriveAutoBackupEnabled(enabled)
        _uiState.update { it.copy(driveAutoBackupEnabled = enabled) }
        if (enabled) {
            scheduleDriveAutoBackupIfEnabled(debounceMs = 1_500L)
        } else {
            driveAutoBackupJob?.cancel()
            driveAutoBackupJob = null
        }
    }

    private fun scheduleDriveAutoBackupIfEnabled(debounceMs: Long = 6_000L) {
        val snapshot = _uiState.value
        if (snapshot.driveEmail == null || !snapshot.driveAutoBackupEnabled) return
        driveAutoBackupJob?.cancel()
        driveAutoBackupJob = viewModelScope.launch {
            delay(debounceMs)
            // Fail silently in background if offline or Drive is unreachable
            runCatching {
                val json = saveMutex.withLock {
                    repository.saveDatabase(_uiState.value.database)
                    repository.readRawJsonForBackup()
                }
                val result = driveSync.uploadBackup(
                    jsonContent = json,
                    cachedFileId = repository.loadDriveFileId(),
                    onFileIdResolved = { id -> repository.saveDriveFileId(id) }
                )
                result.onSuccess {
                    val now = DateUtils.nowIso()
                    repository.saveDriveLastBackupIso(now)
                    _uiState.update { it.copy(driveLastBackupIso = now) }
                }
            }
        }
    }

    fun backupToDriveNow() {
        if (_uiState.value.driveEmail == null || _uiState.value.driveBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(driveBusy = true) }
            try {
                val json = saveMutex.withLock {
                    repository.saveDatabase(_uiState.value.database)
                    repository.readRawJsonForBackup()
                }
                val result = driveSync.uploadBackup(
                    jsonContent = json,
                    cachedFileId = repository.loadDriveFileId(),
                    onFileIdResolved = { id -> repository.saveDriveFileId(id) }
                )
                result.fold(
                    onSuccess = {
                        val now = DateUtils.nowIso()
                        repository.saveDriveLastBackupIso(now)
                        _uiState.update { it.copy(driveLastBackupIso = now) }
                        _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_drive_uploaded)))
                    },
                    onFailure = { err ->
                        if (err is DriveOperationException.NeedsConsent) {
                            _driveConsentIntent.emit(err.intent)
                        } else {
                            _snackbarEvents.emit(
                                SnackbarEvent(err.localizedMessage ?: str(R.string.msg_drive_upload_error))
                            )
                        }
                    }
                )
            } finally {
                _uiState.update { it.copy(driveBusy = false) }
            }
        }
    }

    fun restoreFromDrive() {
        if (_uiState.value.driveEmail == null || _uiState.value.driveBusy) return
        viewModelScope.launch {
            _uiState.update { it.copy(driveBusy = true) }
            try {
                val download = driveSync.downloadBackup(
                    cachedFileId = repository.loadDriveFileId(),
                    onFileIdResolved = { id -> repository.saveDriveFileId(id) }
                )
                download.fold(
                    onSuccess = { raw ->
                        val parsed = repository.parseAndValidateJson(raw)
                        parsed.fold(
                            onSuccess = { db ->
                                _uiState.update {
                                    it.copy(
                                        pendingImport = PendingImport(
                                            fileName = GoogleDriveSyncManager.BACKUP_FILE_NAME,
                                            rawJson = raw,
                                            parsedDatabase = db
                                        )
                                    )
                                }
                            },
                            onFailure = {
                                _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_drive_invalid)))
                            }
                        )
                    },
                    onFailure = { err ->
                        if (err is DriveOperationException.NeedsConsent) {
                            _driveConsentIntent.emit(err.intent)
                        } else {
                            _snackbarEvents.emit(
                                SnackbarEvent(err.localizedMessage ?: str(R.string.msg_drive_download_error))
                            )
                        }
                    }
                )
            } finally {
                _uiState.update { it.copy(driveBusy = false) }
            }
        }
    }

    fun openNewNote(type: NoteType) {
        val currentSection = _uiState.value.currentSection
        val initialLabels = if (currentSection is NavSection.Label) {
            listOf(currentSection.name)
        } else {
            emptyList()
        }
        val now = DateUtils.nowIso()
        val note = Note(
            type = type,
            labels = initialLabels,
            createdAt = now,
            updatedAt = now
        )
        _uiState.update {
            it.copy(
                editingNote = note,
                isEditingNewNote = true,
                selectedNoteIds = emptySet()
            )
        }
    }

    fun openNoteForEdit(note: Note) {
        _uiState.update {
            it.copy(
                editingNote = note,
                isEditingNewNote = false,
                selectedNoteIds = emptySet()
            )
        }
    }

    fun closeEditorAndSave(note: Note) {
        val currentDb = _uiState.value.database
        val isNew = _uiState.value.isEditingNewNote
        val exists = currentDb.notes.any { it.id == note.id }

        _uiState.update {
            it.copy(editingNote = null, isEditingNewNote = false)
        }

        if (note.isEffectivelyEmpty()) {
            if (isNew || !exists) {
                viewModelScope.launch {
                    _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_empty_note_discarded)))
                }
            } else {
                val updatedNotes = currentDb.notes.filterNot { it.id == note.id }
                commitDatabase(
                    newDb = currentDb.copy(notes = updatedNotes),
                    undoPrevious = currentDb,
                    snackbarMessage = str(R.string.msg_empty_note_discarded)
                )
            }
            return
        }

        val original = currentDb.notes.find { it.id == note.id }
        if (original == note && exists) {
            return
        }

        val updatedNote = note.copy(updatedAt = DateUtils.nowIso())
        val updatedNotes = if (exists) {
            currentDb.notes.map { if (it.id == updatedNote.id) updatedNote else it }
        } else {
            listOf(updatedNote) + currentDb.notes
        }
        val mergedLabels = (currentDb.labels + updatedNote.labels)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }

        commitDatabase(currentDb.copy(notes = updatedNotes, labels = mergedLabels))
    }

    fun discardEditingNote() {
        _uiState.update { it.copy(editingNote = null, isEditingNewNote = false) }
    }

    fun toggleNoteSelection(noteId: String) {
        _uiState.update { state ->
            val updated = if (noteId in state.selectedNoteIds) {
                state.selectedNoteIds - noteId
            } else {
                state.selectedNoteIds + noteId
            }
            state.copy(selectedNoteIds = updated)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedNoteIds = emptySet()) }
    }

    fun selectAllVisible() {
        val visibleIds = _uiState.value.filteredNotes.map { it.id }.toSet()
        _uiState.update { it.copy(selectedNoteIds = visibleIds) }
    }

    fun toggleChecklistItemFromCard(noteId: String, itemId: String) {
        val db = _uiState.value.database
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id != noteId) note
            else note.copy(
                checklist = note.checklist.map { item ->
                    if (item.id == itemId) item.copy(checked = !item.checked) else item
                },
                updatedAt = now
            )
        }
        commitDatabase(db.copy(notes = updatedNotes))
    }

    fun togglePin(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        val targets = db.notes.filter { it.id in ids }
        if (targets.isEmpty()) {
            _uiState.update { it.copy(selectedNoteIds = emptySet()) }
            return
        }
        val shouldPin = targets.any { !it.isPinned }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) {
                note.copy(
                    isPinned = shouldPin,
                    isArchived = if (shouldPin) false else note.isArchived,
                    updatedAt = now
                )
            } else note
        }
        _uiState.update { it.copy(selectedNoteIds = emptySet()) }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            snackbarMessage = if (shouldPin) {
                if (ids.size == 1) str(R.string.msg_note_pinned) else str(R.string.msg_notes_pinned, ids.size)
            } else {
                if (ids.size == 1) str(R.string.msg_note_unpinned) else str(R.string.msg_notes_unpinned, ids.size)
            }
        )
    }

    fun setColor(ids: Set<String>, color: NoteColor) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet()) }
            return
        }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) note.copy(color = color, updatedAt = now) else note
        }
        _uiState.update { it.copy(selectedNoteIds = emptySet()) }
        commitDatabase(db.copy(notes = updatedNotes))
    }

    fun archiveNotes(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet(), editingNote = null, isEditingNewNote = false) }
            return
        }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) {
                note.copy(isArchived = true, isPinned = false, isTrashed = false, updatedAt = now)
            } else note
        }
        _uiState.update {
            it.copy(
                selectedNoteIds = emptySet(),
                editingNote = null,
                isEditingNewNote = false
            )
        }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = if (ids.size == 1) str(R.string.msg_note_archived) else str(R.string.msg_notes_archived, ids.size)
        )
    }

    fun unarchiveNotes(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet(), editingNote = null, isEditingNewNote = false) }
            return
        }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) note.copy(isArchived = false, updatedAt = now) else note
        }
        _uiState.update {
            it.copy(
                selectedNoteIds = emptySet(),
                editingNote = null,
                isEditingNewNote = false
            )
        }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = if (ids.size == 1) str(R.string.msg_note_unarchived) else str(R.string.msg_notes_unarchived, ids.size)
        )
    }

    fun trashNotes(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet(), editingNote = null, isEditingNewNote = false) }
            return
        }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) {
                note.copy(
                    isTrashed = true,
                    isPinned = false,
                    isArchived = false,
                    trashedAt = now,
                    updatedAt = now
                )
            } else note
        }
        _uiState.update {
            it.copy(
                selectedNoteIds = emptySet(),
                editingNote = null,
                isEditingNewNote = false
            )
        }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = if (ids.size == 1) str(R.string.msg_note_trashed) else str(R.string.msg_notes_trashed, ids.size)
        )
    }

    fun restoreNotes(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet(), editingNote = null, isEditingNewNote = false) }
            return
        }
        val now = DateUtils.nowIso()
        val updatedNotes = db.notes.map { note ->
            if (note.id in ids) {
                note.copy(isTrashed = false, isArchived = false, trashedAt = null, updatedAt = now)
            } else note
        }
        _uiState.update {
            it.copy(
                selectedNoteIds = emptySet(),
                editingNote = null,
                isEditingNewNote = false
            )
        }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = if (ids.size == 1) str(R.string.msg_note_restored) else str(R.string.msg_notes_restored, ids.size)
        )
    }

    fun deleteNotesForever(ids: Set<String>) {
        if (ids.isEmpty()) return
        val db = _uiState.value.database
        if (db.notes.none { it.id in ids }) {
            _uiState.update { it.copy(selectedNoteIds = emptySet(), editingNote = null, isEditingNewNote = false) }
            return
        }
        val updatedNotes = db.notes.filterNot { it.id in ids }
        _uiState.update {
            it.copy(
                selectedNoteIds = emptySet(),
                editingNote = null,
                isEditingNewNote = false
            )
        }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = if (ids.size == 1) str(R.string.msg_note_deleted_forever) else str(R.string.msg_notes_deleted_forever, ids.size)
        )
    }

    fun emptyTrash() {
        val db = _uiState.value.database
        val trashedCount = db.notes.count { it.isTrashed }
        if (trashedCount == 0) return
        val updatedNotes = db.notes.filterNot { it.isTrashed }
        _uiState.update { it.copy(selectedNoteIds = emptySet()) }
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = str(R.string.msg_trash_emptied, trashedCount)
        )
    }

    fun duplicateNote(note: Note): Note {
        val db = _uiState.value.database
        val now = DateUtils.nowIso()
        val copy = note.copy(
            id = UUID.randomUUID().toString(),
            title = if (note.title.isNotBlank()) str(R.string.msg_copy_suffix, note.title) else "",
            checklist = note.checklist.map { it.copy(id = UUID.randomUUID().toString()) },
            isPinned = false,
            isArchived = false,
            isTrashed = false,
            trashedAt = null,
            createdAt = now,
            updatedAt = now
        )
        val updatedNotes = listOf(copy) + db.notes
        commitDatabase(
            newDb = db.copy(notes = updatedNotes),
            snackbarMessage = str(R.string.msg_note_duplicated)
        )
        return copy
    }

    fun addLabel(rawName: String): String? {
        val name = rawName.trim()
        if (name.isEmpty()) return null
        val db = _uiState.value.database
        val existing = db.labels.firstOrNull { it.equals(name, ignoreCase = true) }
        if (existing != null) return existing
        commitDatabase(
            newDb = db.copy(labels = db.labels + name),
            snackbarMessage = str(R.string.msg_label_created, name)
        )
        return name
    }

    fun renameLabel(oldName: String, rawNewName: String) {
        val newName = rawNewName.trim()
        if (newName.isEmpty() || newName == oldName) return
        val db = _uiState.value.database
        val updatedLabels = db.labels
            .map { if (it == oldName) newName else it }
            .distinctBy { it.lowercase() }
        val updatedNotes = db.notes.map { note ->
            if (oldName in note.labels) {
                note.copy(
                    labels = note.labels.map { if (it == oldName) newName else it }.distinct()
                )
            } else note
        }
        val currentSection = _uiState.value.currentSection
        if (currentSection is NavSection.Label && currentSection.name == oldName) {
            _uiState.update { it.copy(currentSection = NavSection.Label(newName)) }
        }
        commitDatabase(
            newDb = db.copy(labels = updatedLabels, notes = updatedNotes),
            snackbarMessage = str(R.string.msg_label_renamed)
        )
    }

    fun deleteLabel(labelName: String) {
        val db = _uiState.value.database
        val updatedLabels = db.labels.filterNot { it == labelName }
        val updatedNotes = db.notes.map { note ->
            if (labelName in note.labels) {
                note.copy(labels = note.labels.filterNot { it == labelName })
            } else note
        }
        val currentSection = _uiState.value.currentSection
        if (currentSection is NavSection.Label && currentSection.name == labelName) {
            _uiState.update { it.copy(currentSection = NavSection.Notes) }
        }
        commitDatabase(
            newDb = db.copy(labels = updatedLabels, notes = updatedNotes),
            undoPrevious = db,
            snackbarMessage = str(R.string.msg_label_deleted, labelName)
        )
    }

    suspend fun getCurrentPrettyJsonAsync(): String = withContext(Dispatchers.Default) {
        NoteRepository.prettyJson.encodeToString(_uiState.value.database)
    }

    fun getCurrentPrettyJson(): String =
        NoteRepository.prettyJson.encodeToString(_uiState.value.database)

    fun getNotePrettyJson(note: Note): String =
        NoteRepository.prettyJson.encodeToString(note)

    suspend fun applyEditedRawJson(rawJson: String): Result<Unit> {
        val db = _uiState.value.database
        val parsed = repository.parseAndValidateJson(rawJson)
        return parsed.map { newDb ->
            commitDatabase(
                newDb = newDb,
                undoPrevious = db,
                snackbarMessage = "Copia de seguridad restaurada (${newDb.notes.size} notas)"
            )
        }
    }

    fun exportDatabaseToUri(uri: Uri) {
        viewModelScope.launch {
            val result = saveMutex.withLock {
                // Ensure latest in-memory notes are flushed to SQLite before exporting
                repository.saveDatabase(_uiState.value.database)
                repository.exportToUri(uri)
            }
            result.fold(
                onSuccess = { count ->
                    _snackbarEvents.emit(SnackbarEvent(str(R.string.msg_backup_exported, count)))
                },
                onFailure = { error ->
                    _snackbarEvents.emit(
                        SnackbarEvent(str(R.string.msg_export_error, error.localizedMessage ?: "?"))
                    )
                }
            )
        }
    }

    fun prepareImportFromUri(uri: Uri, fileName: String) {
        viewModelScope.launch {
            val textResult = repository.readTextFromUri(uri)
            textResult.fold(
                onSuccess = { raw ->
                    val parseResult = repository.parseAndValidateJson(raw)
                    parseResult.fold(
                        onSuccess = { parsed ->
                            _uiState.update {
                                it.copy(
                                    pendingImport = PendingImport(
                                        fileName = fileName,
                                        rawJson = raw,
                                        parsedDatabase = parsed
                                    )
                                )
                            }
                        },
                        onFailure = { err ->
                            _snackbarEvents.emit(
                                SnackbarEvent(str(R.string.msg_invalid_backup))
                            )
                        }
                    )
                },
                onFailure = { err ->
                    _snackbarEvents.emit(
                        SnackbarEvent(str(R.string.msg_read_error, err.localizedMessage ?: "error"))
                    )
                }
            )
        }
    }

    fun cancelPendingImport() {
        _uiState.update { it.copy(pendingImport = null) }
    }

    fun confirmImport(merge: Boolean) {
        val pending = _uiState.value.pendingImport ?: return
        val current = _uiState.value.database
        _uiState.update { it.copy(pendingImport = null) }

        undoSnapshot = current
        viewModelScope.launch {
            val resultDb = saveMutex.withLock {
                if (merge) {
                    repository.mergeIntoSqlite(pending.parsedDatabase)
                } else {
                    repository.replaceInSqlite(pending.parsedDatabase)
                }
            }
            val fileSize = repository.getFileSizeBytes()
            _uiState.update {
                recomputeDerived(
                    it.copy(
                        database = resultDb,
                        jsonFileSizeBytes = fileSize
                    )
                )
            }
            if (_uiState.value.autoBackupEnabled && repository.loadBackupFolderUri() != null) {
                repository.writeAutoBackupFromSqlite().onSuccess { ts ->
                    _uiState.update { it.copy(lastBackupIso = ts) }
                }
            }
            _snackbarEvents.emit(
                SnackbarEvent(
                    message = if (merge) {
                        str(R.string.msg_notes_merged, resultDb.notes.size)
                    } else {
                        str(R.string.msg_notes_replaced, resultDb.notes.size)
                    },
                    undoAvailable = true
                )
            )
        }
    }

    suspend fun getShareableJsonFile(): File =
        repository.getShareableJsonFile()
}
