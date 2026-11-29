package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

val B = Booth(
    name = "T", widthCm = 600, depthCm = 400, gridCm = 50,
    entranceSide = EntranceSide.BOTTOM, entranceOffset = 5, entranceWidth = 2, clearDepth = 2,
)

/** Default catalog with ids 1..5: 1 Table, 2 Chair, 3 Display board, 4 Screen, 5 Counter. */
fun catalog(boothId: Long = 1): List<EquipmentType> =
    defaultCatalog(boothId).mapIndexed { i, t -> t.copy(id = (i + 1).toLong()) }

class GeometryTest {
    private val table = catalog()[0]

    @Test fun colsRows() {
        assertEquals(12, B.cols)
        assertEquals(8, B.rows)
        assertEquals(13, B.copy(widthCm = 650).cols)
    }

    @Test fun footprint() {
        val r0 = itemRect(PlacedItem(boothId = 1, typeId = 1, x = 0, y = 0, rotation = 0), table, 50)
        assertEquals(3, r0.w); assertEquals(2, r0.h)
        val r90 = itemRect(PlacedItem(boothId = 1, typeId = 1, x = 0, y = 0, rotation = 90), table, 50)
        assertEquals(2, r90.w); assertEquals(3, r90.h)
        assertEquals(1, cellsFor(10, 50))
    }

    @Test fun entranceZones() {
        assertEquals(Rect(5, 6, 2, 2), entranceZone(B))
        assertEquals(Rect(5, 0, 2, 2), entranceZone(B.copy(entranceSide = EntranceSide.TOP)))
        assertEquals(Rect(0, 5, 2, 2), entranceZone(B.copy(entranceSide = EntranceSide.LEFT)))
        assertEquals(Rect(10, 5, 2, 2), entranceZone(B.copy(entranceSide = EntranceSide.RIGHT)))
    }

    @Test fun rectIntersectsHalfOpen() {
        assertFalse(Rect(0, 0, 2, 2).intersects(Rect(2, 0, 2, 2)))
        assertTrue(Rect(0, 0, 2, 2).intersects(Rect(1, 1, 2, 2)))
    }

    @Test fun partialCellDropped() {
        val wide = B.copy(widthCm = 650)
        val at10 = itemRect(PlacedItem(boothId = 1, typeId = 1, x = 10, y = 0, rotation = 0), table, wide.gridCm)
        assertTrue(at10.inside(wide.cols, wide.rows))
        val at11 = at10.copy(x = 11)
        assertFalse(at11.inside(13, 8))
    }

    @Test fun firstFreeCellSkipsOccupied() {
        val types = catalog().associateBy { it.id }
        val items = listOf(PlacedItem(id = 1, boothId = 1, typeId = 1, x = 0, y = 0, rotation = 0))
        assertEquals(3 to 0, firstFreeCell(B, types, items, table))
    }

    @Test fun rotationCycles() {
        assertEquals(90, nextRotation(0))
        assertEquals(0, nextRotation(270))
    }

    @Test fun boothInputErrors() {
        assertTrue(boothInputErrors(B).isEmpty())
        assertTrue(boothInputErrors(B.copy(entranceOffset = 11)).isNotEmpty())
        assertTrue(boothInputErrors(B.copy(gridCm = 0)).isNotEmpty())
    }
}
