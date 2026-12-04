import 'dart:math' as math;

import 'package:flutter/gestures.dart';
import 'package:flutter/material.dart';

import '../../domain/geometry.dart';
import '../../domain/model.dart';
import '../../domain/validation.dart';
import '../booth_painter.dart';
import '../theme.dart';

const minZoom = 1.0;
const maxZoom = 4.0;
const zoomStep = 1.25;

double clampZoom(double z) => z.clamp(minZoom, maxZoom);

/// Where a dragged item lands: snapped to the nearest cell and kept inside the booth,
/// so a drag can never lose an item off the floor.
(int, int) dropTarget(GridRect r, Offset total, double cell, int cols, int rows) {
  final x = r.x + (total.dx / cell).round();
  final y = r.y + (total.dy / cell).round();
  return (x.clamp(0, math.max(0, cols - r.w)), y.clamp(0, math.max(0, rows - r.h)));
}

enum _Gesture { none, drag, pan, zoom }

/// The interactive booth floor: tap to select, drag an item to move it (snaps to the grid),
/// drag the empty floor to pan, pinch (or the mouse wheel) to zoom.
class LayoutBoard extends StatefulWidget {
  const LayoutBoard({
    super.key,
    required this.booth,
    required this.types,
    required this.items,
    required this.issues,
    required this.labels,
    required this.selectedId,
    required this.editable,
    required this.showLabels,
    required this.zoom,
    required this.onZoom,
    required this.onSelect,
    required this.onMove,
  });

  final Booth booth;
  final List<EquipmentType> types;
  final List<PlacedItem> items;
  final List<Issue> issues;
  final Map<int, String> labels;
  final int? selectedId;
  final bool editable;
  final bool showLabels;
  final double zoom;
  final ValueChanged<double> onZoom;
  final ValueChanged<int?> onSelect;
  final void Function(int id, int x, int y) onMove;

  @override
  State<LayoutBoard> createState() => _LayoutBoardState();
}

class _LayoutBoardState extends State<LayoutBoard> {
  Offset _pan = Offset.zero;
  _Gesture _mode = _Gesture.none;
  int? _dragId;
  GridRect? _dragStart;
  Offset _dragTotal = Offset.zero;
  double _zoomAtStart = 1;

  /// Where the finger first touched: drags are measured from here, so the item does not lag
  /// behind the finger by the touch slop the recognizer waits for before it starts.
  Offset? _downPos;
  Size _size = Size.zero;

  int get _cols => math.max(widget.booth.cols, 1);
  int get _rows => math.max(widget.booth.rows, 1);

  BoardGeometry get _geometry => BoardGeometry.compute(_size, _cols, _rows, widget.zoom, _pan);

  /// The top-most item under a view position.
  PlacedItem? _hit(Offset pos) {
    final c = _geometry.toCell(pos);
    final byId = {for (final t in widget.types) t.id: t};
    for (final item in widget.items.reversed) {
      final t = byId[item.typeId];
      if (t == null) continue;
      final r = itemRect(item, t, widget.booth.gridCm);
      if (c.dx >= r.x && c.dx < r.x + r.w && c.dy >= r.y && c.dy < r.y + r.h) return item;
    }
    return null;
  }

  GridRect? _rectOf(int id) {
    final item = widget.items.where((i) => i.id == id).firstOrNull;
    final t = item == null ? null : widget.types.where((t) => t.id == item.typeId).firstOrNull;
    return item == null || t == null ? null : itemRect(item, t, widget.booth.gridCm);
  }

  void _onStart(ScaleStartDetails d) {
    _zoomAtStart = widget.zoom;
    if (d.pointerCount >= 2) {
      _mode = _Gesture.zoom;
      return;
    }
    final hit = _hit(_downPos ?? d.localFocalPoint);
    if (hit != null) {
      widget.onSelect(hit.id);
      if (widget.editable && !hit.locked) {
        setState(() {
          _mode = _Gesture.drag;
          _dragId = hit.id;
          _dragStart = _rectOf(hit.id);
          _dragTotal = Offset.zero;
        });
        return;
      }
    }
    _mode = _Gesture.pan;
  }

  void _onUpdate(ScaleUpdateDetails d) {
    if (d.pointerCount >= 2) {
      if (_mode == _Gesture.drag) setState(() => _dragId = null);
      _mode = _Gesture.zoom;
      widget.onZoom(clampZoom(_zoomAtStart * d.scale));
      return;
    }
    switch (_mode) {
      case _Gesture.drag:
        setState(() => _dragTotal = _downPos == null ? _dragTotal + d.focalPointDelta : d.localFocalPoint - _downPos!);
      case _Gesture.pan:
        setState(() => _pan = BoardGeometry.clampPan(_size, _cols, _rows, widget.zoom, _pan + d.focalPointDelta));
      case _Gesture.zoom:
      case _Gesture.none:
        break;
    }
  }

  void _onEnd(ScaleEndDetails d) {
    final id = _dragId;
    final start = _dragStart;
    if (_mode == _Gesture.drag && id != null && start != null) {
      final (x, y) = dropTarget(start, _dragTotal, _geometry.cell, _cols, _rows);
      if (x != start.x || y != start.y) widget.onMove(id, x, y);
    }
    setState(() {
      _mode = _Gesture.none;
      _dragId = null;
      _dragStart = null;
    });
  }

  @override
  Widget build(BuildContext context) {
    GridRect? ghost;
    if (_dragId != null && _dragStart != null && _size != Size.zero) {
      final (x, y) = dropTarget(_dragStart!, _dragTotal, _geometry.cell, _cols, _rows);
      ghost = GridRect(x, y, _dragStart!.w, _dragStart!.h);
    }
    return LayoutBuilder(builder: (context, box) {
      _size = box.biggest;
      return Listener(
        onPointerDown: (e) => _downPos = e.localPosition,
        // mouse wheel zoom, for running on a desktop during development
        onPointerSignal: (e) {
          if (e is PointerScrollEvent) {
            widget.onZoom(clampZoom(e.scrollDelta.dy < 0 ? widget.zoom * zoomStep : widget.zoom / zoomStep));
          }
        },
        child: GestureDetector(
          key: const Key('layoutBoard'),
          behavior: HitTestBehavior.opaque,
          onTapUp: (d) => widget.onSelect(_hit(d.localPosition)?.id),
          onScaleStart: _onStart,
          onScaleUpdate: _onUpdate,
          onScaleEnd: _onEnd,
          child: CustomPaint(
            size: box.biggest,
            painter: BoothPainter(
              booth: widget.booth,
              types: widget.types,
              items: widget.items,
              issues: widget.issues,
              labels: widget.labels,
              selectedId: widget.selectedId,
              dragId: _dragId,
              dragTarget: ghost,
              zoom: widget.zoom,
              pan: _pan,
              showLabels: widget.showLabels,
            ),
          ),
        ),
      );
    });
  }
}

/// Floating + / − / fit control with the current zoom level.
class ZoomControls extends StatelessWidget {
  const ZoomControls({super.key, required this.zoom, required this.onZoom});

  final double zoom;
  final ValueChanged<double> onZoom;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.white,
      elevation: 4,
      borderRadius: BorderRadius.circular(16),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        IconButton(
          tooltip: 'Zoom in',
          onPressed: zoom < maxZoom ? () => onZoom(clampZoom(zoom * zoomStep)) : null,
          icon: const Icon(Icons.add, color: Palette.primary),
        ),
        Text('${(zoom * 100).round()}%', style: const TextStyle(fontSize: 11, fontWeight: FontWeight.bold, color: Palette.primary)),
        IconButton(
          tooltip: 'Zoom out',
          onPressed: zoom > minZoom ? () => onZoom(clampZoom(zoom / zoomStep)) : null,
          icon: const Icon(Icons.remove, color: Palette.primary),
        ),
        IconButton(
          tooltip: 'Fit to screen',
          onPressed: zoom != 1 ? () => onZoom(1) : null,
          icon: const Icon(Icons.fit_screen, color: Palette.primary),
        ),
      ]),
    );
  }
}
