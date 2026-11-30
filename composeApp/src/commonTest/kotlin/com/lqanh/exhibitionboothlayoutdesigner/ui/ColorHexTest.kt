package com.lqanh.exhibitionboothlayoutdesigner.ui

import androidx.compose.ui.graphics.Color
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class ColorHexTest {
    @Test fun parsesRgbHex() {
        assertEquals(Color(0xFF1E88E5), parseHexColor("#1E88E5"))
        assertEquals(Color(0xFF1E88E5), parseHexColor("1e88e5"))
    }

    @Test fun rejectsGarbage() {
        assertNull(parseHexColor(null))
        assertNull(parseHexColor("#12"))
        assertNull(parseHexColor("#GGGGGG"))
    }

    @Test fun roundTrips() {
        assertEquals("#1E88E5", Color(0xFF1E88E5).toHex())
    }
}
