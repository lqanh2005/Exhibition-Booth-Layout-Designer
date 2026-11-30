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
import androidx.compose.material.icons.filled.CompareArrows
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
    currentBooth: com.lqanh.exhibitionboothlayoutdesigner.domain.Booth? = null,
    currentItems: List<com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem> = emptyList(),
) {
    var comparing by remember { mutableStateOf<LayoutVersion?>(null) }
    var showSave by remember { mutableStateOf(false) }
    var restoring by remember { mutableStateOf<LayoutVersion?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Layout versions", onBack, subtitle = "${versions.size} saved") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { showSave = true }, icon = { Icon(Icons.Default.Save, null) }, text = { Text("Save version") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        if (versions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Default.History, "No versions yet",
                    "Tap \"Save version\" to keep the current layout before big changes.")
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
                                Text("${versions.size} saved versions", color = Color.White, style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold)
                                Text("Latest: ${formatTime(versions.first().createdAt)}", color = Color.White.copy(alpha = 0.88f),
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
                                    TintChip(count(v.snapshot.items.size, "item"), dot)
                                    if (index == 0) TintChip("Latest", Palette.Ok)
                                }
                                Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    FilledTonalButton(onClick = { restoring = v }) {
                                        Icon(Icons.Default.Restore, null, Modifier.size(18.dp)); Text(" Restore")
                                    }
                                    if (currentBooth != null) {
                                        androidx.compose.material3.FilledTonalIconButton(onClick = { comparing = v }) {
                                            Icon(Icons.Default.CompareArrows, "Compare with current", tint = Palette.Purple)
                                        }
                                    }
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

    comparing?.let { v ->
        if (currentBooth != null) CompareDialog(v, currentBooth, currentItems, types, onDismiss = { comparing = null },
            onRestore = { comparing = null; restoring = v })
    }

    restoring?.let { v ->
        AlertDialog(
            onDismissRequest = { restoring = null },
            icon = { Icon(Icons.Default.Restore, null) },
            title = { Text("Restore \"${v.label}\"?") },
            text = { Text("The current layout will be replaced. Setup progress is kept.") },
            confirmButton = { TextButton(onClick = { onRestore(v.id); restoring = null }) { Text("Restore") } },
            dismissButton = { TextButton(onClick = { restoring = null }) { Text("Cancel") } },
        )
    }
}

/** Side-by-side "saved vs now" with what changed, like a version-history diff. */
@Composable
internal fun CompareDialog(
    v: LayoutVersion,
    booth: com.lqanh.exhibitionboothlayoutdesigner.domain.Booth,
    items: List<com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem>,
    types: List<EquipmentType>,
    onDismiss: () -> Unit,
    onRestore: () -> Unit,
) {
    val now = com.lqanh.exhibitionboothlayoutdesigner.domain.LayoutSnapshot(booth, items)
    val diff = com.lqanh.exhibitionboothlayoutdesigner.domain.diffLayouts(v.snapshot, now, types)
    val costBefore = com.lqanh.exhibitionboothlayoutdesigner.domain.layoutCost(types, v.snapshot.items)
    val costNow = com.lqanh.exhibitionboothlayoutdesigner.domain.layoutCost(types, items)
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Default.CompareArrows, null, tint = Palette.Purple) },
        title = { Text("\"${v.label}\" vs now") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        GridPreview(v.snapshot.booth, Modifier.fillMaxWidth(), types, v.snapshot.items, showLabel = false)
                        Text("Saved · ${v.snapshot.items.size} items", style = MaterialTheme.typography.labelMedium)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        GridPreview(booth, Modifier.fillMaxWidth(), types, items, showLabel = false)
                        Text("Now · ${items.size} items", style = MaterialTheme.typography.labelMedium)
                    }
                }
                if (diff.isSame) {
                    TintChip("No differences", Palette.Ok)
                } else {
                    diff.changes.forEach { c ->
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(c.name, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                            Text("${c.before} → ${c.after}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            TintChip(if (c.delta > 0) "+${c.delta}" else "${c.delta}", if (c.delta > 0) Palette.Ok else ErrorRed)
                        }
                    }
                    if (diff.moved > 0) Text("${count(diff.moved, "item")} moved or rotated", style = MaterialTheme.typography.bodyMedium)
                    if (diff.boothChanged) Text("Booth size, grid or entrance changed", style = MaterialTheme.typography.bodyMedium,
                        color = Palette.Orange)
                }
                if (costBefore != costNow) {
                    Text("Cost ${com.lqanh.exhibitionboothlayoutdesigner.domain.formatMoney(costBefore)} → " +
                        com.lqanh.exhibitionboothlayoutdesigner.domain.formatMoney(costNow),
                        style = MaterialTheme.typography.bodyMedium, color = Palette.Ok, fontWeight = FontWeight.SemiBold)
                }
            }
        },
        confirmButton = { TextButton(onClick = onRestore, enabled = !diff.isSame) { Text("Restore saved") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Close") } },
    )
}
