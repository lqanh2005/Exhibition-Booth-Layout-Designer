import 'package:exhibition_booth_layout_designer/app.dart';
import 'package:exhibition_booth_layout_designer/data/app_settings.dart';
import 'package:exhibition_booth_layout_designer/data/booth_repository.dart';
import 'package:exhibition_booth_layout_designer/domain/model.dart';
import 'package:exhibition_booth_layout_designer/ui/booth_painter.dart';
import 'package:flutter/material.dart';
import 'package:flutter_test/flutter_test.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite_common_ffi/sqflite_ffi.dart';

const hallB = Booth(
  name: 'Hall B',
  widthCm: 600,
  depthCm: 400,
  gridCm: 50,
  entranceSide: EntranceSide.bottom,
  entranceOffset: 5,
  entranceWidth: 2,
  clearDepth: 2,
);

/// Lets the database work (real async) and the UI catch up.
Future<void> settle(WidgetTester tester) async {
  for (var i = 0; i < 6; i++) {
    await tester.runAsync(() => Future<void>.delayed(const Duration(milliseconds: 30)));
    await tester.pump(const Duration(milliseconds: 100));
  }
}

/// Runs the whole app on a phone-sized screen with an in-memory database.
void main() {
  sqfliteFfiInit();

  late BoothRepository repo;
  late AppSettings settings;

  Future<void> start(WidgetTester tester, {Size size = const Size(400, 860)}) async {
    tester.view.physicalSize = size * 2;
    tester.view.devicePixelRatio = 2;
    addTearDown(tester.view.reset);
    SharedPreferences.setMockInitialValues({});
    await tester.runAsync(() async {
      repo = BoothRepository(await openAppDatabase(databaseFactoryFfi, inMemoryDatabasePath));
      settings = AppSettings(await SharedPreferences.getInstance());
    });
    await tester.pumpWidget(BoothApp(repo: repo, settings: settings));
    await settle(tester);
  }

  Future<void> tap(WidgetTester tester, Finder f) async {
    await tester.ensureVisible(f);
    await tester.pump();
    await tester.tap(f);
    await settle(tester);
  }

  testWidgets('create a booth, add equipment, open every screen', (tester) async {
    await start(tester);
    expect(find.text('No booths yet'), findsOneWidget);

    await tap(tester, find.byKey(const Key('addBooth')));
    expect(find.text('New booth'), findsWidgets);

    // invalid input is reported and blocks saving
    await tester.enterText(find.byKey(const Key('entranceOffset')), '20');
    await tester.pump();
    expect(find.text('Entrance runs past the booth side (12 cells)'), findsOneWidget);
    await tester.enterText(find.byKey(const Key('entranceOffset')), '5');
    await tester.enterText(find.byKey(const Key('boothName')), 'Hall A');
    await tester.pump();

    await tap(tester, find.byKey(const Key('saveBooth')));
    expect(find.text('Hall A'), findsWidgets);
    expect(find.text('Layout is valid'), findsOneWidget);

    await tap(tester, find.byKey(const Key('lib-Table')));

    // Scenario 1: drag the table (at cell 0,0) into the entrance zone (cells 5-6, rows 6-7), then back out.
    final board = find.byKey(const Key('layoutBoard'));
    // the board resizes when the issue panel opens, so measure it before each drag
    BoardGeometry geo() => BoardGeometry.compute(tester.getSize(board), 12, 8, 1, Offset.zero);
    Offset at(double cx, double cy) => tester.getTopLeft(board) + geo().origin + Offset(cx, cy) * geo().cell;
    await tester.dragFrom(at(1.5, 1), Offset(4, 6) * geo().cell);
    await settle(tester);
    expect(find.text('1 issue to fix'), findsOneWidget);
    expect(find.text('Table #1 blocks the entrance'), findsOneWidget);
    await tester.dragFrom(at(5.5, 7), Offset(-4, -6) * geo().cell);
    await settle(tester);
    expect(find.text('Layout is valid'), findsOneWidget);

    await tap(tester, find.byKey(const Key('lib-Chair')));
    expect(find.text('2 items'), findsWidgets);

    await tap(tester, find.byKey(const Key('openChecklist')));
    expect(find.text('Setup checklist'), findsOneWidget);
    await tap(tester, find.byKey(const Key('inc-1')));
    expect(find.text('1 / 1 installed'), findsOneWidget);
    await tester.pageBack();
    await settle(tester);

    for (final screen in ['Equipment catalog', 'Versions', 'Booth setup']) {
      await tap(tester, find.byKey(const Key('editorMenu')));
      await tap(tester, find.text(screen).last);
      expect(tester.takeException(), isNull);
      await tester.pageBack();
      await settle(tester);
    }

    await tester.pageBack();
    await settle(tester);
    expect(find.text('Your booths'), findsOneWidget);
    expect(find.text('Last opened'), findsOneWidget);

    await tester.runAsync(repo.close);
  });

  testWidgets('installer role sees the layout read-only', (tester) async {
    await start(tester);
    await tester.runAsync(() async {
      await repo.createBooth(hallB);
      await settings.setRole(UserRole.installer);
    });
    await settle(tester);
    expect(find.byKey(const Key('addBooth')), findsNothing);
    await tap(tester, find.text('Hall B'));
    expect(find.byKey(const Key('lib-Table')), findsNothing);
    expect(find.textContaining('Read-only'), findsOneWidget);
    await tester.runAsync(repo.close);
  });

  testWidgets('wide screen editor layout has no overflow', (tester) async {
    await start(tester, size: const Size(1200, 800));
    late int id;
    await tester.runAsync(() async => id = await repo.createBooth(hallB));
    await settle(tester);
    await tap(tester, find.text('Hall B'));
    expect(find.text('In this layout'), findsNothing);
    expect(find.text('Layout is valid'), findsOneWidget);
    expect(id, greaterThan(0));
    await tester.runAsync(repo.close);
  });
}
