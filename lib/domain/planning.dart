// Checklist, stock, cost, saved versions and undo: the pure rules built on top of the model.

import 'dart:convert';

import 'model.dart';

Map<int, int> _countByType(List<PlacedItem> items) {
  final m = <int, int>{};
  for (final i in items) {
    m[i.typeId] = (m[i.typeId] ?? 0) + 1;
  }
  return m;
}

Map<int, int> countByType(List<PlacedItem> items) => _countByType(items);

/// typeId → available − placed (negative when over-placed).
Map<int, int> remainingStock(List<EquipmentType> types, List<PlacedItem> items) {
  final placed = _countByType(items);
  return {for (final t in types) t.id: t.availableQty - (placed[t.id] ?? 0)};
}

class ChecklistRow {
  const ChecklistRow({
    required this.typeId,
    required this.name,
    required this.category,
    required this.required,
    required this.installed,
    required this.remaining,
    required this.surplus,
  });

  final int typeId;
  final String name;
  final Category category;

  /// Items of this type in the current layout.
  final int required;

  /// Installed so far (stored per booth and type, kept when the layout changes).
  final int installed;

  /// max(required − installed, 0).
  final int remaining;

  /// max(installed − required, 0): items to take down after the layout shrank.
  final int surplus;
}

/// Setup checklist: one row per type that is placed or already installed.
List<ChecklistRow> buildChecklist(List<EquipmentType> types, List<PlacedItem> items, Map<int, int> installed) {
  final placed = _countByType(items);
  final rows = <ChecklistRow>[];
  for (final t in types) {
    final req = placed[t.id] ?? 0;
    final done = installed[t.id] ?? 0;
    if (req == 0 && done == 0) continue;
    rows.add(ChecklistRow(
      typeId: t.id,
      name: t.name,
      category: t.category,
      required: req,
      installed: done,
      remaining: req - done > 0 ? req - done : 0,
      surplus: done - req > 0 ? done - req : 0,
    ));
  }
  rows.sort((a, b) {
    final c = a.category.index.compareTo(b.category.index);
    return c != 0 ? c : a.name.compareTo(b.name);
  });
  return rows;
}

// ---------------------------------------------------------------------------
// Cost

const currency = r'$';

/// Cost per equipment type that has at least one placed item.
Map<int, int> costByType(List<EquipmentType> types, List<PlacedItem> items) {
  final byId = {for (final t in types) t.id: t};
  final counts = _countByType(items.where((i) => byId.containsKey(i.typeId)).toList());
  return counts.map((typeId, n) => MapEntry(typeId, byId[typeId]!.unitCost * n));
}

/// Total cost of the placed items (unit cost × count); items of unknown types cost nothing.
int layoutCost(List<EquipmentType> types, List<PlacedItem> items) =>
    costByType(types, items).values.fold(0, (a, b) => a + b);

/// "$1,250": whole currency units with thousands separators.
String formatMoney(int amount) {
  final digits = amount.abs().toString();
  final buf = StringBuffer();
  for (var i = 0; i < digits.length; i++) {
    if (i > 0 && (digits.length - i) % 3 == 0) buf.write(',');
    buf.write(digits[i]);
  }
  return '${amount < 0 ? '-' : ''}$currency$buf';
}

// ---------------------------------------------------------------------------
// Versions

class LayoutSnapshot {
  const LayoutSnapshot(this.booth, this.items);

  final Booth booth;
  final List<PlacedItem> items;

  String encode() => jsonEncode({'booth': booth.toJson(), 'items': items.map((i) => i.toJson()).toList()});

  static LayoutSnapshot decode(String text) {
    final j = jsonDecode(text) as Map<String, Object?>;
    return LayoutSnapshot(
      Booth.fromJson((j['booth'] as Map).cast<String, Object?>()),
      [for (final i in (j['items'] as List)) PlacedItem.fromJson((i as Map).cast<String, Object?>())],
    );
  }
}

class LayoutVersion {
  const LayoutVersion({
    required this.id,
    required this.boothId,
    required this.label,
    required this.createdAt,
    required this.snapshot,
  });

  final int id;
  final int boothId;
  final String label;

  /// Milliseconds since epoch.
  final int createdAt;
  final LayoutSnapshot snapshot;
}

/// How many items of one equipment type there were before and after.
class TypeChange {
  const TypeChange(this.typeId, this.name, this.before, this.after);

  final int typeId;
  final String name;
  final int before;
  final int after;

  int get delta => after - before;
}

class LayoutDiff {
  const LayoutDiff(this.changes, this.moved, this.boothChanged);

  final List<TypeChange> changes;
  final int moved;
  final bool boothChanged;

  bool get isSame => changes.isEmpty && moved == 0 && !boothChanged;
}

/// Compares two layouts. Items are matched by id (undo, redo and restore keep ids);
/// an item present in both with another position or rotation counts as moved.
LayoutDiff diffLayouts(LayoutSnapshot before, LayoutSnapshot after, List<EquipmentType> types) {
  final names = {for (final t in types) t.id: t.name};
  final b = _countByType(before.items);
  final a = _countByType(after.items);
  final ids = {...b.keys, ...a.keys}.toList()..sort();
  final changes = <TypeChange>[
    for (final id in ids)
      if ((b[id] ?? 0) != (a[id] ?? 0)) TypeChange(id, names[id] ?? 'Deleted type', b[id] ?? 0, a[id] ?? 0),
  ];
  final afterById = {for (final i in after.items) i.id: i};
  final moved = before.items.where((old) {
    final now = afterById[old.id];
    return now != null && now.typeId == old.typeId && (now.x != old.x || now.y != old.y || now.rotation != old.rotation);
  }).length;
  return LayoutDiff(changes, moved, !before.booth.sameSetupAs(after.booth));
}

// ---------------------------------------------------------------------------
// Undo

/// Undo/redo for the layout, as whole snapshots of the placed items.
/// Call [record] with the layout as it was *before* each change.
class UndoHistory {
  UndoHistory({this.limit = 50});

  final int limit;
  final _past = <List<PlacedItem>>[];
  final _future = <List<PlacedItem>>[];

  bool get canUndo => _past.isNotEmpty;
  bool get canRedo => _future.isNotEmpty;

  void record(List<PlacedItem> before) {
    _past.add(List.of(before));
    while (_past.length > limit) {
      _past.removeAt(0);
    }
    _future.clear();
  }

  /// The layout to go back to, given the [current] one; null if there is nothing to undo.
  List<PlacedItem>? undo(List<PlacedItem> current) {
    if (_past.isEmpty) return null;
    _future.add(List.of(current));
    return _past.removeLast();
  }

  List<PlacedItem>? redo(List<PlacedItem> current) {
    if (_future.isEmpty) return null;
    _past.add(List.of(current));
    return _future.removeLast();
  }
}
