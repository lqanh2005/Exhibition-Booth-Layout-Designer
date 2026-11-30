package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.ChecklistRow
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.domain.errors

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
        topBar = { BackTopBar("Setup checklist", onBack, subtitle = "Updates automatically with the layout") },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding).keyboardPadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val errors = issues.errors()
            if (errors.isNotEmpty()) item {
                Card(
                    colors = CardDefaults.cardColors(containerColor = Palette.ErrorBg),
                    border = BorderStroke(1.dp, ErrorRed.copy(alpha = 0.25f)),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Warning, null, tint = ErrorRed, modifier = Modifier.size(20.dp))
                        Text("Layout has ${count(errors.size, "issue")} — check before installing", Modifier.padding(start = 10.dp),
                            color = ErrorRed, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
            item {
                val pct = if (required == 0) 0 else done * 100 / required
                val finished = required > 0 && done == required && surplus == 0
                HeroCard(if (finished) Gradients.Mint else Gradients.Ocean) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProgressRing(if (required == 0) 0f else done.toFloat() / required, size = 104.dp) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("$pct%", color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("done", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Column(Modifier.weight(1f).padding(start = 18.dp)) {
                            Text("Overall setup progress", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
                            Text("$done / $required items", color = Color.White, style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold)
                            Text(
                                when {
                                    surplus > 0 -> "${count(surplus, "extra item")} to remove"
                                    finished -> "Everything is installed"
                                    else -> "${count(required - done, "item")} still to install"
                                },
                                color = Color.White.copy(alpha = 0.9f), style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat("$required", "Needed", Modifier.weight(1f))
                        HeroStat("$done", "Installed", Modifier.weight(1f))
                        HeroStat("${required - done}", "Left", Modifier.weight(1f))
                        HeroStat("${rows.size}", "Types", Modifier.weight(1f))
                    }
                }
            }
            if (rows.isEmpty()) item {
                EmptyState(Icons.Default.Checklist, "Checklist is empty",
                    "The layout has no equipment yet. Add items in the layout editor to build the checklist.")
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

    val c = row.category.color()
    Card(
        Modifier.fillMaxWidth(),
        shape = androidx.compose.foundation.shape.RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = CardDefaults.cardElevation(2.dp),
        border = when {
            row.surplus > 0 -> BorderStroke(1.5.dp, ErrorRed.copy(alpha = 0.6f))
            complete -> BorderStroke(1.5.dp, Palette.Ok.copy(alpha = 0.5f))
            else -> null
        },
    ) {
        Column {
            Row(Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.Brush.horizontalGradient(
                    listOf(c.copy(alpha = 0.22f), c.copy(alpha = 0.04f)))).padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(row.category, size = 36.dp)
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(row.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text("${minOf(row.installed, row.required)} / ${row.required} installed", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (complete) TintChip("Complete", Palette.Ok, Icons.Default.CheckCircle)
                else if (row.surplus > 0) TintChip("Extra ${row.surplus}", ErrorRed, Icons.Default.Warning)
            }
            Column(Modifier.padding(start = 14.dp, end = 14.dp, bottom = 14.dp)) {
            SlimBar(
                if (row.required == 0) 0f else minOf(row.installed, row.required).toFloat() / row.required,
                if (complete) Palette.Ok else c, Modifier.padding(top = 12.dp),
            )
            Row(Modifier.fillMaxWidth().padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                TintStat("Required", row.required.toString(), Palette.Primary, Modifier.weight(1f))
                Column(Modifier.weight(1.7f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Installed", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FilledTonalIconButton(onClick = { onSetInstalled(row.typeId, row.installed - 1) }, enabled = row.installed > 0) {
                            Icon(Icons.Default.Remove, "Decrease")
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
                            Icon(Icons.Default.Add, "Increase")
                        }
                    }
                }
                TintStat("Remaining", row.remaining.toString(), if (row.remaining == 0) Palette.Ok else Palette.Orange, Modifier.weight(1f))
            }
            if (row.surplus > 0) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Default.Warning, null, tint = ErrorRed, modifier = Modifier.size(18.dp))
                    Text("${row.surplus} extra — remove", Modifier.weight(1f).padding(start = 6.dp), color = ErrorRed, fontWeight = FontWeight.Bold)
                    QuickAction("Set to ${row.required}", Icons.Default.Remove, ErrorRed) { onSetInstalled(row.typeId, row.required) }
                }
            } else if (row.remaining > 0) {
                Row(Modifier.fillMaxWidth().padding(top = 10.dp), horizontalArrangement = Arrangement.End) {
                    QuickAction("Mark all ${row.required} installed", Icons.Default.CheckCircle, Palette.Ok) { onSetInstalled(row.typeId, row.required) }
                }
            }
            }
        }
    }
}

/** Small one-tap action pill (like Todoist's quick complete). */
@Composable
private fun QuickAction(label: String, icon: androidx.compose.ui.graphics.vector.ImageVector, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.background(color.copy(alpha = 0.10f), androidx.compose.foundation.shape.RoundedCornerShape(50))
            .clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(16.dp))
        Text(" $label", color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
