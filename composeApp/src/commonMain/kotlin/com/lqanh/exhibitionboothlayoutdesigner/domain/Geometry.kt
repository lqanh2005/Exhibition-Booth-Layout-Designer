package com.lqanh.exhibitionboothlayoutdesigner.domain

val Booth.cols: Int get() = if (gridCm > 0) widthCm / gridCm else 0
val Booth.rows: Int get() = if (gridCm > 0) depthCm / gridCm else 0

fun cellsFor(cm: Int, gridCm: Int): Int =
    if (gridCm <= 0) 1 else maxOf(1, (cm + gridCm - 1) / gridCm)

fun entranceZone(b: Booth): Rect = when (b.entranceSide) {
    EntranceSide.TOP -> Rect(b.entranceOffset, 0, b.entranceWidth, b.clearDepth)
    EntranceSide.BOTTOM -> Rect(b.entranceOffset, b.rows - b.clearDepth, b.entranceWidth, b.clearDepth)
    EntranceSide.LEFT -> Rect(0, b.entranceOffset, b.clearDepth, b.entranceWidth)
    EntranceSide.RIGHT -> Rect(b.cols - b.clearDepth, b.entranceOffset, b.clearDepth, b.entranceWidth)
}

fun itemRect(item: PlacedItem, type: EquipmentType, gridCm: Int): Rect {
    val w = cellsFor(type.widthCm, gridCm)
    val h = cellsFor(type.depthCm, gridCm)
    val swap = item.rotation == 90 || item.rotation == 270
    return if (swap) Rect(item.x, item.y, h, w) else Rect(item.x, item.y, w, h)
}

fun nextRotation(r: Int): Int = (r + 90) % 360

fun firstFreeCell(
    b: Booth,
    types: Map<Long, EquipmentType>,
    items: List<PlacedItem>,
    newType: EquipmentType,
): Pair<Int, Int> {
    val occupied = items.mapNotNull { item -> types[item.typeId]?.let { itemRect(item, it, b.gridCm) } }
    val zone = entranceZone(b)
    for (y in 0 until b.rows) for (x in 0 until b.cols) {
        val r = itemRect(PlacedItem(boothId = b.id, typeId = newType.id, x = x, y = y, rotation = 0), newType, b.gridCm)
        if (r.inside(b.cols, b.rows) && !r.intersects(zone) && occupied.none { it.intersects(r) }) return x to y
    }
    return 0 to 0
}

fun defaultCatalog(boothId: Long): List<EquipmentType> = listOf(
    EquipmentType(boothId = boothId, name = "Bàn", category = Category.TABLE, widthCm = 120, depthCm = 60, availableQty = 4),
    EquipmentType(boothId = boothId, name = "Ghế", category = Category.CHAIR, widthCm = 50, depthCm = 50, availableQty = 8),
    EquipmentType(boothId = boothId, name = "Bảng trưng bày", category = Category.DISPLAY_BOARD, widthCm = 100, depthCm = 50, availableQty = 2),
    EquipmentType(boothId = boothId, name = "Màn hình", category = Category.SCREEN, widthCm = 100, depthCm = 50, availableQty = 1),
    EquipmentType(boothId = boothId, name = "Quầy", category = Category.COUNTER, widthCm = 150, depthCm = 60, availableQty = 1),
)

fun boothInputErrors(b: Booth): List<String> {
    val errors = mutableListOf<String>()
    if (b.widthCm <= 0 || b.depthCm <= 0) errors += "Kích thước gian hàng phải lớn hơn 0"
    if (b.gridCm <= 0) {
        errors += "Bước lưới phải lớn hơn 0"
        return errors
    }
    if (b.cols <= 0 || b.rows <= 0) errors += "Gian hàng phải lớn hơn một ô lưới"
    if (b.entranceWidth <= 0) errors += "Độ rộng lối vào phải lớn hơn 0"
    if (b.clearDepth <= 0) errors += "Độ sâu vùng cấm phải lớn hơn 0"
    if (b.entranceOffset < 0) errors += "Vị trí lối vào không được âm"
    val sideLength = if (b.entranceSide == EntranceSide.TOP || b.entranceSide == EntranceSide.BOTTOM) b.cols else b.rows
    val depthLimit = if (b.entranceSide == EntranceSide.TOP || b.entranceSide == EntranceSide.BOTTOM) b.rows else b.cols
    if (b.entranceOffset + b.entranceWidth > sideLength) errors += "Lối vào vượt quá cạnh gian hàng ($sideLength ô)"
    if (b.clearDepth > depthLimit) errors += "Vùng cấm sâu hơn gian hàng ($depthLimit ô)"
    return errors
}
