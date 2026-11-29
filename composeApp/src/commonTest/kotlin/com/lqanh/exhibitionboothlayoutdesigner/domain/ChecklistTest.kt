package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class ChecklistTest {
    private val types = catalog()
    private fun tables(n: Int) = (1..n).map { item(it.toLong(), 1, 0, 0) }

    @Test fun stockGoesNegative() {
        assertEquals(-1, remainingStock(types, tables(5))[1L])
        assertEquals(8, remainingStock(types, tables(5))[2L])
    }

    @Test fun groupsByType() {
        val items = tables(3) + listOf(item(10, 2, 0, 0), item(11, 2, 0, 0))
        val rows = buildChecklist(types, items, emptyMap())
        assertEquals(2, rows.size)
        assertEquals(3, rows.single { it.typeId == 1L }.required)
        assertEquals(2, rows.single { it.typeId == 2L }.required)
    }

    @Test fun essayScenarioAddTable() {
        val before = buildChecklist(types, tables(3), mapOf(1L to 2)).single()
        assertEquals(Triple(3, 2, 1), Triple(before.required, before.installed, before.remaining))
        val after = buildChecklist(types, tables(4), mapOf(1L to 2)).single()
        assertEquals(Triple(4, 2, 2), Triple(after.required, after.installed, after.remaining))
    }

    @Test fun surplusWhenLayoutShrinks() {
        val row = buildChecklist(types, tables(1), mapOf(1L to 3)).single()
        assertEquals(0, row.remaining)
        assertEquals(2, row.surplus)
    }

    @Test fun installedOnlyRowKept() {
        val row = buildChecklist(types, emptyList(), mapOf(1L to 1)).single()
        assertEquals(0, row.required)
        assertEquals(1, row.surplus)
    }
}
