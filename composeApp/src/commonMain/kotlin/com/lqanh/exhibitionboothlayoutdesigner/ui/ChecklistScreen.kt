package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Checklist
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Warning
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.ChecklistRow
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue

@Composable
fun ChecklistScreen(
    rows: List<ChecklistRow>,
    issues: List<Issue>,
    onBack: () -> Unit,
    onSetInstalled: (typeId: Long, qty: Int) -> Unit,
) {
    val required = rows.sumOf { it.required }
    val done = rows.sumOf { minOf(it.installed, it.required) }
    val surplus = rows.sumOf { it.surplus }

    Scaffold(
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Checklist lắp đặt", onBack, subtitle = "Tự cập nhật theo layout hiện tại") },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).keyboardPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (issues.isNotEmpty()) item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Palette.ErrorBg),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                        Text("Layout đang có ${issues.size} lỗi — kiểm tra trước khi lắp", Modifier.padding(start = 10.dp),
                            color = ErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                SectionCard(null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Tổng tiến độ", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text("$done / $required thiết bị đã lắp", style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.SemiBold)
                        }
                        val pct = if (required == 0) 0 else done * 100 / required
                        Text("$pct%", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.Bold,
                            color = if (pct == 100 && surplus == 0) Palette.Ok else MaterialTheme.colorScheme.primary)
                    }
                    LinearProgressIndicator(
                        progress = { if (required == 0) 0f else done.toFloat() / required },
                        modifier = Modifier.fillMaxWidth().height(8.dp),
                        color = if (done == required && required > 0) Palette.Ok else MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceVariant,
                        drawStopIndicator = {},
                    )
                }
            }
            if (rows.isEmpty()) item {
                EmptyState(Icons.Default.Checklist, "Checklist trống",
                    "Layout chưa có thiết bị nào. Thêm thiết bị trong trình chỉnh layout để tạo checklist.")
            }
            items(rows, key = { it.typeId }) { row -> ChecklistCard(row, onSetInstalled) }
        }
    }
}

@Composable
private fun ChecklistCard(row: ChecklistRow, onSetInstalled: (Long, Int) -> Unit) {
    val complete = row.required > 0 && row.remaining == 0 && row.surplus == 0
    var text by remember { mutableStateOf(row.installed.toString()) }
    var focused by remember { mutableStateOf(false) }
    LaunchedEffect(row.installed, focused) {
        // keep the field in sync with stored value; don't fight the user while they are typing
        if (!focused || text.toIntOrNull() != null) {
            if (text.toIntOrNull() != row.installed) text = row.installed.toString()
        }
    }

    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(1.dp),
        border = when {
            row.surplus > 0 -> BorderStroke(1.5.dp, ErrorRed.copy(alpha = 0.6f))
            complete -> BorderStroke(1.5.dp, Palette.Ok.copy(alpha = 0.5f))
            else -> null
        },
    ) {
        Column {
            Row(Modifier.fillMaxWidth().background(row.category.color().copy(alpha = 0.12f)).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(row.category, size = 32.dp)
                Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f).padding(start = 10.dp))
                if (complete) {
                    Icon(Icons.Default.CheckCircle, "Hoàn tất", tint = Palette.Ok)
                    Text(" Đã đủ", color = Palette.Ok, style = MaterialTheme.typography.labelLarge)
                }
            }
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                StatPill("Cần", row.required.toString(), Modifier.weight(1f), valueColor = Palette.Primary)
                Column(Modifier.weight(1.7f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Đã lắp", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center, fontWeight = FontWeight.Bold),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.width(76.dp).padding(horizontal = 4.dp).onFocusChanged { focused = it.isFocused },
                        )
                        FilledTonalIconButton(onClick = { onSetInstalled(row.typeId, row.installed + 1) }) {
                            Icon(Icons.Default.Add, "Thêm")
                        }
                    }
                }
                StatPill("Còn lại", row.remaining.toString(), Modifier.weight(1f),
                    valueColor = if (row.remaining == 0) Palette.Ok else Palette.Orange)
            }
            if (row.surplus > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Warning, null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    Text("Dư ${row.surplus} — cần tháo", Modifier.padding(start = 6.dp), color = ErrorRed, fontWeight = FontWeight.Bold)
                }
            }
            }
        }
    }
}
