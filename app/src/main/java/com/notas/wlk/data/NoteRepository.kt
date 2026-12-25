package com.notas.wlk.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File

class NoteRepository(private val context: Context) {

    companion object {
        const val FILE_NAME = "notas.json"
        const val LEGACY_MIGRATED_NAME = "notas.migrado.json.bak"
        const val AUTO_BACKUP_FILE_NAME = "respaldo-notas.json"

        private const val PREFS_NAME = "notas_prefs"
        private const val KEY_THEME_MODE = "theme_mode"
        private const val KEY_GRID_VIEW = "grid_view"
        private const val KEY_SORT_ORDER = "sort_order"
        private const val KEY_DEFAULT_TEXT_NOTE = "default_text_note"
        private const val KEY_ADD_NEW_ITEMS_BOTTOM = "add_new_items_bottom"
        private const val KEY_MOVE_CHECKED_BOTTOM = "move_checked_bottom"
        private const val KEY_SHOW_LINK_PREVIEWS = "show_link_previews"
        private const val KEY_AUTO_BACKUP_ENABLED = "auto_backup_enabled"
        private const val KEY_BACKUP_FOLDER_URI = "backup_folder_uri"
        private const val KEY_BACKUP_FILE_URI = "backup_file_uri"
        private const val KEY_BACKUP_FOLDER_NAME = "backup_folder_name"
        private const val KEY_LAST_BACKUP_ISO = "last_backup_iso"
        private const val KEY_DRIVE_LAST_BACKUP_ISO = "drive_last_backup_iso"
        private const val KEY_DRIVE_AUTO_BACKUP = "drive_auto_backup_enabled"
        private const val KEY_DRIVE_FILE_ID = "drive_file_id"
        const val TRASH_RETENTION_MS = 7L * 24L * 60L * 60L * 1000L

        val prettyJson = Json {
            prettyPrint = true
            encodeDefaults = true
            ignoreUnknownKeys = true
            coerceInputValues = true
            isLenient = true
        }
    }

    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dbMutex = Mutex()
    private val dbHelper = NotesDatabaseHelper(context.applicationContext, prettyJson)

    private val legacyJsonFile: File
        get() = File(context.filesDir, FILE_NAME)

    private val sqliteFile: File
        get() = context.getDatabasePath(NotesDatabaseHelper.DB_NAME)

    /**
     * Loads the database from private internal SQLite (`notas.db`).
     * On first run after upgrading from JSON storage, silently migrates
     * `filesDir/notas.json` into SQLite and renames it to `notas.migrado.json.bak`.
     */
    suspend fun loadDatabase(): NotesDatabase = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            if (!dbHelper.isMigrationDone()) {
                performSilentMigrationIfNeeded()
            }
            val loaded = normalizeDatabase(dbHelper.readDatabase())
            val purged = purgeExpiredTrash(loaded)
            if (purged.notes.size != loaded.notes.size) {
                dbHelper.writeDatabase(purged, markMigrated = true)
            }
            purged
        }
    }

    private fun performSilentMigrationIfNeeded() {
        val oldFile = legacyJsonFile
        if (oldFile.exists()) {
            try {
                val raw = oldFile.readText(Charsets.UTF_8)
                val migrated = if (raw.isBlank()) {
                    NotesDatabase()
                } else {
                    normalizeDatabase(prettyJson.decodeFromString<NotesDatabase>(raw))
                }
                dbHelper.writeDatabase(migrated, markMigrated = true)
                // Safeguard old file by renaming it so migration never repeats
                val backupFile = File(context.filesDir, LEGACY_MIGRATED_NAME)
                if (backupFile.exists()) backupFile.delete()
                if (!oldFile.renameTo(backupFile)) {
                    runCatching {
                        oldFile.copyTo(backupFile, overwrite = true)
                        oldFile.delete()
                    }
                }
            } catch (_: Exception) {
                // Keep unreadable legacy file as backup so user never loses data silently
                runCatching {
                    val corruptBackup = File(
                        context.filesDir,
                        "notas.corrupto.${System.currentTimeMillis()}.json"
                    )
                    if (!oldFile.renameTo(corruptBackup)) {
                        oldFile.copyTo(corruptBackup, overwrite = true)
                        oldFile.delete()
                    }
                }
                if (!dbHelper.hasAnyNotes()) {
                    dbHelper.writeDatabase(NotesDatabase(), markMigrated = true)
                } else {
                    dbHelper.markMigrationDone()
                }
            }
        } else {
            if (!dbHelper.hasAnyNotes()) {
                dbHelper.writeDatabase(createStarterDatabase(), markMigrated = true)
            } else {
                dbHelper.markMigrationDone()
            }
        }
    }

    suspend fun saveDatabase(database: NotesDatabase): NotesDatabase = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            val updated = normalizeDatabase(database.copy(updatedAt = DateUtils.nowIso()))
            dbHelper.writeDatabase(updated, markMigrated = true)
            updated
        }
    }

    suspend fun mergeIntoSqlite(incoming: NotesDatabase): NotesDatabase = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            val normalizedIncoming = normalizeDatabase(incoming)
            normalizeDatabase(dbHelper.upsertMergedDatabase(normalizedIncoming))
        }
    }

    suspend fun replaceInSqlite(incoming: NotesDatabase): NotesDatabase = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            val updated = normalizeDatabase(incoming.copy(updatedAt = DateUtils.nowIso()))
            dbHelper.writeDatabase(updated, markMigrated = true)
            updated
        }
    }

    suspend fun readDatabaseForExport(): NotesDatabase = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            normalizeDatabase(dbHelper.readDatabase())
        }
    }

    suspend fun readRawJsonForBackup(): String = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            prettyJson.encodeToString(normalizeDatabase(dbHelper.readDatabase()))
        }
    }

    suspend fun parseAndValidateJson(rawJson: String): Result<NotesDatabase> =
        withContext(Dispatchers.Default) {
            runCatching {
                val decoded = prettyJson.decodeFromString<NotesDatabase>(rawJson)
                normalizeDatabase(decoded)
            }
        }

    /**
     * Queries the current database directly from SQLite and exports it as clean JSON.
     */
    suspend fun exportToUri(uri: Uri): Result<Int> = withContext(Dispatchers.IO) {
        runCatching {
            val snapshot = dbMutex.withLock { normalizeDatabase(dbHelper.readDatabase()) }
            val serialized = prettyJson.encodeToString(snapshot)
            context.contentResolver.openOutputStream(uri, "wt")?.use { out ->
                out.write(serialized.toByteArray(Charsets.UTF_8))
                out.flush()
            } ?: error("No se pudo abrir el destino para guardar el respaldo")
            snapshot.notes.size
        }
    }

    suspend fun readTextFromUri(uri: Uri): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("No se pudo leer el archivo seleccionado")
        }
    }

    suspend fun getShareableJsonFile(): File = withContext(Dispatchers.IO) {
        val snapshot = dbMutex.withLock { normalizeDatabase(dbHelper.readDatabase()) }
        val sharedDir = File(context.cacheDir, "shared").apply { mkdirs() }
        val target = File(sharedDir, AUTO_BACKUP_FILE_NAME)
        target.writeText(prettyJson.encodeToString(snapshot), Charsets.UTF_8)
        target
    }

    fun getFileSizeBytes(): Long = if (sqliteFile.exists()) sqliteFile.length() else 0L

    fun loadThemeMode(): ThemeMode {
        val saved = prefs.getString(KEY_THEME_MODE, ThemeMode.SYSTEM.name)
        return runCatching { ThemeMode.valueOf(saved ?: ThemeMode.SYSTEM.name) }
            .getOrDefault(ThemeMode.SYSTEM)
    }

    fun saveThemeMode(mode: ThemeMode) {
        prefs.edit().putString(KEY_THEME_MODE, mode.name).apply()
    }

    fun loadIsGridView(): Boolean = prefs.getBoolean(KEY_GRID_VIEW, true)

    fun saveIsGridView(isGrid: Boolean) {
        prefs.edit().putBoolean(KEY_GRID_VIEW, isGrid).apply()
    }

    fun loadSortOrder(): SortOrder {
        val saved = prefs.getString(KEY_SORT_ORDER, SortOrder.CUSTOM.name)
        return runCatching { SortOrder.valueOf(saved ?: SortOrder.CUSTOM.name) }
            .getOrDefault(SortOrder.CUSTOM)
    }

    fun saveSortOrder(order: SortOrder) {
        prefs.edit().putString(KEY_SORT_ORDER, order.name).apply()
    }

    fun loadDefaultTextNote(): Boolean = prefs.getBoolean(KEY_DEFAULT_TEXT_NOTE, false)

    fun saveDefaultTextNote(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DEFAULT_TEXT_NOTE, enabled).apply()
    }

    fun loadAddNewItemsAtBottom(): Boolean = prefs.getBoolean(KEY_ADD_NEW_ITEMS_BOTTOM, true)

    fun saveAddNewItemsAtBottom(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_ADD_NEW_ITEMS_BOTTOM, enabled).apply()
    }

    fun loadMoveCheckedToBottom(): Boolean = prefs.getBoolean(KEY_MOVE_CHECKED_BOTTOM, true)

    fun saveMoveCheckedToBottom(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_MOVE_CHECKED_BOTTOM, enabled).apply()
    }

    fun loadShowRichLinkPreviews(): Boolean = prefs.getBoolean(KEY_SHOW_LINK_PREVIEWS, false)

    fun saveShowRichLinkPreviews(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_SHOW_LINK_PREVIEWS, enabled).apply()
    }

    fun loadAutoBackupEnabled(): Boolean = prefs.getBoolean(KEY_AUTO_BACKUP_ENABLED, false)

    fun saveAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_AUTO_BACKUP_ENABLED, enabled).apply()
    }

    fun loadBackupFolderUri(): String? = prefs.getString(KEY_BACKUP_FOLDER_URI, null)

    fun loadBackupFolderName(): String? = prefs.getString(KEY_BACKUP_FOLDER_NAME, null)

    fun loadLastBackupIso(): String? = prefs.getString(KEY_LAST_BACKUP_ISO, null)

    fun loadDriveLastBackupIso(): String? = prefs.getString(KEY_DRIVE_LAST_BACKUP_ISO, null)

    fun saveDriveLastBackupIso(iso: String) {
        prefs.edit().putString(KEY_DRIVE_LAST_BACKUP_ISO, iso).apply()
    }

    fun loadDriveAutoBackupEnabled(): Boolean = prefs.getBoolean(KEY_DRIVE_AUTO_BACKUP, false)

    fun saveDriveAutoBackupEnabled(enabled: Boolean) {
        prefs.edit().putBoolean(KEY_DRIVE_AUTO_BACKUP, enabled).apply()
    }

    fun loadDriveFileId(): String? = prefs.getString(KEY_DRIVE_FILE_ID, null)

    fun saveDriveFileId(fileId: String) {
        prefs.edit().putString(KEY_DRIVE_FILE_ID, fileId).apply()
    }

    fun clearDriveState() {
        prefs.edit()
            .remove(KEY_DRIVE_FILE_ID)
            .remove(KEY_DRIVE_LAST_BACKUP_ISO)
            .putBoolean(KEY_DRIVE_AUTO_BACKUP, false)
            .apply()
    }

    fun saveBackupFolder(treeUri: Uri): String {
        val takeFlags = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
        runCatching {
            context.contentResolver.takePersistableUriPermission(treeUri, takeFlags)
        }
        val docId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }.getOrNull().orEmpty()
        val friendlyName = docId.substringAfterLast(':').substringAfterLast('/').ifBlank {
            treeUri.lastPathSegment?.substringAfterLast(':').orEmpty()
                .ifBlank { context.getString(com.notas.wlk.R.string.backups_selected_folder) }
        }
        val oldFolder = prefs.getString(KEY_BACKUP_FOLDER_URI, null)
        val editor = prefs.edit()
            .putString(KEY_BACKUP_FOLDER_URI, treeUri.toString())
            .putString(KEY_BACKUP_FOLDER_NAME, friendlyName)
            .putBoolean(KEY_AUTO_BACKUP_ENABLED, true)
        if (oldFolder != treeUri.toString()) {
            editor.remove(KEY_BACKUP_FILE_URI)
        }
        editor.apply()
        return friendlyName
    }

    /**
     * Reads current notes directly from SQLite and writes them to a SINGLE fixed JSON file
     * (`respaldo-notas.json`) inside the chosen SAF folder, overwriting in place.
     */
    suspend fun writeAutoBackupFromSqlite(): Result<String> = withContext(Dispatchers.IO) {
        dbMutex.withLock {
            runCatching {
                val treeUriStr = prefs.getString(KEY_BACKUP_FOLDER_URI, null)
                    ?: error("No hay carpeta de respaldo configurada")
                val treeUri = Uri.parse(treeUriStr)
                val resolver = context.contentResolver
                val snapshot = normalizeDatabase(dbHelper.readDatabase())
                val serialized = prettyJson.encodeToString(snapshot).toByteArray(Charsets.UTF_8)

                // 1. Try cached document URI first (always overwrites same file)
                val cachedFileUriStr = prefs.getString(KEY_BACKUP_FILE_URI, null)
                var targetDocUri: Uri? = cachedFileUriStr?.let { Uri.parse(it) }
                if (targetDocUri != null && !documentExists(targetDocUri)) {
                    targetDocUri = null
                }

                // 2. Otherwise search folder for existing `respaldo-notas.json` (never duplicate!)
                if (targetDocUri == null) {
                    targetDocUri = findChildDocumentByName(treeUri, AUTO_BACKUP_FILE_NAME)
                }

                // 3. Only if not present at all, create it once
                if (targetDocUri == null) {
                    val parentDocId = DocumentsContract.getTreeDocumentId(treeUri)
                    val parentDocUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocId)
                    targetDocUri = DocumentsContract.createDocument(
                        resolver,
                        parentDocUri,
                        "application/json",
                        AUTO_BACKUP_FILE_NAME
                    ) ?: error("No se pudo crear el archivo de respaldo")
                }

                prefs.edit().putString(KEY_BACKUP_FILE_URI, targetDocUri.toString()).apply()

                val written = resolver.openOutputStream(targetDocUri, "rwt")?.use { out ->
                    out.write(serialized)
                    out.flush()
                    true
                } ?: false
                if (!written) {
                    resolver.openOutputStream(targetDocUri, "wt")?.use { out ->
                        out.write(serialized)
                        out.flush()
                    } ?: error("No se pudo escribir en el archivo de respaldo")
                }

                val now = DateUtils.nowIso()
                prefs.edit().putString(KEY_LAST_BACKUP_ISO, now).apply()
                now
            }
        }
    }

    private fun documentExists(docUri: Uri): Boolean {
        return runCatching {
            context.contentResolver.query(
                docUri,
                arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID),
                null,
                null,
                null
            )?.use { cursor ->
                cursor.moveToFirst()
            } ?: false
        }.getOrDefault(false)
    }

    private fun findChildDocumentByName(treeUri: Uri, targetName: String): Uri? {
        return runCatching {
            val treeDocId = DocumentsContract.getTreeDocumentId(treeUri)
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, treeDocId)
            context.contentResolver.query(
                childrenUri,
                arrayOf(
                    DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                    DocumentsContract.Document.COLUMN_DISPLAY_NAME
                ),
                null,
                null,
                null
            )?.use { cursor ->
                val idCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameCol = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                while (cursor.moveToNext()) {
                    val name = if (nameCol >= 0) cursor.getString(nameCol) else null
                    if (name == targetName && idCol >= 0) {
                        val docId = cursor.getString(idCol)
                        return@runCatching DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    }
                }
                null
            }
        }.getOrNull()
    }

    private fun purgeExpiredTrash(db: NotesDatabase): NotesDatabase {
        val nowMillis = System.currentTimeMillis()
        val kept = db.notes.filterNot { note ->
            if (!note.isTrashed) return@filterNot false
            val ts = note.trashedAt ?: note.updatedAt
            val trashedMs = DateUtils.parseIsoMillis(ts)
            trashedMs > 0L && (nowMillis - trashedMs) >= TRASH_RETENTION_MS
        }
        return if (kept.size == db.notes.size) db else db.copy(notes = kept, updatedAt = DateUtils.nowIso())
    }

    private fun normalizeDatabase(db: NotesDatabase): NotesDatabase {
        val noteLabels = db.notes.flatMap { it.labels }
        val allLabels = (db.labels + noteLabels)
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinctBy { it.lowercase() }
        val canonicalMap = allLabels.associateBy { it.lowercase() }
        val normalizedNotes = db.notes.map { note ->
            val mappedLabels = note.labels
                .mapNotNull { canonicalMap[it.trim().lowercase()] }
                .distinct()
            val cleanChecklist = if (note.checklist.isNotEmpty()) {
                note.checklist.map { item ->
                    if (item.id.isBlank()) item.copy(id = java.util.UUID.randomUUID().toString())
                    else item
                }
            } else {
                emptyList()
            }
            note.copy(
                id = note.id.ifBlank { java.util.UUID.randomUUID().toString() },
                labels = mappedLabels,
                checklist = cleanChecklist
            )
        }
        return db.copy(
            schemaVersion = 1,
            labels = allLabels,
            notes = normalizedNotes
        )
    }

    private fun createStarterDatabase(): NotesDatabase {
        val now = DateUtils.nowIso()
        val personal = context.getString(com.notas.wlk.R.string.starter_label_personal)
        val ideas = context.getString(com.notas.wlk.R.string.starter_label_ideas)
        val work = context.getString(com.notas.wlk.R.string.starter_label_work)
        return NotesDatabase(
            schemaVersion = 1,
            updatedAt = now,
            labels = listOf(personal, ideas, work),
            notes = listOf(
                Note(
                    title = context.getString(com.notas.wlk.R.string.starter_note1_title),
                    content = context.getString(com.notas.wlk.R.string.starter_note1_content),
                    type = NoteType.TEXT,
                    color = NoteColor.SAND,
                    labels = listOf(ideas),
                    isPinned = true,
                    createdAt = now,
                    updatedAt = now
                ),
                Note(
                    title = context.getString(com.notas.wlk.R.string.starter_note2_title),
                    type = NoteType.CHECKLIST,
                    checklist = listOf(
                        ChecklistItem(text = context.getString(com.notas.wlk.R.string.starter_note2_item1), checked = true),
                        ChecklistItem(text = context.getString(com.notas.wlk.R.string.starter_note2_item2), checked = false),
                        ChecklistItem(text = context.getString(com.notas.wlk.R.string.starter_note2_item3), checked = false)
                    ),
                    color = NoteColor.MINT,
                    labels = listOf(personal),
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now
                ),
                Note(
                    title = context.getString(com.notas.wlk.R.string.starter_note3_title),
                    content = context.getString(com.notas.wlk.R.string.starter_note3_content),
                    type = NoteType.TEXT,
                    color = NoteColor.FOG,
                    labels = listOf(work),
                    isPinned = false,
                    createdAt = now,
                    updatedAt = now
                )
            )
        )
    }
}
