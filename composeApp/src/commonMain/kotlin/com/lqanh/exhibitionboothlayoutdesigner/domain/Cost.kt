package com.lqanh.exhibitionboothlayoutdesigner.domain

const val CURRENCY = "$"

/** Total cost of the placed items (unit cost × count); items of unknown types cost nothing. */
fun layoutCost(types: List<EquipmentType>, items: List<PlacedItem>): Long = costByType(types, items).values.sum()

/** Cost per equipment type that has at least one placed item. */
fun costByType(types: List<EquipmentType>, items: List<PlacedItem>): Map<Long, Long> {
    val byId = types.associateBy { it.id }
    return items.filter { it.typeId in byId }.groupingBy { it.typeId }.eachCount()
        .mapValues { (typeId, n) -> byId.getValue(typeId).unitCost * n }
}

/** "$1,250" — whole currency units with thousands separators. */
fun formatMoney(amount: Long): String {
    val digits = kotlin.math.abs(amount).toString()
    val grouped = digits.reversed().chunked(3).joinToString(",").reversed()
    return (if (amount < 0) "-" else "") + CURRENCY + grouped
}
