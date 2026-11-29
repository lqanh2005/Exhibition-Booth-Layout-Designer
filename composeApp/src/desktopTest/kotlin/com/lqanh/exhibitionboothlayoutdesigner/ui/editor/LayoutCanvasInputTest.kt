package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.ImageComposeScene
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.unit.Density
import androidx.compose.ui.use
import com.lqanh.exhibitionboothlayoutdesigner.domain.PlacedItem
import com.lqanh.exhibitionboothlayoutdesigner.domain.defaultCatalog
import com.lqanh.exhibitionboothlayoutdesigner.ui.NewBoothDefaults
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalComposeUiApi::class)
class LayoutCanvasInputTest {
    private val booth = NewBoothDefaults.copy(id = 1) // 12 × 8 cells
    private val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }
    private val table = PlacedItem(id = 1, boothId = 1, typeId = 1, x = 0, y = 0, rotation = 0)

    private fun scene(onSelect: (Long?) -> Unit, onMove: (Long, Int, Int) -> Unit) =
        // 600 × 400 px at density 1 → 50 px cells
        ImageComposeScene(600, 400, Density(1f)) {
            LayoutCanvas(booth, types, listOf(table), emptyList(), emptyMap(), null, onSelect, onMove, Modifier.fillMaxSize())
        }

    private var t = 0L
    private fun ImageComposeScene.event(type: PointerEventType, x: Float, y: Float) {
        t += 16
        sendPointerEvent(type, Offset(x, y), timeMillis = t)
        render(t * 1_000_000)
    }

    @Test fun dragSnapsToNearestCell() = com.lqanh.exhibitionboothlayoutdesigner.ui.onEdt {
        var moved: Triple<Long, Int, Int>? = null
        scene({}, { id, x, y -> moved = Triple(id, x, y) }).use { s ->
            s.render(0)
            s.event(PointerEventType.Press, 25f, 25f)
            for (i in 1..10) s.event(PointerEventType.Move, 25f + 16f * i, 25f + 9.5f * i)
            s.event(PointerEventType.Release, 185f, 120f)
        }
        // dragged +160px, +95px → +3.2 cells, +1.9 cells → (3, 2)
        assertEquals(Triple(1L, 3, 2), moved)
    }

    @Test fun dragPastEdgeKeepsItemInsideBooth() = com.lqanh.exhibitionboothlayoutdesigner.ui.onEdt {
        var moved: Triple<Long, Int, Int>? = null
        scene({}, { id, x, y -> moved = Triple(id, x, y) }).use { s ->
            s.render(0)
            s.event(PointerEventType.Press, 25f, 25f)
            for (i in 1..20) s.event(PointerEventType.Move, 25f + 40f * i, 25f + 30f * i)
            s.event(PointerEventType.Release, 825f, 625f)
        }
        // table is 3 × 2 cells on a 12 × 8 grid → furthest valid origin is (9, 6)
        assertEquals(Triple(1L, 9, 6), moved)
    }

    @Test fun tapSelectsItemOrClears() = com.lqanh.exhibitionboothlayoutdesigner.ui.onEdt {
        val selections = mutableListOf<Long?>()
        scene({ selections += it }, { _, _, _ -> }).use { s ->
            s.render(0)
            s.event(PointerEventType.Press, 60f, 30f); s.event(PointerEventType.Release, 60f, 30f)
            t += 500
            s.event(PointerEventType.Press, 400f, 300f); s.event(PointerEventType.Release, 400f, 300f)
        }
        assertEquals(listOf<Long?>(1L, null), selections)
    }

    @Test fun dragOnEmptyFloorPansInsteadOfMoving() = com.lqanh.exhibitionboothlayoutdesigner.ui.onEdt {
        var moved = false
        var panned = Offset.Zero
        ImageComposeScene(600, 400, Density(1f)) {
            LayoutCanvas(booth, types, listOf(table), emptyList(), emptyMap(), null, {}, { _, _, _ -> moved = true },
                Modifier.fillMaxSize(), onPan = { panned += it })
        }.use { s ->
            s.render(0)
            s.event(PointerEventType.Press, 400f, 300f)
            for (i in 1..10) s.event(PointerEventType.Move, 400f - 10f * i, 300f - 5f * i)
            s.event(PointerEventType.Release, 300f, 250f)
        }
        assertFalse(moved)
        assertTrue(panned.x < -50f && panned.y < -20f, "panned by $panned")
    }
}
