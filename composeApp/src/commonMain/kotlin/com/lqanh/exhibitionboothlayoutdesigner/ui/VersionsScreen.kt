package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.draw.drawBehind
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Restore
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutVersion

@Composable
fun VersionsScreen(
    versions: List<LayoutVersion>,
    types: List<EquipmentType>,
    onBack: () -> Unit,
    onSave: (String) -> Unit,
    onRestore: (Long) -> Unit,
) {
    var showSave by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf<LayoutVersion?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Phiên bản layout", onBack, subtitle = "${versions.size} bản đã lưu") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showSave = true }, icon = { Icon(Icons.Default.Save, null) }, text = { Text("Lưu phiên bản") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        if (versions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Default.History, "Chưa có phiên bản nào",
                    "Bấm \"Lưu phiên bản\" để lưu lại layout hiện tại trước khi thay đổi lớn.")
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    HeroCard(Gradients.Violet) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(52.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.History, null, tint = Color.White, modifier = Modifier.size(30.dp))
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text("${versions.size} phiên bản đã lưu", color = Color.White, style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold)
                                Text("Gần nhất: ${formatTime(versions.first().createdAt)}", color = Color.White.copy(alpha = 0.88f),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
                items(versions.size, key = { versions[it].id }) { index ->
                    val v = versions[index]
                    val dot = listOf(Palette.Purple, Palette.Primary, Palette.Teal, Palette.Orange)[index % 4]
                  Row(Modifier.fillMaxWidth().drawBehind {
                        val x = 14.dp.toPx()
                        drawLine(Palette.Purple.copy(alpha = 0.2f), androidx.compose.ui.geometry.Offset(x, 0f),
                            androidx.compose.ui.geometry.Offset(x, size.height + 12.dp.toPx()), strokeWidth = 2.dp.toPx())
                    }) {
                    Box(Modifier.width(28.dp), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.padding(top = 28.dp).size(16.dp).background(Gradients.of(dot), CircleShape)
                            .border(3.dp, Color.White, CircleShape))
                    }
                    Card(
                        Modifier.weight(1f),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp),
                    ) {
                        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.background(dot.copy(alpha = 0.10f), RoundedCornerShape(14.dp)).padding(8.dp)) {
                                GridPreview(v.snapshot.booth, Modifier.width(96.dp), types, v.snapshot.items, showLabel = false)
                            }
                            Column(Modifier.weight(1f).padding(horizontal = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(v.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 2)
                                Text(formatTime(v.createdAt), style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TintChip("${v.snapshot.items.size} thiết bị", dot)
                                    if (index == 0) TintChip("Mới nhất", Palette.Ok)
                                }
                                FilledTonalButton(onClick = { restoring = v }, Modifier.padding(top = 6.dp)) {
                                    Icon(Icons.Default.Restore, null, Modifier.size(18.dp)); Text(" Khôi phục")
                                }
                            }
                        }
                    }
                  }
                }
            }
        }
    }

    if (showSave) SaveVersionDialog(onDismiss = { showSave = false }, onSave = { onSave(it); showSave = false })

    restoring?.let { v ->
        AlertDialog(
            onDismissRequest = { restoring = null },
            icon = { Icon(Icons.Default.Restore, null) },
            title = { Text("Khôi phục \"${v.label}\"?") },
            text = { Text("Layout hiện tại sẽ bị thay thế. Tiến độ lắp đặt được giữ nguyên.") },
            confirmButton = { TextButton(onClick = { onRestore(v.id); restoring = null }) { Text("Khôi phục") } },
            dismissButton = { TextButton(onClick = { restoring = null }) { Text("Huỷ") } },
        )
    }
}
