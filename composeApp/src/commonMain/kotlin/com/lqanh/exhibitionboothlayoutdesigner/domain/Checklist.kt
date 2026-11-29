package com.lqanh.exhibitionboothlayoutdesigner.domain

/** typeId → available − placed (negative when over-placed). */
fun remainingStock(types: List<EquipmentType>, items: List<PlacedItem>): Map<Long, Int> {
    val placed = items.groupingBy { it.typeId }.eachCount()
    return types.associate { it.id to it.availableQty - (placed[it.id] ?: 0) }
}

data class ChecklistRow(
    val typeId: Long,
    val name: String,
    val category: Category,
    val required: Int,
    val installed: Int,
    val remaining: Int,
    val surplus: Int,
)

fun buildChecklist(
    types: List<EquipmentType>,
    items: List<PlacedItem>,
    installed: Map<Long, Int>,
): List<ChecklistRow> {
    val placed = items.groupingBy { it.typeId }.eachCount()
    return types.mapNotNull { t ->
        val required = placed[t.id] ?: 0
        val done = installed[t.id] ?: 0
        if (required == 0 && done == 0) null
        else ChecklistRow(t.id, t.name, t.category, required, done,
            remaining = maxOf(required - done, 0), surplus = maxOf(done - required, 0))
    }.sortedWith(compareBy({ it.category.ordinal }, { it.name }))
}
