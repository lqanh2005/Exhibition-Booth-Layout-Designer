import 'package:flutter/material.dart';

import '../../domain/geometry.dart';
import '../../domain/model.dart';
import '../../domain/planning.dart';
import '../../domain/validation.dart';
import '../../state/booth_controller.dart';
import '../theme.dart';
import '../widgets.dart';

/// Share of the booth floor covered by items (0..1), counting only cells inside the booth.
double floorUsage(BoothState s) {
  final b = s.booth;
  if (b == null || b.cols <= 0 || b.rows <= 0) return 0;
  final covered = <int>{};
  for (final i in s.items) {
    final t = s.typeOf(i);
    if (t == null) continue;
    final r = itemRect(i, t, b.gridCm);
    for (var x = r.x; x < r.x + r.w; x++) {
      for (var y = r.y; y < r.y + r.h; y++) {
        if (x >= 0 && x < b.cols && y >= 0 && y < b.rows) covered.add(y * b.cols + x);
      }
    }
  }
  return covered.length / (b.cols * b.rows);
}

/// Equipment library at the bottom of the editor: to-scale shape, size, stock badge. Tap to add.
class LibraryBar extends StatelessWidget {
  const LibraryBar({super.key, required this.state, required this.onAdd});

  final BoothState state;
  final ValueChanged<int> onAdd;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: Colors.white,
      elevation: 12,
      borderRadius: const BorderRadius.vertical(top: Radius.circular(24)),
      child: SafeArea(
        top: false,
        child: Padding(
          padding: const EdgeInsets.fromLTRB(12, 10, 12, 10),
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            const Row(children: [
              IconBadge(Icons.inventory_2, Palette.orange, size: 24),
              SizedBox(width: 8),
              Text('Equipment library', style: TextStyle(fontWeight: FontWeight.w600)),
              SizedBox(width: 8),
              Expanded(
                child: Text('tap to add · left / available',
                    textAlign: TextAlign.right,
                    maxLines: 1,
                    overflow: TextOverflow.ellipsis,
                    style: TextStyle(fontSize: 11, color: Palette.muted)),
              ),
            ]),
            const SizedBox(height: 8),
            SingleChildScrollView(
              scrollDirection: Axis.horizontal,
              child: Row(children: [
                for (final t in state.types) ...[
                  _LibraryCard(type: t, left: state.stock[t.id] ?? t.availableQty, onTap: () => onAdd(t.id)),
                  const SizedBox(width: 10),
                ],
              ]),
            ),
          ]),
        ),
      ),
    );
  }
}

class _LibraryCard extends StatelessWidget {
  const _LibraryCard({required this.type, required this.left, required this.onTap});

  final EquipmentType type;
  final int left;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final t = type;
    final over = left < 0;
    final out = left <= 0;
    final c = t.tint;
    return Semantics(
      button: true,
      label: 'Add ${t.name}, $left of ${t.availableQty} left',
      child: Material(
        key: Key('lib-${t.name}'),
        color: over ? Palette.errorBg : c.withValues(alpha: 0.07),
        shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(16),
          side: BorderSide(color: over ? Palette.error : c.withValues(alpha: 0.35)),
        ),
        clipBehavior: Clip.antiAlias,
        child: InkWell(
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.fromLTRB(6, 6, 10, 6),
            child: Row(children: [
              Container(
                padding: const EdgeInsets.all(4),
                decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(12)),
                child: SizedBox(width: 36, height: 36, child: CustomPaint(painter: _ShapePainter(t, out))),
              ),
              const SizedBox(width: 8),
              Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  Text(t.name, style: TextStyle(fontWeight: FontWeight.w600, color: out && !over ? Palette.muted : Palette.ink)),
                  const SizedBox(width: 6),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 1),
                    decoration: BoxDecoration(
                      color: over ? Palette.error : (out ? Palette.muted.withValues(alpha: 0.5) : c),
                      borderRadius: BorderRadius.circular(50),
                    ),
                    child: Text('$left/${t.availableQty}',
                        style: const TextStyle(color: Colors.white, fontSize: 11, fontWeight: FontWeight.bold)),
                  ),
                ]),
                Text('${t.widthCm}×${t.depthCm} cm${t.unitCost > 0 ? ' · ${formatMoney(t.unitCost)}' : ''}',
                    style: const TextStyle(fontSize: 11, color: Palette.muted)),
              ]),
            ]),
          ),
        ),
      ),
    );
  }
}

/// Top-down silhouette of an equipment type, to scale.
class _ShapePainter extends CustomPainter {
  _ShapePainter(this.t, this.dim);

  final EquipmentType t;
  final bool dim;

  @override
  void paint(Canvas canvas, Size size) {
    final maxSide = (t.widthCm > t.depthCm ? t.widthCm : t.depthCm).clamp(1, 1 << 30).toDouble();
    final w = size.width * 0.86 * t.widthCm / maxSide;
    final h = size.height * 0.86 * t.depthCm / maxSide;
    final rect = Rect.fromCenter(center: size.center(Offset.zero), width: w, height: h);
    final rr = RRect.fromRectAndRadius(rect, const Radius.circular(5));
    canvas.drawRRect(rr, Paint()..color = t.tint.withValues(alpha: dim ? 0.12 : 0.22));
    canvas.drawRRect(rr, Paint()..color = t.tint.withValues(alpha: dim ? 0.4 : 1)..style = PaintingStyle.stroke..strokeWidth = 2);
  }

  @override
  bool shouldRepaint(_ShapePainter old) => old.t != t || old.dim != dim;
}

/// Dark floating pill over the board: the selected item's actions, or a hint.
class SelectionBar extends StatelessWidget {
  const SelectionBar({
    super.key,
    required this.state,
    required this.selectedId,
    required this.editable,
    required this.onRotate,
    required this.onDelete,
    required this.onMoveInside,
    required this.onDuplicate,
    required this.onToggleLock,
    required this.onRename,
  });

  final BoothState state;
  final int? selectedId;
  final bool editable;
  final ValueChanged<int> onRotate, onDelete, onMoveInside, onDuplicate, onToggleLock, onRename;

  @override
  Widget build(BuildContext context) {
    final item = state.item(selectedId);
    final type = item == null ? null : state.typeOf(item);
    final white = Colors.white.withValues(alpha: 0.85);
    final List<Widget> children;
    if (item == null || type == null) {
      final empty = state.items.isEmpty;
      children = [
        Icon(empty ? Icons.inventory_2 : Icons.touch_app, color: white, size: 18),
        const SizedBox(width: 8),
        Flexible(
          child: Text(
            !editable
                ? 'Read-only (Installer) · tap an item to see it'
                : empty
                    ? 'Tap equipment below to start'
                    : 'Tap an item to select · drag to move',
            style: TextStyle(color: white),
            overflow: TextOverflow.ellipsis,
          ),
        ),
      ];
    } else {
      final outside = state.issues.any((i) => i.type == IssueType.outOfBounds && i.itemIds.contains(item.id));
      children = [
        CategoryBadge(type.category, size: 30, color: type.tint),
        const SizedBox(width: 8),
        Flexible(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisSize: MainAxisSize.min, children: [
            Text(state.labels[item.id] ?? type.name,
                maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w600)),
            Text('${type.widthCm}×${type.depthCm} cm · ${item.rotation}°${item.locked ? ' · locked' : ''}',
                maxLines: 1, style: TextStyle(color: Colors.white.withValues(alpha: 0.7), fontSize: 11)),
          ]),
        ),
        if (editable) ...[
          const SizedBox(width: 6),
          if (item.locked)
            _PillAction(Icons.lock, 'Unlock', const Color(0xFFFFD54F), () => onToggleLock(item.id))
          else ...[
            if (outside) _PillAction(Icons.zoom_out_map, 'Move inside', Palette.orange, () => onMoveInside(item.id)),
            _PillAction(Icons.rotate_right, 'Rotate', const Color(0xFF4FC3F7), () => onRotate(item.id)),
            _PillAction(Icons.delete, 'Delete', const Color(0xFFFF8A80), () => onDelete(item.id)),
          ],
          PopupMenuButton<String>(
            tooltip: 'More',
            icon: const Icon(Icons.more_horiz, color: Colors.white),
            onSelected: (v) => switch (v) {
              'duplicate' => onDuplicate(item.id),
              'rename' => onRename(item.id),
              _ => onToggleLock(item.id),
            },
            itemBuilder: (_) => [
              const PopupMenuItem(value: 'duplicate', child: ListTile(leading: Icon(Icons.content_copy), title: Text('Duplicate'))),
              const PopupMenuItem(value: 'rename', child: ListTile(leading: Icon(Icons.edit), title: Text('Rename'))),
              PopupMenuItem(
                value: 'lock',
                child: ListTile(leading: Icon(item.locked ? Icons.lock_open : Icons.lock), title: Text(item.locked ? 'Unlock' : 'Lock')),
              ),
            ],
          ),
        ],
      ];
    }
    return Material(
      color: Palette.ink.withValues(alpha: 0.92),
      elevation: 8,
      borderRadius: BorderRadius.circular(40),
      child: Padding(
        padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 6),
        child: Row(mainAxisSize: MainAxisSize.min, children: children),
      ),
    );
  }
}

class _PillAction extends StatelessWidget {
  const _PillAction(this.icon, this.label, this.tint, this.onTap);

  final IconData icon;
  final String label;
  final Color tint;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(left: 4),
      child: Material(
        color: Colors.white.withValues(alpha: 0.10),
        shape: const CircleBorder(),
        child: IconButton(tooltip: label, onPressed: onTap, icon: Icon(icon, color: tint, size: 20)),
      ),
    );
  }
}

/// Status header and the list of problems; tap one to select the item it is about.
class IssuePanel extends StatefulWidget {
  const IssuePanel({super.key, required this.issues, required this.alwaysOpen, required this.onPick});

  final List<Issue> issues;
  final bool alwaysOpen;
  final ValueChanged<int> onPick;

  @override
  State<IssuePanel> createState() => _IssuePanelState();
}

class _IssuePanelState extends State<IssuePanel> {
  bool _open = true;

  @override
  Widget build(BuildContext context) {
    final issues = [...widget.issues]..sort((a, b) => (a.isWarning ? 1 : 0).compareTo(b.isWarning ? 1 : 0));
    final errors = issues.errors.length;
    final warns = issues.warnings.length;
    final ok = errors == 0;
    final collapsible = !widget.alwaysOpen && issues.isNotEmpty;
    final open = widget.alwaysOpen || _open;
    return Card(
      clipBehavior: Clip.antiAlias,
      child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        InkWell(
          onTap: collapsible ? () => setState(() => _open = !_open) : null,
          child: Ink(
            decoration: BoxDecoration(gradient: ok ? Gradients.mint : Gradients.danger),
            padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
            child: Row(children: [
              Icon(ok ? Icons.check_circle : Icons.warning, color: Colors.white, size: 22),
              const SizedBox(width: 10),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text(ok ? 'Layout is valid' : '${count(errors, 'issue')} to fix',
                      key: const Key('issueTitle'), style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
                  Text(
                    !ok && warns > 0
                        ? 'Plus ${count(warns, 'warning')} · tap one to select the item'
                        : !ok
                            ? 'Tap an issue to select the item'
                            : warns > 0
                                ? 'Ready for setup · ${count(warns, 'warning')} to review'
                                : 'Ready for setup',
                    style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 11),
                  ),
                ]),
              ),
              if (collapsible) Icon(open ? Icons.expand_more : Icons.expand_less, color: Colors.white),
            ]),
          ),
        ),
        if (issues.isNotEmpty && open)
          ConstrainedBox(
            constraints: BoxConstraints(maxHeight: widget.alwaysOpen ? 2000 : 128),
            child: ListView(
              shrinkWrap: true,
              padding: const EdgeInsets.all(8),
              children: [
                for (final issue in issues)
                  Padding(
                    padding: const EdgeInsets.only(bottom: 6),
                    child: Material(
                      color: issue.type.tint.withValues(alpha: 0.08),
                      borderRadius: BorderRadius.circular(12),
                      child: InkWell(
                        borderRadius: BorderRadius.circular(12),
                        onTap: issue.itemIds.isEmpty ? null : () => widget.onPick(issue.itemIds.reduce((a, b) => a < b ? a : b)),
                        child: Padding(
                          padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
                          child: Row(children: [
                            IconBadge(issue.type.icon, issue.type.tint, size: 26),
                            const SizedBox(width: 10),
                            Expanded(
                              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                                Text(issue.message, maxLines: 2, overflow: TextOverflow.ellipsis),
                                if (issue.isWarning)
                                  const Text('Warning · layout still valid', style: TextStyle(fontSize: 11, color: Color(0xFF8D6E00))),
                              ]),
                            ),
                          ]),
                        ),
                      ),
                    ),
                  ),
              ],
            ),
          ),
        if (issues.isEmpty && widget.alwaysOpen)
          const Padding(
            padding: EdgeInsets.all(14),
            child: Text('No overlaps, the entrance is clear, every item is inside the booth and within stock.',
                style: TextStyle(color: Palette.ok, fontSize: 12)),
          ),
      ]),
    );
  }
}

/// Wide screens: properties of the selected item, with a nudge pad.
class InspectorCard extends StatelessWidget {
  const InspectorCard({
    super.key,
    required this.state,
    required this.selectedId,
    required this.editable,
    required this.onNudge,
    required this.onRotate,
    required this.onDelete,
    required this.onDuplicate,
    required this.onToggleLock,
    required this.onRename,
  });

  final BoothState state;
  final int? selectedId;
  final bool editable;
  final void Function(int dx, int dy) onNudge;
  final ValueChanged<int> onRotate, onDelete, onDuplicate, onToggleLock, onRename;

  @override
  Widget build(BuildContext context) {
    final b = state.booth;
    final item = state.item(selectedId);
    final type = item == null ? null : state.typeOf(item);
    if (b == null || item == null || type == null) return const SizedBox.shrink();
    final r = itemRect(item, type, b.gridCm);
    final rot = item.rotation == 90 || item.rotation == 270;
    final c = type.tint;
    Widget prop(String label, String value, Color color) => Expanded(
          child: Container(
            padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 8),
            decoration: BoxDecoration(color: color.withValues(alpha: 0.08), borderRadius: BorderRadius.circular(10)),
            child: Row(children: [
              Text(label, style: TextStyle(color: color, fontWeight: FontWeight.bold)),
              const SizedBox(width: 8),
              Flexible(child: Text(value, maxLines: 1, overflow: TextOverflow.ellipsis)),
            ]),
          ),
        );
    Widget key(IconData icon, String tip, int dx, int dy) => IconButton.filledTonal(
          tooltip: tip,
          onPressed: editable && !item.locked ? () => onNudge(dx, dy) : null,
          icon: Icon(icon),
        );
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(14),
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Row(children: [
            CategoryBadge(type.category, color: c),
            const SizedBox(width: 10),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(state.labels[item.id] ?? type.name, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                Text(item.locked ? 'Locked — unlock to edit' : 'Selected item',
                    style: TextStyle(fontSize: 11, color: item.locked ? Palette.orange : Palette.muted)),
              ]),
            ),
            if (editable) ...[
              IconButton(tooltip: 'Rename', onPressed: () => onRename(item.id), icon: const Icon(Icons.edit, color: Palette.purple)),
              IconButton(
                tooltip: item.locked ? 'Unlock' : 'Lock',
                onPressed: () => onToggleLock(item.id),
                icon: Icon(item.locked ? Icons.lock : Icons.lock_open, color: item.locked ? Palette.orange : Palette.muted),
              ),
            ],
          ]),
          const SizedBox(height: 10),
          Row(children: [
            prop('W', '${rot ? type.depthCm : type.widthCm} cm', c),
            const SizedBox(width: 8),
            prop('D', '${rot ? type.widthCm : type.depthCm} cm', c),
            const SizedBox(width: 8),
            prop('↻', '${item.rotation}°', c),
          ]),
          const SizedBox(height: 8),
          Row(children: [
            prop('X', metres(r.x * b.gridCm), Palette.primary),
            const SizedBox(width: 8),
            prop('Y', metres(r.y * b.gridCm), Palette.primary),
          ]),
          if (editable) ...[
            const SizedBox(height: 10),
            Row(children: [
              Column(children: [
                key(Icons.keyboard_arrow_up, 'Move up', 0, -1),
                Row(children: [
                  key(Icons.keyboard_arrow_left, 'Move left', -1, 0),
                  const SizedBox(width: 40),
                  key(Icons.keyboard_arrow_right, 'Move right', 1, 0),
                ]),
                key(Icons.keyboard_arrow_down, 'Move down', 0, 1),
              ]),
              const SizedBox(width: 12),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
                  if (!item.locked)
                    FilledButton.tonalIcon(onPressed: () => onRotate(item.id), icon: const Icon(Icons.rotate_right), label: const Text('Rotate')),
                  const SizedBox(height: 6),
                  FilledButton.tonalIcon(onPressed: () => onDuplicate(item.id), icon: const Icon(Icons.content_copy), label: const Text('Duplicate')),
                  const SizedBox(height: 6),
                  if (!item.locked)
                    FilledButton.tonalIcon(
                      style: FilledButton.styleFrom(foregroundColor: Palette.error),
                      onPressed: () => onDelete(item.id),
                      icon: const Icon(Icons.delete),
                      label: const Text('Delete'),
                    ),
                ]),
              ),
            ]),
          ],
        ]),
      ),
    );
  }
}

/// Wide screens: floor usage, cost and what is in the layout by type.
class LayoutStatsCard extends StatelessWidget {
  const LayoutStatsCard({super.key, required this.state});

  final BoothState state;

  @override
  Widget build(BuildContext context) {
    final s = state;
    final b = s.booth!;
    final usage = floorUsage(s);
    final cost = layoutCost(s.types, s.items);
    final byType = countByType(s.items);
    final placed = s.types.where((t) => (byType[t.id] ?? 0) > 0).toList();
    final max = placed.isEmpty ? 1 : placed.map((t) => byType[t.id]!).reduce((a, c) => a > c ? a : c);
    return Card(
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(gradient: Gradients.ocean, borderRadius: BorderRadius.circular(18)),
            child: Row(children: [
              ProgressRing(
                progress: usage,
                size: 72,
                stroke: 8,
                child: Text('${(usage * 100).round()}%', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold)),
              ),
              const SizedBox(width: 14),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text('Floor used', style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 12)),
                  Text(count(s.items.length, 'item'), style: const TextStyle(color: Colors.white, fontSize: 16, fontWeight: FontWeight.bold)),
                  Text('${b.cols * b.rows} cells · ${count(s.issues.errors.length, 'issue')} · ${count(s.issues.warnings.length, 'warning')}',
                      style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 11)),
                ]),
              ),
            ]),
          ),
          const SizedBox(height: 12),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 10),
            decoration: BoxDecoration(color: Palette.ok.withValues(alpha: 0.08), borderRadius: BorderRadius.circular(14)),
            child: Row(children: [
              const Icon(Icons.payments, color: Palette.ok, size: 20),
              const SizedBox(width: 10),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('Layout cost', style: TextStyle(fontSize: 12, color: Palette.muted)),
                  Text(formatMoney(cost), style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: Palette.ok)),
                ]),
              ),
              if (cost == 0)
                const Flexible(child: Text('set prices in the catalog', style: TextStyle(fontSize: 11, color: Palette.muted))),
            ]),
          ),
          if (placed.isNotEmpty) ...[
            const Padding(
              padding: EdgeInsets.only(top: 14, bottom: 6),
              child: Text('In this layout', style: TextStyle(fontWeight: FontWeight.w600, color: Palette.muted)),
            ),
            for (final t in placed)
              Padding(
                padding: const EdgeInsets.symmetric(vertical: 4),
                child: Row(children: [
                  Container(width: 10, height: 10, decoration: BoxDecoration(color: t.tint, shape: BoxShape.circle)),
                  SizedBox(
                    width: 104,
                    child: Padding(
                      padding: const EdgeInsets.only(left: 8),
                      child: Text(t.name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 12)),
                    ),
                  ),
                  Expanded(child: SlimBar(byType[t.id]! / max, t.tint)),
                  SizedBox(
                    width: 30,
                    child: Text('${byType[t.id]}', textAlign: TextAlign.right, style: const TextStyle(fontWeight: FontWeight.bold)),
                  ),
                ]),
              ),
          ],
        ]),
      ),
    );
  }
}
