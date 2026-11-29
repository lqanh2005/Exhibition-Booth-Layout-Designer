package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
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
        topBar = { BackTopBar("Phiên bản layout", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(onClick = { showSave = true }, icon = { Icon(Icons.Default.Save, null) }, text = { Text("Lưu phiên bản") })
        },
    ) { padding ->
        if (versions.isEmpty()) {
            Box(Modifier.fillMaxSize().padding(padding).padding(24.dp), contentAlignment = Alignment.Center) {
                Text("Chưa có phiên bản nào. Bấm \"Lưu phiên bản\" để lưu layout hiện tại.")
            }
        } else {
            LazyColumn(
                Modifier.fillMaxSize().padding(padding),
                contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                items(versions, key = { it.id }) { v ->
                    Card(Modifier.fillMaxWidth()) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            GridPreview(v.snapshot.booth, Modifier.width(110.dp), types, v.snapshot.items)
                            Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                                Text(v.label, style = MaterialTheme.typography.titleMedium)
                                Text(formatTime(v.createdAt), style = MaterialTheme.typography.bodySmall)
                                Text("${v.snapshot.items.size} vật thể", style = MaterialTheme.typography.bodySmall)
                            }
                            FilledTonalButton(onClick = { restoring = v }) { Text("Khôi phục") }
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
            title = { Text("Khôi phục \"${v.label}\"?") },
            text = { Text("Layout hiện tại sẽ bị thay thế. Tiến độ lắp đặt được giữ nguyên.") },
            confirmButton = { TextButton(onClick = { onRestore(v.id); restoring = null }) { Text("Khôi phục") } },
            dismissButton = { TextButton(onClick = { restoring = null }) { Text("Huỷ") } },
        )
    }
}
