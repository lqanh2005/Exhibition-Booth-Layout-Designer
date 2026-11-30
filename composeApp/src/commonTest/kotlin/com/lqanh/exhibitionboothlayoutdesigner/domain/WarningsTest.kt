package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

/** Booth 12 × 8 cells of 50 cm, entrance at the bottom, cells 5..6 × rows 6..7. */
class WarningsTest {
    private val booth = Booth(1, "B", 600, 400, 50, EntranceSide.BOTTOM, 5, 2, 2)
    private val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) } // 1 Table 3×2, 2 Chair 1×1
    private fun table(id: Long, x: Int, y: Int) = PlacedItem(id, 1, 1, x, y, 0)
    private fun chair(id: Long, x: Int, y: Int) = PlacedItem(id, 1, 2, x, y, 0)

    @Test fun narrowGapBetweenItemsIsAWarning() {
        val w = layoutWarnings(booth, types, listOf(table(1, 0, 0), table(2, 4, 0))) // 1 cell = 50 cm apart
        val aisle = w.single { it.type == IssueType.NARROW_AISLE }
        assertEquals(setOf(1L, 2L), aisle.itemIds)
        assertEquals("Narrow aisle (50 cm) between Table #1 and Table #2", aisle.message)
        assertTrue(w.all { it.severity == Severity.WARNING })
    }

    @Test fun wideGapOrTouchingIsFine() {
        assertTrue(layoutWarnings(booth, types, listOf(table(1, 0, 0), table(2, 5, 0))).none { it.type == IssueType.NARROW_AISLE })
        assertTrue(layoutWarnings(booth, types, listOf(table(1, 0, 0), table(2, 3, 0))).none { it.type == IssueType.NARROW_AISLE })
    }

    @Test fun itemsNotSideBySideAreNotAnAisle() {
        // diagonal neighbours: no shared row or column range
        assertTrue(layoutWarnings(booth, types, listOf(table(1, 0, 0), table(2, 4, 3))).none { it.type == IssueType.NARROW_AISLE })
    }

    @Test fun boxedInItemCannotBeReached() {
        // chair at (1,1) with a chair on each of its four sides; those four can still be reached
        val items = listOf(chair(1, 1, 1), chair(2, 1, 0), chair(3, 0, 1), chair(4, 2, 1), chair(5, 1, 2))
        val unreachable = layoutWarnings(booth, types, items).filter { it.type == IssueType.UNREACHABLE }
        assertEquals(listOf(setOf(1L)), unreachable.map { it.itemIds })
        assertEquals("Chair #1 can't be reached from the entrance", unreachable.single().message)
    }

    @Test fun openLayoutHasNoWarnings() {
        assertEquals(emptyList(), layoutWarnings(booth, types, listOf(table(1, 0, 0), chair(2, 10, 0))))
    }

    @Test fun errorsKeepErrorSeverity() {
        val issues = validate(booth, types, listOf(table(1, 0, 0), table(2, 1, 0)))
        assertTrue(issues.isNotEmpty() && issues.all { it.severity == Severity.ERROR })
    }

    @Test fun gapFilledByAnotherItemIsNotAnAisle() {
        // chairs at x=0 and x=2 with a third chair in the 1-cell gap between them
        val w = layoutWarnings(booth, types, listOf(chair(1, 0, 0), chair(2, 2, 0), chair(3, 1, 0)))
        assertTrue(w.none { it.type == IssueType.NARROW_AISLE }, "got $w")
    }
}
