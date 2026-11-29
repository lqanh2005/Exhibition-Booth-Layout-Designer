package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

object Palette {
    val Primary = Color(0xFF1E5AA8)
    val PrimaryDark = Color(0xFF15427D)
    val Background = Color(0xFFF3F6FA)
    val SurfaceVariant = Color(0xFFE9EEF5)
    val Outline = Color(0xFFD5DCE6)
    val Floor = Color(0xFFFBF7F0)
    val FloorLine = Color(0xFFE9DFCF)
    val Wall = Color(0xFF37474F)
    val Ok = Color(0xFF2E7D32)
    val OkBg = Color(0xFFE8F5E9)
    val Error = Color(0xFFD32F2F)
    val ErrorBg = Color(0xFFFDECEC)
    val Muted = Color(0xFF5F6B7A)
    val Teal = Color(0xFF00897B)
    val Orange = Color(0xFFEF6C00)
    val Purple = Color(0xFF6A4FC4)
    val HeaderBrush = androidx.compose.ui.graphics.Brush.linearGradient(listOf(Color(0xFF1E5AA8), Color(0xFF2B7FD0), Color(0xFF00A38F)))
    val BackgroundBrush = androidx.compose.ui.graphics.Brush.verticalGradient(listOf(Color(0xFFE3EDFA), Color(0xFFF3F6FA), Color(0xFFF3F6FA)))
}

private val Colors = lightColorScheme(
    primary = Palette.Primary,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD9E6F7),
    onPrimaryContainer = Palette.PrimaryDark,
    secondary = Color(0xFF00897B),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD5F0EC),
    onSecondaryContainer = Color(0xFF00574E),
    background = Palette.Background,
    onBackground = Color(0xFF1B2430),
    surface = Color.White,
    onSurface = Color(0xFF1B2430),
    surfaceVariant = Palette.SurfaceVariant,
    onSurfaceVariant = Palette.Muted,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White,
    surfaceContainer = Color(0xFFF7F9FC),
    surfaceContainerHigh = Color(0xFFF0F4F9),
    surfaceContainerHighest = Palette.SurfaceVariant,
    outline = Color(0xFFB8C2D0),
    outlineVariant = Palette.Outline,
    error = Palette.Error,
)

private val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Colors, shapes = AppShapes) {
        androidx.compose.foundation.layout.Box(
            androidx.compose.ui.Modifier.fillMaxSize().background(Palette.BackgroundBrush),
        ) { content() }
    }
}
