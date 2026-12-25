package com.notas.wlk.ui.components

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.automirrored.outlined.Notes
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import com.notas.wlk.R
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.notas.wlk.data.ChecklistItem
import com.notas.wlk.data.DateUtils
import com.notas.wlk.data.Note
import com.notas.wlk.data.NoteColor
import com.notas.wlk.data.NoteType
import com.notas.wlk.data.UrlUtils
import com.notas.wlk.ui.theme.containerColor
import java.util.UUID

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NoteEditorDialog(
    initialNote: Note,
    allLabels: List<String>,
    isDark: Boolean,
    addNewItemsAtBottom: Boolean = true,
    moveCheckedToBottom: Boolean = true,
    showRichLinkPreviews: Boolean = false,
    onSaveAndClose: (Note) -> Unit,
    onArchive: (Note) -> Unit,
    onUnarchive: (Note) -> Unit,
    onTrash: (Note) -> Unit,
    onRestore: (Note) -> Unit,
    onDeleteForever: (Note) -> Unit,
    onDuplicate: (Note) -> Unit,
    onShareText: (String) -> Unit,
    onAddGlobalLabel: (String) -> String?
) {
    var note by remember(initialNote.id) { mutableStateOf(initialNote) }
    var showColorBar by remember { mutableStateOf(false) }
    var showLabelPicker by remember { mutableStateOf(false) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var showInNoteSearch by remember { mutableStateOf(false) }
    var inNoteQuery by remember { mutableStateOf("") }
    var showCompleted by remember { mutableStateOf(true) }
    var pendingShareText by remember { mutableStateOf<String?>(null) }

    val context = LocalContext.current
    val bodyFocusRequester = remember { FocusRequester() }
    val searchFocusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current

    val bgColor = note.color.containerColor(isDark)
    val contentColor = MaterialTheme.colorScheme.onSurface
    val hintColor = MaterialTheme.colorScheme.onSurfaceVariant
    val pillColor = if (note.color == NoteColor.DEFAULT) {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.72f else 0.85f)
    } else if (isDark) {
        Color.White.copy(alpha = 0.09f)
    } else {
        Color.Black.copy(alpha = 0.06f)
    }
    val activePillColor = if (isDark) {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
    } else {
        MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
    }
    val highlightBg = MaterialTheme.colorScheme.primary.copy(alpha = if (isDark) 0.42f else 0.28f)
    val highlightFg = MaterialTheme.colorScheme.onSurface
    val isTrashed = note.isTrashed

    val searchVisualTransformation = remember(inNoteQuery, showInNoteSearch, highlightBg, highlightFg) {
        if (!showInNoteSearch || inNoteQuery.isBlank()) {
            VisualTransformation.None
        } else {
            HighlightVisualTransformation(
                query = inNoteQuery,
                highlightBg = highlightBg,
                highlightFg = highlightFg
            )
        }
    }

    val matchCount = remember(note, inNoteQuery, showInNoteSearch) {
        if (!showInNoteSearch || inNoteQuery.isBlank()) 0
        else countOccurrences(note.title, inNoteQuery) +
            countOccurrences(note.content, inNoteQuery) +
            note.checklist.sumOf { countOccurrences(it.text, inNoteQuery) }
    }

    val closeAndSave = {
        onSaveAndClose(note)
    }

    val focusBodyAndShowKeyboard: () -> Unit = {
        if (!isTrashed && note.type == NoteType.TEXT && !showInNoteSearch) {
            runCatching { bodyFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    BackHandler {
        if (showInNoteSearch) {
            showInNoteSearch = false
            inNoteQuery = ""
        } else {
            closeAndSave()
        }
    }

    LaunchedEffect(showInNoteSearch) {
        if (showInNoteSearch) {
            runCatching { searchFocusRequester.requestFocus() }
            keyboardController?.show()
        }
    }

    // Launch share sheet AFTER the bottom sheet finishes dismissing so OEM skins don't swallow it
    LaunchedEffect(showMoreSheet, pendingShareText) {
        val textToShare = pendingShareText
        if (!showMoreSheet && textToShare != null) {
            kotlinx.coroutines.delay(90L)
            pendingShareText = null
            onShareText(textToShare)
        }
    }

    // Rendered directly in MainActivity's Window (not a separate Dialog window)
    // so adjustResize and WindowInsets.ime work reliably on all Android devices and OEM skins.
    Surface(
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        color = bgColor
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.union(WindowInsets.ime))
        ) {
                // Top Bar (normal vs in-note search mode)
                if (showInNoteSearch) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = {
                            showInNoteSearch = false
                            inNoteQuery = ""
                        }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.close_search),
                                tint = contentColor
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = pillColor,
                            modifier = Modifier
                                .weight(1f)
                                .height(42.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                BasicTextField(
                                    value = inNoteQuery,
                                    onValueChange = { inNoteQuery = it },
                                    singleLine = true,
                                    textStyle = TextStyle(
                                        fontSize = 15.sp,
                                        color = contentColor
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .weight(1f)
                                        .focusRequester(searchFocusRequester),
                                    decorationBox = { inner ->
                                        Box {
                                            if (inNoteQuery.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.search_in_note_hint),
                                                    fontSize = 15.sp,
                                                    color = hintColor.copy(alpha = 0.72f)
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                                if (inNoteQuery.isNotEmpty()) {
                                    Text(
                                        text = if (matchCount == 1) "1" else "$matchCount",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (matchCount > 0) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            hintColor
                                        },
                                        modifier = Modifier.padding(horizontal = 6.dp)
                                    )
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.action_clear),
                                        tint = hintColor,
                                        modifier = Modifier
                                            .size(18.dp)
                                            .clickable { inNoteQuery = "" }
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(6.dp))
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = closeAndSave) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.save_and_back),
                                tint = contentColor
                            )
                        }
                        Spacer(modifier = Modifier.weight(1f))
                        if (!isTrashed) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                SoftPillIconButton(
                                    icon = if (note.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                    contentDescription = stringResource(if (note.isPinned) R.string.action_unpin else R.string.action_pin),
                                    containerColor = if (note.isPinned) activePillColor else pillColor,
                                    iconTint = if (note.isPinned) MaterialTheme.colorScheme.primary else contentColor,
                                    shape = RoundedCornerShape(12.dp),
                                    onClick = {
                                        note = note.copy(
                                            isPinned = !note.isPinned,
                                            isArchived = if (!note.isPinned) false else note.isArchived
                                        )
                                    }
                                )
                                if (note.isArchived) {
                                    SoftPillIconButton(
                                        icon = Icons.Outlined.Unarchive,
                                        contentDescription = stringResource(R.string.action_unarchive),
                                        containerColor = pillColor,
                                        iconTint = contentColor,
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { onUnarchive(note) }
                                    )
                                } else {
                                    SoftPillIconButton(
                                        icon = Icons.Outlined.Archive,
                                        contentDescription = stringResource(R.string.action_archive),
                                        containerColor = pillColor,
                                        iconTint = contentColor,
                                        shape = RoundedCornerShape(12.dp),
                                        onClick = { onArchive(note) }
                                    )
                                }
                            }
                        }
                    }
                }

                // Scrollable editor body — full height tappable area below Title
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    val minBodyHeight = (maxHeight - 88.dp).coerceAtLeast(220.dp)
                    val scrollState = rememberScrollState()

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = focusBodyAndShowKeyboard
                            )
                            .padding(horizontal = 20.dp, vertical = 6.dp)
                    ) {
                        // Title field
                        BasicTextField(
                            value = note.title,
                            onValueChange = { if (!isTrashed) note = note.copy(title = it) },
                            readOnly = isTrashed,
                            visualTransformation = searchVisualTransformation,
                            textStyle = TextStyle(
                                fontSize = 23.sp,
                                fontWeight = FontWeight.Normal,
                                color = contentColor
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 6.dp),
                            decorationBox = { inner ->
                                Box {
                                    if (note.title.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.note_title_hint),
                                            fontSize = 23.sp,
                                            fontWeight = FontWeight.Normal,
                                            color = hintColor.copy(alpha = 0.72f)
                                        )
                                    }
                                    inner()
                                }
                            }
                        )

                        Spacer(modifier = Modifier.height(6.dp))

                        when (note.type) {
                            NoteType.TEXT -> {
                                BasicTextField(
                                    value = note.content,
                                    onValueChange = { if (!isTrashed) note = note.copy(content = it) },
                                    readOnly = isTrashed,
                                    visualTransformation = searchVisualTransformation,
                                    textStyle = TextStyle(
                                        fontSize = 16.sp,
                                        lineHeight = 24.sp,
                                        color = contentColor
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .defaultMinSize(minHeight = minBodyHeight)
                                        .focusRequester(bodyFocusRequester),
                                    decorationBox = { inner ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .defaultMinSize(minHeight = minBodyHeight)
                                        ) {
                                            if (note.content.isEmpty()) {
                                                Text(
                                                    text = stringResource(R.string.note_body_hint),
                                                    fontSize = 16.sp,
                                                    color = hintColor.copy(alpha = 0.7f)
                                                )
                                            }
                                            inner()
                                        }
                                    }
                                )
                            }

                            NoteType.CHECKLIST -> {
                                val addItemAction: () -> Unit = {
                                    val newItem = ChecklistItem()
                                    note = note.copy(
                                        checklist = if (addNewItemsAtBottom) {
                                            note.checklist + newItem
                                        } else {
                                            listOf(newItem) + note.checklist
                                        }
                                    )
                                }

                                val activeItems = if (moveCheckedToBottom) {
                                    note.checklist.filter { !it.checked }
                                } else {
                                    note.checklist
                                }
                                val completedItems = if (moveCheckedToBottom) {
                                    note.checklist.filter { it.checked }
                                } else {
                                    emptyList()
                                }

                                if (!isTrashed && !addNewItemsAtBottom) {
                                    TextButton(
                                        onClick = addItemAction,
                                        modifier = Modifier.padding(bottom = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = contentColor
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.checklist_item_hint), color = contentColor)
                                    }
                                }

                                activeItems.forEachIndexed { idx, item ->
                                    ChecklistEditorRow(
                                        item = item,
                                        readOnly = isTrashed,
                                        canMoveUp = idx > 0,
                                        canMoveDown = idx < activeItems.lastIndex,
                                        contentColor = contentColor,
                                        hintColor = hintColor,
                                        visualTransformation = searchVisualTransformation,
                                        onCheckedChange = { checked ->
                                            note = note.copy(
                                                checklist = note.checklist.map {
                                                    if (it.id == item.id) it.copy(checked = checked) else it
                                                }
                                            )
                                        },
                                        onTextChange = { newText ->
                                            note = note.copy(
                                                checklist = note.checklist.map {
                                                    if (it.id == item.id) it.copy(text = newText) else it
                                                }
                                            )
                                        },
                                        onMoveUp = {
                                            val prev = activeItems[idx - 1]
                                            note = note.copy(checklist = swapItems(note.checklist, item.id, prev.id))
                                        },
                                        onMoveDown = {
                                            val next = activeItems[idx + 1]
                                            note = note.copy(checklist = swapItems(note.checklist, item.id, next.id))
                                        },
                                        onAddAfter = {
                                            val newItem = ChecklistItem()
                                            val list = note.checklist.toMutableList()
                                            val insertPos = list.indexOfFirst { it.id == item.id } + 1
                                            list.add(insertPos.coerceIn(0, list.size), newItem)
                                            note = note.copy(checklist = list)
                                        },
                                        onDelete = {
                                            note = note.copy(checklist = note.checklist.filterNot { it.id == item.id })
                                        }
                                    )
                                }

                                if (!isTrashed && addNewItemsAtBottom) {
                                    TextButton(
                                        onClick = addItemAction,
                                        modifier = Modifier.padding(top = 4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Add,
                                            contentDescription = null,
                                            tint = contentColor
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(stringResource(R.string.checklist_item_hint), color = contentColor)
                                    }
                                }

                                if (completedItems.isNotEmpty()) {
                                    Spacer(modifier = Modifier.height(10.dp))
                                    HorizontalDivider(color = contentColor.copy(alpha = 0.12f))
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showCompleted = !showCompleted }
                                            .padding(vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (showCompleted) {
                                                Icons.Outlined.ExpandLess
                                            } else {
                                                Icons.Outlined.ExpandMore
                                            },
                                            contentDescription = null,
                                            tint = hintColor
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = stringResource(
                                                if (completedItems.size == 1) R.string.checklist_completed_count_one
                                                else R.string.checklist_completed_count_other,
                                                completedItems.size
                                            ),
                                            style = MaterialTheme.typography.labelLarge,
                                            color = hintColor,
                                            modifier = Modifier.weight(1f)
                                        )
                                        if (!isTrashed) {
                                            TextButton(onClick = {
                                                note = note.copy(
                                                    checklist = note.checklist.filterNot { it.checked }
                                                )
                                            }) {
                                                Text(
                                                    text = stringResource(R.string.action_clear),
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = hintColor
                                                )
                                            }
                                        }
                                    }

                                    AnimatedVisibility(visible = showCompleted) {
                                        Column {
                                            completedItems.forEach { item ->
                                                ChecklistEditorRow(
                                                    item = item,
                                                    readOnly = isTrashed,
                                                    canMoveUp = false,
                                                    canMoveDown = false,
                                                    contentColor = contentColor,
                                                    hintColor = hintColor,
                                                    visualTransformation = searchVisualTransformation,
                                                    onCheckedChange = { checked ->
                                                        note = note.copy(
                                                            checklist = note.checklist.map {
                                                                if (it.id == item.id) it.copy(checked = checked) else it
                                                            }
                                                        )
                                                    },
                                                    onTextChange = { newText ->
                                                        note = note.copy(
                                                            checklist = note.checklist.map {
                                                                if (it.id == item.id) it.copy(text = newText) else it
                                                            }
                                                        )
                                                    },
                                                    onMoveUp = {},
                                                    onMoveDown = {},
                                                    onAddAfter = {},
                                                    onDelete = {
                                                        note = note.copy(
                                                            checklist = note.checklist.filterNot { it.id == item.id }
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(24.dp))
                            }
                        }

                        // Rich link previews (when enabled in Configuración)
                        if (showRichLinkPreviews) {
                            val links = remember(note.content, note.checklist, note.type) {
                                val source = if (note.type == NoteType.CHECKLIST) {
                                    note.checklist.joinToString("\n") { it.text }
                                } else {
                                    note.content
                                }
                                UrlUtils.extractUrls(source, maxCount = 3)
                            }
                            if (links.isNotEmpty()) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    links.forEach { url ->
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = pillColor,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    runCatching {
                                                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                                                    }
                                                }
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Link,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = UrlUtils.displayHost(url),
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = contentColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = url,
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = hintColor,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Labels chips
                        if (note.labels.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(14.dp))
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                note.labels.forEach { label ->
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = pillColor,
                                        modifier = Modifier.clickable(enabled = !isTrashed) {
                                            showLabelPicker = true
                                        }
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                        ) {
                                            Text(
                                                text = label,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = contentColor
                                            )
                                            if (!isTrashed) {
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Icon(
                                                    imageVector = Icons.Outlined.Close,
                                                    contentDescription = stringResource(R.string.remove_label),
                                                    tint = hintColor,
                                                    modifier = Modifier
                                                        .size(14.dp)
                                                        .clickable {
                                                            note = note.copy(labels = note.labels - label)
                                                        }
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                    }
                }

                // Inline color palette picker
                AnimatedVisibility(visible = showColorBar && !isTrashed) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(bgColor)
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        NoteColor.entries.forEach { colorOption ->
                            val swatchColor = colorOption.containerColor(isDark)
                            val selected = note.color == colorOption
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(swatchColor)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            contentColor.copy(alpha = 0.35f)
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        note = note.copy(color = colorOption)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        imageVector = Icons.Outlined.Check,
                                        contentDescription = stringResource(colorOption.labelRes),
                                        tint = contentColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Seamless Keep-style footer bar (in Trash, left pills appear muted/disabled like Keep)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(bgColor)
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val leftPillBg = if (isTrashed) pillColor.copy(alpha = 0.55f) else pillColor
                    val leftIconTint = if (isTrashed) contentColor.copy(alpha = 0.28f) else contentColor

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SoftPillIconButton(
                            icon = if (note.type == NoteType.CHECKLIST) {
                                Icons.AutoMirrored.Outlined.Notes
                            } else {
                                Icons.Outlined.CheckBox
                            },
                            contentDescription = stringResource(
                                if (note.type == NoteType.CHECKLIST) R.string.convert_to_text
                                else R.string.convert_to_list
                            ),
                            containerColor = leftPillBg,
                            iconTint = leftIconTint,
                            shape = CircleShape,
                            enabled = !isTrashed,
                            onClick = { note = convertNoteType(note) }
                        )
                        SoftPillIconButton(
                            icon = Icons.Outlined.Palette,
                            contentDescription = stringResource(R.string.action_color),
                            containerColor = if (showColorBar && !isTrashed) activePillColor else leftPillBg,
                            iconTint = if (showColorBar && !isTrashed) MaterialTheme.colorScheme.primary else leftIconTint,
                            shape = CircleShape,
                            enabled = !isTrashed,
                            onClick = { showColorBar = !showColorBar }
                        )
                        SoftPillIconButton(
                            icon = Icons.AutoMirrored.Outlined.Label,
                            contentDescription = stringResource(R.string.action_labels),
                            containerColor = leftPillBg,
                            iconTint = leftIconTint,
                            shape = CircleShape,
                            enabled = !isTrashed,
                            onClick = { showLabelPicker = true }
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    SoftPillIconButton(
                        icon = Icons.Outlined.MoreVert,
                        contentDescription = stringResource(R.string.action_more_options),
                        containerColor = pillColor,
                        iconTint = contentColor,
                        shape = CircleShape,
                        onClick = { showMoreSheet = true }
                    )
                }
            }
        }

    // 3-dot ModalBottomSheet (Keep style)
    if (showMoreSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val editedLabel = if (DateUtils.isJustNow(note.updatedAt)) {
            stringResource(R.string.edited_just_now)
        } else {
            stringResource(R.string.edited_at, DateUtils.formatDisplay(note.updatedAt, context))
        }

        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            sheetState = sheetState,
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            dragHandle = null,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(top = 20.dp, bottom = 14.dp)
            ) {
                Text(
                    text = editedLabel,
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Medium),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 6.dp)
                )
                Spacer(modifier = Modifier.height(6.dp))

                SheetActionRow(
                    icon = Icons.Outlined.Search,
                    label = stringResource(R.string.search_in_note),
                    onClick = {
                        showMoreSheet = false
                        showInNoteSearch = true
                    }
                )

                if (!isTrashed) {
                    SheetActionRow(
                        icon = Icons.Outlined.DeleteOutline,
                        label = stringResource(R.string.action_delete),
                        onClick = {
                            showMoreSheet = false
                            onTrash(note)
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Outlined.FileCopy,
                        label = stringResource(R.string.action_make_copy),
                        onClick = {
                            showMoreSheet = false
                            onSaveAndClose(note)
                            onDuplicate(note)
                        }
                    )
                } else {
                    SheetActionRow(
                        icon = Icons.Outlined.Restore,
                        label = stringResource(R.string.action_restore),
                        onClick = {
                            showMoreSheet = false
                            onRestore(note)
                        }
                    )
                    SheetActionRow(
                        icon = Icons.Outlined.DeleteForever,
                        label = stringResource(R.string.action_delete_forever),
                        tint = MaterialTheme.colorScheme.error,
                        onClick = {
                            showMoreSheet = false
                            onDeleteForever(note)
                        }
                    )
                }

                SheetActionRow(
                    icon = Icons.Outlined.Share,
                    label = stringResource(R.string.action_send),
                    onClick = {
                        pendingShareText = note.toShareBody()
                        showMoreSheet = false
                    }
                )

                if (!isTrashed) {
                    SheetActionRow(
                        icon = Icons.AutoMirrored.Outlined.Label,
                        label = stringResource(R.string.action_labels),
                        onClick = {
                            showMoreSheet = false
                            showLabelPicker = true
                        }
                    )
                }
            }
        }
    }

    if (showLabelPicker) {
        val mergedLabels = (allLabels + note.labels).distinctBy { it.lowercase() }
        NoteLabelPickerDialog(
            allLabels = mergedLabels,
            selectedLabels = note.labels,
            onToggleLabel = { label ->
                note = if (label in note.labels) {
                    note.copy(labels = note.labels - label)
                } else {
                    note.copy(labels = note.labels + label)
                }
            },
            onCreateAndSelectLabel = { raw ->
                val created = onAddGlobalLabel(raw)
                if (created != null && created !in note.labels) {
                    note = note.copy(labels = note.labels + created)
                }
            },
            onDismiss = { showLabelPicker = false }
        )
    }
}

@Composable
private fun SheetActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(22.dp)
        )
        Spacer(modifier = Modifier.width(18.dp))
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = tint
        )
    }
}

@Composable
private fun SoftPillIconButton(
    icon: ImageVector,
    contentDescription: String,
    containerColor: Color,
    iconTint: Color,
    shape: androidx.compose.ui.graphics.Shape,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = shape,
        color = containerColor,
        modifier = Modifier.size(42.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                tint = iconTint,
                modifier = Modifier.size(21.dp)
            )
        }
    }
}

@Composable
private fun ChecklistEditorRow(
    item: ChecklistItem,
    readOnly: Boolean,
    canMoveUp: Boolean,
    canMoveDown: Boolean,
    contentColor: Color,
    hintColor: Color,
    visualTransformation: VisualTransformation = VisualTransformation.None,
    onCheckedChange: (Boolean) -> Unit,
    onTextChange: (String) -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onAddAfter: () -> Unit,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Checkbox(
            checked = item.checked,
            onCheckedChange = if (readOnly) null else onCheckedChange,
            modifier = Modifier.size(34.dp)
        )
        Spacer(modifier = Modifier.width(6.dp))
        BasicTextField(
            value = item.text,
            onValueChange = { if (!readOnly) onTextChange(it) },
            readOnly = readOnly,
            singleLine = false,
            visualTransformation = visualTransformation,
            textStyle = TextStyle(
                fontSize = 16.sp,
                color = if (item.checked) hintColor else contentColor,
                textDecoration = if (item.checked) TextDecoration.LineThrough else TextDecoration.None
            ),
            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(onNext = { if (!readOnly) onAddAfter() }),
            modifier = Modifier.weight(1f),
            decorationBox = { inner ->
                Box {
                    if (item.text.isEmpty()) {
                        Text(
                            text = stringResource(R.string.checklist_new_item_placeholder),
                            fontSize = 16.sp,
                            color = hintColor.copy(alpha = 0.6f)
                        )
                    }
                    inner()
                }
            }
        )
        if (!readOnly && (canMoveUp || canMoveDown)) {
            if (canMoveUp) {
                IconButton(onClick = onMoveUp, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowUpward,
                        contentDescription = stringResource(R.string.action_move_up),
                        tint = hintColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
            if (canMoveDown) {
                IconButton(onClick = onMoveDown, modifier = Modifier.size(28.dp)) {
                    Icon(
                        imageVector = Icons.Outlined.ArrowDownward,
                        contentDescription = stringResource(R.string.action_move_down),
                        tint = hintColor,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }
        if (!readOnly) {
            IconButton(onClick = onDelete, modifier = Modifier.size(30.dp)) {
                Icon(
                    imageVector = Icons.Outlined.Close,
                    contentDescription = stringResource(R.string.checklist_remove_item),
                    tint = hintColor,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

private class HighlightVisualTransformation(
    private val query: String,
    private val highlightBg: Color,
    private val highlightFg: Color
) : VisualTransformation {
    private val regex = if (query.isBlank()) null else {
        runCatching { Regex(Regex.escape(query), RegexOption.IGNORE_CASE) }.getOrNull()
    }

    override fun filter(text: AnnotatedString): TransformedText {
        val pattern = regex ?: return TransformedText(text, OffsetMapping.Identity)
        if (text.text.isEmpty()) return TransformedText(text, OffsetMapping.Identity)
        val matches = pattern.findAll(text.text)
        val annotated = buildAnnotatedString {
            append(text.text)
            for (match in matches) {
                val start = match.range.first
                val end = (match.range.last + 1).coerceAtMost(text.text.length)
                if (start in 0 until end) {
                    addStyle(
                        style = SpanStyle(
                            background = highlightBg,
                            color = highlightFg,
                            fontWeight = FontWeight.SemiBold
                        ),
                        start = start,
                        end = end
                    )
                }
            }
        }
        return TransformedText(annotated, OffsetMapping.Identity)
    }
}

private fun countOccurrences(text: String, query: String): Int {
    if (query.isBlank() || text.isEmpty()) return 0
    return runCatching {
        Regex(Regex.escape(query), RegexOption.IGNORE_CASE).findAll(text).count()
    }.getOrDefault(0)
}

private fun swapItems(list: List<ChecklistItem>, firstId: String, secondId: String): List<ChecklistItem> {
    val i1 = list.indexOfFirst { it.id == firstId }
    val i2 = list.indexOfFirst { it.id == secondId }
    if (i1 < 0 || i2 < 0) return list
    val mutable = list.toMutableList()
    val tmp = mutable[i1]
    mutable[i1] = mutable[i2]
    mutable[i2] = tmp
    return mutable
}

private fun convertNoteType(note: Note): Note {
    return if (note.type == NoteType.TEXT) {
        val lines = note.content
            .lines()
            .map { it.trim() }
            .filter { it.isNotEmpty() }
        val items = if (lines.isEmpty()) {
            listOf(ChecklistItem(id = UUID.randomUUID().toString(), text = "", checked = false))
        } else {
            lines.map { line ->
                val checked = line.startsWith("[x] ", ignoreCase = true) || line.startsWith("✓ ")
                val cleaned = line
                    .removePrefix("[x] ").removePrefix("[X] ")
                    .removePrefix("[ ] ").removePrefix("✓ ")
                    .removePrefix("• ").removePrefix("- ")
                ChecklistItem(text = cleaned, checked = checked)
            }
        }
        note.copy(type = NoteType.CHECKLIST, checklist = items, content = "")
    } else {
        val text = note.checklist
            .filter { it.text.isNotBlank() }
            .joinToString("\n") { it.text }
        note.copy(type = NoteType.TEXT, content = text, checklist = emptyList())
    }
}
