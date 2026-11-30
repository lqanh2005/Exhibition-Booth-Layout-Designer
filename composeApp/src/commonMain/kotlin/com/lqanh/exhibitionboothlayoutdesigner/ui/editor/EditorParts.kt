package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.RotateRight
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.TouchApp
import androidx.compose.material.icons.filled.ZoomOutMap
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import com.lqanh.exhibitionboothlayoutdesigner.domain.errors
import com.lqanh.exhibitionboothlayoutdesigner.domain.warnings
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.ui.BoothUiState
import com.lqanh.exhibitionboothlayoutdesigner.ui.CategoryBadge
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorRed
import com.lqanh.exhibitionboothlayoutdesigner.ui.Gradients
import com.lqanh.exhibitionboothlayoutdesigner.ui.IconBadge
import com.lqanh.exhibitionboothlayoutdesigner.ui.Palette
import com.lqanh.exhibitionboothlayoutdesigner.ui.ProgressRing
import com.lqanh.exhibitionboothlayoutdesigner.ui.SlimBar
import com.lqanh.exhibitionboothlayoutdesigner.ui.color
import androidx.compose.material.icons.filled.Payments
import com.lqanh.exhibitionboothlayoutdesigner.domain.formatMoney
import com.lqanh.exhibitionboothlayoutdesigner.domain.layoutCost
import com.lqanh.exhibitionboothlayoutdesigner.ui.tint
import com.lqanh.exhibitionboothlayoutdesigner.ui.icon
import com.lqanh.exhibitionboothlayoutdesigner.ui.count

private val RulerSize = 22.dp
private val RulerInk = Color(0xFF6B7A8F)

/** Share of the booth floor covered by items (0..1), counting only cells inside the booth. */
fun floorUsage(s: BoothUiState): Float {
    val booth = s.booth ?: return 0f
    val cols = booth.cols
    val rows = booth.rows
    if (cols <= 0 || rows <= 0) return 0f
    val byId = s.types.associateBy { it.id }
    val covered = HashSet<Int>()
    s.items.forEach { i ->
        val t = byId[i.typeId] ?: return@forEach
        val r = itemRect(i, t, booth.gridCm)
        for (x in r.x until r.x + r.w) for (y in r.y until r.y + r.h)
            if (x in 0 until cols && y in 0 until rows) covered += y * cols + x
    }
    return covered.size.toFloat() / (cols * rows)
}

/** Blueprint-style workspace: dot pattern, metre rulers on top and left, the canvas in the corner. */
@Composable
fun BoardWithRulers(
    s: BoothUiState, selected: Long?, canvas: @Composable (Modifier) -> Unit,
    modifier: Modifier = Modifier, bottomInset: Dp = 0.dp, endInset: Dp = 0.dp,
    zoom: Float = 1f,
    hScroll: androidx.compose.foundation.ScrollState? = null,
    vScroll: androidx.compose.foundation.ScrollState? = null,
) {
    val booth = s.booth ?: return
    val cols = booth.cols.coerceAtLeast(1)
    val rows = booth.rows.coerceAtLeast(1)
    val sel = selected?.let { id -> s.items.firstOrNull { it.id == id } }
        ?.let { i -> s.types.firstOrNull { it.id == i.typeId }?.let { t -> itemRect(i, t, booth.gridCm) } }

    BoxWithConstraints(
        modifier.background(Color(0xFFF2F6FC), RoundedCornerShape(16.dp)).drawBehind {
            val step = 14.dp.toPx()
            var y = step / 2
            while (y < size.height) {
                var x = step / 2
                while (x < size.width) { drawCircle(Color(0xFFCAD6E6), 1.2f, Offset(x, y)); x += step }
                y += step
            }
        }.padding(start = 10.dp, end = 10.dp + endInset, top = 10.dp, bottom = 10.dp + bottomInset),
        contentAlignment = Alignment.Center,
    ) {
        val viewW = maxWidth - RulerSize
        val viewH = maxHeight - RulerSize
        val cell: Dp = minOf(viewW / cols, viewH / rows) * zoom
        val w = cell * cols
        val h = cell * rows
        val density = androidx.compose.ui.platform.LocalDensity.current
        val wPx = with(density) { w.toPx() }
        val hPx = with(density) { h.toPx() }
        val viewWPx = with(density) { viewW.toPx() }
        val viewHPx = with(density) { viewH.toPx() }
        // where the floor starts inside the viewport: centred when it fits, otherwise follows the scroll
        val xOrigin = { if (wPx <= viewWPx) (viewWPx - wPx) / 2 else -(hScroll?.value ?: 0).toFloat() }
        val yOrigin = { if (hPx <= viewHPx) 0f else -(vScroll?.value ?: 0).toFloat() }
        val scrollMod = Modifier
            .then(if (hScroll != null) Modifier.horizontalScroll(hScroll) else Modifier)
            .then(if (vScroll != null) Modifier.verticalScroll(vScroll) else Modifier)
        // Rulers stay pinned to the top/left edges (like Figma) and scroll with the floor.
        Column(Modifier.fillMaxSize()) {
            Row {
                Spacer(Modifier.size(RulerSize))
                Ruler(true, Modifier.width(viewW).height(RulerSize), wPx, cols, booth.gridCm, sel?.let { it.x to it.w }, xOrigin)
            }
            Row {
                Ruler(false, Modifier.width(RulerSize).height(viewH), hPx, rows, booth.gridCm, sel?.let { it.y to it.h }, yOrigin)
                Box(Modifier.size(viewW, viewH).then(scrollMod)) {
                    Box(Modifier.size(maxOf(viewW, w), maxOf(viewH, h)), contentAlignment = Alignment.TopCenter) {
                        Box(Modifier.size(w, h)) { canvas(Modifier.fillMaxSize()) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Ruler(
    horizontal: Boolean, modifier: Modifier, lengthPx: Float, cells: Int, gridCm: Int,
    highlight: Pair<Int, Int>?, origin: () -> Float,
) {
    val measurer = rememberTextMeasurer()
    val primary = Palette.Primary
    Canvas(modifier.clipToBounds()) {
        val o = origin()
        val cell = lengthPx / cells
        val thick = if (horizontal) size.height else size.width
        highlight?.let { (start, span) ->
            val a = o + start.coerceIn(0, cells) * cell
            val b = o + (start + span).coerceIn(0, cells) * cell
            if (b > a) {
                if (horizontal) drawRoundRect(primary.copy(alpha = 0.16f), Offset(a, 2f), Size(b - a, thick - 4f), CornerRadius(4f))
                else drawRoundRect(primary.copy(alpha = 0.16f), Offset(2f, a), Size(thick - 4f, b - a), CornerRadius(4f))
            }
        }
        val every = if (gridCm > 0 && 100 % gridCm == 0) 100 / gridCm else 5
        for (i in 0..cells) {
            val p = o + i * cell
            val major = i % every == 0
            val len = if (major) thick * 0.45f else thick * 0.22f
            val ink = RulerInk.copy(alpha = if (major) 0.9f else 0.45f)
            if (horizontal) drawLine(ink, Offset(p, thick), Offset(p, thick - len), 1.2f)
            else drawLine(ink, Offset(thick, p), Offset(thick - len, p), 1.2f)
            if (major && i > 0 && cell * every > 22f) {
                val cm = i * gridCm
                val label = if (cm % 100 == 0) "${cm / 100}m" else "${cm}cm"
                val t = measurer.measure(label, TextStyle(color = RulerInk, fontSize = 9.sp, fontWeight = FontWeight.SemiBold))
                if (horizontal) drawText(t, topLeft = Offset(p - t.size.width - 3f, 1f))
                else drawText(t, topLeft = Offset(1f, p - t.size.height - 1f))
            }
        }
    }
}

/** Dark floating action pill shown over the board for the selected item (or a hint). */
@Composable
fun FloatingSelectionBar(
    s: BoothUiState,
    selected: Long?,
    onRotate: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    onMoveInside: (Long) -> Unit,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    onDuplicate: (Long) -> Unit = {},
    onToggleLock: (Long) -> Unit = {},
    onRename: (Long) -> Unit = {},
) {
    val item = selected?.let { id -> s.items.firstOrNull { it.id == id } }
    val type = item?.let { i -> s.types.firstOrNull { it.id == i.typeId } }
    Surface(modifier, shape = RoundedCornerShape(50), color = Color(0xFF1B2430).copy(alpha = 0.92f), shadowElevation = 8.dp) {
        Row(
            Modifier.padding(horizontal = 8.dp, vertical = 6.dp).then(if (compact) Modifier else Modifier.horizontalScroll(rememberScrollState())),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            if (item == null || type == null) {
                Icon(Icons.Default.TouchApp, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.padding(start = 6.dp).size(18.dp))
                Text("Tap an item to select · drag to move", Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                    color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelLarge)
            } else {
                val outside = s.issues.any { it.type == IssueType.OUT_OF_BOUNDS && item.id in it.itemIds }
                CategoryBadge(type.category, size = 30.dp, color = type.tint())
                Column(Modifier.then(if (compact) Modifier.weight(1f, fill = false) else Modifier).padding(start = 8.dp, end = 10.dp)) {
                    Text(s.labels[item.id] ?: type.name, color = Color.White, style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                    Text("${type.widthCm}×${type.depthCm} cm · rotated ${item.rotation}°", color = Color.White.copy(alpha = 0.7f),
                        style = MaterialTheme.typography.labelSmall, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                }
                if (item.locked) {
                    PillAction(Icons.Default.Lock, "Unlock", Color(0xFFFFD54F), compact) { onToggleLock(item.id) }
                    PillAction(Icons.Default.ContentCopy, "Duplicate", Color(0xFFA5D6A7), compact) { onDuplicate(item.id) }
                } else {
                    if (outside) PillAction(Icons.Default.ZoomOutMap, "Move inside", Palette.Orange, compact) { onMoveInside(item.id) }
                    PillAction(Icons.AutoMirrored.Filled.RotateRight, "Rotate", Color(0xFF4FC3F7), compact) { onRotate(item.id) }
                    if (!compact) {
                        PillAction(Icons.Default.ContentCopy, "Duplicate", Color(0xFFA5D6A7), false) { onDuplicate(item.id) }
                        PillAction(Icons.Default.Edit, "Rename", Color(0xFFCE93D8), true) { onRename(item.id) }
                        PillAction(Icons.Default.LockOpen, "Lock", Color(0xFFFFD54F), true) { onToggleLock(item.id) }
                    }
                    PillAction(Icons.Default.Delete, "Delete", Color(0xFFFF8A80), compact) { onRemove(item.id) }
                    if (compact) {
                        Box {
                            var more by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
                            PillAction(Icons.Default.MoreHoriz, "More", Color.White, true) { more = true }
                            androidx.compose.material3.DropdownMenu(more, onDismissRequest = { more = false }) {
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Duplicate") },
                                    leadingIcon = { Icon(Icons.Default.ContentCopy, null) }, onClick = { more = false; onDuplicate(item.id) })
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Rename") },
                                    leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { more = false; onRename(item.id) })
                                androidx.compose.material3.DropdownMenuItem(text = { Text("Lock") },
                                    leadingIcon = { Icon(Icons.Default.Lock, null) }, onClick = { more = false; onToggleLock(item.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillAction(icon: ImageVector, label: String, tint: Color, compact: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.background(Color.White.copy(alpha = 0.10f), RoundedCornerShape(50)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, if (compact) label else null, tint = tint, modifier = Modifier.size(18.dp))
        if (!compact) Text(" $label", color = Color.White, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}

/** Top-down silhouette of an equipment type, drawn to scale inside a small square. */
@Composable
private fun ShapePreview(t: EquipmentType, box: Dp, dim: Boolean) {
    val c = t.tint()
    val icon = androidx.compose.ui.graphics.vector.rememberVectorPainter(t.category.icon())
    Canvas(Modifier.size(box)) {
        val maxSide = maxOf(t.widthCm, t.depthCm).coerceAtLeast(1).toFloat()
        val w = size.width * 0.86f * t.widthCm / maxSide
        val h = size.height * 0.86f * t.depthCm / maxSide
        val tl = Offset((size.width - w) / 2, (size.height - h) / 2)
        drawRoundRect(c.copy(alpha = if (dim) 0.12f else 0.22f), tl, Size(w, h), CornerRadius(6f))
        drawRoundRect(c.copy(alpha = if (dim) 0.4f else 1f), tl, Size(w, h), CornerRadius(6f),
            style = androidx.compose.ui.graphics.drawscope.Stroke(2.5f))
        val s = minOf(w, h) * 0.7f
        translate(tl.x + (w - s) / 2, tl.y + (h - s) / 2) {
            with(icon) { draw(Size(s, s), alpha = if (dim) 0.4f else 1f, colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(c)) }
        }
    }
}

/** Equipment library: cards with a to-scale shape, size and stock badge. Tap to add. */
@Composable
fun LibraryBar(s: BoothUiState, onAdd: (Long) -> Unit) {
    Surface(color = MaterialTheme.colorScheme.surface, shadowElevation = 12.dp,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 12.dp, vertical = 10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Default.Inventory2, Palette.Orange, size = 24.dp)
                Text("Equipment library", Modifier.padding(start = 8.dp), style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold)
                Spacer(Modifier.weight(1f))
                Text("tap to add · left / available", style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Row(
                Modifier.horizontalScroll(rememberScrollState()).padding(top = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                s.types.forEach { t ->
                    val left = s.stock[t.id] ?: t.availableQty
                    val over = left < 0
                    val out = left <= 0
                    val c = t.tint()
                    Surface(
                        onClick = { onAdd(t.id) },
                        modifier = Modifier.semantics { contentDescription = "Add ${t.name}, $left of ${t.availableQty} left" },
                        shape = RoundedCornerShape(16.dp),
                        color = if (over) Palette.ErrorBg else c.copy(alpha = 0.07f),
                        border = BorderStroke(1.dp, if (over) ErrorRed else c.copy(alpha = 0.35f)),
                    ) {
                        Row(Modifier.padding(start = 6.dp, end = 10.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.background(Color.White, RoundedCornerShape(12.dp)).padding(4.dp)) { ShapePreview(t, 36.dp, out) }
                            Column(Modifier.padding(start = 8.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(t.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, maxLines = 1,
                                        color = if (out && !over) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface)
                                    Box(Modifier.padding(start = 6.dp)
                                        .background(if (over) ErrorRed else if (out) Palette.Muted.copy(alpha = 0.5f) else c, RoundedCornerShape(50))
                                        .padding(horizontal = 7.dp, vertical = 1.dp)) {
                                        Text("$left/${t.availableQty}", color = Color.White, style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold, maxLines = 1)
                                    }
                                }
                                Text("${t.widthCm}×${t.depthCm} cm" + (if (t.unitCost > 0) " · ${formatMoney(t.unitCost)}" else ""),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Side panel header: floor usage ring and counts, then what is in the layout by type. */
@Composable
fun LayoutStatsCard(s: BoothUiState, modifier: Modifier = Modifier) {
    val usage = floorUsage(s)
    val booth = s.booth ?: return
    Column(modifier) {
        Box(Modifier.fillMaxWidth().background(Gradients.Ocean, RoundedCornerShape(18.dp)).padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(usage, size = 72.dp, stroke = 8.dp) {
                    Text("${(usage * 100).toInt()}%", color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                Column(Modifier.padding(start = 14.dp)) {
                    Text("Floor used", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelMedium)
                    Text(count(s.items.size, "item"), color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("${booth.cols * booth.rows} cells · ${count(s.issues.errors().size, "issue")} · ${count(s.issues.warnings().size, "warning")}", color = Color.White.copy(alpha = 0.85f),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        val cost = layoutCost(s.types, s.items)
        Row(Modifier.fillMaxWidth().padding(top = 12.dp).background(Palette.Ok.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Payments, null, tint = Palette.Ok, modifier = Modifier.size(20.dp))
            Column(Modifier.weight(1f).padding(start = 10.dp)) {
                Text("Layout cost", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(formatMoney(cost), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Palette.Ok)
            }
            if (cost == 0L) Text("set prices in the catalog", style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        val byType = s.items.groupingBy { it.typeId }.eachCount()
        val placed = s.types.filter { (byType[it.id] ?: 0) > 0 }
        if (placed.isNotEmpty()) {
            Text("In this layout", Modifier.padding(top = 14.dp, bottom = 6.dp), style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant)
            val max = placed.maxOf { byType[it.id] ?: 0 }.toFloat()
            placed.forEach { t ->
                val n = byType[t.id] ?: 0
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(Modifier.size(10.dp).background(t.tint(), CircleShape))
                    Text(t.name, Modifier.width(96.dp).padding(start = 8.dp), style = MaterialTheme.typography.bodySmall, maxLines = 1)
                    SlimBar(n / max, t.tint(), Modifier.weight(1f), height = 6.dp)
                    Text("$n", Modifier.width(28.dp).padding(start = 8.dp), style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

/** Figma-style properties panel for the selected item: size, position, nudge pad, actions. */
@Composable
fun InspectorCard(
    s: BoothUiState,
    selected: Long?,
    onNudge: (dx: Int, dy: Int) -> Unit,
    onRotate: (Long) -> Unit,
    onRemove: (Long) -> Unit,
    modifier: Modifier = Modifier,
    onDuplicate: (Long) -> Unit = {},
    onToggleLock: (Long) -> Unit = {},
    onRename: (Long) -> Unit = {},
) {
    val booth = s.booth ?: return
    val item = selected?.let { id -> s.items.firstOrNull { it.id == id } } ?: return
    val type = s.types.firstOrNull { it.id == item.typeId } ?: return
    val rect = itemRect(item, type, booth.gridCm)
    val rot = item.rotation == 90 || item.rotation == 270
    val c = type.category.color()
    androidx.compose.material3.Card(
        modifier,
        shape = RoundedCornerShape(22.dp),
        colors = androidx.compose.material3.CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        elevation = androidx.compose.material3.CardDefaults.cardElevation(3.dp),
    ) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                CategoryBadge(type.category, size = 36.dp, color = type.tint())
                Column(Modifier.weight(1f).padding(start = 10.dp)) {
                    Text(s.labels[item.id] ?: type.name, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    Text(if (item.locked) "Locked — unlock to edit" else "Selected item", style = MaterialTheme.typography.labelSmall,
                        color = if (item.locked) Palette.Orange else MaterialTheme.colorScheme.onSurfaceVariant)
                }
                androidx.compose.material3.IconButton(onClick = { onRename(item.id) }) { Icon(Icons.Default.Edit, "Rename", tint = Palette.Purple) }
                androidx.compose.material3.IconButton(onClick = { onToggleLock(item.id) }) {
                    Icon(if (item.locked) Icons.Default.Lock else Icons.Default.LockOpen, if (item.locked) "Unlock" else "Lock",
                        tint = if (item.locked) Palette.Orange else MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PropBox("W", "${if (rot) type.depthCm else type.widthCm} cm", c, Modifier.weight(1f))
                PropBox("D", "${if (rot) type.widthCm else type.depthCm} cm", c, Modifier.weight(1f))
                PropBox("↻", "${item.rotation}°", c, Modifier.weight(1f))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                PropBox("X", com.lqanh.exhibitionboothlayoutdesigner.ui.metres(rect.x * booth.gridCm), Palette.Primary, Modifier.weight(1f))
                PropBox("Y", com.lqanh.exhibitionboothlayoutdesigner.ui.metres(rect.y * booth.gridCm), Palette.Primary, Modifier.weight(1f))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                NudgePad(onNudge)
                Column(Modifier.weight(1f).padding(start = 12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (!item.locked) PanelAction(Icons.AutoMirrored.Filled.RotateRight, "Rotate", Palette.Teal) { onRotate(item.id) }
                    PanelAction(Icons.Default.ContentCopy, "Duplicate", Palette.Primary) { onDuplicate(item.id) }
                    if (!item.locked) PanelAction(Icons.Default.Delete, "Delete", ErrorRed) { onRemove(item.id) }
                    Text("Arrows move · R rotate · Ctrl+D copy · L lock", style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

@Composable
private fun PropBox(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Row(
        modifier.background(color.copy(alpha = 0.08f), RoundedCornerShape(10.dp)).padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, color = color, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
        Text(value, Modifier.padding(start = 8.dp), style = MaterialTheme.typography.labelLarge, maxLines = 1)
    }
}

@Composable
private fun NudgePad(onNudge: (Int, Int) -> Unit) {
    @Composable
    fun key(icon: ImageVector, desc: String, dx: Int, dy: Int) {
        Box(
            Modifier.size(34.dp).background(Palette.Primary.copy(alpha = 0.10f), RoundedCornerShape(10.dp))
                .clickable { onNudge(dx, dy) },
            contentAlignment = Alignment.Center,
        ) { Icon(icon, desc, tint = Palette.Primary, modifier = Modifier.size(20.dp)) }
    }
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        key(Icons.Default.KeyboardArrowUp, "Move up", 0, -1)
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            key(Icons.AutoMirrored.Filled.KeyboardArrowLeft, "Move left", -1, 0)
            Box(Modifier.size(34.dp), contentAlignment = Alignment.Center) {
                Box(Modifier.size(8.dp).background(Palette.Primary.copy(alpha = 0.4f), CircleShape))
            }
            key(Icons.AutoMirrored.Filled.KeyboardArrowRight, "Move right", 1, 0)
        }
        key(Icons.Default.KeyboardArrowDown, "Move down", 0, 1)
    }
}

@Composable
private fun PanelAction(icon: ImageVector, label: String, color: Color, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().background(color.copy(alpha = 0.10f), RoundedCornerShape(12.dp)).clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
        Text(" $label", color = color, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
    }
}
