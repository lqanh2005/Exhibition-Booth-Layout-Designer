import 'dart:async';

import 'package:flutter/foundation.dart';

import '../data/booth_repository.dart';
import '../domain/geometry.dart';
import '../domain/model.dart';
import '../domain/planning.dart';
import '../domain/validation.dart';

/// Everything the screens of one booth show, recomputed from the database after every change.
class BoothState {
  const BoothState({
    this.loaded = false,
    this.booth,
    this.types = const [],
    this.items = const [],
    this.issues = const [],
    this.stock = const {},
    this.checklist = const [],
    this.versions = const [],
    this.labels = const {},
  });

  final bool loaded;
  final Booth? booth;
  final List<EquipmentType> types;
  final List<PlacedItem> items;

  /// Errors first, then warnings.
  final List<Issue> issues;

  /// typeId → available − placed.
  final Map<int, int> stock;
  final List<ChecklistRow> checklist;
  final List<LayoutVersion> versions;

  /// itemId → "Table #1" or the item's own name.
  final Map<int, String> labels;

  EquipmentType? typeOf(PlacedItem i) {
    for (final t in types) {
      if (t.id == i.typeId) return t;
    }
    return null;
  }

  PlacedItem? item(int? id) {
    if (id == null) return null;
    for (final i in items) {
      if (i.id == id) return i;
    }
    return null;
  }
}

/// State and actions of one booth, shared by its editor, catalog, checklist and versions screens.
class BoothController extends ChangeNotifier {
  BoothController(this.repo, this.boothId, {int Function()? minAisleCm}) : _minAisleCm = minAisleCm ?? (() => defaultMinAisleCm) {
    _sub = repo.changes.listen((_) => reload());
    reload();
  }

  final BoothRepository repo;
  final int boothId;
  final int Function() _minAisleCm;
  late final StreamSubscription<void> _sub;

  BoothState _state = const BoothState();
  BoothState get state => _state;

  String? _error;

  /// Last failed action, shown once by the UI and then cleared.
  String? takeError() {
    final e = _error;
    _error = null;
    return e;
  }

  final _history = UndoHistory();
  bool get canUndo => _history.canUndo;
  bool get canRedo => _history.canRedo;

  bool _disposed = false;
  int _loadSeq = 0;

  Future<void> reload() async {
    final seq = ++_loadSeq;
    try {
      final booth = await repo.booth(boothId);
      final types = await repo.types(boothId);
      final items = await repo.items(boothId);
      final installed = await repo.installed(boothId);
      final versions = await repo.versions(boothId);
      if (_disposed || seq != _loadSeq) return; // a newer load has started
      _state = BoothState(
        loaded: true,
        booth: booth,
        types: types,
        items: items,
        issues: booth == null
            ? const []
            : [...validate(booth, types, items), ...layoutWarnings(booth, types, items, minAisleCm: _minAisleCm())],
        stock: remainingStock(types, items),
        checklist: buildChecklist(types, items, installed),
        versions: versions,
        labels: itemLabels(types, items),
      );
      notifyListeners();
    } catch (e) {
      if (_disposed) return;
      _error = 'Could not load the booth. $e';
      _state = BoothState(loaded: true, booth: _state.booth, types: _state.types, items: _state.items);
      notifyListeners();
    }
  }

  // ---- writes: one at a time, so a fast double tap never races itself ----

  Future<void> _queue = Future.value();

  Future<T?> _write<T>(String failure, Future<T> Function() block) {
    final done = Completer<T?>();
    _queue = _queue.then((_) async {
      try {
        done.complete(await block());
      } catch (e) {
        _error = '$failure. $e';
        if (!_disposed) notifyListeners();
        done.complete(null);
      }
    });
    return done.future;
  }

  /// Records the layout as stored right now so the next change can be undone.
  Future<void> _recordUndo() async => _history.record(await repo.items(boothId));

  Future<PlacedItem?> _current(int id) async {
    for (final i in await repo.items(boothId)) {
      if (i.id == id) return i;
    }
    return null;
  }

  Future<void> undo() => _write('Could not undo', () async {
        final prev = _history.undo(await repo.items(boothId));
        if (prev != null) await repo.replaceItems(boothId, prev);
      });

  Future<void> redo() => _write('Could not redo', () async {
        final next = _history.redo(await repo.items(boothId));
        if (next != null) await repo.replaceItems(boothId, next);
      });

  Future<void> updateBooth(Booth b) => _write('Could not save the booth', () => repo.updateBooth(b.copyWith(id: boothId)));

  Future<void> saveType(EquipmentType t) =>
      _write('Could not save the equipment', () => repo.saveType(t.copyWith(boothId: boothId)));

  Future<void> deleteType(int id) => _write('Could not delete the equipment', () => repo.deleteType(id));

  /// Adds an item of [typeId] at the first free cell; returns its id.
  Future<int?> addItem(int typeId) => _write<int?>('Could not add the item', () async {
        final booth = await repo.booth(boothId);
        final types = await repo.types(boothId);
        final type = types.where((t) => t.id == typeId).firstOrNull;
        if (booth == null || type == null) return null;
        final items = await repo.items(boothId);
        final (x, y) = firstFreeCell(booth, {for (final t in types) t.id: t}, items, type);
        _history.record(items);
        return repo.addItem(PlacedItem(boothId: boothId, typeId: typeId, x: x, y: y));
      });

  Future<void> moveItem(int id, int x, int y) => _write('Could not move the item', () async {
        final item = await _current(id);
        if (item == null || item.locked) return;
        await _recordUndo();
        await repo.updateItem(item.copyWith(x: x, y: y));
      });

  Future<void> rotateItem(int id) => _write('Could not rotate the item', () async {
        final item = await _current(id);
        if (item == null || item.locked) return;
        await _recordUndo();
        await repo.updateItem(item.copyWith(rotation: nextRotation(item.rotation)));
      });

  Future<void> removeItem(int id) => _write('Could not delete the item', () async {
        final item = await _current(id);
        if (item == null || item.locked) return;
        await _recordUndo();
        await repo.removeItem(id);
      });

  /// Moves an item that ended up outside the booth (e.g. after shrinking it) to the first free cell, unrotated.
  Future<void> moveInside(int id) => _write('Could not move the item', () async {
        final booth = await repo.booth(boothId);
        final types = await repo.types(boothId);
        final items = await repo.items(boothId);
        final item = items.where((i) => i.id == id).firstOrNull;
        final type = item == null ? null : types.where((t) => t.id == item.typeId).firstOrNull;
        if (booth == null || item == null || type == null) return;
        final (x, y) = firstFreeCell(booth, {for (final t in types) t.id: t}, items.where((i) => i.id != id).toList(), type);
        _history.record(items);
        await repo.updateItem(item.copyWith(x: x, y: y, rotation: 0));
      });

  /// Copies an item (type, rotation, name) to the first free cell; returns the new id.
  Future<int?> duplicateItem(int id) => _write<int?>('Could not duplicate the item', () async {
        final booth = await repo.booth(boothId);
        final types = await repo.types(boothId);
        final items = await repo.items(boothId);
        final source = items.where((i) => i.id == id).firstOrNull;
        final type = source == null ? null : types.where((t) => t.id == source.typeId).firstOrNull;
        if (booth == null || source == null || type == null) return null;
        final (x, y) = firstFreeCell(booth, {for (final t in types) t.id: t}, items, type, rotation: source.rotation);
        _history.record(items);
        return repo.addItem(PlacedItem(boothId: boothId, typeId: source.typeId, x: x, y: y, rotation: source.rotation, note: source.note));
      });

  Future<void> setLocked(int id, bool locked) => _write('Could not change the lock', () async {
        final item = await _current(id);
        if (item == null) return;
        await _recordUndo();
        await repo.updateItem(item.copyWith(locked: locked));
      });

  Future<void> setNote(int id, String note) => _write('Could not rename the item', () async {
        final item = await _current(id);
        if (item == null) return;
        final clean = note.trim();
        await _recordUndo();
        await repo.updateItem(item.copyWith(note: clean.length > 40 ? clean.substring(0, 40) : clean));
      });

  Future<void> setInstalled(int typeId, int qty) =>
      _write('Could not save the progress', () => repo.setInstalled(boothId, typeId, qty));

  Future<void> saveVersion(String label) => _write(
      'Could not save the version', () => repo.saveVersion(boothId, label, DateTime.now().millisecondsSinceEpoch));

  Future<void> restoreVersion(int versionId) => _write('Could not restore this version', () async {
        await _recordUndo();
        await repo.restoreVersion(versionId);
      });

  @override
  void dispose() {
    _disposed = true;
    _sub.cancel();
    super.dispose();
  }
}
