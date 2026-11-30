package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType

/** "#RRGGBB" (or "RRGGBB") → opaque colour; null for anything else. */
fun parseHexColor(hex: String?): Color? {
    val h = hex?.trim()?.removePrefix("#") ?: return null
    if (h.length != 6) return null
    val v = h.toLongOrNull(16) ?: return null
    return Color(0xFF000000 or v)
}

fun Color.toHex(): String = "#" + (toArgb() and 0xFFFFFF).toString(16).uppercase().padStart(6, '0')

/** The colour an equipment type is drawn in: its custom colour, else its category colour. */
fun EquipmentType.tint(): Color = parseHexColor(colorHex) ?: category.color()

/** Swatches offered in the catalog editor. */
val TypeSwatches = listOf(
    Color(0xFF8A6A52), Color(0xFF4E6CC4), Color(0xFF1E9488), Color(0xFF37474F),
    Color(0xFFE08A1E), Color(0xFFD81B60), Color(0xFF8E24AA), Color(0xFF43A047),
)
