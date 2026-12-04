import 'package:exhibition_booth_layout_designer/domain/geometry.dart';
import 'package:exhibition_booth_layout_designer/domain/model.dart';
import 'package:exhibition_booth_layout_designer/domain/planning.dart';
import 'package:exhibition_booth_layout_designer/domain/validation.dart';
import 'package:exhibition_booth_layout_designer/ui/editor/layout_board.dart';
import 'package:flutter_test/flutter_test.dart';

// 600 × 400 cm booth, 50 cm grid → 12 × 8 cells; entrance at the bottom, cells 5–6, 2 deep (rows 6–7).
const booth = Booth(
  id: 1,
  name: 'Test',
  widthCm: 600,
  depthCm: 400,
  gridCm: 50,
  entranceSide: EntranceSide.bottom,
  entranceOffset: 5,
  entranceWidth: 2,
  clearDepth: 2,
);
const table = EquipmentType(id: 1, boothId: 1, name: 'Table', category: Category.table, widthCm: 120, depthCm: 60, availableQty: 4, unitCost: 25);
const chair = EquipmentType(id: 2, boothId: 1, name: 'Chair', category: Category.chair, widthCm: 50, depthCm: 50, availableQty: 2, unitCost: 5);
const types = [table, chair];

PlacedItem item(int id, int typeId, int x, int y, {int rotation = 0}) =>
    PlacedItem(id: id, boothId: 1, typeId: typeId, x: x, y: y, rotation: rotation);

void main() {
  group('geometry', () {
    test('booth has 12 × 8 cells and sizes round up to whole cells', () {
      expect((booth.cols, booth.rows), (12, 8));
      expect(cellsFor(120, 50), 3);
      expect(cellsFor(60, 50), 2);
      expect(cellsFor(10, 50), 1);
    });

    test('entrance zone on each side', () {
      expect(entranceZone(booth), const GridRect(5, 6, 2, 2));
      expect(entranceZone(booth.copyWith(entranceSide: EntranceSide.top)), const GridRect(5, 0, 2, 2));
      expect(entranceZone(booth.copyWith(entranceSide: EntranceSide.left, entranceOffset: 1)), const GridRect(0, 1, 2, 2));
      expect(entranceZone(booth.copyWith(entranceSide: EntranceSide.right, entranceOffset: 1)), const GridRect(10, 1, 2, 2));
    });

    test('rotating by 90° swaps width and depth', () {
      expect(itemRect(item(1, 1, 0, 0), table, 50), const GridRect(0, 0, 3, 2));
      expect(itemRect(item(1, 1, 0, 0, rotation: 90), table, 50), const GridRect(0, 0, 2, 3));
      expect(nextRotation(270), 0);
    });

    test('first free cell skips occupied cells and the entrance zone', () {
      final byId = {for (final t in types) t.id: t};
      expect(firstFreeCell(booth, byId, [], table), (0, 0));
      expect(firstFreeCell(booth, byId, [item(1, 1, 0, 0)], table), (3, 0));
    });

    test('booth input errors: valid defaults, bad entrance, tiny grid', () {
      expect(boothInputErrors(booth), isEmpty);
      expect(boothInputErrors(booth.copyWith(entranceOffset: 11)), contains('Entrance runs past the booth side (12 cells)'));
      expect(boothInputErrors(booth.copyWith(gridCm: 0)), contains('Grid step must be greater than 0'));
      expect(boothInputErrors(booth.copyWith(gridCm: 5)), contains('Grid step must be at least 10 cm'));
      expect(boothInputErrors(booth.copyWith(name: ' ')), contains('Booth name cannot be empty'));
      expect(boothInputErrors(booth.copyWith(clearDepth: 9)), contains('Clear zone is deeper than the booth (8 cells)'));
    });

    test('nudge stays inside the booth', () {
      expect(nudgeTarget(const GridRect(0, 0, 3, 2), -1, 0, 12, 8), isNull);
      expect(nudgeTarget(const GridRect(0, 0, 3, 2), 1, 0, 12, 8), (1, 0));
    });

    test('drag drop snaps to the nearest cell and is kept inside', () {
      expect(dropTarget(const GridRect(0, 0, 3, 2), const Offset(130, 40), 50, 12, 8), (3, 1));
      expect(dropTarget(const GridRect(0, 0, 3, 2), const Offset(5000, 5000), 50, 12, 8), (9, 6));
    });
  });

  group('validation', () {
    test('an empty layout and a tidy layout are valid', () {
      expect(validate(booth, types, []), isEmpty);
      expect(validate(booth, types, [item(1, 1, 0, 0), item(2, 2, 6, 0)]), isEmpty);
    });

    test('OVERLAP marks both items', () {
      final issues = validate(booth, types, [item(1, 1, 0, 0), item(2, 1, 2, 1)]);
      expect(issues.single.type, IssueType.overlap);
      expect(issues.single.itemIds, {1, 2});
      expect(issues.single.message, 'Table #1 overlaps Table #2');
    });

    test('BLOCKED_ENTRANCE marks the item and the zone', () {
      final issues = validate(booth, types, [item(1, 1, 4, 6)]);
      expect(issues.single.type, IssueType.blockedEntrance);
      expect(issues.single.area, const GridRect(5, 6, 2, 2));
      expect(issues.single.message, 'Table #1 blocks the entrance');
    });

    test('OUT_OF_BOUNDS when part of the item is outside', () {
      final issues = validate(booth, types, [item(1, 1, 10, 0)]);
      expect(issues.single.type, IssueType.outOfBounds);
    });

    test('OVER_STOCK marks the items placed last', () {
      final issues = validate(booth, types, [item(1, 2, 0, 0), item(2, 2, 2, 0), item(3, 2, 4, 0)]);
      final over = issues.where((i) => i.type == IssueType.overStock).single;
      expect(over.itemIds, {3});
      expect(over.message, 'Chair: 3 placed, only 2 available');
    });

    test('item names replace the automatic label', () {
      final issues = validate(booth, types, [item(1, 1, 4, 6).copyWith(note: 'Info desk')]);
      expect(issues.single.message, 'Info desk blocks the entrance');
    });
  });

  group('warnings', () {
    test('narrow aisle between two items facing each other', () {
      // tables at x 0–2 and x 4–6 on the same rows: 1 cell = 50 cm gap
      final w = layoutWarnings(booth, types, [item(1, 1, 0, 0), item(2, 1, 4, 0)]);
      expect(w.single.type, IssueType.narrowAisle);
      expect(w.single.isWarning, isTrue);
      expect(w.single.message, 'Narrow aisle (50 cm) between Table #1 and Table #2');
    });

    test('a wide gap is fine and the aisle width is configurable', () {
      expect(layoutWarnings(booth, types, [item(1, 1, 0, 0), item(2, 1, 5, 0)]), isEmpty);
      expect(layoutWarnings(booth, types, [item(1, 1, 0, 0), item(2, 1, 4, 0)], minAisleCm: 50), isEmpty);
    });

    test('unreachable item boxed in by others', () {
      // chair in the top-left corner, walled in by a table to its right and below
      final items = [item(1, 2, 0, 0), item(2, 1, 1, 0, rotation: 90), item(3, 1, 0, 1)];
      final w = layoutWarnings(booth, types, items).where((i) => i.type == IssueType.unreachable);
      expect(w.map((i) => i.itemIds.single), contains(1));
    });

    test('warnings do not count as errors', () {
      final all = [...validate(booth, types, [item(1, 1, 0, 0), item(2, 1, 4, 0)]),
        ...layoutWarnings(booth, types, [item(1, 1, 0, 0), item(2, 1, 4, 0)])];
      expect(all.errors, isEmpty);
      expect(all.warnings, hasLength(1));
    });
  });

  group('checklist', () {
    test('required follows the layout, installed is kept, remaining recalculated', () {
      final three = [item(1, 1, 0, 0), item(2, 1, 4, 0), item(3, 1, 8, 0)];
      var row = buildChecklist(types, three, {1: 2}).single;
      expect((row.required, row.installed, row.remaining, row.surplus), (3, 2, 1, 0));
      final four = [...three, item(4, 1, 0, 3)];
      row = buildChecklist(types, four, {1: 2}).single;
      expect((row.required, row.installed, row.remaining, row.surplus), (4, 2, 2, 0));
    });

    test('surplus when items were removed after installing', () {
      final row = buildChecklist(types, [item(1, 1, 0, 0)], {1: 3}).single;
      expect((row.required, row.remaining, row.surplus), (1, 0, 2));
    });

    test('types neither placed nor installed are left out', () {
      expect(buildChecklist(types, [], {}), isEmpty);
    });

    test('remaining stock goes negative when over-placed', () {
      expect(remainingStock(types, [item(1, 2, 0, 0), item(2, 2, 1, 0), item(3, 2, 2, 0)])[2], -1);
    });
  });

  group('cost, versions, undo', () {
    test('layout cost and money format', () {
      expect(layoutCost(types, [item(1, 1, 0, 0), item(2, 2, 5, 0), item(3, 2, 7, 0)]), 35);
      expect(formatMoney(1250), r'$1,250');
      expect(formatMoney(-1234567), r'-$1,234,567');
      expect(formatMoney(0), r'$0');
    });

    test('snapshot survives encode / decode', () {
      final snap = LayoutSnapshot(booth, [item(7, 1, 2, 3, rotation: 90).copyWith(locked: true, note: 'Desk')]);
      final back = LayoutSnapshot.decode(snap.encode());
      expect(back.booth.sameSetupAs(booth), isTrue);
      expect(back.booth.name, 'Test');
      final i = back.items.single;
      expect((i.id, i.x, i.y, i.rotation, i.locked, i.note), (7, 2, 3, 90, true, 'Desk'));
    });

    test('diff counts type changes, moves and booth changes', () {
      final before = LayoutSnapshot(booth, [item(1, 1, 0, 0), item(2, 2, 5, 0)]);
      final after = LayoutSnapshot(booth.copyWith(widthCm: 700), [item(1, 1, 1, 0), item(3, 1, 4, 4)]);
      final d = diffLayouts(before, after, types);
      expect(d.changes.map((c) => (c.name, c.before, c.after)), [('Table', 1, 2), ('Chair', 1, 0)]);
      expect(d.moved, 1);
      expect(d.boothChanged, isTrue);
      expect(diffLayouts(before, before, types).isSame, isTrue);
    });

    test('undo / redo walk back and forth; a new change clears redo', () {
      final h = UndoHistory(limit: 2);
      final a = [item(1, 1, 0, 0)], b = [item(1, 1, 1, 0)], c = [item(1, 1, 2, 0)];
      h.record(a);
      expect(h.undo(b)!.single.x, 0);
      expect(h.redo(a)!.single.x, 1);
      h.record(b);
      expect(h.canRedo, isFalse);
      h.record(c);
      h.record(c); // limit 2: the oldest is dropped
      expect(h.undo(c), isNotNull);
      expect(h.undo(c), isNotNull);
      expect(h.undo(c), isNull);
    });
  });
}
