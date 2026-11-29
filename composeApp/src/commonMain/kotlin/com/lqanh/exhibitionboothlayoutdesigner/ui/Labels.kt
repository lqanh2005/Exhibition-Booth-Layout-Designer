package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.ui.graphics.Color
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide

fun Category.label(): String = when (this) {
    Category.TABLE -> "Bàn"
    Category.CHAIR -> "Ghế"
    Category.DISPLAY_BOARD -> "Bảng trưng bày"
    Category.SCREEN -> "Màn hình"
    Category.COUNTER -> "Quầy"
}

fun Category.color(): Color = when (this) {
    Category.TABLE -> Color(0xFF8D6E63)
    Category.CHAIR -> Color(0xFF5C6BC0)
    Category.DISPLAY_BOARD -> Color(0xFF26A69A)
    Category.SCREEN -> Color(0xFF424242)
    Category.COUNTER -> Color(0xFFFFA726)
}

fun EntranceSide.label(): String = when (this) {
    EntranceSide.TOP -> "Trên"
    EntranceSide.BOTTOM -> "Dưới"
    EntranceSide.LEFT -> "Trái"
    EntranceSide.RIGHT -> "Phải"
}

val ErrorRed = Color(0xFFD32F2F)
