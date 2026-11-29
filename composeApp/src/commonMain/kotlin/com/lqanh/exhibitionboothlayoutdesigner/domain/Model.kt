package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlinx.serialization.Serializable

enum class EntranceSide { TOP, BOTTOM, LEFT, RIGHT }

enum class Category { TABLE, CHAIR, DISPLAY_BOARD, SCREEN, COUNTER }

@Serializable
data class Booth(
    val id: Long = 0,
    val name: String,
    val widthCm: Int,
    val depthCm: Int,
    val gridCm: Int,
    val entranceSide: EntranceSide,
    val entranceOffset: Int,
    val entranceWidth: Int,
    val clearDepth: Int,
)

data class EquipmentType(
    val id: Long = 0,
    val boothId: Long,
    val name: String,
    val category: Category,
    val widthCm: Int,
    val depthCm: Int,
    val availableQty: Int,
)

@Serializable
data class PlacedItem(
    val id: Long = 0,
    val boothId: Long,
    val typeId: Long,
    val x: Int,
    val y: Int,
    val rotation: Int,
)

/** Half-open rectangle in grid cells: [x, x+w) × [y, y+h). */
data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) {
    fun intersects(o: Rect): Boolean =
        x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h

    fun inside(cols: Int, rows: Int): Boolean =
        x >= 0 && y >= 0 && x + w <= cols && y + h <= rows
}
