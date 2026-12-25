package com.notas.wlk.ui

import android.app.Activity
import android.content.ClipData
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.provider.OpenableColumns
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.zIndex
import kotlin.math.roundToInt
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.SearchOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.FileUpload
import androidx.compose.material.icons.outlined.FilterAlt
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Lightbulb
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.notas.wlk.R
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.notas.wlk.data.NavSection
import com.notas.wlk.data.Note
import com.notas.wlk.data.NoteColor
import com.notas.wlk.data.NoteRepository
import com.notas.wlk.data.NoteType
import com.notas.wlk.data.SortOrder
import com.notas.wlk.data.ThemeMode
import com.notas.wlk.data.TypeFilter
import com.notas.wlk.ui.components.BackupsScreen
import com.notas.wlk.ui.components.ManageLabelsDialog
import com.notas.wlk.ui.components.NoteCard
import com.notas.wlk.ui.components.NoteEditorDialog
import com.notas.wlk.ui.components.SettingsDialog
import com.notas.wlk.ui.theme.containerColor
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KeepApp(viewModel: NotesViewModel) {
    val state by viewModel.uiState.collectAsState()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    val systemDark = isSystemInDarkTheme()
    val isDark = when (state.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    var showManageLabels by remember { mutableStateOf(false) }
    var showBackups by remember { mutableStateOf(false) }
    var showSettings by remember { mutableStateOf(false) }
    var showEmptyTrashConfirm by remember { mutableStateOf(false) }
    var showSelectionColorBar by remember { mutableStateOf(false) }
    var showFiltersBar by remember { mutableStateOf(false) }
    var showSortSheet by remember { mutableStateOf(false) }
    var showArchiveSearch by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }

    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val dragSlopPx = remember(density) { with(density) { 10.dp.toPx() } }
    val gridState = rememberLazyStaggeredGridState()
    val listState = rememberLazyListState()

    var draggingNoteId by remember { mutableStateOf<String?>(null) }
    var fingerInCardOffset by remember { mutableStateOf(Offset.Zero) }
    var fingerInViewport by remember { mutableStateOf(Offset.Zero) }
    var dragStartViewport by remember { mutableStateOf(Offset.Zero) }
    var hasDraggedPastSlop by remember { mutableStateOf(false) }
    var selectionWasEmptyOnDragStart by remember { mutableStateOf(false) }
    var lastSwapMs by remember { mutableLongStateOf(0L) }

    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }
    BackHandler(enabled = state.selectedNoteIds.isNotEmpty()) {
        showSelectionColorBar = false
        viewModel.clearSelection()
    }
    BackHandler(enabled = showArchiveSearch) {
        showArchiveSearch = false
        viewModel.updateSearchQuery("")
    }
    BackHandler(enabled = fabExpanded) { fabExpanded = false }

    LaunchedEffect(state.currentSection, state.selectedNoteIds.isNotEmpty()) {
        if (state.currentSection is NavSection.Trash || state.selectedNoteIds.isNotEmpty()) {
            fabExpanded = false
        }
        if (state.currentSection !is NavSection.Archive) {
            showArchiveSearch = false
        }
    }

    // SAF Export notas.json
    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            viewModel.exportDatabaseToUri(uri)
        }
    }

    // SAF Import notas.json
    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            var fileName = NoteRepository.FILE_NAME
            runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIndex >= 0 && cursor.moveToFirst()) {
                        fileName = cursor.getString(nameIndex) ?: NoteRepository.FILE_NAME
                    }
                }
            }
            viewModel.prepareImportFromUri(uri, fileName)
        }
    }

    // SAF Pick folder for single-file automatic backup
    val backupFolderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            viewModel.setBackupFolder(uri)
        }
    }

    // Optional Google Sign-In launcher (only triggered manually in Copias de seguridad)
    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        viewModel.onGoogleSignInResult(result.data)
    }

    val driveConsentLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            viewModel.backupToDriveNow()
        }
    }

    // Share notas.json file via FileProvider
    val shareJsonFile: () -> Unit = {
        scope.launch {
            runCatching {
                val file = viewModel.getShareableJsonFile()
                val uri = FileProvider.getUriForFile(
                    context,
                    "${context.packageName}.fileprovider",
                    file
                )
                val intent = Intent(Intent.ACTION_SEND).apply {
                    type = "application/json"
                    putExtra(Intent.EXTRA_STREAM, uri)
                    putExtra(Intent.EXTRA_SUBJECT, NoteRepository.FILE_NAME)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(Intent.createChooser(intent, "Compartir ${NoteRepository.FILE_NAME}"))
            }.onFailure {
                snackbarHostState.showSnackbar("No se pudo compartir el archivo JSON")
            }
        }
    }

    val sharePlainText: (String) -> Unit = { text ->
        if (text.isBlank()) {
            Toast.makeText(
                context,
                context.getString(R.string.msg_note_no_content_share),
                Toast.LENGTH_SHORT
            ).show()
        } else {
            val sendIntent = Intent(Intent.ACTION_SEND).apply {
                type = "text/plain"
                putExtra(Intent.EXTRA_TEXT, text)
                clipData = ClipData.newPlainText(null, text)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooser = Intent.createChooser(sendIntent, context.getString(R.string.msg_share_title))
            val activity = context.findActivity()
            runCatching {
                if (activity != null) {
                    activity.startActivity(chooser)
                } else {
                    chooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    context.startActivity(chooser)
                }
            }.onFailure {
                // Fallback for very large notes (TransactionTooLargeException) or strict ROMs
                scope.launch {
                    val fileFallback = runCatching {
                        val uri = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                            val sharedDir = java.io.File(context.cacheDir, "shared").apply { mkdirs() }
                            val target = java.io.File(sharedDir, "nota.txt")
                            target.writeText(text, Charsets.UTF_8)
                            FileProvider.getUriForFile(
                                context,
                                "${context.packageName}.fileprovider",
                                target
                            )
                        }
                        val fileIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_STREAM, uri)
                            clipData = ClipData.newUri(context.contentResolver, "nota", uri)
                            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                        }
                        val fileChooser = Intent.createChooser(fileIntent, context.getString(R.string.msg_share_title))
                        if (activity != null) {
                            activity.startActivity(fileChooser)
                        } else {
                            fileChooser.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                            context.startActivity(fileChooser)
                        }
                    }
                    if (fileFallback.isFailure) {
                        Toast.makeText(
                            context,
                            context.getString(R.string.msg_share_error),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.driveConsentIntent.collect { intent ->
            runCatching { driveConsentLauncher.launch(intent) }
        }
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { event ->
            val result = snackbarHostState.showSnackbar(
                message = event.message,
                actionLabel = if (event.undoAvailable) context.getString(R.string.action_undo) else null,
                duration = SnackbarDuration.Short
            )
            if (result == SnackbarResult.ActionPerformed && event.undoAvailable) {
                viewModel.undoLastAction()
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
    ModalNavigationDrawer(
        drawerState = drawerState,
        gesturesEnabled = state.editingNote == null && !showManageLabels && !showBackups && !showSettings,
        drawerContent = {
            ModalDrawerSheet(modifier = Modifier.width(300.dp)) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 12.dp)
                ) {
                    // Drawer header (solo texto, sin ícono)
                    Text(
                        text = stringResource(R.string.nav_notes),
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Bold),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 16.dp)
                    )

                    Spacer(modifier = Modifier.height(6.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_notes)) },
                        icon = { Icon(Icons.Outlined.Lightbulb, contentDescription = null) },
                        badge = {
                            if (state.activeNotesCount > 0) {
                                Text(
                                    text = state.activeNotesCount.toString(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        selected = state.currentSection is NavSection.Notes,
                        onClick = {
                            viewModel.selectSection(NavSection.Notes)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(6.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 24.dp, end = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = stringResource(R.string.nav_labels_header),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = {
                            scope.launch { drawerState.close() }
                            showManageLabels = true
                        }) {
                            Text(stringResource(R.string.action_edit), style = MaterialTheme.typography.labelMedium)
                        }
                    }

                    state.database.labels.forEach { label ->
                        val count = state.labelCount(label)
                        NavigationDrawerItem(
                            label = {
                                Text(text = label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            },
                            icon = { Icon(Icons.AutoMirrored.Outlined.Label, contentDescription = null) },
                            badge = {
                                if (count > 0) {
                                    Text(text = count.toString(), style = MaterialTheme.typography.labelMedium)
                                }
                            },
                            selected = state.currentSection == NavSection.Label(label),
                            onClick = {
                                viewModel.selectSection(NavSection.Label(label))
                                scope.launch { drawerState.close() }
                            },
                            modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                        )
                    }

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_create_label)) },
                        icon = { Icon(Icons.Outlined.Add, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showManageLabels = true
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_archive)) },
                        icon = { Icon(Icons.Outlined.Archive, contentDescription = null) },
                        badge = {
                            if (state.archivedNotesCount > 0) {
                                Text(
                                    text = state.archivedNotesCount.toString(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        selected = state.currentSection is NavSection.Archive,
                        onClick = {
                            viewModel.selectSection(NavSection.Archive)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_trash)) },
                        icon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                        badge = {
                            if (state.trashedNotesCount > 0) {
                                Text(
                                    text = state.trashedNotesCount.toString(),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        },
                        selected = state.currentSection is NavSection.Trash,
                        onClick = {
                            viewModel.selectSection(NavSection.Trash)
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    Spacer(modifier = Modifier.height(8.dp))
                    HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
                    Spacer(modifier = Modifier.height(8.dp))

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_backups)) },
                        icon = { Icon(Icons.Outlined.Backup, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showBackups = true
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )

                    NavigationDrawerItem(
                        label = { Text(stringResource(R.string.nav_settings)) },
                        icon = { Icon(Icons.Outlined.Settings, contentDescription = null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            showSettings = true
                        },
                        modifier = Modifier.padding(NavigationDrawerItemDefaults.ItemPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = {
                SnackbarHost(snackbarHostState) { data ->
                    key(data) {
                        val dismissState = rememberSwipeToDismissBoxState(
                            confirmValueChange = { value ->
                                if (value != SwipeToDismissBoxValue.Settled) {
                                    data.dismiss()
                                    true
                                } else {
                                    false
                                }
                            }
                        )
                        SwipeToDismissBox(
                            state = dismissState,
                            backgroundContent = {},
                            enableDismissFromStartToEnd = true,
                            enableDismissFromEndToStart = true
                        ) {
                            Snackbar(
                                snackbarData = data,
                                shape = RoundedCornerShape(12.dp)
                            )
                        }
                    }
                }
            },
            floatingActionButton = {
                if (state.currentSection !is NavSection.Trash && state.selectedNoteIds.isEmpty()) {
                    ExpandableCreateFab(
                        expanded = fabExpanded,
                        defaultTextNote = state.defaultTextNote,
                        onPrimaryClick = {
                            if (state.defaultTextNote && !fabExpanded) {
                                viewModel.openNewNote(NoteType.TEXT)
                            } else {
                                fabExpanded = !fabExpanded
                            }
                        },
                        onPrimaryLongClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            fabExpanded = true
                        },
                        onCreateChecklist = {
                            fabExpanded = false
                            viewModel.openNewNote(NoteType.CHECKLIST)
                        },
                        onCreateText = {
                            fabExpanded = false
                            viewModel.openNewNote(NoteType.TEXT)
                        }
                    )
                }
            }
        ) { innerPadding ->
            Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Top Bar (Selection Mode vs Keep Floating Search Pill)
                if (state.selectedNoteIds.isNotEmpty()) {
                    val allVisibleSelected = state.filteredNotes.isNotEmpty() &&
                        state.filteredNotes.all { it.id in state.selectedNoteIds }
                    SelectionTopBar(
                        selectedCount = state.selectedNoteIds.size,
                        allSelected = allVisibleSelected,
                        inTrash = state.currentSection is NavSection.Trash,
                        inArchive = state.currentSection is NavSection.Archive,
                        onClear = {
                            showSelectionColorBar = false
                            viewModel.clearSelection()
                        },
                        onSelectAll = {
                            if (allVisibleSelected) {
                                showSelectionColorBar = false
                                viewModel.clearSelection()
                            } else {
                                viewModel.selectAllVisible()
                            }
                        },
                        onPin = { viewModel.togglePin(state.selectedNoteIds) },
                        onToggleColors = { showSelectionColorBar = !showSelectionColorBar },
                        onArchive = {
                            showSelectionColorBar = false
                            viewModel.archiveNotes(state.selectedNoteIds)
                        },
                        onUnarchive = {
                            showSelectionColorBar = false
                            viewModel.unarchiveNotes(state.selectedNoteIds)
                        },
                        onTrash = {
                            showSelectionColorBar = false
                            viewModel.trashNotes(state.selectedNoteIds)
                        },
                        onRestore = {
                            showSelectionColorBar = false
                            viewModel.restoreNotes(state.selectedNoteIds)
                        },
                        onDeleteForever = {
                            showSelectionColorBar = false
                            viewModel.deleteNotesForever(state.selectedNoteIds)
                        },
                        onEmptyTrash = {
                            showSelectionColorBar = false
                            viewModel.clearSelection()
                            showEmptyTrashConfirm = true
                        }
                    )

                    AnimatedVisibility(visible = showSelectionColorBar && state.currentSection !is NavSection.Trash) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            NoteColor.entries.forEach { colorOption ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(colorOption.containerColor(isDark))
                                        .border(
                                            1.dp,
                                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f),
                                            CircleShape
                                        )
                                        .clickable {
                                            viewModel.setColor(state.selectedNoteIds, colorOption)
                                            showSelectionColorBar = false
                                        }
                                )
                            }
                        }
                    }
                } else if (state.currentSection is NavSection.Trash) {
                    TrashTopBar(
                        hasTrashedNotes = state.trashedNotesCount > 0,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onEmptyTrash = { showEmptyTrashConfirm = true }
                    )
                } else if (state.currentSection is NavSection.Archive && !showArchiveSearch && state.searchQuery.isBlank()) {
                    ArchiveTopBar(
                        isGridView = state.isGridView,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onSearchClick = { showArchiveSearch = true },
                        onToggleGrid = { viewModel.toggleGridView() }
                    )
                } else {
                    SearchPillBar(
                        section = state.currentSection,
                        query = state.searchQuery,
                        isGridView = state.isGridView,
                        hasActiveFilters = state.filterColor != null || state.filterType != TypeFilter.ALL,
                        isCustomSort = state.sortOrder == SortOrder.CUSTOM,
                        onMenuClick = { scope.launch { drawerState.open() } },
                        onQueryChange = { viewModel.updateSearchQuery(it) },
                        onToggleGrid = { viewModel.toggleGridView() },
                        onOpenSort = { showSortSheet = true },
                        onToggleFilters = { showFiltersBar = !showFiltersBar }
                    )

                    AnimatedVisibility(
                        visible = showFiltersBar ||
                            state.searchQuery.isNotBlank() ||
                            state.filterColor != null ||
                            state.filterType != TypeFilter.ALL
                    ) {
                        FiltersStrip(
                            selectedType = state.filterType,
                            selectedColor = state.filterColor,
                            isDark = isDark,
                            onSelectType = { viewModel.setTypeFilter(it) },
                            onSelectColor = { viewModel.setColorFilter(it) },
                            onClearAll = {
                                viewModel.clearFilters()
                                showFiltersBar = false
                            }
                        )
                    }
                }

                // Main Notes Area
                if (state.isLoading) {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                } else {
                    val notes = state.filteredNotes
                    if (notes.isEmpty()) {
                        EmptyNotesState(
                            section = state.currentSection,
                            isFiltering = state.searchQuery.isNotBlank() ||
                                state.filterColor != null ||
                                state.filterType != TypeFilter.ALL
                        )
                    } else {
                        val pinned = state.pinnedNotes
                        val others = state.otherNotes
                        val currentPinnedIds by rememberUpdatedState(pinned.map { it.id }.toSet())
                        val currentOtherIds by rememberUpdatedState(others.map { it.id }.toSet())
                        val currentSelectedIds by rememberUpdatedState(state.selectedNoteIds)
                        val canReorder = state.currentSection !is NavSection.Trash &&
                            state.searchQuery.isBlank() &&
                            state.filterColor == null &&
                            state.filterType == TypeFilter.ALL

                        val onCardClick: (Note) -> Unit = { note ->
                            if (state.selectedNoteIds.isNotEmpty()) {
                                viewModel.toggleNoteSelection(note.id)
                            } else {
                                viewModel.openNoteForEdit(note)
                            }
                        }

                        if (state.isGridView) {
                            LazyVerticalStaggeredGrid(
                                state = gridState,
                                columns = StaggeredGridCells.Fixed(2),
                                userScrollEnabled = draggingNoteId == null,
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 120.dp
                                ),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalItemSpacing = 8.dp,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (pinned.isNotEmpty()) {
                                    item(
                                        span = StaggeredGridItemSpan.FullLine,
                                        key = "hdr_pinned",
                                        contentType = "header"
                                    ) {
                                        SectionHeader(stringResource(R.string.section_pinned))
                                    }
                                    items(
                                        items = pinned,
                                        key = { it.id },
                                        contentType = { "note" }
                                    ) { note ->
                                        val isDragging = draggingNoteId == note.id
                                        val isSelected = note.id in state.selectedNoteIds
                                        val itemInfo = if (isDragging) {
                                            gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id }
                                        } else null
                                        val translation = if (isDragging && itemInfo != null) {
                                            Offset(
                                                x = fingerInViewport.x - (itemInfo.offset.x + fingerInCardOffset.x),
                                                y = fingerInViewport.y - (itemInfo.offset.y + fingerInCardOffset.y)
                                            )
                                        } else Offset.Zero

                                        NoteCard(
                                            note = note,
                                            isDark = isDark,
                                            isSelected = isSelected,
                                        inSelectionMode = state.selectedNoteIds.isNotEmpty(),
                                        moveCheckedToBottom = state.moveCheckedToBottom,
                                        showRichLinkPreviews = state.showRichLinkPreviews,
                                            isDragging = isDragging && hasDraggedPastSlop,
                                            onToggleChecklistItem = { itemId ->
                                                viewModel.toggleChecklistItemFromCard(note.id, itemId)
                                            },
                                            modifier = Modifier
                                                .zIndex(if (isDragging) 10f else 0f)
                                                .graphicsLayer {
                                                    translationX = translation.x
                                                    translationY = translation.y
                                                    if (isDragging && hasDraggedPastSlop) {
                                                        scaleX = 1.04f
                                                        scaleY = 1.04f
                                                        alpha = 0.94f
                                                    }
                                                }
                                                .clickable(enabled = draggingNoteId == null) {
                                                    onCardClick(note)
                                                }
                                                .pointerInput(note.id, canReorder) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { startInCard ->
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val wasSelected = note.id in currentSelectedIds
                                                            val hadNoneSelected = currentSelectedIds.isEmpty()
                                                            viewModel.toggleNoteSelection(note.id)
                                                            // When already in selection mode, do not allow dragging other notes
                                                            if (!canReorder || !hadNoneSelected) {
                                                                return@detectDragGesturesAfterLongPress
                                                            }
                                                            val info = gridState.layoutInfo.visibleItemsInfo
                                                                .firstOrNull { it.key == note.id }
                                                            if (info != null) {
                                                                val startVP = Offset(
                                                                    info.offset.x + startInCard.x,
                                                                    info.offset.y + startInCard.y
                                                                )
                                                                fingerInCardOffset = startInCard
                                                                fingerInViewport = startVP
                                                                dragStartViewport = startVP
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = !wasSelected
                                                                draggingNoteId = note.id
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            if (draggingNoteId != note.id) return@detectDragGesturesAfterLongPress
                                                            change.consume()
                                                            fingerInViewport += dragAmount
                                                            if (!hasDraggedPastSlop &&
                                                                (fingerInViewport - dragStartViewport).getDistance() > dragSlopPx
                                                            ) {
                                                                hasDraggedPastSlop = true
                                                            }
                                                            if (hasDraggedPastSlop) {
                                                                val now = System.currentTimeMillis()
                                                                if (now - lastSwapMs > 120L) {
                                                                    val sameGroup = currentPinnedIds
                                                                    val target = gridState.layoutInfo.visibleItemsInfo
                                                                        .firstOrNull { info ->
                                                                            val k = info.key as? String ?: return@firstOrNull false
                                                                            k != note.id && k in sameGroup &&
                                                                                fingerInViewport.x >= info.offset.x &&
                                                                                fingerInViewport.x <= info.offset.x + info.size.width &&
                                                                                fingerInViewport.y >= info.offset.y &&
                                                                                fingerInViewport.y <= info.offset.y + info.size.height
                                                                        }
                                                                    val targetId = target?.key as? String
                                                                    if (targetId != null) {
                                                                        lastSwapMs = now
                                                                        viewModel.reorderNoteInMemory(note.id, targetId)
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            if (draggingNoteId == note.id) {
                                                                if (hasDraggedPastSlop) {
                                                                    viewModel.persistCurrentOrder()
                                                                    if (selectionWasEmptyOnDragStart) {
                                                                        viewModel.clearSelection()
                                                                    }
                                                                }
                                                                draggingNoteId = null
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = false
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            if (draggingNoteId == note.id) {
                                                                if (hasDraggedPastSlop) {
                                                                    viewModel.persistCurrentOrder()
                                                                    if (selectionWasEmptyOnDragStart) {
                                                                        viewModel.clearSelection()
                                                                    }
                                                                }
                                                                draggingNoteId = null
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = false
                                                            }
                                                        }
                                                    )
                                                }
                                        )
                                    }
                                    if (others.isNotEmpty()) {
                                        item(
                                            span = StaggeredGridItemSpan.FullLine,
                                            key = "hdr_others",
                                            contentType = "header"
                                        ) {
                                            SectionHeader(stringResource(R.string.section_others), topPadding = 12.dp)
                                        }
                                    }
                                }
                                items(
                                    items = others,
                                    key = { it.id },
                                    contentType = { "note" }
                                ) { note ->
                                    val isDragging = draggingNoteId == note.id
                                    val isSelected = note.id in state.selectedNoteIds
                                    val itemInfo = if (isDragging) {
                                        gridState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id }
                                    } else null
                                    val translation = if (isDragging && itemInfo != null) {
                                        Offset(
                                            x = fingerInViewport.x - (itemInfo.offset.x + fingerInCardOffset.x),
                                            y = fingerInViewport.y - (itemInfo.offset.y + fingerInCardOffset.y)
                                        )
                                    } else Offset.Zero

                                    NoteCard(
                                        note = note,
                                        isDark = isDark,
                                        isSelected = isSelected,
                                        inSelectionMode = state.selectedNoteIds.isNotEmpty(),
                                        moveCheckedToBottom = state.moveCheckedToBottom,
                                        showRichLinkPreviews = state.showRichLinkPreviews,
                                        isDragging = isDragging && hasDraggedPastSlop,
                                        onToggleChecklistItem = { itemId ->
                                            viewModel.toggleChecklistItemFromCard(note.id, itemId)
                                        },
                                        modifier = Modifier
                                            .zIndex(if (isDragging) 10f else 0f)
                                            .graphicsLayer {
                                                translationX = translation.x
                                                translationY = translation.y
                                                if (isDragging && hasDraggedPastSlop) {
                                                    scaleX = 1.04f
                                                    scaleY = 1.04f
                                                    alpha = 0.94f
                                                }
                                            }
                                            .clickable(enabled = draggingNoteId == null) {
                                                onCardClick(note)
                                            }
                                            .pointerInput(note.id, canReorder) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { startInCard ->
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        val wasSelected = note.id in currentSelectedIds
                                                        val hadNoneSelected = currentSelectedIds.isEmpty()
                                                        viewModel.toggleNoteSelection(note.id)
                                                        if (!canReorder || !hadNoneSelected) {
                                                            return@detectDragGesturesAfterLongPress
                                                        }
                                                        val info = gridState.layoutInfo.visibleItemsInfo
                                                            .firstOrNull { it.key == note.id }
                                                        if (info != null) {
                                                            val startVP = Offset(
                                                                info.offset.x + startInCard.x,
                                                                info.offset.y + startInCard.y
                                                            )
                                                            fingerInCardOffset = startInCard
                                                            fingerInViewport = startVP
                                                            dragStartViewport = startVP
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = !wasSelected
                                                            draggingNoteId = note.id
                                                        }
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        if (draggingNoteId != note.id) return@detectDragGesturesAfterLongPress
                                                        change.consume()
                                                        fingerInViewport += dragAmount
                                                        if (!hasDraggedPastSlop &&
                                                            (fingerInViewport - dragStartViewport).getDistance() > dragSlopPx
                                                        ) {
                                                            hasDraggedPastSlop = true
                                                        }
                                                        if (hasDraggedPastSlop) {
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastSwapMs > 120L) {
                                                                val sameGroup = currentOtherIds
                                                                val target = gridState.layoutInfo.visibleItemsInfo
                                                                    .firstOrNull { info ->
                                                                        val k = info.key as? String ?: return@firstOrNull false
                                                                        k != note.id && k in sameGroup &&
                                                                            fingerInViewport.x >= info.offset.x &&
                                                                            fingerInViewport.x <= info.offset.x + info.size.width &&
                                                                            fingerInViewport.y >= info.offset.y &&
                                                                            fingerInViewport.y <= info.offset.y + info.size.height
                                                                    }
                                                                val targetId = target?.key as? String
                                                                if (targetId != null) {
                                                                    lastSwapMs = now
                                                                    viewModel.reorderNoteInMemory(note.id, targetId)
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        if (draggingNoteId == note.id) {
                                                            if (hasDraggedPastSlop) {
                                                                viewModel.persistCurrentOrder()
                                                                if (selectionWasEmptyOnDragStart) {
                                                                    viewModel.clearSelection()
                                                                }
                                                            }
                                                            draggingNoteId = null
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = false
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        if (draggingNoteId == note.id) {
                                                            if (hasDraggedPastSlop) {
                                                                viewModel.persistCurrentOrder()
                                                                if (selectionWasEmptyOnDragStart) {
                                                                    viewModel.clearSelection()
                                                                }
                                                            }
                                                            draggingNoteId = null
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = false
                                                        }
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                state = listState,
                                userScrollEnabled = draggingNoteId == null,
                                contentPadding = PaddingValues(
                                    start = 12.dp,
                                    end = 12.dp,
                                    top = 8.dp,
                                    bottom = 120.dp
                                ),
                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxSize()
                            ) {
                                if (pinned.isNotEmpty()) {
                                    item(key = "hdr_pinned", contentType = "header") { SectionHeader(stringResource(R.string.section_pinned)) }
                                    items(
                                        items = pinned,
                                        key = { it.id },
                                        contentType = { "note" }
                                    ) { note ->
                                        val isDragging = draggingNoteId == note.id
                                        val isSelected = note.id in state.selectedNoteIds
                                        val itemInfo = if (isDragging) {
                                            listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id }
                                        } else null
                                        val translationY = if (isDragging && itemInfo != null) {
                                            fingerInViewport.y - (itemInfo.offset + fingerInCardOffset.y)
                                        } else 0f

                                        NoteCard(
                                            note = note,
                                            isDark = isDark,
                                            isSelected = isSelected,
                                        inSelectionMode = state.selectedNoteIds.isNotEmpty(),
                                        moveCheckedToBottom = state.moveCheckedToBottom,
                                        showRichLinkPreviews = state.showRichLinkPreviews,
                                            isDragging = isDragging && hasDraggedPastSlop,
                                            onToggleChecklistItem = { itemId ->
                                                viewModel.toggleChecklistItemFromCard(note.id, itemId)
                                            },
                                            modifier = Modifier
                                                .zIndex(if (isDragging) 10f else 0f)
                                                .graphicsLayer {
                                                    this.translationY = translationY
                                                    if (isDragging && hasDraggedPastSlop) {
                                                        scaleX = 1.02f
                                                        scaleY = 1.02f
                                                        alpha = 0.94f
                                                    }
                                                }
                                                .clickable(enabled = draggingNoteId == null) {
                                                    onCardClick(note)
                                                }
                                                .pointerInput(note.id, canReorder) {
                                                    detectDragGesturesAfterLongPress(
                                                        onDragStart = { startInCard ->
                                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                            val wasSelected = note.id in currentSelectedIds
                                                            val hadNoneSelected = currentSelectedIds.isEmpty()
                                                            viewModel.toggleNoteSelection(note.id)
                                                            if (!canReorder || !hadNoneSelected) {
                                                                return@detectDragGesturesAfterLongPress
                                                            }
                                                            val info = listState.layoutInfo.visibleItemsInfo
                                                                .firstOrNull { it.key == note.id }
                                                            if (info != null) {
                                                                val startVP = Offset(startInCard.x, info.offset + startInCard.y)
                                                                fingerInCardOffset = startInCard
                                                                fingerInViewport = startVP
                                                                dragStartViewport = startVP
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = !wasSelected
                                                                draggingNoteId = note.id
                                                            }
                                                        },
                                                        onDrag = { change, dragAmount ->
                                                            if (draggingNoteId != note.id) return@detectDragGesturesAfterLongPress
                                                            change.consume()
                                                            fingerInViewport += dragAmount
                                                            if (!hasDraggedPastSlop &&
                                                                (fingerInViewport - dragStartViewport).getDistance() > dragSlopPx
                                                            ) {
                                                                hasDraggedPastSlop = true
                                                            }
                                                            if (hasDraggedPastSlop) {
                                                                val now = System.currentTimeMillis()
                                                                if (now - lastSwapMs > 120L) {
                                                                    val sameGroup = currentPinnedIds
                                                                    val target = listState.layoutInfo.visibleItemsInfo
                                                                        .firstOrNull { info ->
                                                                            val k = info.key as? String ?: return@firstOrNull false
                                                                            k != note.id && k in sameGroup &&
                                                                                fingerInViewport.y >= info.offset &&
                                                                                fingerInViewport.y <= info.offset + info.size
                                                                        }
                                                                    val targetId = target?.key as? String
                                                                    if (targetId != null) {
                                                                        lastSwapMs = now
                                                                        viewModel.reorderNoteInMemory(note.id, targetId)
                                                                    }
                                                                }
                                                            }
                                                        },
                                                        onDragEnd = {
                                                            if (draggingNoteId == note.id) {
                                                                if (hasDraggedPastSlop) {
                                                                    viewModel.persistCurrentOrder()
                                                                    if (selectionWasEmptyOnDragStart) {
                                                                        viewModel.clearSelection()
                                                                    }
                                                                }
                                                                draggingNoteId = null
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = false
                                                            }
                                                        },
                                                        onDragCancel = {
                                                            if (draggingNoteId == note.id) {
                                                                if (hasDraggedPastSlop) {
                                                                    viewModel.persistCurrentOrder()
                                                                    if (selectionWasEmptyOnDragStart) {
                                                                        viewModel.clearSelection()
                                                                    }
                                                                }
                                                                draggingNoteId = null
                                                                hasDraggedPastSlop = false
                                                                selectionWasEmptyOnDragStart = false
                                                            }
                                                        }
                                                    )
                                                }
                                        )
                                    }
                                    if (others.isNotEmpty()) {
                                        item(key = "hdr_others", contentType = "header") {
                                            SectionHeader(stringResource(R.string.section_others), topPadding = 12.dp)
                                        }
                                    }
                                }
                                items(
                                    items = others,
                                    key = { it.id },
                                    contentType = { "note" }
                                ) { note ->
                                    val isDragging = draggingNoteId == note.id
                                    val isSelected = note.id in state.selectedNoteIds
                                    val itemInfo = if (isDragging) {
                                        listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == note.id }
                                    } else null
                                    val translationY = if (isDragging && itemInfo != null) {
                                        fingerInViewport.y - (itemInfo.offset + fingerInCardOffset.y)
                                    } else 0f

                                    NoteCard(
                                        note = note,
                                        isDark = isDark,
                                        isSelected = isSelected,
                                        inSelectionMode = state.selectedNoteIds.isNotEmpty(),
                                        moveCheckedToBottom = state.moveCheckedToBottom,
                                        showRichLinkPreviews = state.showRichLinkPreviews,
                                        isDragging = isDragging && hasDraggedPastSlop,
                                        onToggleChecklistItem = { itemId ->
                                            viewModel.toggleChecklistItemFromCard(note.id, itemId)
                                        },
                                        modifier = Modifier
                                            .zIndex(if (isDragging) 10f else 0f)
                                            .graphicsLayer {
                                                this.translationY = translationY
                                                if (isDragging && hasDraggedPastSlop) {
                                                    scaleX = 1.02f
                                                    scaleY = 1.02f
                                                    alpha = 0.94f
                                                }
                                            }
                                            .clickable(enabled = draggingNoteId == null) {
                                                onCardClick(note)
                                            }
                                            .pointerInput(note.id, canReorder) {
                                                detectDragGesturesAfterLongPress(
                                                    onDragStart = { startInCard ->
                                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                        val wasSelected = note.id in currentSelectedIds
                                                        val hadNoneSelected = currentSelectedIds.isEmpty()
                                                        viewModel.toggleNoteSelection(note.id)
                                                        if (!canReorder || !hadNoneSelected) {
                                                            return@detectDragGesturesAfterLongPress
                                                        }
                                                        val info = listState.layoutInfo.visibleItemsInfo
                                                            .firstOrNull { it.key == note.id }
                                                        if (info != null) {
                                                            val startVP = Offset(startInCard.x, info.offset + startInCard.y)
                                                            fingerInCardOffset = startInCard
                                                            fingerInViewport = startVP
                                                            dragStartViewport = startVP
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = !wasSelected
                                                            draggingNoteId = note.id
                                                        }
                                                    },
                                                    onDrag = { change, dragAmount ->
                                                        if (draggingNoteId != note.id) return@detectDragGesturesAfterLongPress
                                                        change.consume()
                                                        fingerInViewport += dragAmount
                                                        if (!hasDraggedPastSlop &&
                                                            (fingerInViewport - dragStartViewport).getDistance() > dragSlopPx
                                                        ) {
                                                            hasDraggedPastSlop = true
                                                        }
                                                        if (hasDraggedPastSlop) {
                                                            val now = System.currentTimeMillis()
                                                            if (now - lastSwapMs > 120L) {
                                                                val sameGroup = currentOtherIds
                                                                val target = listState.layoutInfo.visibleItemsInfo
                                                                    .firstOrNull { info ->
                                                                        val k = info.key as? String ?: return@firstOrNull false
                                                                        k != note.id && k in sameGroup &&
                                                                            fingerInViewport.y >= info.offset &&
                                                                            fingerInViewport.y <= info.offset + info.size
                                                                    }
                                                                val targetId = target?.key as? String
                                                                if (targetId != null) {
                                                                    lastSwapMs = now
                                                                    viewModel.reorderNoteInMemory(note.id, targetId)
                                                                }
                                                            }
                                                        }
                                                    },
                                                    onDragEnd = {
                                                        if (draggingNoteId == note.id) {
                                                            if (hasDraggedPastSlop) {
                                                                viewModel.persistCurrentOrder()
                                                                if (selectionWasEmptyOnDragStart) {
                                                                    viewModel.clearSelection()
                                                                }
                                                            }
                                                            draggingNoteId = null
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = false
                                                        }
                                                    },
                                                    onDragCancel = {
                                                        if (draggingNoteId == note.id) {
                                                            if (hasDraggedPastSlop) {
                                                                viewModel.persistCurrentOrder()
                                                                if (selectionWasEmptyOnDragStart) {
                                                                    viewModel.clearSelection()
                                                                }
                                                            }
                                                            draggingNoteId = null
                                                            hasDraggedPastSlop = false
                                                            selectionWasEmptyOnDragStart = false
                                                        }
                                                    }
                                                )
                                            }
                                    )
                                }
                            }
                        }
                    }
                }
            }
            // Dimmed backdrop when expandable FAB is open (tap outside to close)
            AnimatedVisibility(
                visible = fabExpanded,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.28f))
                        .clickable { fabExpanded = false }
                )
            }
            }
        }
    }

    // Note Editor Dialog
    state.editingNote?.let { note ->
        NoteEditorDialog(
            initialNote = note,
            allLabels = state.database.labels,
            isDark = isDark,
            addNewItemsAtBottom = state.addNewItemsAtBottom,
            moveCheckedToBottom = state.moveCheckedToBottom,
            showRichLinkPreviews = state.showRichLinkPreviews,
            onSaveAndClose = { edited -> viewModel.closeEditorAndSave(edited) },
            onArchive = { edited ->
                viewModel.closeEditorAndSave(edited)
                viewModel.archiveNotes(setOf(edited.id))
            },
            onUnarchive = { edited ->
                viewModel.closeEditorAndSave(edited)
                viewModel.unarchiveNotes(setOf(edited.id))
            },
            onTrash = { edited ->
                viewModel.closeEditorAndSave(edited)
                viewModel.trashNotes(setOf(edited.id))
            },
            onRestore = { edited -> viewModel.restoreNotes(setOf(edited.id)) },
            onDeleteForever = { edited -> viewModel.deleteNotesForever(setOf(edited.id)) },
            onDuplicate = { edited ->
                if (!edited.isEffectivelyEmpty()) {
                    val copy = viewModel.duplicateNote(edited)
                    viewModel.openNoteForEdit(copy)
                }
            },
            onShareText = sharePlainText,
            onAddGlobalLabel = { raw -> viewModel.addLabel(raw) }
        )
    }

    // Sort Order ModalBottomSheet (Keep style)
    if (showSortSheet) {
        val sortSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { showSortSheet = false },
            sheetState = sortSheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 20.dp)
            ) {
                Text(
                    text = stringResource(R.string.sort_by),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))
                SortOrder.entries.forEach { order ->
                    val selected = state.sortOrder == order
                    Surface(
                        onClick = {
                            viewModel.setSortOrder(order)
                            showSortSheet = false
                        },
                        shape = CircleShape,
                        color = if (selected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            Color.Transparent
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 18.dp)
                        ) {
                            Box(
                                modifier = Modifier.width(34.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }
                            Text(
                                text = stringResource(order.labelRes),
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = if (selected) FontWeight.Medium else FontWeight.Normal
                                ),
                                color = if (selected) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    // Manage Labels dialog
    if (showManageLabels) {
        ManageLabelsDialog(
            labels = state.database.labels,
            onAddLabel = { viewModel.addLabel(it) },
            onRenameLabel = { old, new -> viewModel.renameLabel(old, new) },
            onDeleteLabel = { viewModel.deleteLabel(it) },
            onDismiss = { showManageLabels = false }
        )
    }

    // Copias de seguridad full-screen
    if (showBackups) {
        BackupsScreen(
            totalNotes = state.database.notes.size,
            totalLabels = state.database.labels.size,
            autoBackupEnabled = state.autoBackupEnabled,
            backupFolderName = state.backupFolderName,
            lastBackupIso = state.lastBackupIso,
            driveEmail = state.driveEmail,
            driveLastBackupIso = state.driveLastBackupIso,
            driveAutoBackupEnabled = state.driveAutoBackupEnabled,
            driveBusy = state.driveBusy,
            onExportJson = { exportLauncher.launch(NoteRepository.AUTO_BACKUP_FILE_NAME) },
            onImportJson = { importLauncher.launch(arrayOf("application/json", "text/plain", "*/*")) },
            onToggleAutoBackup = { enabled ->
                if (enabled && !viewModel.hasBackupFolder()) {
                    backupFolderLauncher.launch(null)
                } else {
                    viewModel.setAutoBackupEnabled(enabled)
                }
            },
            onPickBackupFolder = { backupFolderLauncher.launch(null) },
            onConnectDrive = {
                runCatching { googleSignInLauncher.launch(viewModel.getGoogleSignInIntent()) }
            },
            onDisconnectDrive = { viewModel.disconnectGoogleAccount() },
            onBackupDriveNow = { viewModel.backupToDriveNow() },
            onRestoreDriveNow = { viewModel.restoreFromDrive() },
            onToggleDriveAutoBackup = { viewModel.setDriveAutoBackupEnabled(it) },
            onDismiss = { showBackups = false }
        )
    }

    // Settings full-screen (without duplicate backup section)
    if (showSettings) {
        SettingsDialog(
            themeMode = state.themeMode,
            addNewItemsAtBottom = state.addNewItemsAtBottom,
            moveCheckedToBottom = state.moveCheckedToBottom,
            showRichLinkPreviews = state.showRichLinkPreviews,
            defaultTextNote = state.defaultTextNote,
            onSelectTheme = { viewModel.setThemeMode(it) },
            onToggleAddNewItemsAtBottom = { viewModel.setAddNewItemsAtBottom(it) },
            onToggleMoveCheckedToBottom = { viewModel.setMoveCheckedToBottom(it) },
            onToggleShowRichLinkPreviews = { viewModel.setShowRichLinkPreviews(it) },
            onToggleDefaultTextNote = { viewModel.setDefaultTextNote(it) },
            onDismiss = { showSettings = false }
        )
    }
    } // end root Box

    // Empty trash confirmation dialog
    if (showEmptyTrashConfirm) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashConfirm = false },
            title = { Text(stringResource(R.string.empty_trash_confirm_title)) },
            text = {
                Text(stringResource(R.string.empty_trash_confirm_body, state.trashedNotesCount))
            },
            confirmButton = {
                Button(onClick = {
                    showEmptyTrashConfirm = false
                    viewModel.emptyTrash()
                }) {
                    Text(stringResource(R.string.action_empty))
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashConfirm = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    // Import confirmation dialog (Merge vs Replace)
    state.pendingImport?.let { pending ->
        AlertDialog(
            onDismissRequest = { viewModel.cancelPendingImport() },
            title = { Text(stringResource(R.string.import_title, pending.fileName)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        stringResource(
                            R.string.import_found_counts,
                            pending.parsedDatabase.notes.size,
                            pending.parsedDatabase.labels.size
                        )
                    )
                    Text(
                        stringResource(R.string.import_choice_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(onClick = { viewModel.confirmImport(merge = true) }) {
                    Text(stringResource(R.string.action_merge))
                }
            },
            dismissButton = {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TextButton(onClick = { viewModel.cancelPendingImport() }) {
                        Text(stringResource(R.string.action_cancel))
                    }
                    OutlinedButton(onClick = { viewModel.confirmImport(merge = false) }) {
                        Text(stringResource(R.string.action_replace))
                    }
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ExpandableCreateFab(
    expanded: Boolean,
    defaultTextNote: Boolean,
    onPrimaryClick: () -> Unit,
    onPrimaryLongClick: () -> Unit,
    onCreateChecklist: () -> Unit,
    onCreateText: () -> Unit
) {
    val rotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        label = "fab_rotation"
    )
    val cornerRadius by animateDpAsState(
        targetValue = if (expanded) 28.dp else 16.dp,
        label = "fab_corner"
    )
    val fabContainerColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        label = "fab_container"
    )
    val fabContentColor by animateColorAsState(
        targetValue = if (expanded) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onPrimaryContainer
        },
        label = "fab_content"
    )

    Column(
        horizontalAlignment = Alignment.End,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        AnimatedVisibility(
            visible = expanded,
            enter = fadeIn() + slideInVertically(initialOffsetY = { it / 2 }),
            exit = fadeOut() + slideOutVertically(targetOffsetY = { it / 2 })
        ) {
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                SpeedDialPill(
                    label = stringResource(R.string.fab_list),
                    icon = Icons.Outlined.CheckBox,
                    onClick = onCreateChecklist
                )
                SpeedDialPill(
                    label = stringResource(R.string.fab_text),
                    icon = Icons.Outlined.Edit,
                    onClick = onCreateText
                )
            }
        }

        Surface(
            shape = RoundedCornerShape(cornerRadius),
            color = fabContainerColor,
            contentColor = fabContentColor,
            shadowElevation = 6.dp,
            tonalElevation = 4.dp,
            modifier = Modifier
                .size(58.dp)
                .clip(RoundedCornerShape(cornerRadius))
                .combinedClickable(
                    onClick = onPrimaryClick,
                    onLongClick = if (defaultTextNote && !expanded) onPrimaryLongClick else null
                )
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = stringResource(if (expanded) R.string.fab_close else R.string.fab_create),
                    modifier = Modifier
                        .size(28.dp)
                        .rotate(rotation)
                )
            }
        }
    }
}

@Composable
private fun SpeedDialPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        tonalElevation = 3.dp,
        shadowElevation = 2.dp,
        modifier = Modifier.height(48.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 20.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium)
            )
        }
    }
}

@Composable
private fun ArchiveTopBar(
    isGridView: Boolean,
    onMenuClick: () -> Unit,
    onSearchClick: () -> Unit,
    onToggleGrid: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Outlined.Menu,
                contentDescription = stringResource(R.string.action_menu),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.nav_archive),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onSearchClick) {
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = stringResource(R.string.search_in_archive),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onToggleGrid) {
            Icon(
                imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                contentDescription = stringResource(if (isGridView) R.string.view_list else R.string.view_grid),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun TrashTopBar(
    hasTrashedNotes: Boolean,
    onMenuClick: () -> Unit,
    onEmptyTrash: () -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(64.dp)
            .padding(horizontal = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                imageVector = Icons.Outlined.Menu,
                contentDescription = stringResource(R.string.action_menu),
                tint = MaterialTheme.colorScheme.onSurface
            )
        }
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = stringResource(R.string.nav_trash),
            style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.Normal),
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Outlined.MoreVert,
                    contentDescription = stringResource(R.string.action_more_options),
                    tint = MaterialTheme.colorScheme.onSurface
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false }
            ) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.empty_trash)) },
                    enabled = hasTrashedNotes,
                    onClick = {
                        showMenu = false
                        onEmptyTrash()
                    }
                )
            }
        }
    }
}

@Composable
private fun SearchPillBar(
    section: NavSection,
    query: String,
    isGridView: Boolean,
    hasActiveFilters: Boolean,
    isCustomSort: Boolean,
    onMenuClick: () -> Unit,
    onQueryChange: (String) -> Unit,
    onToggleGrid: () -> Unit,
    onOpenSort: () -> Unit,
    onToggleFilters: () -> Unit
) {
    val placeholder = when (section) {
        is NavSection.Notes -> stringResource(R.string.search_notes)
        is NavSection.Archive -> stringResource(R.string.search_archive)
        is NavSection.Trash -> stringResource(R.string.search_trash)
        is NavSection.Label -> stringResource(R.string.search_label, section.name)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .height(50.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onMenuClick) {
                Icon(
                    imageVector = Icons.Outlined.Menu,
                    contentDescription = stringResource(R.string.action_menu),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                textStyle = TextStyle(
                    fontSize = 15.sp,
                    color = MaterialTheme.colorScheme.onSurface
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                modifier = Modifier.weight(1f),
                decorationBox = { inner ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholder,
                                fontSize = 15.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        inner()
                    }
                }
            )

            if (query.isNotEmpty()) {
                IconButton(onClick = { onQueryChange("") }, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.action_clear),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                IconButton(onClick = onToggleFilters, modifier = Modifier.size(40.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.FilterAlt,
                        contentDescription = stringResource(R.string.filter_by_color_or_type),
                        tint = if (hasActiveFilters) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }
            }

            IconButton(onClick = onToggleGrid, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = if (isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                    contentDescription = stringResource(if (isGridView) R.string.view_list else R.string.view_grid),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            IconButton(onClick = onOpenSort, modifier = Modifier.size(40.dp)) {
                Icon(
                    imageVector = Icons.Outlined.SwapVert,
                    contentDescription = stringResource(R.string.sort_notes),
                    tint = if (!isCustomSort) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
            }
        }
    }
}

@Composable
private fun SelectionTopBar(
    selectedCount: Int,
    allSelected: Boolean,
    inTrash: Boolean,
    inArchive: Boolean,
    onClear: () -> Unit,
    onSelectAll: () -> Unit,
    onPin: () -> Unit,
    onToggleColors: () -> Unit,
    onArchive: () -> Unit,
    onUnarchive: () -> Unit,
    onTrash: () -> Unit,
    onRestore: () -> Unit,
    onDeleteForever: () -> Unit,
    onEmptyTrash: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(58.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onClear) {
                Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.cancel_selection))
            }
            Text(
                text = selectedCount.toString(),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onSelectAll) {
                Icon(
                    imageVector = Icons.Outlined.SelectAll,
                    contentDescription = stringResource(if (allSelected) R.string.deselect_all else R.string.select_all),
                    tint = if (allSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.onSurface
                    }
                )
            }
            if (!inTrash) {
                IconButton(onClick = onPin) {
                    Icon(Icons.Outlined.PushPin, contentDescription = stringResource(R.string.action_pin))
                }
                IconButton(onClick = onToggleColors) {
                    Icon(Icons.Outlined.Palette, contentDescription = stringResource(R.string.action_color))
                }
                if (inArchive) {
                    IconButton(onClick = onUnarchive) {
                        Icon(Icons.Outlined.Unarchive, contentDescription = stringResource(R.string.action_unarchive))
                    }
                } else {
                    IconButton(onClick = onArchive) {
                        Icon(Icons.Outlined.Archive, contentDescription = stringResource(R.string.action_archive))
                    }
                }
                IconButton(onClick = onTrash) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = stringResource(R.string.move_to_trash))
                }
            } else {
                var showTrashSelectionMenu by remember { mutableStateOf(false) }
                IconButton(onClick = onRestore) {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = stringResource(R.string.action_restore),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
                Box {
                    IconButton(onClick = { showTrashSelectionMenu = true }) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.action_more_options),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    DropdownMenu(
                        expanded = showTrashSelectionMenu,
                        onDismissRequest = { showTrashSelectionMenu = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.empty_trash)) },
                            onClick = {
                                showTrashSelectionMenu = false
                                onEmptyTrash()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FiltersStrip(
    selectedType: TypeFilter,
    selectedColor: NoteColor?,
    isDark: Boolean,
    onSelectType: (TypeFilter) -> Unit,
    onSelectColor: (NoteColor?) -> Unit,
    onClearAll: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 2.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            TypeFilter.entries.forEach { tf ->
                FilterChip(
                    selected = selectedType == tf,
                    onClick = { onSelectType(tf) },
                    label = { Text(stringResource(tf.labelRes)) }
                )
            }
            if (selectedColor != null || selectedType != TypeFilter.ALL) {
                TextButton(onClick = onClearAll) {
                    Text(stringResource(R.string.clear_filters))
                }
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(bottom = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NoteColor.entries.forEach { colorOption ->
                val selected = selectedColor == colorOption
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colorOption.containerColor(isDark))
                        .border(
                            width = if (selected) 2.5.dp else 1.dp,
                            color = if (selected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurface.copy(alpha = 0.25f)
                            },
                            shape = CircleShape
                        )
                        .clickable { onSelectColor(colorOption) },
                    contentAlignment = Alignment.Center
                ) {
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(title: String, topPadding: androidx.compose.ui.unit.Dp = 2.dp) {
    Text(
        text = title,
        style = MaterialTheme.typography.labelSmall.copy(
            fontWeight = FontWeight.SemiBold,
            letterSpacing = 0.8.sp
        ),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 6.dp, top = topPadding, bottom = 2.dp)
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun EmptyNotesState(section: NavSection, isFiltering: Boolean) {
    val (icon, title, subtitle) = when {
        isFiltering -> Triple(
            Icons.Outlined.SearchOff,
            stringResource(R.string.empty_search_title),
            stringResource(R.string.empty_search_subtitle)
        )
        section is NavSection.Archive -> Triple(
            Icons.Outlined.Archive,
            stringResource(R.string.empty_archive_title),
            ""
        )
        section is NavSection.Trash -> Triple(
            Icons.Outlined.DeleteOutline,
            stringResource(R.string.empty_trash_title),
            stringResource(R.string.empty_trash_subtitle)
        )
        section is NavSection.Label -> Triple(
            Icons.AutoMirrored.Outlined.Label,
            stringResource(R.string.empty_label_title, section.name),
            stringResource(R.string.empty_label_subtitle)
        )
        else -> Triple(
            Icons.Outlined.Lightbulb,
            stringResource(R.string.empty_notes_title),
            stringResource(R.string.empty_notes_subtitle)
        )
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f),
                modifier = Modifier.size(72.dp)
            )
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (subtitle.isNotEmpty()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}
