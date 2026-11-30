package com.lqanh.exhibitionboothlayoutdesigner.domain

/** Gaps between items narrower than this are flagged; ~90 cm lets a visitor walk through comfortably. */
const val MIN_AISLE_CM = 90

/**
 * Advisory checks that do not make the layout invalid:
 *  - NARROW_AISLE: two items side by side with a gap that is open but narrower than [minAisleCm].
 *  - UNREACHABLE: an item with no free cell next to it that a visitor can walk to from the entrance.
 */
fun layoutWarnings(b: Booth, types: List<EquipmentType>, items: List<PlacedItem>, minAisleCm: Int = MIN_AISLE_CM): List<Issue> {
    val byId = types.associateBy { it.id }
    val known = items.filter { it.typeId in byId }.sortedBy { it.id }
    val labels = itemLabels(types, known)
    val rects = known.associate { it.id to itemRect(it, byId.getValue(it.typeId), b.gridCm) }
        .filterValues { it.inside(b.cols, b.rows) }
    val warnings = mutableListOf<Issue>()

    val ids = rects.keys.toList()
    for (i in ids.indices) for (j in i + 1 until ids.size) {
        val a = rects.getValue(ids[i]); val c = rects.getValue(ids[j])
        // the strip of floor between the two items (only when they face each other)
        val gap: Rect? = when {
            a.y < c.y + c.h && c.y < a.y + a.h -> {   // side by side
                val top = maxOf(a.y, c.y); val bottom = minOf(a.y + a.h, c.y + c.h)
                val left = minOf(a.x + a.w, c.x + c.w); val right = maxOf(a.x, c.x)
                if (right > left) Rect(left, top, right - left, bottom - top) else null
            }
            a.x < c.x + c.w && c.x < a.x + a.w -> {   // one above the other
                val left = maxOf(a.x, c.x); val right = minOf(a.x + a.w, c.x + c.w)
                val top = minOf(a.y + a.h, c.y + c.h); val bottom = maxOf(a.y, c.y)
                if (bottom > top) Rect(left, top, right - left, bottom - top) else null
            }
            else -> null
        }
        val gapCells = gap?.let { if (a.y < c.y + c.h && c.y < a.y + a.h) it.w else it.h } ?: 0
        val gapCm = gapCells * b.gridCm
        val stripIsOpen = gap != null && rects.none { (id, r) -> id != ids[i] && id != ids[j] && r.intersects(gap) }
        if (gapCells > 0 && gapCm < minAisleCm && stripIsOpen) {
            warnings += Issue(IssueType.NARROW_AISLE, setOf(ids[i], ids[j]),
                message = "Narrow aisle ($gapCm cm) between ${labels[ids[i]]} and ${labels[ids[j]]}", severity = Severity.WARNING)
        }
    }

    // Walk from the free entrance cells through free cells (4-neighbour).
    val cols = b.cols; val rows = b.rows
    if (cols > 0 && rows > 0) {
        val blocked = BooleanArray(cols * rows)
        rects.values.forEach { r -> for (x in r.x until r.x + r.w) for (y in r.y until r.y + r.h) blocked[y * cols + x] = true }
        val zone = entranceZone(b)
        val seen = BooleanArray(cols * rows)
        val queue = ArrayDeque<Int>()
        for (x in zone.x until zone.x + zone.w) for (y in zone.y until zone.y + zone.h) {
            if (x in 0 until cols && y in 0 until rows && !blocked[y * cols + x]) { seen[y * cols + x] = true; queue += y * cols + x }
        }
        if (queue.isNotEmpty()) {
            while (queue.isNotEmpty()) {
                val cell = queue.removeFirst()
                val x = cell % cols; val y = cell / cols
                for ((nx, ny) in listOf(x + 1 to y, x - 1 to y, x to y + 1, x to y - 1)) {
                    if (nx !in 0 until cols || ny !in 0 until rows) continue
                    val n = ny * cols + nx
                    if (!seen[n] && !blocked[n]) { seen[n] = true; queue += n }
                }
            }
            for ((id, r) in rects) {
                val reachable = buildList {
                    for (x in r.x until r.x + r.w) { add(x to r.y - 1); add(x to r.y + r.h) }
                    for (y in r.y until r.y + r.h) { add(r.x - 1 to y); add(r.x + r.w to y) }
                }.any { (x, y) -> x in 0 until cols && y in 0 until rows && seen[y * cols + x] }
                if (!reachable) {
                    warnings += Issue(IssueType.UNREACHABLE, setOf(id),
                        message = "${labels[id]} can't be reached from the entrance", severity = Severity.WARNING)
                }
            }
        }
    }
    return warnings
}
