package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType

@Composable
fun CatalogScreen(
    types: List<EquipmentType>,
    placedCount: Map<Long, Int>,
    onBack: () -> Unit,
    onSave: (EquipmentType) -> Unit,
    onDelete: (Long) -> Unit,
) {
    var editing by remember { mutableStateOf<EquipmentType?>(null) }
    var deleting by remember { mutableStateOf<EquipmentType?>(null) }

    Scaffold(
        topBar = { BackTopBar("Danh mục thiết bị", onBack) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = EquipmentType(boothId = 0, name = "", category = Category.TABLE, widthCm = 100, depthCm = 50, availableQty = 1) },
                icon = { Icon(Icons.Default.Add, null) }, text = { Text("Thêm thiết bị") },
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(types, key = { it.id }) { t ->
                val placed = placedCount[t.id] ?: 0
                Card(Modifier.fillMaxWidth().clickable { editing = t }) {
                    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(28.dp).background(t.category.color(), RoundedCornerShape(6.dp)))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium)
                            Text("${t.category.label()} · ${t.widthCm}×${t.depthCm} cm", style = MaterialTheme.typography.bodySmall)
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text("Có sẵn: ${t.availableQty}", style = MaterialTheme.typography.bodyMedium)
                            Text("Đã đặt: $placed", style = MaterialTheme.typography.bodySmall,
                                color = if (placed > t.availableQty) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleting = t }) { Icon(Icons.Default.Delete, "Xoá") }
                    }
                }
            }
        }
    }

    editing?.let { t ->
        TypeDialog(t, onDismiss = { editing = null }, onSave = { onSave(it); editing = null })
    }
    deleting?.let { t ->
        val placed = placedCount[t.id] ?: 0
        AlertDialog(
            onDismissRequest = { deleting = null },
            title = { Text("Xoá \"${t.name}\"?") },
            text = { Text(if (placed > 0) "Sẽ xoá $placed vật thể đã đặt trong layout và tiến độ lắp của loại này." else "Loại thiết bị này chưa được đặt trong layout.") },
            confirmButton = { TextButton(onClick = { onDelete(t.id); deleting = null }) { Text("Xoá") } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Huỷ") } },
        )
    }
}

@Composable
private fun TypeDialog(initial: EquipmentType, onDismiss: () -> Unit, onSave: (EquipmentType) -> Unit) {
    var name by remember { mutableStateOf(initial.name) }
    var category by remember { mutableStateOf(initial.category) }
    var width by remember { mutableStateOf(initial.widthCm.toString()) }
    var depth by remember { mutableStateOf(initial.depthCm.toString()) }
    var qty by remember { mutableStateOf(initial.availableQty.toString()) }
    var menu by remember { mutableStateOf(false) }

    val errors = buildList {
        if (name.isBlank()) add("Tên không được để trống")
        if (width.toIntOrZero() <= 0 || depth.toIntOrZero() <= 0) add("Kích thước phải lớn hơn 0")
        if (qty.isEmpty()) add("Nhập số lượng (≥ 0)")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial.id == 0L) "Thêm thiết bị" else "Sửa thiết bị") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Tên") }, singleLine = true)
                Box {
                    OutlinedButton(onClick = { menu = true }) { Text("Loại: ${category.label()}") }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        Category.entries.forEach { c ->
                            DropdownMenuItem(text = { Text(c.label()) }, onClick = { category = c; menu = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Rộng (cm)", width, { width = it }, Modifier.weight(1f))
                    NumberField("Sâu (cm)", depth, { depth = it }, Modifier.weight(1f))
                }
                NumberField("Số lượng có sẵn", qty, { qty = it })
                errors.forEach { Text("• $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = errors.isEmpty(), onClick = {
                onSave(initial.copy(name = name.trim(), category = category, widthCm = width.toIntOrZero(),
                    depthCm = depth.toIntOrZero(), availableQty = qty.toIntOrZero()))
            }) { Text("Lưu") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Huỷ") } },
    )
}
