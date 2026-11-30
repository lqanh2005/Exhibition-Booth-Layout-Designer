package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import androidx.compose.foundation.border
import com.lqanh.exhibitionboothlayoutdesigner.domain.CURRENCY
import com.lqanh.exhibitionboothlayoutdesigner.domain.formatMoney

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
        containerColor = androidx.compose.ui.graphics.Color.Transparent,
        topBar = { BackTopBar("Equipment catalog", onBack, subtitle = "${types.size} types · tap to edit") },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { editing = EquipmentType(boothId = 0, name = "", category = Category.TABLE, widthCm = 100, depthCm = 50, availableQty = 1) },
                icon = { Icon(Icons.Default.Add, null) }, text = { Text("Add equipment") },
                containerColor = MaterialTheme.colorScheme.primary, contentColor = Color.White,
            )
        },
    ) { padding ->
        LazyColumn(
            Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(16.dp, 16.dp, 16.dp, 96.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                HeroCard(Gradients.Sunset) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(52.dp).background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp)),
                            contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Inventory2, null, tint = Color.White, modifier = Modifier.size(30.dp))
                        }
                        Column(Modifier.weight(1f).padding(start = 14.dp)) {
                            Text("Equipment stock", color = Color.White, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Available quantity limits how many can be placed", color = Color.White.copy(alpha = 0.88f),
                                style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    val total = types.sumOf { it.availableQty }
                    val placedAll = types.sumOf { placedCount[it.id] ?: 0 }
                    val cost = types.sumOf { it.unitCost * (placedCount[it.id] ?: 0) }
                    Row(Modifier.fillMaxWidth().padding(top = 16.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        HeroStat("${types.size}", "Types", Modifier.weight(1f))
                        HeroStat("$total", "Stock", Modifier.weight(1f))
                        HeroStat("$placedAll", "Placed", Modifier.weight(1f))
                        HeroStat(formatMoney(cost), "Layout cost", Modifier.weight(1.4f))
                    }
                }
            }
            items(types, key = { it.id }) { t ->
                val placed = placedCount[t.id] ?: 0
                val over = placed > t.availableQty
                Card(
                    Modifier.fillMaxWidth().clickable { editing = t },
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = androidx.compose.ui.graphics.lerp(Color.White, t.tint(), 0.07f)),
                    border = androidx.compose.foundation.BorderStroke(1.dp, t.tint().copy(alpha = 0.25f)),
                    elevation = CardDefaults.cardElevation(1.dp),
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryBadge(t.category, size = 48.dp, color = t.tint())
                        Column(Modifier.weight(1f).padding(start = 14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(t.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (t.name != t.category.label()) TintChip(t.category.label(), t.category.color())
                                TintChip("${t.widthCm}×${t.depthCm} cm", Palette.Muted)
                            }
                            Text(
                                if (t.unitCost > 0) "${formatMoney(t.unitCost)}/unit · ${formatMoney(t.unitCost * placed)} total" else "No price set",
                                style = MaterialTheme.typography.labelMedium,
                                color = if (t.unitCost > 0) Palette.Ok else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            SlimBar(if (t.availableQty == 0) 0f else placed.toFloat() / t.availableQty,
                                if (over) ErrorRed else t.tint(), Modifier.padding(top = 2.dp), height = 5.dp)
                        }
                        Column(Modifier.padding(start = 12.dp), horizontalAlignment = Alignment.End) {
                            Text("$placed / ${t.availableQty}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold,
                                color = if (over) ErrorRed else MaterialTheme.colorScheme.onSurface)
                            Text(if (over) "over by ${placed - t.availableQty}" else "placed / avail.", style = MaterialTheme.typography.labelSmall,
                                color = if (over) ErrorRed else MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        IconButton(onClick = { deleting = t }) {
                            Icon(Icons.Default.DeleteOutline, "Delete", tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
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
            title = { Text("Delete \"${t.name}\"?") },
            text = {
                Text(if (placed > 0) "This removes ${count(placed, "placed item")} from the layout and this type's setup progress."
                else "This type is not placed in the layout yet.")
            },
            confirmButton = { TextButton(onClick = { onDelete(t.id); deleting = null }) { Text("Delete", color = ErrorRed) } },
            dismissButton = { TextButton(onClick = { deleting = null }) { Text("Cancel") } },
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
    var cost by remember { mutableStateOf(if (initial.unitCost == 0L) "" else initial.unitCost.toString()) }
    var colorHex by remember { mutableStateOf(initial.colorHex) }
    var menu by remember { mutableStateOf(false) }

    val errors = buildList {
        if (name.isBlank()) add("Name cannot be empty")
        if (width.toIntOrZero() <= 0 || depth.toIntOrZero() <= 0) add("Size must be greater than 0")
        if (qty.isEmpty()) add("Enter a quantity (≥ 0)")
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        icon = { CategoryBadge(category, size = 40.dp, color = parseHexColor(colorHex) ?: category.color()) },
        title = { Text(if (initial.id == 0L) "Add equipment" else "Edit equipment") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(name, { name = it }, label = { Text("Name") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Box {
                    OutlinedButton(onClick = { menu = true }, modifier = Modifier.fillMaxWidth()) {
                        Icon(category.icon(), null, Modifier.size(18.dp))
                        Text("  Type: ${category.label()}", Modifier.weight(1f))
                        Icon(Icons.Default.ArrowDropDown, null)
                    }
                    DropdownMenu(menu, onDismissRequest = { menu = false }) {
                        Category.entries.forEach { c ->
                            DropdownMenuItem(text = { Text(c.label()) }, leadingIcon = { CategoryBadge(c, size = 24.dp) },
                                onClick = { category = c; menu = false })
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Width", width, { width = it }, Modifier.weight(1f), suffix = "cm")
                    NumberField("Depth", depth, { depth = it }, Modifier.weight(1f), suffix = "cm")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    NumberField("Available quantity", qty, { qty = it }, Modifier.weight(1f))
                    NumberField("Unit cost", cost, { cost = it }, Modifier.weight(1f), maxDigits = 7, prefix = CURRENCY)
                }
                Text("Colour", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Swatch(category.color(), selected = colorHex == null, label = "A") { colorHex = null }
                    TypeSwatches.forEach { c -> Swatch(c, selected = colorHex == c.toHex()) { colorHex = c.toHex() } }
                }
                errors.forEach { Text("• $it", color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall) }
            }
        },
        confirmButton = {
            TextButton(enabled = errors.isEmpty(), onClick = {
                onSave(initial.copy(name = name.trim(), category = category, widthCm = width.toIntOrZero(),
                    depthCm = depth.toIntOrZero(), availableQty = qty.toIntOrZero(),
                    unitCost = cost.toLongOrNull() ?: 0L, colorHex = colorHex))
            }) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } },
    )
}

@Composable
private fun Swatch(color: Color, selected: Boolean, label: String? = null, onClick: () -> Unit) {
    Box(
        Modifier.size(28.dp).background(color, androidx.compose.foundation.shape.CircleShape)
            .then(if (selected) Modifier.border(3.dp, Color.White, androidx.compose.foundation.shape.CircleShape)
                .border(5.dp, color.copy(alpha = 0.5f), androidx.compose.foundation.shape.CircleShape) else Modifier)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) { if (label != null) Text(label, color = Color.White, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
}
