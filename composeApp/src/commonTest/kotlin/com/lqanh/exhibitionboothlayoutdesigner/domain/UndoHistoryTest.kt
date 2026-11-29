package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class UndoHistoryTest {
    private fun item(x: Int) = PlacedItem(1, 1, 1, x, 0, 0)
    private val a = listOf(item(0))
    private val b = listOf(item(1))
    private val c = listOf(item(2))

    @Test fun emptyHistoryCannotUndoOrRedo() {
        val h = UndoHistory()
        assertFalse(h.canUndo); assertFalse(h.canRedo)
        assertNull(h.undo(a)); assertNull(h.redo(a))
    }

    @Test fun undoReturnsPreviousLayoutAndRedoReturnsItBack() {
        val h = UndoHistory()
        h.record(a)            // layout was a, then changed to b
        h.record(b)            // then changed to c
        assertEquals(b, h.undo(c))
        assertEquals(a, h.undo(b))
        assertFalse(h.canUndo)
        assertEquals(b, h.redo(a))
        assertEquals(c, h.redo(b))
        assertFalse(h.canRedo)
    }

    @Test fun newChangeClearsRedo() {
        val h = UndoHistory()
        h.record(a)
        h.undo(b)
        assertTrue(h.canRedo)
        h.record(a)
        assertFalse(h.canRedo)
    }

    @Test fun keepsOnlyTheLastLimitSteps() {
        val h = UndoHistory(limit = 2)
        h.record(a); h.record(b); h.record(c)
        assertEquals(c, h.undo(listOf()))
        assertEquals(b, h.undo(c))
        assertFalse(h.canUndo)
    }
}
