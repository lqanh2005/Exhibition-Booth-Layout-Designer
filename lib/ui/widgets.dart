import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:flutter/services.dart';

import '../domain/model.dart';
import 'theme.dart';

/// Gradient app bar used by every screen.
PreferredSizeWidget gradientAppBar(BuildContext context, String title,
    {String? subtitle, List<Widget> actions = const [], bool showBack = true}) {
  return AppBar(
    automaticallyImplyLeading: showBack,
    foregroundColor: Colors.white,
    backgroundColor: Colors.transparent,
    flexibleSpace: const DecoratedBox(decoration: BoxDecoration(gradient: Gradients.header)),
    titleSpacing: showBack ? 0 : 16,
    title: Column(
      crossAxisAlignment: CrossAxisAlignment.start,
      children: [
        Text(title, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w600)),
        if (subtitle != null)
          Text(subtitle,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: TextStyle(fontSize: 12, color: Colors.white.withValues(alpha: 0.85))),
      ],
    ),
    actions: actions,
  );
}

/// Large rounded gradient card with soft decorative circles; content is white on colour.
class HeroCard extends StatelessWidget {
  const HeroCard({super.key, this.gradient = Gradients.ocean, required this.children});

  final Gradient gradient;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return Container(
      decoration: BoxDecoration(
        gradient: gradient,
        borderRadius: BorderRadius.circular(22),
        boxShadow: [BoxShadow(color: Palette.primary.withValues(alpha: 0.25), blurRadius: 14, offset: const Offset(0, 6))],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(22),
        child: CustomPaint(
          painter: _HeroCircles(),
          child: Padding(
            padding: const EdgeInsets.all(18),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: children),
          ),
        ),
      ),
    );
  }
}

class _HeroCircles extends CustomPainter {
  @override
  void paint(Canvas canvas, Size size) {
    final p = Paint();
    p.color = Colors.white.withValues(alpha: 0.10);
    canvas.drawCircle(Offset(size.width * 0.95, -size.height * 0.15), size.height * 0.9, p);
    p.color = Colors.white.withValues(alpha: 0.07);
    canvas.drawCircle(Offset(size.width * 0.78, size.height * 1.05), size.height * 0.55, p);
  }

  @override
  bool shouldRepaint(covariant CustomPainter oldDelegate) => false;
}

/// Icon tile + title + subtitle row used at the top of hero cards.
class HeroHeader extends StatelessWidget {
  const HeroHeader({super.key, required this.icon, required this.title, this.subtitle, this.overline});

  final IconData icon;
  final String title;
  final String? subtitle;
  final String? overline;

  @override
  Widget build(BuildContext context) {
    final white85 = Colors.white.withValues(alpha: 0.85);
    return Row(children: [
      Container(
        width: 52,
        height: 52,
        decoration: BoxDecoration(color: Colors.white.withValues(alpha: 0.2), borderRadius: BorderRadius.circular(16)),
        child: Icon(icon, color: Colors.white, size: 30),
      ),
      const SizedBox(width: 14),
      Expanded(
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          if (overline != null) Text(overline!, style: TextStyle(color: white85, fontSize: 13)),
          Text(title,
              maxLines: 1,
              overflow: TextOverflow.ellipsis,
              style: const TextStyle(color: Colors.white, fontSize: 21, fontWeight: FontWeight.bold)),
          if (subtitle != null) Text(subtitle!, style: TextStyle(color: white85, fontSize: 12)),
        ]),
      ),
    ]);
  }
}

/// Row of equal-width stat tiles on a hero card.
class HeroStats extends StatelessWidget {
  const HeroStats(this.stats, {super.key});

  final List<(String value, String caption)> stats;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(top: 16),
      child: Row(children: [
        for (var i = 0; i < stats.length; i++) ...[
          if (i > 0) const SizedBox(width: 8),
          Expanded(
            child: Container(
              padding: const EdgeInsets.symmetric(horizontal: 6, vertical: 8),
              decoration: BoxDecoration(color: Colors.white.withValues(alpha: 0.16), borderRadius: BorderRadius.circular(14)),
              child: Column(children: [
                FittedBox(
                  fit: BoxFit.scaleDown,
                  child: Text(stats[i].$1,
                      style: const TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.bold)),
                ),
                Text(stats[i].$2,
                    maxLines: 1, style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 11)),
              ]),
            ),
          ),
        ],
      ]),
    );
  }
}

/// Coloured pill: icon + text on a tinted background.
class TintChip extends StatelessWidget {
  const TintChip(this.text, this.color, {super.key, this.icon});

  final String text;
  final Color color;
  final IconData? icon;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(color: color.withValues(alpha: 0.13), borderRadius: BorderRadius.circular(50)),
      child: Row(mainAxisSize: MainAxisSize.min, children: [
        if (icon != null) ...[Icon(icon, color: color, size: 15), const SizedBox(width: 5)],
        Flexible(
          child: Text(text,
              maxLines: 1, overflow: TextOverflow.ellipsis, style: TextStyle(color: color, fontSize: 12, fontWeight: FontWeight.w600)),
        ),
      ]),
    );
  }
}

/// Value tile tinted by its colour (on white cards).
class TintStat extends StatelessWidget {
  const TintStat(this.label, this.value, this.color, {super.key});

  final String label;
  final String value;
  final Color color;

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(vertical: 8),
      decoration: BoxDecoration(color: color.withValues(alpha: 0.10), borderRadius: BorderRadius.circular(14)),
      child: Column(children: [
        Text(label, style: TextStyle(color: color, fontSize: 12)),
        Text(value, style: TextStyle(color: color, fontSize: 22, fontWeight: FontWeight.bold)),
      ]),
    );
  }
}

/// Thin rounded progress bar.
class SlimBar extends StatelessWidget {
  const SlimBar(this.progress, this.color, {super.key, this.height = 6});

  final double progress;
  final Color color;
  final double height;

  @override
  Widget build(BuildContext context) {
    return ClipRRect(
      borderRadius: BorderRadius.circular(height),
      child: SizedBox(
        height: height,
        child: Stack(children: [
          Positioned.fill(child: ColoredBox(color: color.withValues(alpha: 0.15))),
          FractionallySizedBox(
            widthFactor: progress.clamp(0.0, 1.0),
            child: DecoratedBox(decoration: BoxDecoration(gradient: Gradients.of(color))),
          ),
        ]),
      ),
    );
  }
}

/// Circular progress ring with a centred child.
class ProgressRing extends StatelessWidget {
  const ProgressRing({super.key, required this.progress, this.size = 96, this.stroke = 10, required this.child});

  final double progress;
  final double size;
  final double stroke;
  final Widget child;

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: size,
      height: size,
      child: CustomPaint(painter: _RingPainter(progress.clamp(0.0, 1.0), stroke), child: Center(child: child)),
    );
  }
}

class _RingPainter extends CustomPainter {
  _RingPainter(this.progress, this.stroke);

  final double progress;
  final double stroke;

  @override
  void paint(Canvas canvas, Size size) {
    final rect = Offset(stroke / 2, stroke / 2) & Size(size.width - stroke, size.height - stroke);
    final p = Paint()
      ..style = PaintingStyle.stroke
      ..strokeWidth = stroke
      ..color = Colors.white.withValues(alpha: 0.25);
    canvas.drawArc(rect, 0, 2 * math.pi, false, p);
    p
      ..color = Colors.white
      ..strokeCap = StrokeCap.round;
    canvas.drawArc(rect, -math.pi / 2, 2 * math.pi * progress, false, p);
  }

  @override
  bool shouldRepaint(_RingPainter old) => old.progress != progress;
}

/// Category icon on a rounded tile in the category (or custom) colour.
class CategoryBadge extends StatelessWidget {
  const CategoryBadge(this.category, {super.key, this.size = 36, this.color});

  final Category category;
  final double size;
  final Color? color;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(color: color ?? category.color, borderRadius: BorderRadius.circular(size * 0.28)),
      child: Icon(category.icon, color: Colors.white, size: size * 0.6),
    );
  }
}

/// Icon on a gradient rounded square.
class IconBadge extends StatelessWidget {
  const IconBadge(this.icon, this.color, {super.key, this.size = 30});

  final IconData icon;
  final Color color;
  final double size;

  @override
  Widget build(BuildContext context) {
    return Container(
      width: size,
      height: size,
      decoration: BoxDecoration(gradient: Gradients.of(color), borderRadius: BorderRadius.circular(size * 0.3)),
      child: Icon(icon, color: Colors.white, size: size * 0.58),
    );
  }
}

/// White card with a small section title.
class SectionCard extends StatelessWidget {
  const SectionCard({super.key, required this.title, required this.icon, this.color = Palette.primary, required this.children});

  final String title;
  final IconData icon;
  final Color color;
  final List<Widget> children;

  @override
  Widget build(BuildContext context) {
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(16),
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Row(children: [
            IconBadge(icon, color),
            const SizedBox(width: 10),
            Expanded(child: Text(title, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600))),
          ]),
          for (final c in children) ...[const SizedBox(height: 12), c],
        ]),
      ),
    );
  }
}

/// Big icon in a soft circle, a title and a hint.
class EmptyState extends StatelessWidget {
  const EmptyState({super.key, required this.icon, required this.title, required this.body});

  final IconData icon;
  final String title;
  final String body;

  @override
  Widget build(BuildContext context) {
    final p = Theme.of(context).colorScheme.primary;
    return Padding(
      padding: const EdgeInsets.all(32),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        Container(
          width: 112,
          height: 112,
          decoration: BoxDecoration(
            shape: BoxShape.circle,
            gradient: RadialGradient(colors: [p.withValues(alpha: 0.16), p.withValues(alpha: 0.03)]),
          ),
          child: Icon(icon, size: 52, color: p.withValues(alpha: 0.75)),
        ),
        const SizedBox(height: 14),
        Text(title, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600), textAlign: TextAlign.center),
        const SizedBox(height: 6),
        Text(body, textAlign: TextAlign.center, style: const TextStyle(color: Palette.muted)),
      ]),
    );
  }
}

/// Integer text field: digits only, at most [maxDigits]; validation is done by the form.
class NumberField extends StatelessWidget {
  const NumberField({
    super.key,
    required this.label,
    required this.controller,
    this.suffix,
    this.prefix,
    this.maxDigits = 4,
    this.onChanged,
    this.fieldKey,
  });

  final String label;
  final TextEditingController controller;
  final String? suffix;
  final String? prefix;
  final int maxDigits;
  final ValueChanged<String>? onChanged;
  final Key? fieldKey;

  @override
  Widget build(BuildContext context) {
    return TextField(
      key: fieldKey,
      controller: controller,
      keyboardType: TextInputType.number,
      inputFormatters: [FilteringTextInputFormatter.digitsOnly, LengthLimitingTextInputFormatter(maxDigits)],
      decoration: InputDecoration(labelText: label, suffixText: suffix, prefixText: prefix),
      onChanged: onChanged,
    );
  }
}

int parseIntOrZero(String s) => int.tryParse(s.trim()) ?? 0;

/// Simple error dialog for a failed save or load.
Future<void> showErrorDialog(BuildContext context, String message) => showDialog<void>(
      context: context,
      builder: (c) => AlertDialog(
        icon: const Icon(Icons.error_outline, color: Palette.error),
        title: const Text('Something went wrong'),
        content: Text(message),
        actions: [TextButton(onPressed: () => Navigator.pop(c), child: const Text('OK'))],
      ),
    );

/// Asks a yes/no question; true when confirmed.
Future<bool> confirm(BuildContext context,
    {required String title, required String body, required String action, bool destructive = false}) async {
  final ok = await showDialog<bool>(
    context: context,
    builder: (c) => AlertDialog(
      title: Text(title),
      content: Text(body),
      actions: [
        TextButton(onPressed: () => Navigator.pop(c, false), child: const Text('Cancel')),
        TextButton(
          onPressed: () => Navigator.pop(c, true),
          child: Text(action, style: destructive ? const TextStyle(color: Palette.error) : null),
        ),
      ],
    ),
  );
  return ok ?? false;
}
