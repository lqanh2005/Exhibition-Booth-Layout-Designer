package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Category
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material.icons.filled.Save
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.ui.BackTopBar
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothUiState
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorRed
import com.lqanh.exhibitionboothlayoutdesigner.ui.SaveVersionDialog
import com.lqanh.exhibitionboothlayoutdesigner.ui.color

private val OkGreen = Color(0xFF2E7D32)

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
) {
    val booth = s.booth ?: return
    var selected by remember { mutableStateOf(initialSelected) }
    var showSave by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    if (selected != null && s.items.none { it.id == selected }) selected = null

    Scaffold(
        topBar = {
            BackTopBar(booth.name, onBack) {
                IconButton(onClick = { onOpen("checklist") }) { Icon(Icons.Default.Checklist, "Checklist") }
                IconButton(onClick = { onOpen("versions") }) { Icon(Icons.Default.History, "Phiên bản") }
                Box {
                    IconButton(onClick = { menu = true }) { Icon(Icons.Default.MoreVert, "Thêm") }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text("Thiết lập gian hàng") }, leadingIcon = { Icon(Icons.Default.Settings, null) },
                            onClick = { menu = false; onOpen("setup") })
                        DropdownMenuItem(text = { Text("Danh mục thiết bị") }, leadingIcon = { Icon(Icons.Default.Category, null) },
                            onClick = { menu = false; onOpen("catalog") })
                        DropdownMenuItem(text = { Text("Lưu phiên bản") }, leadingIcon = { Icon(Icons.Default.Save, null) },
                            onClick = { menu = false; showSave = true })
                    }
                }
            }
        },
        bottomBar = {
            StockBar(s, onAdd = { typeId -> onAdd(typeId) { selected = it } })
        },
    ) { padding ->
        BoxWithConstraints(Modifier.fillMaxSize().padding(padding)) {
            val wide = maxWidth >= 840.dp
            val canvas = @Composable { mod: Modifier ->
                Column(mod.padding(12.dp)) {
                    Box(Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                        LayoutCanvas(
                            booth, s.types, s.items, s.issues, s.labels, selected,
                            onSelect = { selected = it }, onMove = onMove,
                        )
                    }
                    SelectionBar(s, selected, onRotate, onRemove)
                }
            }
            if (wide) {
                Row(Modifier.fillMaxSize()) {
                    canvas(Modifier.weight(1f).fillMaxHeight())
                    IssuePanel(s.issues, s.labels, alwaysOpen = true, onPick = { selected = it },
                        modifier = Modifier.width(320.dp).fillMaxHeight().padding(12.dp))
                }
            } else {
                Column(Modifier.fillMaxSize()) {
                    canvas(Modifier.weight(1f).fillMaxWidth())
                    IssuePanel(s.issues, s.labels, alwaysOpen = false, onPick = { selected = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 4.dp))
                }
            }
        }
    }

    if (showSave) {
        SaveVersionDialog(onDismiss = { showSave = false }, onSave = { onSaveVersion(it); showSave = false })
    }
}

@Composable
private fun SelectionBar(s: BoothUiState, selected: Long?, onRotate: (Long) -> Unit, onRemove: (Long) -> Unit) {
    val id = selected
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (id == null) {
            Text("Bấm chip bên dưới để thêm vật thể · Chạm để chọn · Kéo để di chuyển",
                style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else {
            Text(s.labels[id] ?: "", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
            FilledTonalButton(onClick = { onRotate(id) }) {
                Icon(Icons.AutoMirrored.Filled.RotateRight, null); Text(" Xoay 90°")
            }
            OutlinedButton(onClick = { onRemove(id) }) {
                Icon(Icons.Default.Delete, null, tint = ErrorRed); Text(" Xoá", color = ErrorRed)
            }
        }
    }
}

@Composable
private fun StockBar(s: BoothUiState, onAdd: (Long) -> Unit) {
    Surface(tonalElevation = 3.dp) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp)) {
            Text("Thêm vật thể · còn lại / có sẵn", style = MaterialTheme.typography.labelMedium)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                s.types.forEach { t ->
                    val left = s.stock[t.id] ?: t.availableQty
                    AssistChip(
                        onClick = { onAdd(t.id) },
                        label = {
                            Text("${t.name} $left/${t.availableQty}",
                                color = if (left < 0) ErrorRed else MaterialTheme.colorScheme.onSurface,
                                fontWeight = if (left <= 0) FontWeight.Bold else FontWeight.Normal)
                        },
                        leadingIcon = { Box(Modifier.size(14.dp).background(t.category.color(), RoundedCornerShape(3.dp))) },
                        border = if (left < 0) AssistChipDefaults.assistChipBorder(true, borderColor = ErrorRed) else AssistChipDefaults.assistChipBorder(true),
                    )
                }
            }
        }
    }
}

@Composable
private fun IssuePanel(
    issues: List<Issue>,
    labels: Map<Long, String>,
    alwaysOpen: Boolean,
    onPick: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    var open by rememberSaveable { mutableStateOf(true) }
    val ok = issues.isEmpty()
    Card(
        modifier,
        colors = CardDefaults.cardColors(containerColor = if (ok) Color(0xFFE8F5E9) else Color(0xFFFFEBEE)),
    ) {
        Row(
            Modifier.fillMaxWidth().clickable(enabled = !alwaysOpen && !ok) { open = !open }.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                if (ok) "✓ Layout hợp lệ" else "⚠ ${issues.size} lỗi",
                color = if (ok) OkGreen else ErrorRed, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f),
            )
            if (!alwaysOpen && !ok) Icon(if (open) Icons.Default.ExpandMore else Icons.Default.ExpandLess, null)
        }
        if (!ok && (open || alwaysOpen)) {
            HorizontalDivider()
            Column(Modifier.heightIn(max = if (alwaysOpen) 2000.dp else 140.dp).verticalScroll(rememberScrollState())) {
                issues.forEach { issue ->
                    Text(
                        "• ${issue.message}",
                        Modifier.fillMaxWidth().clickable { issue.itemIds.minOrNull()?.let(onPick) }
                            .padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                }
            }
        }
    }
}
