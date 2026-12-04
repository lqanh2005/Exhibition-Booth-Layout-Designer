import 'package:flutter/material.dart';

import '../domain/model.dart';
import '../domain/validation.dart';

abstract final class Palette {
  static const primary = Color(0xFF1E5AA8);
  static const primaryDark = Color(0xFF15427D);
  static const background = Color(0xFFF3F6FA);
  static const surfaceVariant = Color(0xFFE9EEF5);
  static const outline = Color(0xFFD5DCE6);
  static const floor = Color(0xFFFBF7F0);
  static const floorLine = Color(0xFFE9DFCF);
  static const wall = Color(0xFF37474F);
  static const ok = Color(0xFF2E7D32);
  static const okBg = Color(0xFFE8F5E9);
  static const error = Color(0xFFD32F2F);
  static const errorBg = Color(0xFFFDECEC);
  static const muted = Color(0xFF5F6B7A);
  static const teal = Color(0xFF00897B);
  static const orange = Color(0xFFEF6C00);
  static const purple = Color(0xFF6A4FC4);
  static const amber = Color(0xFFF9A825);
  static const ink = Color(0xFF1B2430);
}

abstract final class Gradients {
  static const ocean = LinearGradient(colors: [Color(0xFF1E5AA8), Color(0xFF2B7FD0), Color(0xFF00A38F)]);
  static const sunset = LinearGradient(colors: [Color(0xFFEF6C00), Color(0xFFE5486B)]);
  static const violet = LinearGradient(colors: [Color(0xFF6A4FC4), Color(0xFF2B7FD0)]);
  static const mint = LinearGradient(colors: [Color(0xFF00897B), Color(0xFF43A047)]);
  static const danger = LinearGradient(colors: [Color(0xFFD32F2F), Color(0xFFEF6C00)]);
  static const header = LinearGradient(colors: [Color(0xFF1E5AA8), Color(0xFF2B7FD0), Color(0xFF00A38F)]);

  static LinearGradient of(Color c) => LinearGradient(colors: [c, Color.lerp(c, Colors.white, 0.25)!]);
}

ThemeData buildTheme() {
  final scheme = ColorScheme.fromSeed(seedColor: Palette.primary).copyWith(
    primary: Palette.primary,
    onPrimary: Colors.white,
    primaryContainer: const Color(0xFFD9E6F7),
    onPrimaryContainer: Palette.primaryDark,
    secondary: Palette.teal,
    surface: Colors.white,
    onSurface: Palette.ink,
    onSurfaceVariant: Palette.muted,
    surfaceContainerHighest: Palette.surfaceVariant,
    outlineVariant: Palette.outline,
    error: Palette.error,
  );
  return ThemeData(
    colorScheme: scheme,
    useMaterial3: true,
    scaffoldBackgroundColor: Palette.background,
    cardTheme: CardThemeData(
      color: Colors.white,
      elevation: 2,
      shadowColor: Palette.primary.withValues(alpha: 0.25),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(20)),
      margin: EdgeInsets.zero,
    ),
    inputDecorationTheme: const InputDecorationTheme(border: OutlineInputBorder(), isDense: true),
    snackBarTheme: const SnackBarThemeData(behavior: SnackBarBehavior.floating),
  );
}

extension CategoryUi on Category {
  String get label => switch (this) {
        Category.table => 'Table',
        Category.chair => 'Chair',
        Category.displayBoard => 'Display board',
        Category.screen => 'Screen',
        Category.counter => 'Counter',
      };

  Color get color => switch (this) {
        Category.table => const Color(0xFF8A6A52),
        Category.chair => const Color(0xFF4E6CC4),
        Category.displayBoard => const Color(0xFF1E9488),
        Category.screen => const Color(0xFF37474F),
        Category.counter => const Color(0xFFE08A1E),
      };

  IconData get icon => switch (this) {
        Category.table => Icons.table_restaurant,
        Category.chair => Icons.chair,
        Category.displayBoard => Icons.dashboard,
        Category.screen => Icons.tv,
        Category.counter => Icons.storefront,
      };
}

extension EntranceSideUi on EntranceSide {
  String get label => switch (this) {
        EntranceSide.top => 'Top',
        EntranceSide.bottom => 'Bottom',
        EntranceSide.left => 'Left',
        EntranceSide.right => 'Right',
      };

  IconData get icon => switch (this) {
        EntranceSide.top => Icons.arrow_upward,
        EntranceSide.bottom => Icons.arrow_downward,
        EntranceSide.left => Icons.arrow_back,
        EntranceSide.right => Icons.arrow_forward,
      };
}

extension IssueTypeUi on IssueType {
  Color get tint => switch (this) {
        IssueType.overlap => Palette.orange,
        IssueType.blockedEntrance => Palette.error,
        IssueType.outOfBounds => Palette.purple,
        IssueType.overStock => const Color(0xFFC2185B),
        IssueType.narrowAisle || IssueType.unreachable => Palette.amber,
      };

  IconData get icon => switch (this) {
        IssueType.overlap => Icons.content_copy,
        IssueType.blockedEntrance => Icons.block,
        IssueType.outOfBounds => Icons.open_with,
        IssueType.overStock => Icons.inventory_2,
        IssueType.narrowAisle => Icons.compress,
        IssueType.unreachable => Icons.directions_walk,
      };
}

/// "#RRGGBB" (or "RRGGBB") → opaque colour; null for anything else.
Color? parseHexColor(String? hex) {
  if (hex == null) return null;
  var h = hex.trim();
  if (h.startsWith('#')) h = h.substring(1);
  if (h.length != 6) return null;
  final v = int.tryParse(h, radix: 16);
  return v == null ? null : Color(0xFF000000 | v);
}

String toHex(Color c) => '#${(c.toARGB32() & 0xFFFFFF).toRadixString(16).toUpperCase().padLeft(6, '0')}';

/// The colour an equipment type is drawn in: its custom colour, else its category colour.
extension TypeTint on EquipmentType {
  Color get tint => parseHexColor(colorHex) ?? category.color;
}

/// Swatches offered in the catalog editor.
const typeSwatches = [
  Color(0xFF8A6A52), Color(0xFF4E6CC4), Color(0xFF1E9488), Color(0xFF37474F),
  Color(0xFFE08A1E), Color(0xFFD81B60), Color(0xFF8E24AA), Color(0xFF43A047),
];

/// "1 item", "3 items".
String count(int n, String one, [String? many]) => '$n ${n == 1 ? one : (many ?? '${one}s')}';

/// "6 m", "6.5 m": no trailing ".0".
String metres(int cm) {
  final whole = cm ~/ 100;
  final frac = cm % 100;
  if (frac == 0) return '$whole m';
  var f = frac.toString().padLeft(2, '0');
  while (f.endsWith('0')) {
    f = f.substring(0, f.length - 1);
  }
  return '$whole.$f m';
}

/// dd/MM/yyyy HH:mm in the device's time zone.
String formatTime(int millis) {
  final t = DateTime.fromMillisecondsSinceEpoch(millis);
  String two(int n) => n.toString().padLeft(2, '0');
  return '${two(t.day)}/${two(t.month)}/${t.year} ${two(t.hour)}:${two(t.minute)}';
}
