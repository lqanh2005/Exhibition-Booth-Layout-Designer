package com.lqanh.exhibitionboothlayoutdesigner.ui.editor

import kotlin.test.Test
import kotlin.test.assertEquals

class GridMathTest {
    @Test fun cellSize() {
        assertEquals(50f, cellSizePx(600f, 800f, 12, 8))
    }

    @Test fun snapRounds() {
        assertEquals(1, snapCell(74f, 50f))
        assertEquals(2, snapCell(76f, 50f))
    }

    @Test fun snapAllowsNegative() {
        assertEquals(-1, snapCell(-30f, 50f))
    }

    private val table = com.lqanh.exhibitionboothlayoutdesigner.domain.Rect(2, 3, 3, 2)

    @Test fun nudgeMovesOneCell() {
        assertEquals(3 to 3, nudgeTarget(table, 1, 0, 12, 8))
        assertEquals(2 to 2, nudgeTarget(table, 0, -1, 12, 8))
    }

    @Test fun nudgeStopsAtTheWall() {
        assertEquals(null, nudgeTarget(table.copy(x = 9), 1, 0, 12, 8))   // already touching the right wall
        assertEquals(null, nudgeTarget(table.copy(y = 0), 0, -1, 12, 8))  // already touching the top wall
    }

    @Test fun nudgeBringsAnOutsideItemBackIn() {
        assertEquals(9 to 3, nudgeTarget(table.copy(x = 11), -1, 0, 12, 8))
    }
}
