import 'dart:math' as math;

import 'package:flutter/material.dart';

import '../domain/geometry.dart';
import '../domain/model.dart';
import '../domain/validation.dart';
import 'theme.dart';

/// Where the booth floor sits inside a view: the top-left corner and the size of one cell, in pixels.
class BoardGeometry {
  const BoardGeometry(this.origin, this.cell);

  final Offset origin;
  final double cell;

  /// Base cell size that fits [cols] × [rows] into [size].
  static double fitCell(Size size, int cols, int rows) =>
      math.min(size.width / math.max(cols, 1), size.height / math.max(rows, 1));

  /// Centred floor at [zoom] (1 = fit) and pan offset [pan]; pan is clamped so the floor stays in view.
  static BoardGeometry compute(Size view, int cols, int rows, double zoom, Offset pan) {
    const margin = 4.0; // room for the walls, which are drawn centred on the floor's edge
    final inner = Size(math.max(view.width - 2 * margin, 1), math.max(view.height - 2 * margin, 1));
    final cell = fitCell(inner, cols, rows) * zoom;
    final w = cols * cell;
    final h = rows * cell;
    double axis(double viewLen, double len, double p) =>
        margin + (len <= viewLen ? (viewLen - len) / 2 : p.clamp(viewLen - len, 0.0));
    return BoardGeometry(Offset(axis(inner.width, w, pan.dx), axis(inner.height, h, pan.dy)), cell);
  }

  /// The pan offset clamped to what [compute] would actually use.
  static Offset clampPan(Size view, int cols, int rows, double zoom, Offset pan) {
    final g = compute(view, cols, rows, zoom, pan);
    return g.origin - const Offset(4, 4);
  }

  /// Fractional cell under a view position.
  Offset toCell(Offset pos) => (pos - origin) / cell;
}

/// Draws the booth floor, entrance zone and items. Used by the editor and by every thumbnail.
class BoothPainter extends CustomPainter {
  BoothPainter({
    required this.booth,
    required this.types,
    required this.items,
    this.issues = const [],
    this.labels = const {},
    this.selectedId,
    this.dragId,
    this.dragTarget,
    this.zoom = 1,
    this.pan = Offset.zero,
    this.showLabels = false,
    this.showEntranceText = true,
  });

  final Booth booth;
  final List<EquipmentType> types;
  final List<PlacedItem> items;
  final List<Issue> issues;
  final Map<int, String> labels;
  final int? selectedId;
  final int? dragId;
  final GridRect? dragTarget;
  final double zoom;
  final Offset pan;
  final bool showLabels;
  final bool showEntranceText;

  @override
  void paint(Canvas canvas, Size size) {
    final cols = math.max(booth.cols, 1);
    final rows = math.max(booth.rows, 1);
    final g = BoardGeometry.compute(size, cols, rows, zoom, pan);
    final cell = g.cell;
    canvas.save();
    canvas.clipRect(Offset.zero & size);
    canvas.translate(g.origin.dx, g.origin.dy);

    final hasEntrance = booth.entranceWidth > 0 && booth.clearDepth > 0;
    final zone = hasEntrance ? entranceZone(booth) : null;
    _drawFloor(canvas, cols, rows, cell, zone);
    if (zone != null) {
      _drawEntrance(canvas, zone, cell, issues.any((i) => i.type == IssueType.blockedEntrance));
    }

    final byId = {for (final t in types) t.id: t};
    final errorIds = {for (final i in issues.where((i) => !i.isWarning)) ...i.itemIds};
    final warnIds = {for (final i in issues.where((i) => i.isWarning)) ...i.itemIds}.difference(errorIds);
    final primary = Palette.primary;

    for (final item in items) {
      final t = byId[item.typeId];
      if (t == null) continue;
      final r = itemRect(item, t, booth.gridCm);
      final border = errorIds.contains(item.id)
          ? Palette.error
          : item.id == selectedId
              ? primary
              : warnIds.contains(item.id)
                  ? Palette.amber
                  : null;
      final thick = item.id == selectedId || errorIds.contains(item.id);
      _drawItem(canvas, r, cell, t, alpha: item.id == dragId ? 0.35 : 1, border: border, borderWidth: thick ? 4 : 2.5);
      if (showLabels && r.h * cell >= 56 && r.w * cell >= 44) {
        _drawText(canvas, labels[item.id] ?? t.name,
            maxWidth: r.w * cell - 8,
            size: (cell * 0.2).clamp(8.0, 12.0),
            color: Colors.white,
            center: Offset((r.x + r.w / 2) * cell, (r.y + r.h) * cell - cell * 0.28));
      }
      if (item.locked) {
        final bs = (cell * 0.42).clamp(14.0, 24.0);
        final c = Offset((r.x + r.w) * cell - bs * 0.75, r.y * cell + bs * 0.75);
        canvas.drawCircle(c, bs / 2, Paint()..color = Palette.ink.withValues(alpha: 0.85));
        _drawIcon(canvas, Icons.lock, c, bs * 0.62, const Color(0xFFFFD54F));
      }
    }

    // selection: corner handles and a size tag, like a design tool
    final sel = items.where((i) => i.id == selectedId).firstOrNull;
    final selType = sel == null ? null : byId[sel.typeId];
    if (sel != null && selType != null && dragId == null) {
      final r = itemRect(sel, selType, booth.gridCm);
      final l = r.x * cell, t = r.y * cell, rr = (r.x + r.w) * cell, b = (r.y + r.h) * cell;
      final hs = (cell * 0.16).clamp(6.0, 11.0);
      for (final c in [Offset(l, t), Offset(rr, t), Offset(l, b), Offset(rr, b)]) {
        final rect = Rect.fromCenter(center: c, width: hs, height: hs);
        canvas.drawRect(rect, Paint()..color = Colors.white);
        canvas.drawRect(rect, Paint()..color = primary..style = PaintingStyle.stroke..strokeWidth = 2);
      }
      final rot = sel.rotation == 90 || sel.rotation == 270;
      final tag = '${rot ? selType.depthCm : selType.widthCm}×${rot ? selType.widthCm : selType.depthCm} cm';
      final tp = _layout(tag, 10, Colors.white, FontWeight.bold);
      const pad = 5.0;
      final tw = tp.width + 2 * pad, th = tp.height + 2 * pad;
      final tx = ((l + rr) / 2 - tw / 2).clamp(0.0, math.max(0.0, cols * cell - tw)).toDouble();
      final double ty = t - th - 6 >= 0 ? t - th - 6 : math.min(b + 6, rows * cell - th);
      canvas.drawRRect(RRect.fromRectAndRadius(Rect.fromLTWH(tx, ty, tw, th), Radius.circular(th / 2)), Paint()..color = primary);
      tp.paint(canvas, Offset(tx + pad, ty + pad));
    }

    // drag ghost at the snapped drop cell
    if (dragId != null && dragTarget != null) {
      final item = items.where((i) => i.id == dragId).firstOrNull;
      final t = item == null ? null : byId[item.typeId];
      if (t != null) _drawItem(canvas, dragTarget!, cell, t, alpha: 0.75, border: primary, borderWidth: 3.5);
    }
    canvas.restore();
  }

  /// Warm floor, light grid lines and dark walls with a gap where the entrance is.
  void _drawFloor(Canvas canvas, int cols, int rows, double cell, GridRect? gap) {
    final w = cols * cell, h = rows * cell;
    canvas.drawRect(Rect.fromLTWH(0, 0, w, h), Paint()..color = Palette.floor);
    final line = Paint()
      ..color = Palette.floorLine
      ..strokeWidth = 1;
    for (var c = 1; c < cols; c++) {
      canvas.drawLine(Offset(c * cell, 0), Offset(c * cell, h), line);
    }
    for (var r = 1; r < rows; r++) {
      canvas.drawLine(Offset(0, r * cell), Offset(w, r * cell), line);
    }
    final wall = Paint()
      ..color = Palette.wall
      ..strokeWidth = (cell * 0.12).clamp(2.0, 8.0)
      ..strokeCap = StrokeCap.square;
    void hWall(double y, bool open) {
      if (open && gap != null) {
        canvas.drawLine(Offset(0, y), Offset(gap.x * cell, y), wall);
        canvas.drawLine(Offset((gap.x + gap.w) * cell, y), Offset(w, y), wall);
      } else {
        canvas.drawLine(Offset(0, y), Offset(w, y), wall);
      }
    }

    void vWall(double x, bool open) {
      if (open && gap != null) {
        canvas.drawLine(Offset(x, 0), Offset(x, gap.y * cell), wall);
        canvas.drawLine(Offset(x, (gap.y + gap.h) * cell), Offset(x, h), wall);
      } else {
        canvas.drawLine(Offset(x, 0), Offset(x, h), wall);
      }
    }

    final side = gap == null ? null : booth.entranceSide;
    hWall(0, side == EntranceSide.top);
    hWall(h, side == EntranceSide.bottom);
    vWall(0, side == EntranceSide.left);
    vWall(w, side == EntranceSide.right);
  }

  /// Red hatched keep-clear zone; solid red outline when something blocks it.
  void _drawEntrance(Canvas canvas, GridRect zone, double cell, bool blocked) {
    final rect = Rect.fromLTWH(zone.x * cell, zone.y * cell, zone.w * cell, zone.h * cell);
    final tint = blocked ? Palette.error : const Color(0xFFE57373);
    canvas.drawRect(rect, Paint()..color = tint.withValues(alpha: blocked ? 0.28 : 0.10));
    canvas.save();
    canvas.clipRect(rect);
    final hatch = Paint()
      ..color = tint.withValues(alpha: 0.35)
      ..strokeWidth = 1.5;
    for (var d = -rect.height; d < rect.width; d += math.max(cell / 2.5, 3)) {
      canvas.drawLine(Offset(rect.left + d, rect.bottom), Offset(rect.left + d + rect.height, rect.top), hatch);
    }
    canvas.restore();
    final outline = Paint()
      ..color = tint
      ..style = PaintingStyle.stroke
      ..strokeWidth = blocked ? 3 : 1.5;
    canvas.drawRect(rect, outline);
    if (showEntranceText && rect.width > 40 && rect.height > 18) {
      final tp = _layout('ENTRANCE', (cell * 0.22).clamp(8.0, 13.0), tint, FontWeight.bold, spacing: 1);
      if (tp.width < rect.width) tp.paint(canvas, rect.center - Offset(tp.width / 2, tp.height / 2));
    }
  }

  /// An item: soft shadow, rounded tile in its colour, white category icon.
  void _drawItem(Canvas canvas, GridRect r, double cell, EquipmentType t,
      {double alpha = 1, Color? border, double borderWidth = 3}) {
    final inset = cell * 0.07;
    final rect = Rect.fromLTWH(r.x * cell + inset, r.y * cell + inset, r.w * cell - 2 * inset, r.h * cell - 2 * inset);
    final rr = RRect.fromRectAndRadius(rect, Radius.circular(cell * 0.18));
    canvas.drawRRect(rr.shift(Offset(0, cell * 0.05)), Paint()..color = Colors.black.withValues(alpha: 0.10 * alpha));
    canvas.drawRRect(rr, Paint()..color = t.tint.withValues(alpha: alpha));
    if (border != null) {
      canvas.drawRRect(rr, Paint()..color = border..style = PaintingStyle.stroke..strokeWidth = borderWidth);
    }
    final s = math.min(math.min(rect.width, rect.height), cell * 0.9) * 0.62;
    if (s >= 4) _drawIcon(canvas, t.category.icon, rect.center, s, Colors.white.withValues(alpha: 0.95 * alpha));
  }

  void _drawIcon(Canvas canvas, IconData icon, Offset center, double size, Color color) {
    final tp = TextPainter(
      text: TextSpan(
        text: String.fromCharCode(icon.codePoint),
        style: TextStyle(fontSize: size, fontFamily: icon.fontFamily, package: icon.fontPackage, color: color),
      ),
      textDirection: TextDirection.ltr,
    )..layout();
    tp.paint(canvas, center - Offset(tp.width / 2, tp.height / 2));
  }

  void _drawText(Canvas canvas, String text,
      {required double maxWidth, required double size, required Color color, required Offset center}) {
    if (maxWidth <= 4) return;
    final tp = _layout(text, size, color, FontWeight.w500, maxWidth: maxWidth);
    tp.paint(canvas, center - Offset(tp.width / 2, tp.height / 2));
  }

  TextPainter _layout(String text, double size, Color color, FontWeight weight, {double spacing = 0, double? maxWidth}) {
    return TextPainter(
      text: TextSpan(text: text, style: TextStyle(fontSize: size, color: color, fontWeight: weight, letterSpacing: spacing)),
      textDirection: TextDirection.ltr,
      maxLines: 1,
      ellipsis: '…',
    )..layout(maxWidth: maxWidth ?? double.infinity);
  }

  @override
  bool shouldRepaint(BoothPainter old) => true;
}

/// Static thumbnail of a booth floor, entrance and (optionally) items, keeping the booth's aspect ratio.
class BoothThumbnail extends StatelessWidget {
  const BoothThumbnail({super.key, required this.booth, this.types = const [], this.items = const [], this.showEntranceText = false});

  final Booth booth;
  final List<EquipmentType> types;
  final List<PlacedItem> items;
  final bool showEntranceText;

  @override
  Widget build(BuildContext context) {
    final ratio = math.max(booth.cols, 1) / math.max(booth.rows, 1);
    return AspectRatio(
      aspectRatio: ratio,
      child: CustomPaint(
        painter: BoothPainter(booth: booth, types: types, items: items, showEntranceText: showEntranceText),
      ),
    );
  }
}
