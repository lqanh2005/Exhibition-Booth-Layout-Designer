import 'dart:async';

import 'package:sqflite/sqflite.dart';

import '../domain/geometry.dart';
import '../domain/model.dart';
import '../domain/planning.dart';

const _schema = [
  '''CREATE TABLE booth (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    name TEXT NOT NULL,
    widthCm INTEGER NOT NULL,
    depthCm INTEGER NOT NULL,
    gridCm INTEGER NOT NULL,
    entranceSide TEXT NOT NULL,
    entranceOffset INTEGER NOT NULL,
    entranceWidth INTEGER NOT NULL,
    clearDepth INTEGER NOT NULL,
    createdAt INTEGER NOT NULL DEFAULT 0
  )''',
  '''CREATE TABLE equipment_type (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    name TEXT NOT NULL,
    category TEXT NOT NULL,
    widthCm INTEGER NOT NULL,
    depthCm INTEGER NOT NULL,
    availableQty INTEGER NOT NULL,
    unitCost INTEGER NOT NULL DEFAULT 0,
    colorHex TEXT
  )''',
  '''CREATE TABLE placed_item (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    typeId INTEGER NOT NULL REFERENCES equipment_type(id) ON DELETE CASCADE,
    x INTEGER NOT NULL,
    y INTEGER NOT NULL,
    rotation INTEGER NOT NULL,
    locked INTEGER NOT NULL DEFAULT 0,
    note TEXT NOT NULL DEFAULT ''
  )''',
  '''CREATE TABLE install_progress (
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    typeId INTEGER NOT NULL REFERENCES equipment_type(id) ON DELETE CASCADE,
    installedQty INTEGER NOT NULL,
    PRIMARY KEY (boothId, typeId)
  )''',
  '''CREATE TABLE layout_version (
    id INTEGER PRIMARY KEY AUTOINCREMENT,
    boothId INTEGER NOT NULL REFERENCES booth(id) ON DELETE CASCADE,
    label TEXT NOT NULL,
    createdAt INTEGER NOT NULL,
    snapshot TEXT NOT NULL
  )''',
];

/// Opens (and creates on first run) the SQLite database at [path].
Future<Database> openAppDatabase(DatabaseFactory factory, String path) => factory.openDatabase(
      path,
      options: OpenDatabaseOptions(
        version: 1,
        onConfigure: (db) => db.execute('PRAGMA foreign_keys = ON'),
        onCreate: (db, _) async {
          for (final sql in _schema) {
            await db.execute(sql);
          }
        },
      ),
    );

/// Everything a booth card on the home screen needs.
class BoothSummary {
  const BoothSummary(this.booth, this.types, this.items);

  final Booth booth;
  final List<EquipmentType> types;
  final List<PlacedItem> items;
}

/// All reads and writes of the app's data. Every write is saved immediately and then
/// announced on [changes], so open screens reload what they show.
class BoothRepository {
  BoothRepository(this._db);

  final Database _db;
  final _changes = StreamController<void>.broadcast();

  /// Emits after every write.
  Stream<void> get changes => _changes.stream;

  void _changed() => _changes.add(null);

  Future<void> close() async {
    await _changes.close();
    await _db.close();
  }

  // ---- booth ----

  Future<List<Booth>> booths() async =>
      (await _db.query('booth', orderBy: 'id')).map(_toBooth).toList();

  Future<Booth?> booth(int id) async {
    final rows = await _db.query('booth', where: 'id = ?', whereArgs: [id]);
    return rows.isEmpty ? null : _toBooth(rows.first);
  }

  Future<List<BoothSummary>> summaries() async {
    final all = await booths();
    final types = (await _db.query('equipment_type', orderBy: 'id')).map(_toType).toList();
    final items = (await _db.query('placed_item', orderBy: 'id')).map(_toItem).toList();
    return [
      for (final b in all)
        BoothSummary(b, types.where((t) => t.boothId == b.id).toList(), items.where((i) => i.boothId == b.id).toList()),
    ];
  }

  /// Creates a booth with the default equipment catalog; returns its id.
  Future<int> createBooth(Booth b) async {
    final id = await _db.transaction((txn) async {
      final id = await txn.insert('booth', {..._boothRow(b), 'createdAt': DateTime.now().millisecondsSinceEpoch});
      for (final t in defaultCatalog(id)) {
        await txn.insert('equipment_type', _typeRow(t));
      }
      return id;
    });
    _changed();
    return id;
  }

  Future<void> updateBooth(Booth b) async {
    await _db.update('booth', _boothRow(b), where: 'id = ?', whereArgs: [b.id]);
    _changed();
  }

  Future<void> deleteBooth(int id) async {
    await _db.delete('booth', where: 'id = ?', whereArgs: [id]);
    _changed();
  }

  // ---- equipment types ----

  Future<List<EquipmentType>> types(int boothId) async =>
      (await _db.query('equipment_type', where: 'boothId = ?', whereArgs: [boothId], orderBy: 'id')).map(_toType).toList();

  Future<int> saveType(EquipmentType t) async {
    final int id;
    if (t.id == 0) {
      id = await _db.insert('equipment_type', _typeRow(t));
    } else {
      await _db.update('equipment_type', _typeRow(t), where: 'id = ?', whereArgs: [t.id]);
      id = t.id;
    }
    _changed();
    return id;
  }

  Future<void> deleteType(int id) async {
    await _db.delete('equipment_type', where: 'id = ?', whereArgs: [id]);
    _changed();
  }

  // ---- placed items ----

  Future<List<PlacedItem>> items(int boothId) async =>
      (await _db.query('placed_item', where: 'boothId = ?', whereArgs: [boothId], orderBy: 'id')).map(_toItem).toList();

  /// Adds an item (new id) and returns that id.
  Future<int> addItem(PlacedItem item) async {
    final row = _itemRow(item)..remove('id');
    final id = await _db.insert('placed_item', row);
    _changed();
    return id;
  }

  Future<void> updateItem(PlacedItem item) async {
    await _db.update('placed_item', _itemRow(item), where: 'id = ?', whereArgs: [item.id]);
    _changed();
  }

  Future<void> removeItem(int id) async {
    await _db.delete('placed_item', where: 'id = ?', whereArgs: [id]);
    _changed();
  }

  /// Replaces the booth's whole layout, keeping item ids (undo/redo). Items of deleted types are skipped.
  Future<void> replaceItems(int boothId, List<PlacedItem> items) async {
    await _db.transaction((txn) async {
      final typeIds = (await txn.query('equipment_type', columns: ['id'], where: 'boothId = ?', whereArgs: [boothId]))
          .map((r) => r['id'] as int)
          .toSet();
      await txn.delete('placed_item', where: 'boothId = ?', whereArgs: [boothId]);
      for (final i in items.where((i) => typeIds.contains(i.typeId))) {
        await txn.insert('placed_item', _itemRow(i)..['boothId'] = boothId);
      }
    });
    _changed();
  }

  // ---- install progress ----

  Future<Map<int, int>> installed(int boothId) async {
    final rows = await _db.query('install_progress', where: 'boothId = ?', whereArgs: [boothId]);
    return {for (final r in rows) r['typeId'] as int: r['installedQty'] as int};
  }

  Future<void> setInstalled(int boothId, int typeId, int qty) async {
    await _db.insert(
      'install_progress',
      {'boothId': boothId, 'typeId': typeId, 'installedQty': qty < 0 ? 0 : qty},
      conflictAlgorithm: ConflictAlgorithm.replace,
    );
    _changed();
  }

  // ---- versions ----

  Future<List<LayoutVersion>> versions(int boothId) async {
    final rows = await _db.query('layout_version',
        where: 'boothId = ?', whereArgs: [boothId], orderBy: 'createdAt DESC, id DESC');
    final out = <LayoutVersion>[];
    for (final r in rows) {
      try {
        out.add(LayoutVersion(
          id: r['id'] as int,
          boothId: r['boothId'] as int,
          label: r['label'] as String,
          createdAt: r['createdAt'] as int,
          snapshot: LayoutSnapshot.decode(r['snapshot'] as String),
        ));
      } catch (_) {
        // A damaged snapshot is skipped instead of breaking the whole list.
      }
    }
    return out;
  }

  Future<int> saveVersion(int boothId, String label, int now) async {
    final b = await booth(boothId);
    if (b == null) throw StateError('Booth $boothId not found');
    final snap = LayoutSnapshot(b, await items(boothId));
    final id = await _db.insert('layout_version', {'boothId': boothId, 'label': label, 'createdAt': now, 'snapshot': snap.encode()});
    _changed();
    return id;
  }

  /// Replaces booth setup and layout with the version's snapshot; install progress is kept.
  Future<void> restoreVersion(int versionId) async {
    await _db.transaction((txn) async {
      final rows = await txn.query('layout_version', where: 'id = ?', whereArgs: [versionId]);
      if (rows.isEmpty) return;
      final boothId = rows.first['boothId'] as int;
      final snap = LayoutSnapshot.decode(rows.first['snapshot'] as String);
      final current = await txn.query('booth', where: 'id = ?', whereArgs: [boothId]);
      if (current.isEmpty) return;
      // the name is not part of the layout: keep the booth's current name
      final restored = snap.booth.copyWith(id: boothId, name: current.first['name'] as String);
      await txn.update('booth', _boothRow(restored), where: 'id = ?', whereArgs: [boothId]);
      final typeIds = (await txn.query('equipment_type', columns: ['id'], where: 'boothId = ?', whereArgs: [boothId]))
          .map((r) => r['id'] as int)
          .toSet();
      await txn.delete('placed_item', where: 'boothId = ?', whereArgs: [boothId]);
      for (final i in snap.items.where((i) => typeIds.contains(i.typeId))) {
        await txn.insert('placed_item', _itemRow(i)..['boothId'] = boothId);
      }
    });
    _changed();
  }

  // ---- mapping ----

  static Map<String, Object?> _boothRow(Booth b) => {
        'name': b.name,
        'widthCm': b.widthCm,
        'depthCm': b.depthCm,
        'gridCm': b.gridCm,
        'entranceSide': b.entranceSide.name,
        'entranceOffset': b.entranceOffset,
        'entranceWidth': b.entranceWidth,
        'clearDepth': b.clearDepth,
      };

  static Booth _toBooth(Map<String, Object?> r) => Booth(
        id: r['id'] as int,
        name: r['name'] as String,
        widthCm: r['widthCm'] as int,
        depthCm: r['depthCm'] as int,
        gridCm: r['gridCm'] as int,
        entranceSide: entranceSideFromName(r['entranceSide'] as String),
        entranceOffset: r['entranceOffset'] as int,
        entranceWidth: r['entranceWidth'] as int,
        clearDepth: r['clearDepth'] as int,
      );

  static Map<String, Object?> _typeRow(EquipmentType t) => {
        'boothId': t.boothId,
        'name': t.name,
        'category': t.category.name,
        'widthCm': t.widthCm,
        'depthCm': t.depthCm,
        'availableQty': t.availableQty,
        'unitCost': t.unitCost,
        'colorHex': t.colorHex,
      };

  static EquipmentType _toType(Map<String, Object?> r) => EquipmentType(
        id: r['id'] as int,
        boothId: r['boothId'] as int,
        name: r['name'] as String,
        category: categoryFromName(r['category'] as String),
        widthCm: r['widthCm'] as int,
        depthCm: r['depthCm'] as int,
        availableQty: r['availableQty'] as int,
        unitCost: r['unitCost'] as int,
        colorHex: r['colorHex'] as String?,
      );

  static Map<String, Object?> _itemRow(PlacedItem i) => {
        'id': i.id,
        'boothId': i.boothId,
        'typeId': i.typeId,
        'x': i.x,
        'y': i.y,
        'rotation': i.rotation,
        'locked': i.locked ? 1 : 0,
        'note': i.note,
      };

  static PlacedItem _toItem(Map<String, Object?> r) => PlacedItem(
        id: r['id'] as int,
        boothId: r['boothId'] as int,
        typeId: r['typeId'] as int,
        x: r['x'] as int,
        y: r['y'] as int,
        rotation: r['rotation'] as int,
        locked: (r['locked'] as int) != 0,
        note: r['note'] as String,
      );
}
