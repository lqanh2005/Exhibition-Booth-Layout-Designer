package com.lqanh.exhibitionboothlayoutdesigner.domain

/**
 * Undo/redo for the layout, as whole snapshots of the placed items.
 * Call [record] with the layout as it was *before* each change.
 */
class UndoHistory(private val limit: Int = 50) {
    private val past = ArrayDeque<List<PlacedItem>>()
    private val future = ArrayDeque<List<PlacedItem>>()

    val canUndo: Boolean get() = past.isNotEmpty()
    val canRedo: Boolean get() = future.isNotEmpty()

    fun record(before: List<PlacedItem>) {
        past.addLast(before)
        while (past.size > limit) past.removeFirst()
        future.clear()
    }

    /** Returns the layout to go back to, given the [current] one; null if nothing to undo. */
    fun undo(current: List<PlacedItem>): List<PlacedItem>? {
        val prev = past.removeLastOrNull() ?: return null
        future.addLast(current)
        return prev
    }

    fun redo(current: List<PlacedItem>): List<PlacedItem>? {
        val next = future.removeLastOrNull() ?: return null
        past.addLast(current)
        return next
    }
}
