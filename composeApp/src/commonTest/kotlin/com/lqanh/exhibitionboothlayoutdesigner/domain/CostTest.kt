package com.lqanh.exhibitionboothlayoutdesigner.domain

import kotlin.test.Test
import kotlin.test.assertEquals

class CostTest {
    private val types = defaultCatalog(1).mapIndexed { i, t -> t.copy(id = i + 1L) }
        .map { if (it.id == 1L) it.copy(unitCost = 150) else if (it.id == 2L) it.copy(unitCost = 20) else it }
    private val items = listOf(PlacedItem(1, 1, 1, 0, 0, 0), PlacedItem(2, 1, 1, 3, 0, 0), PlacedItem(3, 1, 2, 6, 0, 0))

    @Test fun layoutCostSumsPlacedItems() {
        assertEquals(150L * 2 + 20, layoutCost(types, items))
    }

    @Test fun costByTypeListsOnlyPlacedTypes() {
        assertEquals(mapOf(1L to 300L, 2L to 20L), costByType(types, items))
    }

    @Test fun itemsOfDeletedTypesCostNothing() {
        assertEquals(0L, layoutCost(types, listOf(PlacedItem(9, 1, 99, 0, 0, 0))))
    }

    @Test fun moneyIsGroupedByThousands() {
        assertEquals("$0", formatMoney(0))
        assertEquals("$950", formatMoney(950))
        assertEquals("$1,250", formatMoney(1250))
        assertEquals("$12,345,678", formatMoney(12_345_678))
    }
}
