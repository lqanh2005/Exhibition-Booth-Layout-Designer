package com.lqanh.exhibitionboothlayoutdesigner.domain

/** How many items of one equipment type there were before and after. */
data class TypeChange(val typeId: Long, val name: String, val before: Int, val after: Int) {
    val delta: Int get() = after - before
}

/** Differences between two layouts: count changes per type, moved/rotated items, booth setup change. */
data class LayoutDiff(val changes: List<TypeChange>, val moved: Int, val boothChanged: Boolean) {
    val isSame: Boolean get() = changes.isEmpty() && moved == 0 && !boothChanged
}

/**
 * Compares [before] with [after]. Items are matched by id (undo, redo and restore keep or reuse ids);
 * an item present in both with a different position or rotation counts as moved.
 */
fun diffLayouts(before: LayoutSnapshot, after: LayoutSnapshot, types: List<EquipmentType>): LayoutDiff {
    val names = types.associate { it.id to it.name }
    val b = before.items.groupingBy { it.typeId }.eachCount()
    val a = after.items.groupingBy { it.typeId }.eachCount()
    val changes = (b.keys + a.keys).sorted().mapNotNull { id ->
        val x = b[id] ?: 0; val y = a[id] ?: 0
        if (x == y) null else TypeChange(id, names[id] ?: "Deleted type", x, y)
    }
    val afterById = after.items.associateBy { it.id }
    val moved = before.items.count { old ->
        val now = afterById[old.id]
        now != null && now.typeId == old.typeId && (now.x != old.x || now.y != old.y || now.rotation != old.rotation)
    }
    fun Booth.setup() = copy(id = 0, name = "")
    return LayoutDiff(changes, moved, before.booth.setup() != after.booth.setup())
}
