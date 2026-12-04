import 'dart:io';

import 'package:exhibition_booth_layout_designer/data/booth_repository.dart';
import 'package:exhibition_booth_layout_designer/domain/model.dart';
import 'package:exhibition_booth_layout_designer/domain/validation.dart';
import 'package:exhibition_booth_layout_designer/state/booth_controller.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:path/path.dart' as p;
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

const newBooth = Booth(
  name: 'Hall A',
  widthCm: 600,
  depthCm: 400,
  gridCm: 50,
  entranceSide: EntranceSide.bottom,
  entranceOffset: 5,
  entranceWidth: 2,
  clearDepth: 2,
);

void main() {
  sqfliteFfiInit();
  late Directory dir;
  late String path;

  setUp(() async {
    dir = await Directory.systemTemp.createTemp('booth_test');
    path = p.join(dir.path, 'booth.db');
  });

  tearDown(() async {
    await dir.delete(recursive: true);
  });

  Future<BoothRepository> open() async => BoothRepository(await openAppDatabase(databaseFactoryFfi, path));

  test('a new booth gets the default catalog', () async {
    final repo = await open();
    final id = await repo.createBooth(newBooth);
    final types = await repo.types(id);
    expect(types.map((t) => t.name), ['Table', 'Chair', 'Display board', 'Screen', 'Counter']);
    await repo.close();
  });

  test('layout, progress and versions survive closing and reopening the database', () async {
    var repo = await open();
    final id = await repo.createBooth(newBooth);
    final table = (await repo.types(id)).first;
    final itemId = await repo.addItem(PlacedItem(boothId: id, typeId: table.id, x: 2, y: 1, rotation: 90, note: 'Desk'));
    await repo.setInstalled(id, table.id, 1);
    await repo.saveVersion(id, 'First', 1000);
    await repo.close();

    repo = await open(); // "restart the app"
    final items = await repo.items(id);
    expect(items.single.id, itemId);
    expect((items.single.x, items.single.y, items.single.rotation, items.single.note), (2, 1, 90, 'Desk'));
    expect(await repo.installed(id), {table.id: 1});
    expect((await repo.versions(id)).single.label, 'First');
    await repo.close();
  });

  test('restoring a version replaces the layout but keeps install progress', () async {
    final repo = await open();
    final id = await repo.createBooth(newBooth);
    final table = (await repo.types(id)).first;
    final first = await repo.addItem(PlacedItem(boothId: id, typeId: table.id, x: 0, y: 0));
    await repo.saveVersion(id, 'One table', 1);
    await repo.updateItem((await repo.items(id)).single.copyWith(x: 6));
    await repo.addItem(PlacedItem(boothId: id, typeId: table.id, x: 0, y: 3));
    await repo.setInstalled(id, table.id, 2);

    final version = (await repo.versions(id)).single;
    await repo.restoreVersion(version.id);
    final items = await repo.items(id);
    expect(items.single.id, first);
    expect(items.single.x, 0);
    expect(await repo.installed(id), {table.id: 2});
    await repo.close();
  });

  test('deleting a booth removes everything that belongs to it', () async {
    final repo = await open();
    final id = await repo.createBooth(newBooth);
    final table = (await repo.types(id)).first;
    await repo.addItem(PlacedItem(boothId: id, typeId: table.id, x: 0, y: 0));
    await repo.deleteBooth(id);
    expect(await repo.booths(), isEmpty);
    expect(await repo.items(id), isEmpty);
    expect(await repo.types(id), isEmpty);
    await repo.close();
  });

  test('controller: blocked entrance, fix it, then add a table after setup started (essay scenarios)', () async {
    final repo = await open();
    final id = await repo.createBooth(newBooth);
    final c = BoothController(repo, id);
    Future<void> settle() async {
      await c.reload();
    }

    await settle();
    final table = c.state.types.first;

    // Scenario 1: a table in the entrance zone is an error; moving it away fixes it.
    final tableId = (await c.addItem(table.id))!;
    await c.moveItem(tableId, 4, 6);
    await settle();
    expect(c.state.issues.errors.single.message, 'Table #1 blocks the entrance');
    await c.moveItem(tableId, 0, 0);
    await settle();
    expect(c.state.issues.errors, isEmpty);

    // Scenario 2: 3 tables, 2 installed, then a 4th is added.
    await c.addItem(table.id);
    await c.addItem(table.id);
    await c.setInstalled(table.id, 2);
    await settle();
    var row = c.state.checklist.single;
    expect((row.required, row.installed, row.remaining), (3, 2, 1));
    await c.addItem(table.id);
    await settle();
    row = c.state.checklist.single;
    expect((row.required, row.installed, row.remaining), (4, 2, 2));
    expect(c.state.stock[table.id], 0);

    // Undo the 4th table.
    await c.undo();
    await settle();
    expect(c.state.items, hasLength(3));
    expect(c.canRedo, isTrue);

    // Locked items cannot be moved or deleted.
    await c.setLocked(tableId, true);
    await c.removeItem(tableId);
    await settle();
    expect(c.state.item(tableId), isNotNull);

    c.dispose();
    await repo.close();
  });
}
