package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Gradient pairs used for hero cards and badges. */
object Gradients {
    val Ocean = Brush.linearGradient(listOf(Color(0xFF1E5AA8), Color(0xFF2B7FD0), Color(0xFF00A38F)))
    val Sunset = Brush.linearGradient(listOf(Color(0xFFEF6C00), Color(0xFFE5486B)))
    val Violet = Brush.linearGradient(listOf(Color(0xFF6A4FC4), Color(0xFF2B7FD0)))
    val Mint = Brush.linearGradient(listOf(Color(0xFF00897B), Color(0xFF43A047)))
    val Danger = Brush.linearGradient(listOf(Color(0xFFD32F2F), Color(0xFFEF6C00)))

    fun of(c: Color): Brush = Brush.linearGradient(listOf(c, lerpColor(c, Color.White, 0.25f)))
}

fun lerpColor(a: Color, b: Color, t: Float): Color = androidx.compose.ui.graphics.lerp(a, b, t)

/** Large rounded gradient card with soft decorative circles; content is white on colour. */
@Composable
fun HeroCard(brush: Brush = Gradients.Ocean, modifier: Modifier = Modifier, content: @Composable ColumnScope.() -> Unit) {
    val shape = RoundedCornerShape(22.dp)
    Box(
        modifier.fillMaxWidth()
            .shadow(10.dp, shape, ambientColor = Palette.Primary.copy(alpha = 0.4f), spotColor = Palette.Primary.copy(alpha = 0.4f))
            .clip(shape)
            .background(brush)
            .drawBehind {
                drawCircle(Color.White.copy(alpha = 0.10f), radius = size.height * 0.9f, center = Offset(size.width * 0.95f, -size.height * 0.15f))
                drawCircle(Color.White.copy(alpha = 0.07f), radius = size.height * 0.55f, center = Offset(size.width * 0.78f, size.height * 1.05f))
                drawCircle(Color.White.copy(alpha = 0.06f), radius = size.height * 0.25f, center = Offset(size.width * 0.05f, size.height * 0.95f))
            },
    ) {
        Column(Modifier.padding(20.dp), content = content)
    }
}

/** Circular progress ring with a centred slot. */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    stroke: Dp = 10.dp,
    color: Color = Color.White,
    track: Color = Color.White.copy(alpha = 0.25f),
    center: @Composable BoxScope.() -> Unit = {},
) {
    Box(modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val s = stroke.toPx()
            val d = this.size.minDimension - s
            val tl = Offset(s / 2, s / 2)
            drawArc(track, 0f, 360f, false, tl, Size(d, d), style = Stroke(s))
            drawArc(color, -90f, 360f * progress.coerceIn(0f, 1f), false, tl, Size(d, d), style = Stroke(s, cap = StrokeCap.Round))
        }
        center()
    }
}

/** Icon on a gradient rounded square. */
@Composable
fun IconBadge(icon: ImageVector, color: Color, size: Dp = 32.dp, modifier: Modifier = Modifier) {
    Box(
        modifier.size(size).background(Gradients.of(color), RoundedCornerShape(size * 0.3f)),
        contentAlignment = Alignment.Center,
    ) { Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.58f)) }
}

/** Number + caption block on a translucent white tile (for use on hero cards). */
@Composable
fun HeroStat(value: String, caption: String, modifier: Modifier = Modifier) {
    Column(
        modifier.background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(14.dp)).padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(value, color = Color.White, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1, softWrap = false)
        Text(caption, color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall, maxLines = 1)
    }
}

/** Value tile tinted by its colour (for use on white cards). */
@Composable
fun TintStat(label: String, value: String, color: Color, modifier: Modifier = Modifier) {
    Column(
        modifier.background(color.copy(alpha = 0.10f), RoundedCornerShape(14.dp)).padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(label, style = MaterialTheme.typography.labelMedium, color = color.copy(alpha = 0.9f))
        Text(value, style = MaterialTheme.typography.headlineSmall, color = color, fontWeight = FontWeight.Bold)
    }
}

/** Thin rounded progress bar in a given colour. */
@Composable
fun SlimBar(progress: Float, color: Color, modifier: Modifier = Modifier, height: Dp = 6.dp) {
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(color.copy(alpha = 0.15f))) {
        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).fillMaxHeight().clip(CircleShape).background(Gradients.of(color)))
    }
}

/** Section heading: gradient icon badge + title. */
@Composable
fun SectionHeader(title: String, icon: ImageVector, color: Color = Palette.Primary, trailing: @Composable () -> Unit = {}) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        IconBadge(icon, color, size = 30.dp)
        Text(title, Modifier.weight(1f).padding(start = 10.dp), style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface)
        trailing()
    }
}
