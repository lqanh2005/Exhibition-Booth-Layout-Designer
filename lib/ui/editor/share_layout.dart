import 'dart:io';
import 'dart:math' as math;
import 'dart:ui' as ui;

import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:share_plus/share_plus.dart';

import '../../domain/planning.dart';
import '../../domain/validation.dart';
import '../../state/booth_controller.dart';
import '../booth_painter.dart';
import '../theme.dart';

/// Draws the booth layout into a PNG image (white margin, item names shown).
Future<List<int>> renderLayoutPng(BoothState s, {double cellPx = 48}) async {
  final b = s.booth!;
  final cols = math.max(b.cols, 1), rows = math.max(b.rows, 1);
  final size = Size(cols * cellPx + 8, rows * cellPx + 8);
  final recorder = ui.PictureRecorder();
  final canvas = Canvas(recorder);
  canvas.drawRect(Offset.zero & size, Paint()..color = Colors.white);
  BoothPainter(
    booth: b,
    types: s.types,
    items: s.items,
    issues: s.issues,
    labels: s.labels,
    showLabels: true,
  ).paint(canvas, size);
  final image = await recorder.endRecording().toImage(size.width.ceil(), size.height.ceil());
  final data = await image.toByteData(format: ui.ImageByteFormat.png);
  return data!.buffer.asUint8List();
}

/// Plain-text summary: booth, status, checklist and cost.
String layoutSummary(BoothState s) {
  final b = s.booth!;
  final buf = StringBuffer()
    ..writeln('${b.name} — ${metres(b.widthCm)} × ${metres(b.depthCm)}, grid ${b.gridCm} cm, entrance ${b.entranceSide.label.toLowerCase()}')
    ..writeln(s.issues.errors.isEmpty ? 'Layout is valid' : '${count(s.issues.errors.length, 'issue')} to fix:');
  for (final i in s.issues.errors) {
    buf.writeln('  • ${i.message}');
  }
  buf.writeln('Setup checklist:');
  for (final r in s.checklist) {
    buf.writeln('  • ${r.name}: required ${r.required}, installed ${r.installed}, remaining ${r.remaining}'
        '${r.surplus > 0 ? ' (${r.surplus} extra)' : ''}');
  }
  buf.writeln('Layout cost: ${formatMoney(layoutCost(s.types, s.items))}');
  return buf.toString();
}

/// Opens the system share sheet with the layout image and the text summary.
Future<void> shareLayout(BoothState s, {Rect? origin}) async {
  final bytes = await renderLayoutPng(s);
  final dir = await getTemporaryDirectory();
  final safe = s.booth!.name.replaceAll(RegExp(r'[^A-Za-z0-9_-]+'), '_');
  final file = File(p.join(dir.path, 'booth_${safe}_layout.png'));
  await file.writeAsBytes(bytes, flush: true);
  await SharePlus.instance.share(ShareParams(
    text: layoutSummary(s),
    subject: '${s.booth!.name} layout',
    files: [XFile(file.path, mimeType: 'image/png')],
    sharePositionOrigin: origin,
  ));
}
