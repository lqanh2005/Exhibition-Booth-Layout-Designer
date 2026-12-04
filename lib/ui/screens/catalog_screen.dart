import 'package:flutter/material.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../../domain/model.dart';
import '../../domain/planning.dart';
import '../../state/booth_controller.dart';
import '../theme.dart';
import '../widgets.dart';

/// Equipment types of a booth: size, available stock, unit cost and colour.
class CatalogScreen extends StatelessWidget {
  const CatalogScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = context.watch<BoothController>();
    final editable = context.watch<AppSettings>().canEditLayout;
    final s = c.state;
    final placed = countByType(s.items);
    final total = s.types.fold<int>(0, (a, t) => a + t.availableQty);
    final placedAll = s.types.fold<int>(0, (a, t) => a + (placed[t.id] ?? 0));

    Future<void> edit(EquipmentType t) async {
      final saved = await showDialog<EquipmentType>(context: context, builder: (_) => _TypeDialog(initial: t));
      if (saved != null) await c.saveType(saved);
    }

    Future<void> delete(EquipmentType t) async {
      final n = placed[t.id] ?? 0;
      final ok = await confirm(context,
          title: 'Delete "${t.name}"?',
          body: n > 0
              ? "This removes ${count(n, 'placed item')} from the layout and this type's setup progress."
              : 'This type is not placed in the layout yet.',
          action: 'Delete',
          destructive: true);
      if (ok) await c.deleteType(t.id);
    }

    return Scaffold(
      appBar: gradientAppBar(context, 'Equipment catalog',
          subtitle: editable ? '${s.types.length} types · tap to edit' : '${s.types.length} types · read-only'),
      floatingActionButton: editable
          ? FloatingActionButton.extended(
              onPressed: () => edit(EquipmentType(
                  boothId: c.boothId, name: '', category: Category.table, widthCm: 100, depthCm: 50, availableQty: 1)),
              icon: const Icon(Icons.add),
              label: const Text('Add equipment'),
            )
          : null,
      body: ListView(padding: const EdgeInsets.fromLTRB(16, 16, 16, 96), children: [
        HeroCard(gradient: Gradients.sunset, children: [
          const HeroHeader(
            icon: Icons.inventory_2,
            title: 'Equipment stock',
            subtitle: 'Available quantity limits how many can be placed',
          ),
          HeroStats([
            ('${s.types.length}', 'Types'),
            ('$total', 'Stock'),
            ('$placedAll', 'Placed'),
            (formatMoney(layoutCost(s.types, s.items)), 'Layout cost'),
          ]),
        ]),
        for (final t in s.types) ...[
          const SizedBox(height: 10),
          _TypeCard(
            type: t,
            placed: placed[t.id] ?? 0,
            onTap: editable ? () => edit(t) : null,
            onDelete: editable ? () => delete(t) : null,
          ),
        ],
      ]),
    );
  }
}

class _TypeCard extends StatelessWidget {
  const _TypeCard({required this.type, required this.placed, this.onTap, this.onDelete});

  final EquipmentType type;
  final int placed;
  final VoidCallback? onTap;
  final VoidCallback? onDelete;

  @override
  Widget build(BuildContext context) {
    final t = type;
    final over = placed > t.availableQty;
    return Card(
      color: Color.lerp(Colors.white, t.tint, 0.07),
      shape: RoundedRectangleBorder(
          borderRadius: BorderRadius.circular(20), side: BorderSide(color: t.tint.withValues(alpha: 0.25))),
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.all(14),
          child: Row(children: [
            CategoryBadge(t.category, size: 48, color: t.tint),
            const SizedBox(width: 14),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(t.name, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                const SizedBox(height: 4),
                Wrap(spacing: 6, runSpacing: 4, children: [
                  if (t.name != t.category.label) TintChip(t.category.label, t.category.color),
                  TintChip('${t.widthCm}×${t.depthCm} cm', Palette.muted),
                ]),
                const SizedBox(height: 4),
                Text(
                  t.unitCost > 0
                      ? '${formatMoney(t.unitCost)}/unit · ${formatMoney(t.unitCost * placed)} total'
                      : 'No price set',
                  style: TextStyle(fontSize: 12, color: t.unitCost > 0 ? Palette.ok : Palette.muted),
                ),
                const SizedBox(height: 6),
                SlimBar(t.availableQty == 0 ? 0 : placed / t.availableQty, over ? Palette.error : t.tint, height: 5),
              ]),
            ),
            const SizedBox(width: 12),
            Column(crossAxisAlignment: CrossAxisAlignment.end, children: [
              Text('$placed / ${t.availableQty}',
                  style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold, color: over ? Palette.error : Palette.ink)),
              Text(over ? 'over by ${placed - t.availableQty}' : 'placed / avail.',
                  style: TextStyle(fontSize: 11, color: over ? Palette.error : Palette.muted)),
            ]),
            if (onDelete != null)
              IconButton(tooltip: 'Delete', onPressed: onDelete, icon: const Icon(Icons.delete_outline, color: Palette.muted)),
          ]),
        ),
      ),
    );
  }
}

/// Add/edit an equipment type; returns the edited type, or null when cancelled.
class _TypeDialog extends StatefulWidget {
  const _TypeDialog({required this.initial});

  final EquipmentType initial;

  @override
  State<_TypeDialog> createState() => _TypeDialogState();
}

class _TypeDialogState extends State<_TypeDialog> {
  late final _name = TextEditingController(text: widget.initial.name);
  late final _width = TextEditingController(text: '${widget.initial.widthCm}');
  late final _depth = TextEditingController(text: '${widget.initial.depthCm}');
  late final _qty = TextEditingController(text: '${widget.initial.availableQty}');
  late final _cost = TextEditingController(text: widget.initial.unitCost == 0 ? '' : '${widget.initial.unitCost}');
  late Category _category = widget.initial.category;
  late String? _colorHex = widget.initial.colorHex;

  @override
  void dispose() {
    for (final c in [_name, _width, _depth, _qty, _cost]) {
      c.dispose();
    }
    super.dispose();
  }

  List<String> get _errors => [
        if (_name.text.trim().isEmpty) 'Name cannot be empty',
        if (parseIntOrZero(_width.text) <= 0 || parseIntOrZero(_depth.text) <= 0) 'Size must be greater than 0',
        if (_qty.text.trim().isEmpty) 'Enter a quantity (0 or more)',
      ];

  @override
  Widget build(BuildContext context) {
    void changed(String _) => setState(() {});
    final errors = _errors;
    return AlertDialog(
      icon: CategoryBadge(_category, size: 40, color: parseHexColor(_colorHex) ?? _category.color),
      title: Text(widget.initial.id == 0 ? 'Add equipment' : 'Edit equipment'),
      content: SingleChildScrollView(
        child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          TextField(controller: _name, decoration: const InputDecoration(labelText: 'Name'), maxLength: 30, onChanged: changed),
          const SizedBox(height: 4),
          DropdownButtonFormField<Category>(
            initialValue: _category,
            decoration: const InputDecoration(labelText: 'Type'),
            items: [
              for (final c in Category.values)
                DropdownMenuItem(
                  value: c,
                  child: Row(children: [CategoryBadge(c, size: 24), const SizedBox(width: 10), Text(c.label)]),
                ),
            ],
            onChanged: (c) => setState(() => _category = c ?? _category),
          ),
          const SizedBox(height: 12),
          Row(children: [
            Expanded(child: NumberField(label: 'Width', suffix: 'cm', controller: _width, onChanged: changed)),
            const SizedBox(width: 8),
            Expanded(child: NumberField(label: 'Depth', suffix: 'cm', controller: _depth, onChanged: changed)),
          ]),
          const SizedBox(height: 12),
          Row(children: [
            Expanded(child: NumberField(label: 'Available qty', controller: _qty, onChanged: changed)),
            const SizedBox(width: 8),
            Expanded(child: NumberField(label: 'Unit cost', prefix: currency, maxDigits: 7, controller: _cost, onChanged: changed)),
          ]),
          const SizedBox(height: 12),
          const Text('Colour', style: TextStyle(color: Palette.muted)),
          const SizedBox(height: 6),
          Wrap(spacing: 6, runSpacing: 6, children: [
            _Swatch(color: _category.color, selected: _colorHex == null, label: 'A', onTap: () => setState(() => _colorHex = null)),
            for (final c in typeSwatches)
              _Swatch(color: c, selected: _colorHex == toHex(c), onTap: () => setState(() => _colorHex = toHex(c))),
          ]),
          for (final e in errors)
            Padding(
              padding: const EdgeInsets.only(top: 6),
              child: Text('• $e', style: const TextStyle(color: Palette.error, fontSize: 12)),
            ),
        ]),
      ),
      actions: [
        TextButton(onPressed: () => Navigator.pop(context), child: const Text('Cancel')),
        TextButton(
          onPressed: errors.isEmpty
              ? () => Navigator.pop(
                    context,
                    widget.initial.copyWith(
                      name: _name.text.trim(),
                      category: _category,
                      widthCm: parseIntOrZero(_width.text),
                      depthCm: parseIntOrZero(_depth.text),
                      availableQty: parseIntOrZero(_qty.text),
                      unitCost: parseIntOrZero(_cost.text),
                      colorHex: () => _colorHex,
                    ),
                  )
              : null,
          child: const Text('Save'),
        ),
      ],
    );
  }
}

class _Swatch extends StatelessWidget {
  const _Swatch({required this.color, required this.selected, required this.onTap, this.label});

  final Color color;
  final bool selected;
  final VoidCallback onTap;
  final String? label;

  @override
  Widget build(BuildContext context) {
    return GestureDetector(
      onTap: onTap,
      child: Container(
        width: 30,
        height: 30,
        decoration: BoxDecoration(
          color: color,
          shape: BoxShape.circle,
          border: selected ? Border.all(color: Colors.white, width: 3) : null,
          boxShadow: selected ? [BoxShadow(color: color.withValues(alpha: 0.6), spreadRadius: 2)] : null,
        ),
        alignment: Alignment.center,
        child: label == null ? null : Text(label!, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.bold, fontSize: 11)),
      ),
    );
  }
}
