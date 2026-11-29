package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.data.BoothRepository
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalFoundationApi::class)
@Composable
fun BoothListScreen(repo: BoothRepository, onOpen: (Long) -> Unit, onNew: () -> Unit) {
    val booths by remember(repo) { repo.booths() }.collectAsState(emptyList())
    val scope = rememberCoroutineScope()
    var toDelete by remember { mutableStateOf<Booth?>(null) }

    Scaffold(
        topBar = { TopAppBar(title = { Text("Thiết kế gian hàng triển lãm") }) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = onNew, icon = { Icon(Icons.Default.Add, null) }, text = { Text("Thêm gian hàng") })
        },
    ) { padding ->
        if (booths.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                Text("Chưa có gian hàng nào. Bấm \"Thêm gian hàng\" để bắt đầu.")
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                items(booths, key = { it.id }) { b ->
                    Card(Modifier.fillMaxWidth().combinedClickable(onClick = { onOpen(b.id) }, onLongClick = { toDelete = b })) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            GridPreview(b, Modifier.width(96.dp))
                            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                                Text(b.name, style = MaterialTheme.typography.titleMedium)
                                Text("${b.widthCm / 100.0}m × ${b.depthCm / 100.0}m · lưới ${b.gridCm}cm (${b.cols}×${b.rows} ô)",
                                    style = MaterialTheme.typography.bodySmall)
                            }
                            IconButton(onClick = { toDelete = b }) { Icon(Icons.Default.Delete, "Xoá") }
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
            text = { Text("Gian hàng \"${b.name}\" cùng layout, checklist và các phiên bản sẽ bị xoá.") },
            confirmButton = { TextButton(onClick = { scope.launch { repo.deleteBooth(b.id) }; toDelete = null }) { Text("Xoá") } },
            dismissButton = { TextButton(onClick = { toDelete = null }) { Text("Huỷ") } },
        )
    }
}
