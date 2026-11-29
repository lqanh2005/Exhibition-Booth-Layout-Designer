package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.sp
import com.lqanh.exhibitionboothlayoutdesigner.domain.Booth
import com.lqanh.exhibitionboothlayoutdesigner.domain.EquipmentType
import com.lqanh.exhibitionboothlayoutdesigner.domain.Issue
import com.lqanh.exhibitionboothlayoutdesigner.domain.IssueType
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.Rect
import com.lqanh.exhibitionboothlayoutdesigner.domain.cols
import com.lqanh.exhibitionboothlayoutdesigner.domain.entranceZone
import com.lqanh.exhibitionboothlayoutdesigner.domain.itemRect
import com.lqanh.exhibitionboothlayoutdesigner.domain.rows
import com.lqanh.exhibitionboothlayoutdesigner.ui.ErrorRed
import com.lqanh.exhibitionboothlayoutdesigner.ui.color
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawEntrance
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawGrid
import com.lqanh.exhibitionboothlayoutdesigner.ui.drawItemBox

private data class Drag(val id: Long, val total: Offset)

@Composable
fun LayoutCanvas(
    booth: Booth,
    types: List<EquipmentType>,
    items: List<PlacedItem>,
    issues: List<Issue>,
    labels: Map<Long, String>,
    selectedId: Long?,
    onSelect: (Long?) -> Unit,
    onMove: (id: Long, x: Int, y: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val cols = booth.cols.coerceAtLeast(1)
    val rows = booth.rows.coerceAtLeast(1)
    val byId = types.associateBy { it.id }
    val rects = items.mapNotNull { i -> byId[i.typeId]?.let { i to itemRect(i, it, booth.gridCm) } }
    val errorIds = issues.flatMap { it.itemIds }.toSet()
    val blocked = issues.any { it.type == IssueType.BLOCKED_ENTRANCE }
    val primary = MaterialTheme.colorScheme.primary
    val measurer = rememberTextMeasurer()

    var drag by remember { mutableStateOf<Drag?>(null) }
    val currentRects by rememberUpdatedState(rects)
    val currentCols by rememberUpdatedState(cols)
    val currentRows by rememberUpdatedState(rows)
    val select by rememberUpdatedState(onSelect)
    val move by rememberUpdatedState(onMove)

    fun hit(pos: Offset, cell: Float): PlacedItem? {
        val cx = pos.x / cell
        val cy = pos.y / cell
        return currentRects.lastOrNull { (_, r) -> cx >= r.x && cx < r.x + r.w && cy >= r.y && cy < r.y + r.h }?.first
    }

    Canvas(
        modifier
            .aspectRatio(cols.toFloat() / rows)
            .pointerInput(Unit) {
                detectTapGestures { pos ->
                    val cell = cellSizePx(size.width.toFloat(), size.height.toFloat(), currentCols, currentRows)
                    select(hit(pos, cell)?.id)
                }
            }
            .pointerInput(Unit) {
                var cell = 1f
                detectDragGestures(
                    onDragStart = { pos ->
                        cell = cellSizePx(size.width.toFloat(), size.height.toFloat(), currentCols, currentRows)
                        hit(pos, cell)?.let { drag = Drag(it.id, Offset.Zero); select(it.id) }
                    },
                    onDrag = { change, amount ->
                        drag?.let { change.consume(); drag = it.copy(total = it.total + amount) }
                    },
                    onDragEnd = {
                        drag?.let { d ->
                            currentRects.firstOrNull { it.first.id == d.id }?.let { (item, _) ->
                                val nx = item.x + snapCell(d.total.x, cell)
                                val ny = item.y + snapCell(d.total.y, cell)
                                if (nx != item.x || ny != item.y) move(item.id, nx, ny)
                            }
                        }
                        drag = null
                    },
                    onDragCancel = { drag = null },
                )
            },
    ) {
        val cell = cellSizePx(size.width, size.height, cols, rows)
        drawGrid(cols, rows, cell)
        drawEntrance(entranceZone(booth), cell, blocked)

        rects.forEach { (item, r) ->
            val type = byId.getValue(item.typeId)
            val dragging = drag?.id == item.id
            val border = when {
                item.id == selectedId -> primary
                item.id in errorIds -> ErrorRed
                else -> null
            }
            drawItemBox(r, cell, type.category.color().copy(alpha = if (dragging) 0.35f else 0.9f), border,
                borderWidth = if (item.id == selectedId) 6f else 4f)
            if (item.id in errorIds && item.id == selectedId) {
                drawItemBox(r, cell, Color.Transparent, ErrorRed, 2f)
            }
            val label = labels[item.id] ?: type.name
            val maxW = (r.w * cell - 4).toInt().coerceAtLeast(1)
            val layout = measurer.measure(
                label,
                TextStyle(color = Color.White, fontSize = (cell * 0.28f).coerceIn(9f, 16f).sp),
                maxLines = 2, overflow = TextOverflow.Ellipsis,
                constraints = Constraints(maxWidth = maxW),
            )
            drawText(layout, topLeft = Offset(
                r.x * cell + (r.w * cell - layout.size.width) / 2,
                r.y * cell + (r.h * cell - layout.size.height) / 2,
            ))
        }

        drag?.let { d ->
            rects.firstOrNull { it.first.id == d.id }?.let { (_, r) ->
                val ghost = Rect(r.x + snapCell(d.total.x, cell), r.y + snapCell(d.total.y, cell), r.w, r.h)
                val type = byId.getValue(items.first { it.id == d.id }.typeId)
                drawItemBox(ghost, cell, type.category.color().copy(alpha = 0.6f), primary, 4f)
            }
        }
    }
}
