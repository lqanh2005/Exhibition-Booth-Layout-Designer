// Pure data model of the app. Positions and sizes on the layout are in grid cells;
// the user enters real sizes in centimetres and the app converts them.

enum EntranceSide { top, bottom, left, right }

enum Category { table, chair, displayBoard, screen, counter }

EntranceSide entranceSideFromName(String s) =>
    EntranceSide.values.firstWhere((e) => e.name == s, orElse: () => EntranceSide.bottom);

Category categoryFromName(String s) =>
    Category.values.firstWhere((e) => e.name == s, orElse: () => Category.table);

class Booth {
  const Booth({
    this.id = 0,
    required this.name,
    required this.widthCm,
    required this.depthCm,
    required this.gridCm,
    required this.entranceSide,
    required this.entranceOffset,
    required this.entranceWidth,
    required this.clearDepth,
  });

  final int id;
  final String name;
  final int widthCm;
  final int depthCm;
  final int gridCm;
  final EntranceSide entranceSide;

  /// First cell of the entrance along its side (counted from 0).
  final int entranceOffset;

  /// Entrance width in cells.
  final int entranceWidth;

  /// Depth of the keep-clear zone in cells, measured from the side inwards.
  final int clearDepth;

  int get cols => gridCm > 0 ? widthCm ~/ gridCm : 0;
  int get rows => gridCm > 0 ? depthCm ~/ gridCm : 0;

  Booth copyWith({
    int? id,
    String? name,
    int? widthCm,
    int? depthCm,
    int? gridCm,
    EntranceSide? entranceSide,
    int? entranceOffset,
    int? entranceWidth,
    int? clearDepth,
  }) =>
      Booth(
        id: id ?? this.id,
        name: name ?? this.name,
        widthCm: widthCm ?? this.widthCm,
        depthCm: depthCm ?? this.depthCm,
        gridCm: gridCm ?? this.gridCm,
        entranceSide: entranceSide ?? this.entranceSide,
        entranceOffset: entranceOffset ?? this.entranceOffset,
        entranceWidth: entranceWidth ?? this.entranceWidth,
        clearDepth: clearDepth ?? this.clearDepth,
      );

  /// Size, grid and entrance only (ignores id and name).
  bool sameSetupAs(Booth o) =>
      widthCm == o.widthCm &&
      depthCm == o.depthCm &&
      gridCm == o.gridCm &&
      entranceSide == o.entranceSide &&
      entranceOffset == o.entranceOffset &&
      entranceWidth == o.entranceWidth &&
      clearDepth == o.clearDepth;

  Map<String, Object?> toJson() => {
        'id': id,
        'name': name,
        'widthCm': widthCm,
        'depthCm': depthCm,
        'gridCm': gridCm,
        'entranceSide': entranceSide.name,
        'entranceOffset': entranceOffset,
        'entranceWidth': entranceWidth,
        'clearDepth': clearDepth,
      };

  factory Booth.fromJson(Map<String, Object?> j) => Booth(
        id: j['id'] as int? ?? 0,
        name: j['name'] as String? ?? '',
        widthCm: j['widthCm'] as int,
        depthCm: j['depthCm'] as int,
        gridCm: j['gridCm'] as int,
        entranceSide: entranceSideFromName(j['entranceSide'] as String),
        entranceOffset: j['entranceOffset'] as int,
        entranceWidth: j['entranceWidth'] as int,
        clearDepth: j['clearDepth'] as int,
      );
}

class EquipmentType {
  const EquipmentType({
    this.id = 0,
    required this.boothId,
    required this.name,
    required this.category,
    required this.widthCm,
    required this.depthCm,
    required this.availableQty,
    this.unitCost = 0,
    this.colorHex,
  });

  final int id;
  final int boothId;
  final String name;
  final Category category;
  final int widthCm;
  final int depthCm;
  final int availableQty;

  /// Rental/purchase cost of one unit, in whole currency units.
  final int unitCost;

  /// Optional custom colour as "#RRGGBB"; null = category colour.
  final String? colorHex;

  EquipmentType copyWith({
    int? id,
    int? boothId,
    String? name,
    Category? category,
    int? widthCm,
    int? depthCm,
    int? availableQty,
    int? unitCost,
    String? Function()? colorHex,
  }) =>
      EquipmentType(
        id: id ?? this.id,
        boothId: boothId ?? this.boothId,
        name: name ?? this.name,
        category: category ?? this.category,
        widthCm: widthCm ?? this.widthCm,
        depthCm: depthCm ?? this.depthCm,
        availableQty: availableQty ?? this.availableQty,
        unitCost: unitCost ?? this.unitCost,
        colorHex: colorHex != null ? colorHex() : this.colorHex,
      );
}

class PlacedItem {
  const PlacedItem({
    this.id = 0,
    required this.boothId,
    required this.typeId,
    required this.x,
    required this.y,
    this.rotation = 0,
    this.locked = false,
    this.note = '',
  });

  final int id;
  final int boothId;
  final int typeId;
  final int x;
  final int y;

  /// 0, 90, 180 or 270 degrees.
  final int rotation;

  /// Locked items cannot be moved, rotated or deleted until unlocked.
  final bool locked;

  /// Optional name shown instead of "Table #1".
  final String note;

  PlacedItem copyWith({int? id, int? x, int? y, int? rotation, bool? locked, String? note}) => PlacedItem(
        id: id ?? this.id,
        boothId: boothId,
        typeId: typeId,
        x: x ?? this.x,
        y: y ?? this.y,
        rotation: rotation ?? this.rotation,
        locked: locked ?? this.locked,
        note: note ?? this.note,
      );

  Map<String, Object?> toJson() => {
        'id': id,
        'boothId': boothId,
        'typeId': typeId,
        'x': x,
        'y': y,
        'rotation': rotation,
        'locked': locked,
        'note': note,
      };

  factory PlacedItem.fromJson(Map<String, Object?> j) => PlacedItem(
        id: j['id'] as int? ?? 0,
        boothId: j['boothId'] as int? ?? 0,
        typeId: j['typeId'] as int,
        x: j['x'] as int,
        y: j['y'] as int,
        rotation: j['rotation'] as int? ?? 0,
        locked: j['locked'] as bool? ?? false,
        note: j['note'] as String? ?? '',
      );
}

/// Half-open rectangle in grid cells: [x, x+w) × [y, y+h).
class GridRect {
  const GridRect(this.x, this.y, this.w, this.h);

  final int x;
  final int y;
  final int w;
  final int h;

  bool intersects(GridRect o) => x < o.x + o.w && o.x < x + w && y < o.y + o.h && o.y < y + h;

  bool inside(int cols, int rows) => x >= 0 && y >= 0 && x + w <= cols && y + h <= rows;

  @override
  bool operator ==(Object other) =>
      other is GridRect && other.x == x && other.y == y && other.w == w && other.h == h;

  @override
  int get hashCode => Object.hash(x, y, w, h);

  @override
  String toString() => 'GridRect($x, $y, $w, $h)';
}
