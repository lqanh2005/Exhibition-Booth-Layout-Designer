package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
fun BoothListScreen(repo: BoothRepository, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val booths by remember(repo) { repo.booths() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Booth?>(null) }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Thiết kế gian hàng triển lãm", onBack = null, subtitle = "Chọn một gian hàng để chỉnh layout") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Thêm gian hàng") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        if (booths.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                EmptyState(Icons.Default.Storefront, "Chưa có gian hàng nào",
                    "Bấm \"Thêm gian hàng\" để nhập kích thước, lưới và vị trí lối vào.")
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(booths.size, key = { booths[it].id }) { index ->
                    val b = booths[index]
                    val accent = listOf(Palette.Primary, Palette.Teal, Palette.Purple, Palette.Orange)[index % 4]
                    Card(
                        Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(b.id) }, onLongClick = { toDelete = b }),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        elevation = CardDefaults.cardElevation(1.dp),
                    ) {
                        Row(Modifier.height(IntrinsicSize.Min), verticalAlignment = Alignment.CenterVertically) {
                          Box(Modifier.width(6.dp).fillMaxHeight().background(accent))
                          Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                            GridPreview(b, Modifier.width(112.dp), showLabel = false)
                            Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                                Text("${metres(b.widthCm)} × ${metres(b.depthCm)} · lưới ${b.gridCm} cm",
                                    style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(Modifier.padding(top = 4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    TintChip("${b.cols}×${b.rows} ô", accent)
                                    TintChip("Lối vào ${b.entranceSide.label().lowercase()}", Palette.Purple)
                                }
                            }
                            IconButton(onClick = { toDelete = b }) {
                                Icon(Icons.Default.DeleteOutline, "Xoá", tint = MaterialTheme.colorScheme.onSurfaceVariant)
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
            title = { Text("Xoá gian hàng?") },
            text = { Text("Gian hàng \"${b.name}\" cùng layout, checklist và các phiên bản sẽ bị xoá vĩnh viễn.") },
            confirmButton = { TextButton(onClick = { scope.launch { repo.deleteBooth(b.id) }; toDelete = null }) { Text("Xoá", color = ErrorRed) } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Huỷ") } },
        )
    }
}
