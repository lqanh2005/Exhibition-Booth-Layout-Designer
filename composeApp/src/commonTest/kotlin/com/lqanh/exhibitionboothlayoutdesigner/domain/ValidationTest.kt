package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

fun item(id: Long, typeId: Long, x: Int, y: Int, rotation: Int = 0) =
    PlacedItem(id = id, boothId = 1, typeId = typeId, x = x, y = y, rotation = rotation)

class ValidationTest {
    private val types = catalog()

    @Test fun validLayoutHasNoIssues() {
        assertTrue(validate(B, types, listOf(item(1, 1, 0, 0), item(2, 2, 4, 0))).isEmpty())
    }

    @Test fun overlapFlagsBoth() {
        val issues = validate(B, types, listOf(item(1, 1, 0, 0), item(2, 2, 1, 1)))
        assertEquals(1, issues.size)
        assertEquals(IssueType.OVERLAP, issues[0].type)
        assertEquals(setOf(1L, 2L), issues[0].itemIds)
        assertEquals("Table #1 overlaps Chair #1", issues[0].message)
    }

    @Test fun blockedEntrance() {
        val issues = validate(B, types, listOf(item(1, 1, 5, 6)))
        assertEquals(1, issues.size)
        val i = issues[0]
        assertEquals(IssueType.BLOCKED_ENTRANCE, i.type)
        assertEquals(setOf(1L), i.itemIds)
        assertEquals(Rect(5, 6, 2, 2), i.area)
        assertEquals("Table #1 blocks the entrance", i.message)
    }

    @Test fun outOfBounds() {
        val issues = validate(B, types, listOf(item(1, 1, 10, 0)))
        assertEquals(listOf(IssueType.OUT_OF_BOUNDS), issues.map { it.type })
    }

    @Test fun shrinkingBoothFlagsInsteadOfDropping() {
        val items = listOf(item(1, 1, 8, 0))
        assertTrue(validate(B, types, items).isEmpty())
        val issues = validate(B.copy(widthCm = 500), types, items)
        assertEquals(IssueType.OUT_OF_BOUNDS, issues.single().type)
        assertEquals(setOf(1L), issues.single().itemIds)
        assertEquals(1, items.size)
    }

    @Test fun overStockFlagsLastPlaced() {
        val issues = validate(B, types, listOf(item(3, 4, 0, 0), item(7, 4, 0, 4)))
        val over = issues.single { it.type == IssueType.OVER_STOCK }
        assertEquals(setOf(7L), over.itemIds)
        assertEquals("Screen: 2 placed, only 1 available", over.message)
    }

    @Test fun reducingStockFlags() {
        val tables = listOf(item(1, 1, 0, 0), item(2, 1, 3, 0), item(3, 1, 6, 0), item(4, 1, 0, 2))
        val reduced = types.map { if (it.id == 1L) it.copy(availableQty = 2) else it }
        val over = validate(B, reduced, tables).single { it.type == IssueType.OVER_STOCK }
        assertEquals(setOf(3L, 4L), over.itemIds)
    }

    @Test fun unknownTypeIgnored() {
        assertTrue(validate(B, types, listOf(item(1, 99, 0, 0))).isEmpty())
    }

    @Test fun noteReplacesTheNumberedLabel() {
        val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }
        val items = listOf(PlacedItem(1, 1, 1, 0, 0, 0), PlacedItem(2, 1, 1, 3, 0, 0, note = "Demo table"))
        assertEquals(mapOf(1L to "Table #1", 2L to "Demo table"), itemLabels(types, items))
    }
}
