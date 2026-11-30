package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class LayoutDiffTest {
    private val booth = Booth(1, "B", 600, 400, 50, EntranceSide.BOTTOM, 5, 2, 2)
    private val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }
    private fun item(id: Long, type: Long, x: Int, y: Int = 0, rot: Int = 0) = PlacedItem(id, 1, type, x, y, rot)

    @Test fun sameLayoutHasNoChanges() {
        val items = listOf(item(1, 1, 0), item(2, 2, 5))
        val d = diffLayouts(LayoutSnapshot(booth, items), LayoutSnapshot(booth, items), types)
        assertTrue(d.isSame)
    }

    @Test fun countsAddedAndRemovedPerType() {
        val before = LayoutSnapshot(booth, listOf(item(1, 1, 0), item(2, 1, 3), item(3, 1, 6), item(4, 2, 10)))
        val after = LayoutSnapshot(booth, listOf(item(1, 1, 0), item(2, 1, 3), item(3, 1, 6), item(5, 1, 0, 3)))
        val d = diffLayouts(before, after, types)
        assertEquals(listOf(TypeChange(1, "Table", 3, 4), TypeChange(2, "Chair", 1, 0)), d.changes)
        assertEquals(1, d.changes[0].delta)
        assertEquals(-1, d.changes[1].delta)
        assertFalse(d.isSame)
    }

    @Test fun movedAndRotatedItemsAreCounted() {
        val before = LayoutSnapshot(booth, listOf(item(1, 1, 0), item(2, 2, 5), item(3, 2, 7)))
        val after = LayoutSnapshot(booth, listOf(item(1, 1, 3), item(2, 2, 5, rot = 90), item(3, 2, 7)))
        val d = diffLayouts(before, after, types)
        assertEquals(2, d.moved)
        assertTrue(d.changes.isEmpty())
    }

    @Test fun boothChangesAreReported() {
        val d = diffLayouts(LayoutSnapshot(booth, emptyList()), LayoutSnapshot(booth.copy(widthCm = 800), emptyList()), types)
        assertTrue(d.boothChanged)
        assertFalse(d.isSame)
    }
}
