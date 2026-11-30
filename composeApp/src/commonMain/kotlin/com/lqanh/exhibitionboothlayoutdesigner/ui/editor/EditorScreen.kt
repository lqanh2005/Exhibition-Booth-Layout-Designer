package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.material.icons.automirrored.filled.Redo
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import com.lqanh.exhibitionboothlayoutdesigner.ui.IconBadge
import com.lqanh.exhibitionboothlayoutdesigner.ui.Gradients
import androidx.compose.ui.graphics.Brush
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Block
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.domain.isWarning
import com.lqanh.exhibitionboothlayoutdesigner.domain.warnings
import com.lqanh.exhibitionboothlayoutdesigner.domain.errors
import androidx.compose.material.icons.automirrored.filled.DirectionsWalk
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Compress
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.ui.BackTopBar
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothUiState
import com.lqanh.exhibitionboothlayoutdesigner.ui.CategoryBadge
import com.lqanh.exhibitionboothlayoutdesigner.ui.TintChip
import com.lqanh.exhibitionboothlayoutdesigner.ui.label
import com.lqanh.exhibitionboothlayoutdesigner.ui.color
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.PieChart
import androidx.compose.material.icons.filled.MeetingRoom
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorRed
import com.lqanh.exhibitionboothlayoutdesigner.ui.Palette
import com.lqanh.exhibitionboothlayoutdesigner.ui.SaveVersionDialog
import com.lqanh.exhibitionboothlayoutdesigner.ui.metres
import com.lqanh.exhibitionboothlayoutdesigner.ui.count

@Composable
fun EditorScreen(
    s: BoothUiState,
    onBack: () -> Unit,
    onOpen: (screen: String) -> Unit,
    onAdd: (typeId: Long, onAdded: (Long) -> Unit) -> Unit,
    onMove: (Long, Int, Int) -> Unit,
    onRotate: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onSaveVersion: (String) -> Unit,
    initialSelected: Long? = null,
    onMoveInside: (Long) -> Unit = {},
    canUndo: Boolean = false,
    canRedo: Boolean = false,
    onUndo: () -> Unit = {},
    onRedo: () -> Unit = {},
    onDuplicate: (id: Long, onAdded: (Long) -> Unit) -> Unit = { _, _ -> },
    onSetLocked: (Long, Boolean) -> Unit = { _, _ -> },
    onSetNote: (Long, String) -> Unit = { _, _ -> },
) {
    val booth = s.booth ?: return
    var zoom by rememberSaveable { mutableStateOf(1f) }
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    var selected by remember { mutableStateOf(initialSelected) }
    var renaming by remember { mutableStateOf<Long?>(null) }
    val duplicate: (Long) -> Unit = { id -> onDuplicate(id) { selected = it } }
    val toggleLock: (Long) -> Unit = { id -> s.items.firstOrNull { it.id == id }?.let { onSetLocked(id, !it.locked) } }
    val nudge: (Int, Int) -> Unit = { dx, dy ->
        val item = s.items.firstOrNull { it.id == selected }
        val type = item?.let { i -> s.types.firstOrNull { it.id == i.typeId } }
        if (item != null && type != null) {
            nudgeTarget(itemRect(item, type, booth.gridCm), dx, dy, booth.cols, booth.rows)?.let { (x, y) -> onMove(item.id, x, y) }
        }
    }
    var showSave by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    // Clear the selection only when an item we had seen is removed (a just-added id may not be in state yet).
    var seenIds by remember { mutableStateOf(emptySet<Long>()) }
    val ids = s.items.map { it.id }.toSet()
    if (selected != null && selected in seenIds && selected !in ids) selected = null
    seenIds = ids

    Scaffold(
        modifier = Modifier.focusRequester(focus).focusable().onPreviewKeyEvent { e ->
            if (e.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
            val ctrl = e.isCtrlPressed || e.isMetaPressed
            val sel = selected
            when {
                ctrl && e.key == Key.Z && e.isShiftPressed -> { onRedo(); true }
                ctrl && e.key == Key.Z -> { onUndo(); true }
                ctrl && e.key == Key.Y -> { onRedo(); true }
                ctrl && (e.key == Key.Equals || e.key == Key.Plus || e.key == Key.NumPadAdd) -> { zoom = clampZoom(zoom * ZOOM_STEP); true }
                ctrl && (e.key == Key.Minus || e.key == Key.NumPadSubtract) -> { zoom = clampZoom(zoom / ZOOM_STEP); true }
                ctrl && (e.key == Key.Zero || e.key == Key.NumPad0) -> { zoom = 1f; true }
                !ctrl && sel != null && (e.key == Key.Delete || e.key == Key.Backspace) -> { onRemove(sel); true }
                !ctrl && sel != null && e.key == Key.R -> { onRotate(sel); true }
                e.key == Key.Escape && sel != null -> { selected = null; true }
                ctrl && sel != null && e.key == Key.D -> { duplicate(sel); true }
                !ctrl && sel != null && e.key == Key.L -> { toggleLock(sel); true }
                sel != null && e.key == Key.F2 -> { renaming = sel; true }
                !ctrl && sel != null && e.key == Key.DirectionLeft -> { nudge(-1, 0); true }
                !ctrl && sel != null && e.key == Key.DirectionRight -> { nudge(1, 0); true }
                !ctrl && sel != null && e.key == Key.DirectionUp -> { nudge(0, -1); true }
                !ctrl && sel != null && e.key == Key.DirectionDown -> { nudge(0, 1); true }
                else -> false
            }
        },
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            BackTopBar(
                booth.name, onBack,
                subtitle = "${metres(booth.widthCm)} × ${metres(booth.depthCm)} · grid ${booth.gridCm} cm · ${booth.cols}×${booth.rows} cells",
            ) {
                IconButton(onClick = onUndo, enabled = canUndo) {
                    Icon(Icons.AutoMirrored.Filled.Undo, "Undo", tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.4f))
                }
                IconButton(onClick = onRedo, enabled = canRedo) {
                    Icon(Icons.AutoMirrored.Filled.Redo, "Redo", tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.4f))
                }
                IconButton(onClick = { onOpen("checklist") }) { Icon(Icons.Default.Checklist, "Checklist") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Booth setup") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                            onClick = { menu = false; onOpen("setup") })
                        DropdownMenuItem(text = { Text("Equipment catalog") }, leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { menu = false; onOpen("catalog") })
                        DropdownMenuItem(text = { Text("Versions") }, leadingIcon = { Icon(Icons.Default.History, null) },
                            onClick = { menu = false; onOpen("versions") })
                        DropdownMenuItem(text = { Text("Save version") }, leadingIcon = { Icon(Icons.Default.Save, null) },
                            onClick = { menu = false; showSave = true })
                    }
                }
            }
        },
        bottomBar = { LibraryBar(s, onAdd = { typeId -> onAdd(typeId) { selected = it } }) },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 840.dp
            val board = @Composable { mod: Modifier ->
                Card(
                    mod.padding(12.dp),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    elevation = CardDefaults.cardElevation(3.dp),
                ) {
                    Column(Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(bottom = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            val errs = s.issues.errors().size
                            val warns = s.issues.warnings().size
                            if (errs == 0) TintChip("Valid", Palette.Ok, Icons.Default.CheckCircle)
                            else TintChip(count(errs, "issue"), ErrorRed, Icons.Default.Warning)
                            if (warns > 0) TintChip(count(warns, "warning"), Amber, Icons.Default.Info)
                            TintChip("${booth.cols}×${booth.rows} cells", Palette.Primary, Icons.Default.GridOn)
                            TintChip(count(s.items.size, "item"), Palette.Teal, Icons.Default.Inventory2)
                            TintChip("${(floorUsage(s) * 100).toInt()}% floor used", Palette.Orange, Icons.Default.PieChart)
                            TintChip("Entrance: ${booth.entranceSide.label().lowercase()}", Palette.Purple, Icons.Default.MeetingRoom)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth().zoomGestures { f -> zoom = clampZoom(zoom * f) }) {
                            BoardWithRulers(
                                s, selected,
                                canvas = { m ->
                                    LayoutCanvas(
                                        booth, s.types, s.items, s.issues, s.labels, selected,
                                        onSelect = { selected = it }, onMove = onMove, modifier = m,
                                        onPan = { d -> hScroll.dispatchRawDelta(-d.x); vScroll.dispatchRawDelta(-d.y) },
                                    )
                                },
                                modifier = Modifier.fillMaxSize(), bottomInset = 58.dp, endInset = 52.dp,
                                zoom = zoom, hScroll = hScroll, vScroll = vScroll,
                            )
                            ZoomControls(zoom, { zoom = it }, Modifier.align(Alignment.TopEnd).padding(top = 10.dp, end = 10.dp))
                            FloatingSelectionBar(s, selected, onRotate, onRemove, onMoveInside,
                                Modifier.align(Alignment.BottomCenter).padding(bottom = 10.dp, start = 10.dp, end = 10.dp),
                                compact = true, onDuplicate = duplicate, onToggleLock = toggleLock, onRename = { renaming = it })
                        }
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    board(Modifier.weight(1f).fillMaxHeight())
                    Column(Modifier.width(330.dp).fillMaxHeight().padding(top = 12.dp, end = 12.dp, bottom = 12.dp)
                        .verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        InspectorCard(s, selected, onNudge = nudge, onRotate = onRotate, onRemove = onRemove, modifier = Modifier.fillMaxWidth(),
                            onDuplicate = duplicate, onToggleLock = toggleLock, onRename = { renaming = it })
                        IssuePanel(s.issues, alwaysOpen = true, onPick = { selected = it }, modifier = Modifier.fillMaxWidth())
                        Card(shape = RoundedCornerShape(22.dp), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            elevation = CardDefaults.cardElevation(3.dp)) {
                            LayoutStatsCard(s, Modifier.padding(12.dp))
                        }
                    }
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    board(Modifier.weight(1f).fillMaxWidth())
                    IssuePanel(s.issues, alwaysOpen = false, onPick = { selected = it },
                        modifier = Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 8.dp))
                }
            }
        }
    }

    renaming?.let { id ->
        val item = s.items.firstOrNull { it.id == id }
        if (item == null) renaming = null else RenameDialog(
            current = item.note, placeholder = s.labels[id] ?: "",
            onDismiss = { renaming = null }, onSave = { onSetNote(id, it); renaming = null },
        )
    }

    if (showSave) {
        SaveVersionDialog(onDismiss = { showSave = false }, onSave = { onSaveVersion(it); showSave = false })
    }
}



private fun IssueType.tint(): Color = when (this) {
    IssueType.OVERLAP -> Palette.Orange
    IssueType.BLOCKED_ENTRANCE -> ErrorRed
    IssueType.OUT_OF_BOUNDS -> Palette.Purple
    IssueType.OVER_STOCK -> Color(0xFFC2185B)
    IssueType.NARROW_AISLE, IssueType.UNREACHABLE -> Amber
}

private val Amber = Color(0xFFF9A825)

private fun IssueType.icon(): ImageVector = when (this) {
    IssueType.OVERLAP -> Icons.Default.ContentCopy
    IssueType.BLOCKED_ENTRANCE -> Icons.Default.Block
    IssueType.OUT_OF_BOUNDS -> Icons.Default.OpenWith
    IssueType.OVER_STOCK -> Icons.Default.Inventory2
    IssueType.NARROW_AISLE -> Icons.Default.Compress
    IssueType.UNREACHABLE -> Icons.AutoMirrored.Filled.DirectionsWalk
}

@Composable
private fun IssuePanel(issues: List<Issue>, alwaysOpen: Boolean, onPick: (Long) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(true) }
    val errorCount = issues.errors().size
    val warnCount = issues.warnings().size
    val ok = errorCount == 0
    val sorted = issues.sortedBy { it.isWarning }
    Card(
        modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().background(if (ok) Gradients.Mint else Gradients.Danger)
                .clickable(enabled = !alwaysOpen && issues.isNotEmpty()) { open = !open }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (ok) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(if (ok) "Layout is valid" else "${count(errorCount, "issue")} to fix", color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall)
                Text(
                    when {
                        !ok && warnCount > 0 -> "Plus ${count(warnCount, "warning")} · tap one to select the item"
                        !ok -> "Tap an issue to select the item"
                        warnCount > 0 -> "Ready for setup · ${count(warnCount, "warning")} to review"
                        else -> "Ready for setup"
                    },
                    color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall)
            }
            if (!alwaysOpen && issues.isNotEmpty()) Icon(if (open) Icons.Default.ExpandMore else Icons.Default.ExpandLess, null, tint = Color.White)
        }
        if (issues.isEmpty() && alwaysOpen) {
            Text("No overlaps, the entrance is clear, every item is inside the booth and within stock.",
                Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodySmall, color = Palette.Ok)
        }
        if (issues.isNotEmpty() && (open || alwaysOpen)) {
            Column(Modifier.heightIn(max = if (alwaysOpen) 2000.dp else 132.dp).verticalScroll(rememberScrollState())
                .padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                sorted.forEach { issue ->
                    val ic = issue.type.tint()
                    Row(
                        Modifier.fillMaxWidth().background(ic.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .clickable { issue.itemIds.minOrNull()?.let(onPick) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(issue.type.icon(), ic, size = 26.dp)
                        Column(Modifier.padding(start = 10.dp)) {
                            Text(issue.message, style = MaterialTheme.typography.bodyMedium,
                                color = Color(0xFF3A1E1E), maxLines = 2, overflow = TextOverflow.Ellipsis)
                            if (issue.isWarning) Text("Warning · layout still valid", style = MaterialTheme.typography.labelSmall, color = Color(0xFF8D6E00))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameDialog(current: String, placeholder: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by remember { mutableStateOf(current) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.Edit, null, tint = Palette.Purple) },
        title = { Text("Rename item") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                androidx.compose.material3.OutlinedTextField(
                    value = text, onValueChange = { if (it.length <= 40) text = it }, singleLine = true,
                    label = { Text("Name or note") }, placeholder = { Text(placeholder) },
                )
                Text("Leave empty to use the automatic name.", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        },
        confirmButton = { androidx.compose.material3.TextButton(onClick = { onSave(text) }) { Text("Save") } },
        dismissButton = { androidx.compose.material3.TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}
