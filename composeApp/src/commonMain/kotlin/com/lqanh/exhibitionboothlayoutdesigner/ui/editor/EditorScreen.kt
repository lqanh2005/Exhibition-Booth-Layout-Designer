package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.BorderStroke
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
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.ui.BackTopBar
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothUiState
import com.lqanh.exhibitionboothlayoutdesigner.ui.CategoryBadge
import com.lqanh.exhibitionboothlayoutdesigner.ui.TintChip
import com.lqanh.exhibitionboothlayoutdesigner.ui.label
import com.lqanh.exhibitionboothlayoutdesigner.ui.color
import androidx.compose.material.icons.filled.GridOn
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
) {
    val booth = s.booth ?: return
    var selected by remember { mutableStateOf(initialSelected) }
    var showSave by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    // Clear the selection only when an item we had seen is removed (a just-added id may not be in state yet).
    var seenIds by remember { mutableStateOf(emptySet<Long>()) }
    val ids = s.items.map { it.id }.toSet()
    if (selected != null && selected in seenIds && selected !in ids) selected = null
    seenIds = ids

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = {
            BackTopBar(
                booth.name, onBack,
                subtitle = "${metres(booth.widthCm)} × ${metres(booth.depthCm)} · grid ${booth.gridCm} cm · ${booth.cols}×${booth.rows} cells",
            ) {
                IconButton(onClick = { onOpen("checklist") }) { Icon(Icons.Default.Checklist, "Checklist") }
                IconButton(onClick = { onOpen("versions") }) { Icon(Icons.Default.History, "Versions") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "More") }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Booth setup") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                            onClick = { menu = false; onOpen("setup") })
                        DropdownMenuItem(text = { Text("Equipment catalog") }, leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { menu = false; onOpen("catalog") })
                        DropdownMenuItem(text = { Text("Save version") }, leadingIcon = { Icon(Icons.Default.Save, null) },
                            onClick = { menu = false; showSave = true })
                    }
                }
            }
        },
        bottomBar = { StockBar(s, onAdd = { typeId -> onAdd(typeId) { selected = it } }) },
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
                            if (s.issues.isEmpty()) TintChip("Valid", Palette.Ok, Icons.Default.CheckCircle)
                            else TintChip(count(s.issues.size, "issue"), ErrorRed, Icons.Default.Warning)
                            TintChip("${booth.cols}×${booth.rows} cells", Palette.Primary, Icons.Default.GridOn)
                            TintChip(count(s.items.size, "item"), Palette.Teal, Icons.Default.Inventory2)
                            TintChip("Entrance: ${booth.entranceSide.label().lowercase()} side", Palette.Purple, Icons.Default.MeetingRoom)
                        }
                        Box(Modifier.weight(1f).fillMaxWidth()
                            .background(Brush.verticalGradient(listOf(Color(0xFFEFF4FB), Color(0xFFE6EEF8))), RoundedCornerShape(16.dp))
                            .padding(10.dp), contentAlignment = Alignment.Center) {
                            LayoutCanvas(
                                booth, s.types, s.items, s.issues, s.labels, selected,
                                onSelect = { selected = it }, onMove = onMove,
                            )
                        }
                        HorizontalDivider(Modifier.padding(top = 12.dp), color = MaterialTheme.colorScheme.outlineVariant)
                        SelectionBar(s, selected, onRotate, onRemove, onMoveInside)
                    }
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    board(Modifier.weight(1f).fillMaxHeight())
                    IssuePanel(s.issues, alwaysOpen = true, onPick = { selected = it },
                        modifier = Modifier.width(320.dp).fillMaxHeight().padding(top = 12.dp, end = 12.dp, bottom = 12.dp))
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

    if (showSave) {
        SaveVersionDialog(onDismiss = { showSave = false }, onSave = { onSaveVersion(it); showSave = false })
    }
}

@Composable
private fun SelectionBar(
    s: BoothUiState,
    selected: Long?,
    onRotate: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMoveInside: (Long) -> Unit,
) {
    val item = selected?.let { id -> s.items.firstOrNull { it.id == id } }
    val type = item?.let { i -> s.types.firstOrNull { it.id == i.typeId } }
    Row(
        Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(top = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (item == null || type == null) {
            Icon(Icons.Default.TouchApp, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
            Text("Pick equipment below to add · tap to select · drag to move",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            val outside = s.issues.any { it.type == IssueType.OUT_OF_BOUNDS && item.id in it.itemIds }
            CategoryBadge(type.category, size = 32.dp)
            Column(Modifier.weight(1f)) {
                Text(s.labels[item.id] ?: type.name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Text("${type.widthCm}×${type.depthCm} cm · rotated ${item.rotation}°", style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (outside) {
                FilledTonalButton(onClick = { onMoveInside(item.id) }) {
                    Icon(Icons.Default.ZoomOutMap, null, Modifier.size(18.dp)); Text(" Move inside")
                }
            }
            FilledTonalButton(onClick = { onRotate(item.id) }) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, null, Modifier.size(18.dp)); Text(" Rotate")
            }
            OutlinedButton(onClick = { onRemove(item.id) }, border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.5f))) {
                Icon(Icons.Default.Delete, null, Modifier.size(18.dp), tint = ErrorRed); Text(" Delete", color = ErrorRed)
            }
        }
    }
}

@Composable
private fun StockBar(s: BoothUiState, onAdd: (Long) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Default.Inventory2, Palette.Orange, size = 24.dp)
                Text("Tap to add equipment", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("left / available", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                s.types.forEach { t ->
                    val left = s.stock[t.id] ?: t.availableQty
                    val over = left < 0
                    val out = left == 0
                    val c = t.category.color()
                    Surface(
                        onClick = { onAdd(t.id) },
                        shape = RoundedCornerShape(12.dp),
                        color = if (over) Palette.ErrorBg else c.copy(alpha = 0.10f),
                        border = BorderStroke(1.dp, if (over) ErrorRed else c.copy(alpha = 0.45f)),
                    ) {
                        Row(Modifier.padding(start = 6.dp, end = 8.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryBadge(t.category, size = 30.dp)
                            Text(t.name, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge,
                                color = if (out) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold, maxLines = 1)
                            Box(Modifier.padding(start = 8.dp)
                                .background(if (over) ErrorRed else if (out) Palette.Muted.copy(alpha = 0.5f) else c, RoundedCornerShape(50))
                                .padding(horizontal = 8.dp, vertical = 2.dp)) {
                                Text("$left/${t.availableQty}", color = Color.White, style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

private fun IssueType.tint(): Color = when (this) {
    IssueType.OVERLAP -> Palette.Orange
    IssueType.BLOCKED_ENTRANCE -> ErrorRed
    IssueType.OUT_OF_BOUNDS -> Palette.Purple
    IssueType.OVER_STOCK -> Color(0xFFC2185B)
}

private fun IssueType.icon(): ImageVector = when (this) {
    IssueType.OVERLAP -> Icons.Default.ContentCopy
    IssueType.BLOCKED_ENTRANCE -> Icons.Default.Block
    IssueType.OUT_OF_BOUNDS -> Icons.Default.OpenWith
    IssueType.OVER_STOCK -> Icons.Default.Inventory2
}

@Composable
private fun IssuePanel(issues: List<Issue>, alwaysOpen: Boolean, onPick: (Long) -> Unit, modifier: Modifier = Modifier) {
    var open by rememberSaveable { mutableStateOf(true) }
    val ok = issues.isEmpty()
    Card(
        modifier,
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(3.dp),
    ) {
        Row(
            Modifier.fillMaxWidth().background(if (ok) Gradients.Mint else Gradients.Danger)
                .clickable(enabled = !alwaysOpen && !ok) { open = !open }.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(if (ok) Icons.Default.CheckCircle else Icons.Default.Warning, null, tint = Color.White, modifier = Modifier.size(22.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text(if (ok) "Layout is valid" else "${count(issues.size, "issue")} to fix", color = Color.White, fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall)
                Text(if (ok) "Ready for setup" else "Tap an issue to select the item", color = Color.White.copy(alpha = 0.85f),
                    style = MaterialTheme.typography.labelSmall)
            }
            if (!alwaysOpen && !ok) Icon(if (open) Icons.Default.ExpandMore else Icons.Default.ExpandLess, null, tint = Color.White)
        }
        if (ok && alwaysOpen) {
            Text("No overlaps, the entrance is clear, every item is inside the booth and within stock.",
                Modifier.padding(14.dp),
                style = MaterialTheme.typography.bodySmall, color = Palette.Ok)
        }
        if (!ok && (open || alwaysOpen)) {
            Column(Modifier.heightIn(max = if (alwaysOpen) 2000.dp else 132.dp).verticalScroll(rememberScrollState())
                .padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                issues.forEach { issue ->
                    val ic = issue.type.tint()
                    Row(
                        Modifier.fillMaxWidth().background(ic.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                            .clickable { issue.itemIds.minOrNull()?.let(onPick) }
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconBadge(issue.type.icon(), ic, size = 26.dp)
                        Text(issue.message, Modifier.padding(start = 10.dp), style = MaterialTheme.typography.bodyMedium,
                            color = Color(0xFF3A1E1E), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}
