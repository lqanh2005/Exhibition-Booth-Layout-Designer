package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.FitScreen
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.isCtrlPressed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.lqanh.exhibitionboothlayoutdesigner.ui.Palette
import kotlin.math.roundToInt

const val MIN_ZOOM = 1f
const val MAX_ZOOM = 4f
const val ZOOM_STEP = 1.25f

fun clampZoom(z: Float): Float = z.coerceIn(MIN_ZOOM, MAX_ZOOM)

/** Two-finger pinch (touch) and Ctrl + mouse wheel (desktop) change the zoom; one-finger drags pass through. */
fun Modifier.zoomGestures(onZoomBy: (Float) -> Unit): Modifier = this
    .pointerInput(Unit) {
        awaitEachGesture {
            awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            do {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                if (ev.changes.count { it.pressed } >= 2) {
                    val z = ev.calculateZoom()
                    if (z != 1f) onZoomBy(z)
                    ev.changes.forEach { it.consume() }
                }
            } while (ev.changes.any { it.pressed })
        }
    }
    .pointerInput(Unit) {
        awaitPointerEventScope {
            while (true) {
                val ev = awaitPointerEvent(PointerEventPass.Initial)
                if (ev.type == PointerEventType.Scroll && ev.keyboardModifiers.isCtrlPressed) {
                    val dy = ev.changes.firstOrNull()?.scrollDelta?.y ?: 0f
                    if (dy != 0f) onZoomBy(if (dy < 0) ZOOM_STEP else 1 / ZOOM_STEP)
                    ev.changes.forEach { it.consume() }
                }
            }
        }
    }

/** Floating +/−/fit control with the current zoom level. */
@Composable
fun ZoomControls(zoom: Float, onZoom: (Float) -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier, shape = RoundedCornerShape(16.dp), color = MaterialTheme.colorScheme.surface, shadowElevation = 6.dp) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            IconButton(onClick = { onZoom(clampZoom(zoom * ZOOM_STEP)) }, enabled = zoom < MAX_ZOOM, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Add, "Zoom in", tint = Palette.Primary)
            }
            Text("${(zoom * 100).roundToInt()}%", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
                color = Palette.Primary)
            IconButton(onClick = { onZoom(clampZoom(zoom / ZOOM_STEP)) }, enabled = zoom > MIN_ZOOM, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.Remove, "Zoom out", tint = Palette.Primary)
            }
            HorizontalDivider(Modifier.padding(horizontal = 8.dp).size(24.dp, 1.dp))
            IconButton(onClick = { onZoom(1f) }, enabled = zoom != 1f, modifier = Modifier.size(40.dp)) {
                Icon(Icons.Default.FitScreen, "Fit to screen", tint = Palette.Primary)
            }
        }
    }
}
