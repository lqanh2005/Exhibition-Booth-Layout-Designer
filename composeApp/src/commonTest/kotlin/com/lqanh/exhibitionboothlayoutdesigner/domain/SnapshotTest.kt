package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class SnapshotTest {
    @Test fun roundTrip() {
        val s = LayoutSnapshot(B.copy(id = 4), listOf(item(1, 1, 0, 0), item(2, 2, 4, 1, 90)))
        assertEquals(s, decodeSnapshot(s.encode()))
    }
}
