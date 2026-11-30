package com.lqanh.exhibitionboothlayoutdesigner.domain

enum class IssueType { OVERLAP, BLOCKED_ENTRANCE, OUT_OF_BOUNDS, OVER_STOCK, NARROW_AISLE, UNREACHABLE }

/** ERROR makes the layout invalid; WARNING is advice. */
enum class Severity { ERROR, WARNING }

data class Issue(
    val type: IssueType,
    val itemIds: Set<Long>,
    val area: Rect? = null,
    val message: String,
    val severity: Severity = Severity.ERROR,
)

val Issue.isWarning: Boolean get() = severity == Severity.WARNING
fun List<Issue>.errors(): List<Issue> = filter { !it.isWarning }
fun List<Issue>.warnings(): List<Issue> = filter { it.isWarning }

/** "<type name> #<n>", n = 1-based position among items of the same type ordered by id. */
fun itemLabels(types: List<EquipmentType>, items: List<PlacedItem>): Map<Long, String> {
    val byId = types.associateBy { it.id }
    return items.filter { it.typeId in byId }
        .groupBy { it.typeId }
        .flatMap { (typeId, list) ->
            list.sortedBy { it.id }.mapIndexed { i, item -> item.id to item.note.ifBlank { "${byId.getValue(typeId).name} #${i + 1}" } }
        }.toMap()
}

fun validate(b: Booth, types: List<EquipmentType>, items: List<PlacedItem>): List<Issue> {
    val byId = types.associateBy { it.id }
    val known = items.filter { it.typeId in byId }.sortedBy { it.id }
    val labels = itemLabels(types, known)
    val rects = known.associate { it.id to itemRect(it, byId.getValue(it.typeId), b.gridCm) }
    val zone = entranceZone(b)
    val issues = mutableListOf<Issue>()

    for (i in known.indices) for (j in i + 1 until known.size) {
        val a = known[i]; val c = known[j]
        if (rects.getValue(a.id).intersects(rects.getValue(c.id))) {
            issues += Issue(IssueType.OVERLAP, setOf(a.id, c.id),
                message = "${labels[a.id]} overlaps ${labels[c.id]}")
        }
    }
    for (it in known) {
        val r = rects.getValue(it.id)
        if (r.intersects(zone)) {
            issues += Issue(IssueType.BLOCKED_ENTRANCE, setOf(it.id), zone, "${labels[it.id]} blocks the entrance")
        }
        if (!r.inside(b.cols, b.rows)) {
            issues += Issue(IssueType.OUT_OF_BOUNDS, setOf(it.id), message = "${labels[it.id]} is outside the booth")
        }
    }
    for (type in types) {
        val placed = known.filter { it.typeId == type.id }
        if (placed.size > type.availableQty) {
            issues += Issue(IssueType.OVER_STOCK, placed.drop(maxOf(type.availableQty, 0)).map { it.id }.toSet(),
                message = "${type.name}: ${placed.size} placed, only ${type.availableQty} available")
        }
    }
    return issues
}
