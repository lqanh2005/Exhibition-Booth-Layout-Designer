import 'model.dart';

/// Cells an item of [cm] occupies on a grid of [gridCm] (rounded up, at least 1).
int cellsFor(int cm, int gridCm) {
  if (gridCm <= 0) return 1;
  final n = (cm + gridCm - 1) ~/ gridCm;
  return n < 1 ? 1 : n;
}

/// The keep-clear zone in front of the entrance.
GridRect entranceZone(Booth b) {
  switch (b.entranceSide) {
    case EntranceSide.top:
      return GridRect(b.entranceOffset, 0, b.entranceWidth, b.clearDepth);
    case EntranceSide.bottom:
      return GridRect(b.entranceOffset, b.rows - b.clearDepth, b.entranceWidth, b.clearDepth);
    case EntranceSide.left:
      return GridRect(0, b.entranceOffset, b.clearDepth, b.entranceWidth);
    case EntranceSide.right:
      return GridRect(b.cols - b.clearDepth, b.entranceOffset, b.clearDepth, b.entranceWidth);
  }
}

/// Cells covered by a placed item; 90° and 270° swap width and depth.
GridRect itemRect(PlacedItem item, EquipmentType type, int gridCm) {
  final w = cellsFor(type.widthCm, gridCm);
  final h = cellsFor(type.depthCm, gridCm);
  final swap = item.rotation == 90 || item.rotation == 270;
  return swap ? GridRect(item.x, item.y, h, w) : GridRect(item.x, item.y, w, h);
}

int nextRotation(int r) => (r + 90) % 360;

/// First cell (row by row) where [newType] fits inside the booth, outside the entrance zone
/// and without overlapping anything; (0, 0) when there is none (validation then reports it).
(int, int) firstFreeCell(
  Booth b,
  Map<int, EquipmentType> types,
  List<PlacedItem> items,
  EquipmentType newType, {
  int rotation = 0,
}) {
  final occupied = <GridRect>[
    for (final item in items)
      if (types[item.typeId] != null) itemRect(item, types[item.typeId]!, b.gridCm),
  ];
  final zone = entranceZone(b);
  for (var y = 0; y < b.rows; y++) {
    for (var x = 0; x < b.cols; x++) {
      final r = itemRect(
        PlacedItem(boothId: b.id, typeId: newType.id, x: x, y: y, rotation: rotation),
        newType,
        b.gridCm,
      );
      if (r.inside(b.cols, b.rows) && !r.intersects(zone) && !occupied.any((o) => o.intersects(r))) {
        return (x, y);
      }
    }
  }
  return (0, 0);
}

/// Where an item lands when nudged by (dx, dy) cells, kept inside the booth;
/// null when it would not move (already against that wall).
(int, int)? nudgeTarget(GridRect r, int dx, int dy, int cols, int rows) {
  final x = (r.x + dx).clamp(0, (cols - r.w) < 0 ? 0 : cols - r.w);
  final y = (r.y + dy).clamp(0, (rows - r.h) < 0 ? 0 : rows - r.h);
  return (x == r.x && y == r.y) ? null : (x, y);
}

/// The five equipment types every new booth starts with.
List<EquipmentType> defaultCatalog(int boothId) => [
      EquipmentType(boothId: boothId, name: 'Table', category: Category.table, widthCm: 120, depthCm: 60, availableQty: 4, unitCost: 25),
      EquipmentType(boothId: boothId, name: 'Chair', category: Category.chair, widthCm: 50, depthCm: 50, availableQty: 8, unitCost: 5),
      EquipmentType(boothId: boothId, name: 'Display board', category: Category.displayBoard, widthCm: 100, depthCm: 50, availableQty: 2, unitCost: 40),
      EquipmentType(boothId: boothId, name: 'Screen', category: Category.screen, widthCm: 100, depthCm: 50, availableQty: 1, unitCost: 120),
      EquipmentType(boothId: boothId, name: 'Counter', category: Category.counter, widthCm: 150, depthCm: 60, availableQty: 1, unitCost: 60),
    ];

/// Upper bound for number inputs: keeps grids and loops to a sane size.
const maxNumberInput = 9999;

/// Input errors for the booth setup form (empty = valid).
List<String> boothInputErrors(Booth b) {
  final errors = <String>[];
  if (b.name.trim().isEmpty) errors.add('Booth name cannot be empty');
  if (b.widthCm <= 0 || b.depthCm <= 0) errors.add('Booth size must be greater than 0');
  if (b.gridCm <= 0) {
    errors.add('Grid step must be greater than 0');
    return errors;
  }
  if (b.gridCm < 10) errors.add('Grid step must be at least 10 cm');
  if (b.cols <= 0 || b.rows <= 0) errors.add('Booth must be larger than one grid cell');
  if (b.cols > 200 || b.rows > 200) errors.add('Too many cells (max 200 per side) — use a larger grid step');
  if (b.entranceWidth <= 0) errors.add('Entrance width must be greater than 0');
  if (b.clearDepth <= 0) errors.add('Clear zone depth must be greater than 0');
  if (b.entranceOffset < 0) errors.add('Entrance position cannot be negative');
  final horizontal = b.entranceSide == EntranceSide.top || b.entranceSide == EntranceSide.bottom;
  final sideLength = horizontal ? b.cols : b.rows;
  final depthLimit = horizontal ? b.rows : b.cols;
  if (b.entranceOffset + b.entranceWidth > sideLength) {
    errors.add('Entrance runs past the booth side ($sideLength cells)');
  }
  if (b.clearDepth > depthLimit) errors.add('Clear zone is deeper than the booth ($depthLimit cells)');
  return errors;
}
