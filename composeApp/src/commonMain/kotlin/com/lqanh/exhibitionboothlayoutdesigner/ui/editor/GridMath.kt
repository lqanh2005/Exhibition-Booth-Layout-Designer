package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import kotlin.math.roundToInt

fun cellSizePx(canvasW: Float, canvasH: Float, cols: Int, rows: Int): Float =
    minOf(canvasW / cols.coerceAtLeast(1), canvasH / rows.coerceAtLeast(1))

/** Nearest cell offset for a pixel offset; may be negative so off-grid drags surface as OUT_OF_BOUNDS. */
fun snapCell(px: Float, cellPx: Float): Int = (px / cellPx).roundToInt()

/**
 * Where an item lands when nudged by (dx, dy) cells, kept inside the booth.
 * Returns null when it would not move (already against that wall).
 */
fun nudgeTarget(r: com.lqanh.exhibitionboothlayoutdesigner.domain.Rect, dx: Int, dy: Int, cols: Int, rows: Int): Pair<Int, Int>? {
    val x = (r.x + dx).coerceIn(0, maxOf(0, cols - r.w))
    val y = (r.y + dy).coerceIn(0, maxOf(0, rows - r.h))
    return if (x == r.x && y == r.y) null else x to y
}
