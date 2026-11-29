package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import kotlin.math.roundToInt

fun cellSizePx(canvasW: Float, canvasH: Float, cols: Int, rows: Int): Float =
    minOf(canvasW / cols.coerceAtLeast(1), canvasH / rows.coerceAtLeast(1))

/** Nearest cell offset for a pixel offset; may be negative so off-grid drags surface as OUT_OF_BOUNDS. */
fun snapCell(px: Float, cellPx: Float): Int = (px / cellPx).roundToInt()
