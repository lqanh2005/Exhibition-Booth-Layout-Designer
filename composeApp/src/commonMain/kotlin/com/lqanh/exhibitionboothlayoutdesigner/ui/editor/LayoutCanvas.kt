package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.material.icons.filled.Lock
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import com.lqanh.exhibitionboothlayoutdesigner.domain.isWarning
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.Rect
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.entranceZone
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorRed
import com.lqanh.exhibitionboothlayoutdesigner.ui.tint
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawEntrance
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawFloor
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawItem
import com.lqanh.exhibitionboothlayoutdesigner.ui.rememberCategoryIcons

private data class Drag(val id: Long, val total: Offset)

/**
 * Where a dragged item lands: snapped to the nearest cell and kept inside the booth, so a drag can
 * never lose an item off-canvas. (Items can still be out of bounds after the booth is shrunk —
 * validation flags those, and dragging one moves it back inside.)
 */
internal fun dropTarget(r: Rect, total: Offset, cell: Float, cols: Int, rows: Int): Pair<Int, Int> {
    val x = r.x + snapCell(total.x, cell)
    val y = r.y + snapCell(total.y, cell)
    return x.coerceIn(0, maxOf(0, cols - r.w)) to y.coerceIn(0, maxOf(0, rows - r.h))
}

@Composable
fun LayoutCanvas(
    booth: Booth,
    types: List<EquipmentType>,
    items: List<PlacedItem>,
    issues: List<Issue>,
    labels: Map<Long, String>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onMove: (id: Long, x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier,
    onPan: ((Offset) -> Unit)? = null,
) {
    val cols = booth.cols.coerceAtLeast(1)
    val rows = booth.rows.coerceAtLeast(1)
    val byId = types.associateBy { it.id }
    val rects = items.mapNotNull { i -> byId[i.typeId]?.let { i to itemRect(i, it, booth.gridCm) } }
    val errorIds = issues.filter { !it.isWarning }.flatMap { it.itemIds }.toSet()
    val warnIds = issues.filter { it.isWarning }.flatMap { it.itemIds }.toSet() - errorIds
    val blocked = issues.any { it.type == IssueType.BLOCKED_ENTRANCE }
    val primary = MaterialTheme.colorScheme.primary
    val measurer = rememberTextMeasurer()
    val icons = rememberCategoryIcons()
    val lockIcon = androidx.compose.ui.graphics.vector.rememberVectorPainter(androidx.compose.material.icons.Icons.Default.Lock)

    var drag by remember { mutableStateOf<Drag?>(null) }
    val currentRects by rememberUpdatedState(rects)
    val currentCols by rememberUpdatedState(cols)
    val currentRows by rememberUpdatedState(rows)
    val select by rememberUpdatedState(onSelect)
    val move by rememberUpdatedState(onMove)
    val pan by rememberUpdatedState(onPan)

    fun hit(pos: Offset, cell: Float): PlacedItem? {
        val cx = pos.x / cell
        val cy = pos.y / cell
        return currentRects.lastOrNull { (_, r) -> cx >= r.x && cx < r.x + r.w && cy >= r.y && cy < r.y + r.h }?.first
    }

    Canvas(
        modifier
            .aspectRatio(cols.toFloat() / rows)
            .clipToBounds()
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val cell = cellSizePx(size.width.toFloat(), size.height.toFloat(), currentCols, currentRows)
                    select(hit(pos, cell)?.id)
                }
            }
            .pointerInput(Unit) {
                var cell = 1f
                var panning = false
                detectDragGestures(
                    onDragStart = { pos ->
                        cell = cellSizePx(size.width.toFloat(), size.height.toFloat(), currentCols, currentRows)
                        val h = hit(pos, cell)
                        if (h != null) { select(h.id); if (!h.locked) drag = Drag(h.id, Offset.Zero) }
                        panning = h == null && pan != null
                    },
                    onDrag = { change, amount ->
                        drag?.let { change.consume(); drag = it.copy(total = it.total + amount) }
                        if (panning) { change.consume(); pan?.invoke(amount) }
                    },
                    onDragEnd = {
                        drag?.let { d ->
                            currentRects.firstOrNull { it.first.id == d.id }?.let { (item, r) ->
                                val (nx, ny) = dropTarget(r, d.total, cell, currentCols, currentRows)
                                if (nx != item.x || ny != item.y) move(item.id, nx, ny)
                            }
                        }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                )
            },
    ) {
        val cell = cellSizePx(size.width, size.height, cols, rows)
        val zone = entranceZone(booth)
        drawFloor(cols, rows, cell, zone, booth.entranceSide)
        drawEntrance(zone, cell, blocked, measurer)

        rects.forEach { (item, r) ->
            val type = byId.getValue(item.typeId)
            val dragging = drag?.id == item.id
            val border = when {
                item.id in errorIds -> ErrorRed
                item.id == selectedId -> primary
                item.id in warnIds -> Color(0xFFF9A825)
                else -> null
            }
            drawItem(r, cell, type.category, icons[type.category], color = type.tint(), alpha = if (dragging) 0.35f else 1f,
                border = border, borderWidth = if (item.id == selectedId || item.id in errorIds) 5f else 3f)
            if (item.id == selectedId && item.id in errorIds) {
                // selected + in error: outer primary ring around the red border
                drawItem(r.copy(), cell, type.category, null, alpha = 0f, border = primary, borderWidth = 2f)
            }
            // name label on tiles tall enough to fit it under the icon
            if (r.h * cell >= 56f && r.w * cell >= 44f) {
                val label = labels[item.id] ?: type.name
                val layout = measurer.measure(
                    label,
                    TextStyle(color = Color.White, fontSize = (cell * 0.2f).coerceIn(8f, 12f).sp, fontWeight = FontWeight.Medium),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    constraints = Constraints(maxWidth = (r.w * cell - 8).toInt().coerceAtLeast(1)),
                )
                drawText(layout, topLeft = Offset(
                    r.x * cell + (r.w * cell - layout.size.width) / 2,
                    (r.y + r.h) * cell - layout.size.height - cell * 0.14f,
                ))
            }
        }

        // lock badge on locked items
        rects.filter { it.first.locked }.forEach { (_, r) ->
            val bs = (cell * 0.42f).coerceIn(14f, 24f)
            val c = Offset((r.x + r.w) * cell - bs * 0.75f, r.y * cell + bs * 0.75f)
            drawCircle(Color(0xFF1B2430).copy(alpha = 0.85f), bs / 2, c)
            translate(c.x - bs * 0.32f, c.y - bs * 0.32f) {
                with(lockIcon) { draw(Size(bs * 0.64f, bs * 0.64f), colorFilter = androidx.compose.ui.graphics.ColorFilter.tint(Color(0xFFFFD54F))) }
            }
        }

        // selection: corner handles and a size tag, like a design tool
        if (drag == null) rects.firstOrNull { it.first.id == selectedId }?.let { (item, r) ->
            val type = byId.getValue(item.typeId)
            val l = r.x * cell; val t = r.y * cell; val rr = (r.x + r.w) * cell; val b = (r.y + r.h) * cell
            val hs = (cell * 0.16f).coerceIn(6f, 11f)
            listOf(Offset(l, t), Offset(rr, t), Offset(l, b), Offset(rr, b)).forEach { c ->
                drawRect(Color.White, c - Offset(hs / 2, hs / 2), Size(hs, hs))
                drawRect(primary, c - Offset(hs / 2, hs / 2), Size(hs, hs), style = Stroke(2f))
            }
            val rot = item.rotation == 90 || item.rotation == 270
            val tag = measurer.measure(
                "${if (rot) type.depthCm else type.widthCm}×${if (rot) type.widthCm else type.depthCm} cm",
                TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold),
            )
            val pad = 5f
            val tw = tag.size.width + 2 * pad
            val th = tag.size.height + 2 * pad
            val tx = ((l + rr) / 2 - tw / 2).coerceIn(0f, size.width - tw)
            val ty = if (t - th - 6f >= 0f) t - th - 6f else (b + 6f).coerceAtMost(size.height - th)
            drawRoundRect(primary, Offset(tx, ty), Size(tw, th), CornerRadius(th / 2))
            drawText(tag, topLeft = Offset(tx + pad, ty + pad))
        }

        drag?.let { d ->
            rects.firstOrNull { it.first.id == d.id }?.let { (item, r) ->
                val (gx, gy) = dropTarget(r, d.total, cell, cols, rows)
                val type = byId.getValue(item.typeId)
                drawItem(Rect(gx, gy, r.w, r.h), cell, type.category, icons[type.category], color = type.tint(), alpha = 0.75f,
                    border = primary, borderWidth = 4f)
            }
        }
    }
}
