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
}
