import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../../domain/model.dart';
import '../../domain/planning.dart';
import '../../state/booth_controller.dart';
import '../booth_painter.dart';
import '../theme.dart';
import '../widgets.dart';

/// Asks for a version name (default: the current date and time); null when cancelled.
Future<String?> askVersionName(BuildContext context) {
  final text = TextEditingController(text: formatTime(DateTime.now().millisecondsSinceEpoch));
  return showDialog<String>(
    context: context,
    builder: (c) => StatefulBuilder(
      builder: (c, setState) => AlertDialog(
        title: const Text('Save layout version'),
        content: TextField(
          key: const Key('versionName'),
          controller: text,
          autofocus: true,
          maxLength: 40,
          decoration: const InputDecoration(labelText: 'Version name'),
          onChanged: (_) => setState(() {}),
        ),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: const Text('Cancel')),
          TextButton(
            onPressed: text.text.trim().isEmpty ? null : () => Navigator.pop(c, text.text.trim()),
            child: const Text('Save'),
          ),
        ],
      ),
    ),
  );
}

/// Saved layouts of the booth, newest first, with restore and compare-with-now.
class VersionsScreen extends StatelessWidget {
  const VersionsScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = context.watch<BoothController>();
    final designer = context.watch<AppSettings>().canEditLayout;
    final s = c.state;
    final versions = s.versions;

    Future<void> restore(LayoutVersion v) async {
      final ok = await confirm(context,
          title: 'Restore "${v.label}"?',
          body: 'The current layout will be replaced. Setup progress is kept. You can undo this in the editor.',
          action: 'Restore');
      if (!ok) return;
      await c.restoreVersion(v.id);
      if (context.mounted) context.pop();
    }

    return Scaffold(
      appBar: gradientAppBar(context, 'Layout versions', subtitle: '${versions.length} saved'),
      floatingActionButton: designer
          ? FloatingActionButton.extended(
              onPressed: () async {
                final name = await askVersionName(context);
                if (name != null) await c.saveVersion(name);
              },
              icon: const Icon(Icons.save),
              label: const Text('Save version'),
            )
          : null,
      body: versions.isEmpty
          ? const Center(
              child: EmptyState(
                icon: Icons.history,
                title: 'No versions yet',
                body: 'Tap "Save version" to keep the current layout before big changes.',
              ),
            )
          : ListView(padding: const EdgeInsets.fromLTRB(16, 16, 16, 96), children: [
              HeroCard(gradient: Gradients.violet, children: [
                HeroHeader(
                  icon: Icons.history,
                  title: count(versions.length, 'saved version'),
                  subtitle: 'Latest: ${formatTime(versions.first.createdAt)}',
                ),
              ]),
              for (var i = 0; i < versions.length; i++) ...[
                const SizedBox(height: 12),
                _VersionCard(
                  version: versions[i],
                  latest: i == 0,
                  types: s.types,
                  onRestore: designer ? () => restore(versions[i]) : null,
                  onCompare: () => showDialog<void>(
                    context: context,
                    builder: (_) => _CompareDialog(
                      v: versions[i],
                      now: LayoutSnapshot(s.booth!, s.items),
                      types: s.types,
                      onRestore: designer ? () => restore(versions[i]) : null,
                    ),
                  ),
                ),
              ],
            ]),
    );
  }
}

class _VersionCard extends StatelessWidget {
  const _VersionCard({required this.version, required this.latest, required this.types, this.onRestore, required this.onCompare});

  final LayoutVersion version;
  final bool latest;
  final List<EquipmentType> types;
  final VoidCallback? onRestore;
  final VoidCallback onCompare;

  @override
  Widget build(BuildContext context) {
    final v = version;
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Row(children: [
          Container(
            width: 110,
            padding: const EdgeInsets.all(8),
            decoration: BoxDecoration(color: Palette.purple.withValues(alpha: 0.08), borderRadius: BorderRadius.circular(14)),
            child: BoothThumbnail(booth: v.snapshot.booth, types: types, items: v.snapshot.items),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(v.label, maxLines: 2, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
              Text(formatTime(v.createdAt), style: const TextStyle(fontSize: 12, color: Palette.muted)),
              const SizedBox(height: 6),
              Wrap(spacing: 6, children: [
                TintChip(count(v.snapshot.items.length, 'item'), Palette.purple),
                if (latest) const TintChip('Latest', Palette.ok),
              ]),
              const SizedBox(height: 6),
              Row(children: [
                if (onRestore != null)
                  FilledButton.tonalIcon(onPressed: onRestore, icon: const Icon(Icons.restore, size: 18), label: const Text('Restore')),
                const SizedBox(width: 6),
                IconButton.filledTonal(
                  tooltip: 'Compare with current',
                  onPressed: onCompare,
                  icon: const Icon(Icons.compare_arrows, color: Palette.purple),
                ),
              ]),
            ]),
          ),
        ]),
      ),
    );
  }
}

/// Saved vs now, side by side, with what changed.
class _CompareDialog extends StatelessWidget {
  const _CompareDialog({required this.v, required this.now, required this.types, this.onRestore});

  final LayoutVersion v;
  final LayoutSnapshot now;
  final List<EquipmentType> types;
  final VoidCallback? onRestore;

  @override
  Widget build(BuildContext context) {
    final t = types;
    final diff = diffLayouts(v.snapshot, now, t);
    final costBefore = layoutCost(t, v.snapshot.items);
    final costNow = layoutCost(t, now.items);
    return AlertDialog(
      icon: const Icon(Icons.compare_arrows, color: Palette.purple),
      title: Text('"${v.label}" vs now'),
      content: SingleChildScrollView(
        child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Expanded(
              child: Column(children: [
                BoothThumbnail(booth: v.snapshot.booth, types: t, items: v.snapshot.items),
                const SizedBox(height: 4),
                Text('Saved · ${v.snapshot.items.length} items', style: const TextStyle(fontSize: 12)),
              ]),
            ),
            const SizedBox(width: 10),
            Expanded(
              child: Column(children: [
                BoothThumbnail(booth: now.booth, types: t, items: now.items),
                const SizedBox(height: 4),
                Text('Now · ${now.items.length} items', style: const TextStyle(fontSize: 12)),
              ]),
            ),
          ]),
          const SizedBox(height: 12),
          if (diff.isSame)
            const Align(alignment: Alignment.centerLeft, child: TintChip('No differences', Palette.ok))
          else ...[
            for (final ch in diff.changes)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 3),
                child: Row(children: [
                  Expanded(child: Text(ch.name)),
                  Text('${ch.before} → ${ch.after}  ', style: const TextStyle(fontWeight: FontWeight.w600)),
                  TintChip(ch.delta > 0 ? '+${ch.delta}' : '${ch.delta}', ch.delta > 0 ? Palette.ok : Palette.error),
                ]),
              ),
            if (diff.moved > 0) Text('${count(diff.moved, 'item')} moved or rotated'),
            if (diff.boothChanged) const Text('Booth size, grid or entrance changed', style: TextStyle(color: Palette.orange)),
          ],
          if (costBefore != costNow)
            Padding(
              padding: const EdgeInsets.only(top: 8),
              child: Text('Cost ${formatMoney(costBefore)} → ${formatMoney(costNow)}',
                  style: const TextStyle(color: Palette.ok, fontWeight: FontWeight.w600)),
            ),
        ]),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('Close')),
        if (onRestore != null)
          TextButton(
            onPressed: diff.isSame
                ? null
                : () {
                    Navigator.pop(context);
                    onRestore!();
                  },
            child: const Text('Restore saved'),
          ),
      ],
    );
  }
}
