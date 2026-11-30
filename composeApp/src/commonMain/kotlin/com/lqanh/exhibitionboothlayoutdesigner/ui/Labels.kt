package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Chair
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.Storefront
import androidx.compose.material.icons.filled.TableRestaurant
import androidx.compose.material.icons.filled.Tv
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Category
import com.lqanh.exhibitionboothlayoutdesigner.domain.EntranceSide

fun Category.label(): String = when (this) {
    Category.TABLE -> "Table"
    Category.CHAIR -> "Chair"
    Category.DISPLAY_BOARD -> "Display board"
    Category.SCREEN -> "Screen"
    Category.COUNTER -> "Counter"
}

fun Category.color(): Color = when (this) {
    Category.TABLE -> Color(0xFF8A6A52)
    Category.CHAIR -> Color(0xFF4E6CC4)
    Category.DISPLAY_BOARD -> Color(0xFF1E9488)
    Category.SCREEN -> Color(0xFF37474F)
    Category.COUNTER -> Color(0xFFE08A1E)
}

fun Category.icon(): ImageVector = when (this) {
    Category.TABLE -> Icons.Filled.TableRestaurant
    Category.CHAIR -> Icons.Filled.Chair
    Category.DISPLAY_BOARD -> Icons.Filled.Dashboard
    Category.SCREEN -> Icons.Filled.Tv
    Category.COUNTER -> Icons.Filled.Storefront
}

/** Category icon on a rounded tile in the category colour. */
@Composable
fun CategoryBadge(category: Category, size: Dp = 36.dp, modifier: Modifier = Modifier, color: Color = category.color()) {
    Box(
        modifier.size(size).background(color, RoundedCornerShape(size * 0.28f)),
        contentAlignment = Alignment.Center,
    ) {
        Icon(category.icon(), contentDescription = null, tint = Color.White, modifier = Modifier.size(size * 0.6f))
    }
}

fun EntranceSide.label(): String = when (this) {
    EntranceSide.TOP -> "Top"
    EntranceSide.BOTTOM -> "Bottom"
    EntranceSide.LEFT -> "Left"
    EntranceSide.RIGHT -> "Right"
}

val ErrorRed = Palette.Error
