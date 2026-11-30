package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.sp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.Rect
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.entranceZone
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows

/** Booth floor: warm floor, light grid, dark walls with a gap where the entrance is. */
fun DrawScope.drawFloor(cols: Int, rows: Int, cell: Float, entrance: Rect? = null, side: EntranceSide? = null) {
    val w = cols * cell
    val h = rows * cell
    drawRect(Palette.Floor, size = Size(w, h))
    for (c in 1 until cols) drawLine(Palette.FloorLine, Offset(c * cell, 0f), Offset(c * cell, h), strokeWidth = 1f)
    for (r in 1 until rows) drawLine(Palette.FloorLine, Offset(0f, r * cell), Offset(w, r * cell), strokeWidth = 1f)

    val wall = (cell * 0.12f).coerceIn(3f, 8f)
    fun wallLine(a: Offset, b: Offset) = drawLine(Palette.Wall, a, b, strokeWidth = wall, cap = StrokeCap.Square)
    // Split the wall on the entrance side around the doorway.
    val gap = entrance?.takeIf { side != null }
    fun hWall(y: Float, open: Boolean) {
        if (open && gap != null) {
            wallLine(Offset(0f, y), Offset(gap.x * cell, y))
            wallLine(Offset((gap.x + gap.w) * cell, y), Offset(w, y))
        } else wallLine(Offset(0f, y), Offset(w, y))
    }
    fun vWall(x: Float, open: Boolean) {
        if (open && gap != null) {
            wallLine(Offset(x, 0f), Offset(x, gap.y * cell))
            wallLine(Offset(x, (gap.y + gap.h) * cell), Offset(x, h))
        } else wallLine(Offset(x, 0f), Offset(x, h))
    }
    hWall(0f, side == EntranceSide.TOP)
    hWall(h, side == EntranceSide.BOTTOM)
    vWall(0f, side == EntranceSide.LEFT)
    vWall(w, side == EntranceSide.RIGHT)
}

fun DrawScope.drawEntrance(zone: Rect, cell: Float, blocked: Boolean, measurer: TextMeasurer? = null) {
    val topLeft = Offset(zone.x * cell, zone.y * cell)
    val size = Size(zone.w * cell, zone.h * cell)
    val tint = if (blocked) Palette.Error else Color(0xFFE57373)
    drawRect(tint.copy(alpha = if (blocked) 0.28f else 0.10f), topLeft, size)
    clipRect(topLeft.x, topLeft.y, topLeft.x + size.width, topLeft.y + size.height) {
        var d = -size.height
        while (d < size.width) {
            drawLine(tint.copy(alpha = 0.35f), Offset(topLeft.x + d, topLeft.y + size.height),
                Offset(topLeft.x + d + size.height, topLeft.y), strokeWidth = 1.5f)
            d += cell / 2.5f
        }
    }
    drawRect(tint, topLeft, size, style = Stroke(if (blocked) 3f else 1.5f,
        pathEffect = if (blocked) null else PathEffect.dashPathEffect(floatArrayOf(8f, 6f))))
    if (measurer != null && size.width > 40f && size.height > 18f) {
        val text = measurer.measure("ENTRANCE", TextStyle(color = tint, fontSize = (cell * 0.22f).coerceIn(8f, 13f).sp,
            fontWeight = FontWeight.Bold, letterSpacing = 1.sp))
        if (text.size.width < size.width) {
            drawText(text, topLeft = Offset(topLeft.x + (size.width - text.size.width) / 2,
                topLeft.y + (size.height - text.size.height) / 2))
        }
    }
}

/** An item: soft shadow, rounded tile in the category colour, white icon. */
fun DrawScope.drawItem(
    r: Rect, cell: Float, category: Category, icon: Painter?,
    alpha: Float = 1f, border: Color? = null, borderWidth: Float = 3f,
    color: Color = category.color(),
) {
    val inset = cell * 0.07f
    val topLeft = Offset(r.x * cell + inset, r.y * cell + inset)
    val size = Size(r.w * cell - 2 * inset, r.h * cell - 2 * inset)
    val radius = CornerRadius(cell * 0.18f)
    drawRoundRect(Color.Black.copy(alpha = 0.10f * alpha), topLeft + Offset(0f, cell * 0.05f), size, radius)
    drawRoundRect(color.copy(alpha = alpha), topLeft, size, radius)
    if (border != null) drawRoundRect(border, topLeft, size, radius, style = Stroke(borderWidth))
    if (icon != null) {
        val s = minOf(size.width, size.height, cell * 0.9f) * 0.62f
        translate(topLeft.x + (size.width - s) / 2, topLeft.y + (size.height - s) / 2) {
            with(icon) { draw(Size(s, s), alpha = 0.95f * alpha, colorFilter = ColorFilter.tint(Color.White)) }
        }
    }
}

@Composable
fun rememberCategoryIcons(): Map<Category, Painter> =
    Category.entries.associateWith { rememberVectorPainter(it.icon()) }

/** Static preview of a booth floor, entrance zone and (optionally) items. */
@Composable
fun GridPreview(
    booth: Booth,
    modifier: Modifier = Modifier,
    types: List<EquipmentType> = emptyList(),
    items: List<PlacedItem> = emptyList(),
    showLabel: Boolean = true,
) {
    val cols = booth.cols.coerceAtLeast(1)
    val rows = booth.rows.coerceAtLeast(1)
    val byId = types.associateBy { it.id }
    val icons = rememberCategoryIcons()
    val measurer = rememberTextMeasurer()
    val hasEntrance = booth.entranceWidth > 0 && booth.clearDepth > 0
    Canvas(modifier.aspectRatio(cols.toFloat() / rows).clipToBounds()) {
        val cell = minOf(size.width / cols, size.height / rows)
        val zone = if (hasEntrance) entranceZone(booth) else null
        drawFloor(cols, rows, cell, zone, if (hasEntrance) booth.entranceSide else null)
        if (zone != null) drawEntrance(zone, cell, blocked = false, measurer = if (showLabel) measurer else null)
        items.forEach { item ->
            val t = byId[item.typeId] ?: return@forEach
            drawItem(itemRect(item, t, booth.gridCm), cell, t.category, icons[t.category], color = t.tint())
        }
    }
}
