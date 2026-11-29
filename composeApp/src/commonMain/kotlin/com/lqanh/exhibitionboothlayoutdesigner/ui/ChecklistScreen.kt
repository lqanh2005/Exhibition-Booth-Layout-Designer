package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.ChecklistRow
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue

private val DoneGreen = Color(0xFF2E7D32)

@Composable
fun ChecklistScreen(
    rows: List<ChecklistRow>,
    issues: List<Issue>,
    onBack: () -> Unit,
    onSetInstalled: (typeId: Long, qty: Int) -> Unit,
) {
    val required = rows.sumOf { it.required }
    val done = rows.sumOf { minOf(it.installed, it.required) }

    Scaffold(topBar = { BackTopBar("Checklist lắp đặt", onBack) }) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (issues.isNotEmpty()) item {
                Card(colors = CardDefaults.cardColors(containerColor = Color(0xFFFFEBEE))) {
                    Text("⚠ Layout đang có ${issues.size} lỗi — kiểm tra trước khi lắp",
                        Modifier.padding(12.dp), color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
            item {
                Column {
                    Text("Tổng tiến độ: $done / $required vật thể", style = MaterialTheme.typography.titleMedium)
                    LinearProgressIndicator(
                        progress = { if (required == 0) 0f else done.toFloat() / required },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                    )
                }
            }
            if (rows.isEmpty()) item {
                Text("Layout chưa có vật thể nào. Thêm vật thể trong trình chỉnh layout để tạo checklist.")
            }
            items(rows, key = { it.typeId }) { row -> ChecklistCard(row, onSetInstalled) }
        }
    }
}

@Composable
private fun ChecklistCard(row: ChecklistRow, onSetInstalled: (Long, Int) -> Unit) {
    val complete = row.required > 0 && row.remaining == 0 && row.surplus == 0
    var text by remember { mutableStateOf(row.installed.toString()) }
    LaunchedEffect(row.installed) { if (text.toIntOrNull() != row.installed) text = row.installed.toString() }

    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(18.dp).background(row.category.color(), RoundedCornerShape(4.dp)))
                Text(row.name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).padding(start = 8.dp))
                if (complete) Icon(Icons.Default.CheckCircle, "Hoàn tất", tint = DoneGreen)
            }
            Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                Stat("Cần", row.required.toString(), Modifier.weight(1f))
                Column(Modifier.weight(1.6f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Đã lắp", style = MaterialTheme.typography.labelMedium)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(onClick = { onSetInstalled(row.typeId, row.installed - 1) }, enabled = row.installed > 0) {
                            Icon(Icons.Default.Remove, "Bớt")
                        }
                        OutlinedTextField(
                            value = text,
                            onValueChange = { v ->
                                if (v.isEmpty() || v.all { it.isDigit() } && v.length <= 4) {
                                    text = v
                                    v.toIntOrNull()?.let { onSetInstalled(row.typeId, it) }
                                }
                            },
                            singleLine = true,
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(72.dp).padding(horizontal = 4.dp),
                        )
                        FilledTonalIconButton(onClick = { onSetInstalled(row.typeId, row.installed + 1) }) {
                            Icon(Icons.Default.Add, "Thêm")
                        }
                    }
                }
                Stat("Còn lại", row.remaining.toString(), Modifier.weight(1f),
                    color = if (row.remaining == 0) DoneGreen else MaterialTheme.colorScheme.onSurface)
            }
            if (row.surplus > 0) {
                Text("Dư ${row.surplus} — cần tháo", color = ErrorRed, fontWeight = FontWeight.Bold, modifier = Modifier.padding(top = 6.dp))
            }
        }
    }
}

@Composable
private fun Stat(label: String, value: String, modifier: Modifier, color: Color = MaterialTheme.colorScheme.onSurface) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.labelMedium)
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
    }
}
