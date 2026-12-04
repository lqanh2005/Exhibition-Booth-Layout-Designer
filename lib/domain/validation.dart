import 'geometry.dart';
import 'model.dart';

enum IssueType { overlap, blockedEntrance, outOfBounds, overStock, narrowAisle, unreachable }

/// ERROR makes the layout invalid; WARNING is advice.
enum Severity { error, warning }

class Issue {
  const Issue({
    required this.type,
    required this.itemIds,
    this.area,
    required this.message,
    this.severity = Severity.error,
  });

  final IssueType type;
  final Set<int> itemIds;
  final GridRect? area;
  final String message;
  final Severity severity;

  bool get isWarning => severity == Severity.warning;
}

extension IssueList on List<Issue> {
  List<Issue> get errors => where((i) => !i.isWarning).toList();
  List<Issue> get warnings => where((i) => i.isWarning).toList();
}

/// "Type name #n" (n = 1-based position among items of the same type, ordered by id),
/// or the item's own name when it has one.
Map<int, String> itemLabels(List<EquipmentType> types, List<PlacedItem> items) {
  final byId = {for (final t in types) t.id: t};
  final byType = <int, List<PlacedItem>>{};
  for (final i in items) {
    if (byId.containsKey(i.typeId)) byType.putIfAbsent(i.typeId, () => []).add(i);
  }
  final labels = <int, String>{};
  byType.forEach((typeId, list) {
    list.sort((a, b) => a.id.compareTo(b.id));
    for (var n = 0; n < list.length; n++) {
      final item = list[n];
      labels[item.id] = item.note.trim().isEmpty ? '${byId[typeId]!.name} #${n + 1}' : item.note.trim();
    }
  });
  return labels;
}

/// The main rule of the app: every problem that makes the layout invalid.
///  - OVERLAP: two items share a cell (both are marked).
///  - BLOCKED_ENTRANCE: an item is inside the keep-clear zone (item and zone are marked).
///  - OUT_OF_BOUNDS: part of an item is outside the booth.
///  - OVER_STOCK: more items of a type than available (the most recently placed ones are marked).
List<Issue> validate(Booth b, List<EquipmentType> types, List<PlacedItem> items) {
  final byId = {for (final t in types) t.id: t};
  final known = items.where((i) => byId.containsKey(i.typeId)).toList()..sort((a, c) => a.id.compareTo(c.id));
  final labels = itemLabels(types, known);
  final rects = {for (final i in known) i.id: itemRect(i, byId[i.typeId]!, b.gridCm)};
  final zone = entranceZone(b);
  final issues = <Issue>[];

  for (var i = 0; i < known.length; i++) {
    for (var j = i + 1; j < known.length; j++) {
      final a = known[i];
      final c = known[j];
      if (rects[a.id]!.intersects(rects[c.id]!)) {
        issues.add(Issue(
          type: IssueType.overlap,
          itemIds: {a.id, c.id},
          message: '${labels[a.id]} overlaps ${labels[c.id]}',
        ));
      }
    }
  }
  for (final it in known) {
    final r = rects[it.id]!;
    if (r.intersects(zone)) {
      issues.add(Issue(
        type: IssueType.blockedEntrance,
        itemIds: {it.id},
        area: zone,
        message: '${labels[it.id]} blocks the entrance',
      ));
    }
    if (!r.inside(b.cols, b.rows)) {
      issues.add(Issue(type: IssueType.outOfBounds, itemIds: {it.id}, message: '${labels[it.id]} is outside the booth'));
    }
  }
  for (final type in types) {
    final placed = known.where((i) => i.typeId == type.id).toList();
    if (placed.length > type.availableQty) {
      final keep = type.availableQty < 0 ? 0 : type.availableQty;
      issues.add(Issue(
        type: IssueType.overStock,
        itemIds: placed.skip(keep).map((i) => i.id).toSet(),
        message: '${type.name}: ${placed.length} placed, only ${type.availableQty} available',
      ));
    }
  }
  return issues;
}

/// Gaps between items narrower than this are flagged; ~90 cm lets a visitor walk through.
const defaultMinAisleCm = 90;

/// Advisory checks that do not make the layout invalid:
///  - NARROW_AISLE: two items facing each other with an open gap narrower than [minAisleCm].
///  - UNREACHABLE: an item with no free cell next to it that a visitor can walk to from the entrance.
List<Issue> layoutWarnings(Booth b, List<EquipmentType> types, List<PlacedItem> items,
    {int minAisleCm = defaultMinAisleCm}) {
  final byId = {for (final t in types) t.id: t};
  final known = items.where((i) => byId.containsKey(i.typeId)).toList()..sort((a, c) => a.id.compareTo(c.id));
  final labels = itemLabels(types, known);
  final rects = <int, GridRect>{};
  for (final i in known) {
    final r = itemRect(i, byId[i.typeId]!, b.gridCm);
    if (r.inside(b.cols, b.rows)) rects[i.id] = r;
  }
  final warnings = <Issue>[];

  final ids = rects.keys.toList();
  for (var i = 0; i < ids.length; i++) {
    for (var j = i + 1; j < ids.length; j++) {
      final a = rects[ids[i]]!;
      final c = rects[ids[j]]!;
      final sideBySide = a.y < c.y + c.h && c.y < a.y + a.h;
      final stacked = a.x < c.x + c.w && c.x < a.x + a.w;
      GridRect? gap;
      if (sideBySide) {
        final top = a.y > c.y ? a.y : c.y;
        final bottom = (a.y + a.h) < (c.y + c.h) ? a.y + a.h : c.y + c.h;
        final left = (a.x + a.w) < (c.x + c.w) ? a.x + a.w : c.x + c.w;
        final right = a.x > c.x ? a.x : c.x;
        if (right > left) gap = GridRect(left, top, right - left, bottom - top);
      } else if (stacked) {
        final left = a.x > c.x ? a.x : c.x;
        final right = (a.x + a.w) < (c.x + c.w) ? a.x + a.w : c.x + c.w;
        final top = (a.y + a.h) < (c.y + c.h) ? a.y + a.h : c.y + c.h;
        final bottom = a.y > c.y ? a.y : c.y;
        if (bottom > top) gap = GridRect(left, top, right - left, bottom - top);
      }
      if (gap == null) continue;
      final gapCells = sideBySide ? gap.w : gap.h;
      final gapCm = gapCells * b.gridCm;
      final g = gap;
      final open = !rects.entries.any((e) => e.key != ids[i] && e.key != ids[j] && e.value.intersects(g));
      if (gapCells > 0 && gapCm < minAisleCm && open) {
        warnings.add(Issue(
          type: IssueType.narrowAisle,
          itemIds: {ids[i], ids[j]},
          message: 'Narrow aisle ($gapCm cm) between ${labels[ids[i]]} and ${labels[ids[j]]}',
          severity: Severity.warning,
        ));
      }
    }
  }

  // Walk from the free entrance cells through free cells (4 neighbours).
  final cols = b.cols;
  final rows = b.rows;
  if (cols > 0 && rows > 0) {
    final blocked = List<bool>.filled(cols * rows, false);
    for (final r in rects.values) {
      for (var x = r.x; x < r.x + r.w; x++) {
        for (var y = r.y; y < r.y + r.h; y++) {
          blocked[y * cols + x] = true;
        }
      }
    }
    final zone = entranceZone(b);
    final seen = List<bool>.filled(cols * rows, false);
    final queue = <int>[];
    for (var x = zone.x; x < zone.x + zone.w; x++) {
      for (var y = zone.y; y < zone.y + zone.h; y++) {
        if (x >= 0 && x < cols && y >= 0 && y < rows && !blocked[y * cols + x]) {
          seen[y * cols + x] = true;
          queue.add(y * cols + x);
        }
      }
    }
    if (queue.isNotEmpty) {
      var head = 0;
      while (head < queue.length) {
        final cell = queue[head++];
        final x = cell % cols;
        final y = cell ~/ cols;
        for (final (nx, ny) in [(x + 1, y), (x - 1, y), (x, y + 1), (x, y - 1)]) {
          if (nx < 0 || nx >= cols || ny < 0 || ny >= rows) continue;
          final n = ny * cols + nx;
          if (!seen[n] && !blocked[n]) {
            seen[n] = true;
            queue.add(n);
          }
        }
      }
      rects.forEach((id, r) {
        final around = <(int, int)>[
          for (var x = r.x; x < r.x + r.w; x++) ...[(x, r.y - 1), (x, r.y + r.h)],
          for (var y = r.y; y < r.y + r.h; y++) ...[(r.x - 1, y), (r.x + r.w, y)],
        ];
        final reachable = around.any((p) => p.$1 >= 0 && p.$1 < cols && p.$2 >= 0 && p.$2 < rows && seen[p.$2 * cols + p.$1]);
        if (!reachable) {
          warnings.add(Issue(
            type: IssueType.unreachable,
            itemIds: {id},
            message: "${labels[id]} can't be reached from the entrance",
            severity: Severity.warning,
          ));
        }
      });
    }
  }
  return warnings;
}
