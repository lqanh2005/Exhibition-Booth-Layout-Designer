package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import kotlinx.coroutines.launch

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun BoothListScreen(repo: BoothRepository, onOpen: (Long) -> Unit, onNew: () -> Unit, onError: (String) -> Unit = {}) {
    val booths by remember(repo) { repo.booths() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Booth?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Exhibition Booth Designer", onBack = null, subtitle = "Pick a booth to edit its layout") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add booth") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        run {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                item {
                    HeroCard(Gradients.Ocean) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(56.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(18.dp)),
                                contentAlignment = Alignment.Center) {
                                Icon(Icons.Default.Storefront, null, tint = Color.White, modifier = Modifier.size(32.dp))
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp)) {
                                Text("Welcome!", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                                Text("Exhibition booths", color = Color.White, style = MaterialTheme.typography.titleLarge,
                                    fontWeight = FontWeight.Bold)
                                Text("Arrange · validate · track setup", color = Color.White.copy(alpha = 0.85f),
                                    style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            HeroStat("${booths.size}", "Booths", Modifier.weight(1f))
                            HeroStat("${booths.sumOf { it.widthCm.toLong() * it.depthCm } / 10000} m²", "Area", Modifier.weight(1f))
                            HeroStat("${booths.sumOf { it.cols * it.rows }}", "Cells", Modifier.weight(1f))
                        }
                    }
                }
                if (booths.isEmpty()) item {
                    EmptyState(Icons.Default.Storefront, "No booths yet",
                        "Tap \"Add booth\" to enter the size, grid and entrance position.", Modifier.fillMaxWidth())
                } else item {
                    Text("Your booths", Modifier.padding(top = 6.dp, start = 4.dp), style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                }
                items(booths.size, key = { booths[it].id }) { index ->
                    val b = booths[index]
                    val accent = listOf(Palette.Primary, Palette.Teal, Palette.Purple, Palette.Orange)[index % 4]
                    Card(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(b.id) }, onLongClick = { toDelete = b }),
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(2.dp),
                    ) {
                        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                          Box(Modifier.width(6.dp).fillMaxHeight().background(Gradients.of(accent)))
                          Row(Modifier.padding(start = 12.dp, top = 12.dp, bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.background(accent.copy(alpha = 0.10f), RoundedCornerShape(14.dp)).padding(8.dp)) {
                                GridPreview(b, Modifier.width(84.dp), showLabel = false)
                            }
                            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                                Text("${metres(b.widthCm)} × ${metres(b.depthCm)} · grid ${b.gridCm} cm", maxLines = 1,
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TintChip("${b.cols}×${b.rows} cells", accent)
                                    TintChip("Entrance ${b.entranceSide.label().lowercase()}", Palette.Purple)
                                }
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                IconButton(onClick = { toDelete = b }) {
                                    Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, tint = accent)
                            }
                          }
                        }
                    }
                }
            }
        }
    }

    toDelete?.let { b ->
        AlertDialog(
            onDismissRequest = { toDelete = null },
            title = { Text("Delete booth?") },
            text = { Text("Booth \"${b.name}\" and its layout, checklist and versions will be deleted permanently.") },
            confirmButton = { TextButton(onClick = { scope.launch { runCatching { repo.deleteBooth(b.id) }.onFailure { onError("Could not delete the booth. ${it.message ?: ""}".trim()) } }; toDelete = null }) { Text("Delete", color = ErrorRed) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Cancel") } },
        )
    }
}
