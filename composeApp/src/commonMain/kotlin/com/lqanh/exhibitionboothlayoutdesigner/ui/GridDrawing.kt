package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.Rect
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.entranceZone
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows

fun DrawScope.drawGrid(cols: Int, rows: Int, cell: Float) {
    drawRect(Color.White, size = Size(cols * cell, rows * cell))
    val line = Color(0xFFDDDDDD)
    for (c in 0..cols) drawLine(line, Offset(c * cell, 0f), Offset(c * cell, rows * cell))
    for (r in 0..rows) drawLine(line, Offset(0f, r * cell), Offset(cols * cell, r * cell))
    drawRect(Color(0xFF616161), size = Size(cols * cell, rows * cell), style = Stroke(2f))
}

fun DrawScope.drawEntrance(zone: Rect, cell: Float, blocked: Boolean) {
    val topLeft = Offset(zone.x * cell, zone.y * cell)
    val size = Size(zone.w * cell, zone.h * cell)
    drawRect(ErrorRed.copy(alpha = if (blocked) 0.45f else 0.12f), topLeft, size)
    clipRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height) {
        var d = -size.height
        while (d < size.width) {
            drawLine(ErrorRed.copy(alpha = 0.5f), Offset(topLeft.x + d, topLeft.y + size.height),
                Offset(topLeft.x + d + size.height, topLeft.y), strokeWidth = 2f)
            d += cell / 2
        }
    }
    drawRect(ErrorRed, topLeft, size, style = Stroke(if (blocked) 4f else 2f))
}

fun DrawScope.drawItemBox(r: Rect, cell: Float, fill: Color, border: Color?, borderWidth: Float = 3f) {
    val inset = cell * 0.06f
    val topLeft = Offset(r.x * cell + inset, r.y * cell + inset)
    val size = Size(r.w * cell - 2 * inset, r.h * cell - 2 * inset)
    drawRoundRect(fill, topLeft, size, CornerRadius(cell * 0.15f))
    if (border != null) drawRoundRect(border, topLeft, size, CornerRadius(cell * 0.15f), style = Stroke(borderWidth))
}

/** Static preview of a booth grid, entrance zone and (optionally) items. */
@Composable
fun GridPreview(
    booth: Booth,
    modifier: Modifier = Modifier,
    types: List<EquipmentType> = emptyList(),
    items: List<PlacedItem> = emptyList(),
) {
    val cols = booth.cols.coerceAtLeast(1)
    val rows = booth.rows.coerceAtLeast(1)
    val byId = types.associateBy { it.id }
    Canvas(modifier.aspectRatio(cols.toFloat() / rows)) {
        val cell = minOf(size.width / cols, size.height / rows)
        drawGrid(cols, rows, cell)
        if (booth.entranceWidth > 0 && booth.clearDepth > 0) drawEntrance(entranceZone(booth), cell, blocked = false)
        items.forEach { item ->
            val t = byId[item.typeId] ?: return@forEach
            drawItemBox(itemRect(item, t, booth.gridCm), cell, t.category.color(), null)
        }
    }
}
