import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:provider/provider.dart';

import '../../domain/planning.dart';
import '../../domain/validation.dart';
import '../../state/booth_controller.dart';
import '../theme.dart';
import '../widgets.dart';

/// Setup checklist built from the layout: Required / Installed / Remaining per equipment type.
class ChecklistScreen extends StatelessWidget {
  const ChecklistScreen({super.key});

  @override
  Widget build(BuildContext context) {
    final c = context.watch<BoothController>();
    final rows = c.state.checklist;
    final errors = c.state.issues.errors;
    final required = rows.fold<int>(0, (a, r) => a + r.required);
    final done = rows.fold<int>(0, (a, r) => a + (r.installed < r.required ? r.installed : r.required));
    final surplus = rows.fold<int>(0, (a, r) => a + r.surplus);
    final finished = required > 0 && done == required && surplus == 0;
    final pct = required == 0 ? 0 : done * 100 ~/ required;

    return Scaffold(
      appBar: gradientAppBar(context, 'Setup checklist', subtitle: 'Updates automatically with the layout'),
      body: ListView(padding: const EdgeInsets.all(16), children: [
        if (errors.isNotEmpty) ...[
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: Palette.errorBg,
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: Palette.error.withValues(alpha: 0.25)),
            ),
            child: Row(children: [
              const Icon(Icons.warning, color: Palette.error, size: 20),
              const SizedBox(width: 10),
              Expanded(
                child: Text('Layout has ${count(errors.length, 'issue')} — check before installing',
                    style: const TextStyle(color: Palette.error, fontWeight: FontWeight.w600)),
              ),
            ]),
          ),
          const SizedBox(height: 12),
        ],
        HeroCard(gradient: finished ? Gradients.mint : Gradients.ocean, children: [
          Row(children: [
            ProgressRing(
              progress: required == 0 ? 0 : done / required,
              size: 100,
              child: Column(mainAxisSize: MainAxisSize.min, children: [
                Text('$pct%', style: const TextStyle(color: Colors.white, fontSize: 22, fontWeight: FontWeight.bold)),
                Text('done', style: TextStyle(color: Colors.white.withValues(alpha: 0.85), fontSize: 11)),
              ]),
            ),
            const SizedBox(width: 18),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text('Overall setup progress', style: TextStyle(color: Colors.white.withValues(alpha: 0.85))),
                Text('$done / $required items',
                    style: const TextStyle(color: Colors.white, fontSize: 20, fontWeight: FontWeight.bold)),
                Text(
                  surplus > 0
                      ? '${count(surplus, 'extra item')} to remove'
                      : finished
                          ? 'Everything is installed'
                          : '${count(required - done, 'item')} still to install',
                  style: TextStyle(color: Colors.white.withValues(alpha: 0.9), fontSize: 12),
                ),
              ]),
            ),
          ]),
          HeroStats([('$required', 'Needed'), ('$done', 'Installed'), ('${required - done}', 'Left'), ('${rows.length}', 'Types')]),
        ]),
        if (rows.isEmpty)
          const EmptyState(
            icon: Icons.checklist,
            title: 'Checklist is empty',
            body: 'The layout has no equipment yet. Add items in the layout editor to build the checklist.',
          ),
        for (final r in rows) ...[
          const SizedBox(height: 12),
          _ChecklistCard(key: ValueKey(r.typeId), row: r, onSet: (q) => c.setInstalled(r.typeId, q)),
        ],
      ]),
    );
  }
}

class _ChecklistCard extends StatefulWidget {
  const _ChecklistCard({super.key, required this.row, required this.onSet});

  final ChecklistRow row;
  final ValueChanged<int> onSet;

  @override
  State<_ChecklistCard> createState() => _ChecklistCardState();
}

class _ChecklistCardState extends State<_ChecklistCard> {
  late final _text = TextEditingController(text: '${widget.row.installed}');
  final _focus = FocusNode();

  @override
  void didUpdateWidget(_ChecklistCard old) {
    super.didUpdateWidget(old);
    // keep the field in step with the stored value, without fighting the user while they type
    if (!_focus.hasFocus && int.tryParse(_text.text) != widget.row.installed) {
      _text.text = '${widget.row.installed}';
    }
  }

  @override
  void dispose() {
    _text.dispose();
    _focus.dispose();
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    final row = widget.row;
    final complete = row.required > 0 && row.remaining == 0 && row.surplus == 0;
    final c = row.category.color;
    final shown = row.installed < row.required ? row.installed : row.required;
    return Card(
      clipBehavior: Clip.antiAlias,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(20),
        side: row.surplus > 0
            ? BorderSide(color: Palette.error.withValues(alpha: 0.6), width: 1.5)
            : complete
                ? BorderSide(color: Palette.ok.withValues(alpha: 0.5), width: 1.5)
                : BorderSide.none,
      ),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Container(
          padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
          decoration: BoxDecoration(gradient: LinearGradient(colors: [c.withValues(alpha: 0.22), c.withValues(alpha: 0.04)])),
          child: Row(children: [
            CategoryBadge(row.category),
            const SizedBox(width: 10),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(row.name, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                Text('$shown / ${row.required} installed', style: const TextStyle(fontSize: 11, color: Palette.muted)),
              ]),
            ),
            if (complete)
              const TintChip('Complete', Palette.ok, icon: Icons.check_circle)
            else if (row.surplus > 0)
              TintChip('Extra ${row.surplus}', Palette.error, icon: Icons.warning),
          ]),
        ),
        Padding(
          padding: const EdgeInsets.fromLTRB(14, 12, 14, 14),
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            SlimBar(row.required == 0 ? 0 : shown / row.required, complete ? Palette.ok : c),
            const SizedBox(height: 12),
            Row(children: [
              Expanded(child: TintStat('Required', '${row.required}', Palette.primary)),
              const SizedBox(width: 8),
              Expanded(
                flex: 2,
                child: Column(children: [
                  const Text('Installed', style: TextStyle(fontSize: 12, color: Palette.muted)),
                  const SizedBox(height: 4),
                  Row(mainAxisAlignment: MainAxisAlignment.center, children: [
                    IconButton.filledTonal(
                      key: Key('dec-${row.typeId}'),
                      tooltip: 'Decrease',
                      onPressed: row.installed > 0 ? () => widget.onSet(row.installed - 1) : null,
                      icon: const Icon(Icons.remove),
                    ),
                    SizedBox(
                      width: 60,
                      child: TextField(
                        key: Key('installed-${row.typeId}'),
                        controller: _text,
                        focusNode: _focus,
                        textAlign: TextAlign.center,
                        keyboardType: TextInputType.number,
                        style: const TextStyle(fontSize: 16, fontWeight: FontWeight.bold),
                        inputFormatters: [FilteringTextInputFormatter.digitsOnly, LengthLimitingTextInputFormatter(4)],
                        onChanged: (v) {
                          final n = int.tryParse(v);
                          if (n != null) widget.onSet(n);
                        },
                      ),
                    ),
                    IconButton.filledTonal(
                      key: Key('inc-${row.typeId}'),
                      tooltip: 'Increase',
                      onPressed: () => widget.onSet(row.installed + 1),
                      icon: const Icon(Icons.add),
                    ),
                  ]),
                ]),
              ),
              const SizedBox(width: 8),
              Expanded(child: TintStat('Remaining', '${row.remaining}', row.remaining == 0 ? Palette.ok : Palette.orange)),
            ]),
            if (row.surplus > 0)
              Padding(
                padding: const EdgeInsets.only(top: 10),
                child: Row(children: [
                  const Icon(Icons.warning, color: Palette.error, size: 18),
                  const SizedBox(width: 6),
                  Expanded(
                    child: Text('${row.surplus} extra — remove',
                        style: const TextStyle(color: Palette.error, fontWeight: FontWeight.bold)),
                  ),
                  _QuickAction('Set to ${row.required}', Icons.remove, Palette.error, () => widget.onSet(row.required)),
                ]),
              )
            else if (row.remaining > 0)
              Padding(
                padding: const EdgeInsets.only(top: 10),
                child: Align(
                  alignment: Alignment.centerRight,
                  child: _QuickAction('Mark all ${row.required} installed', Icons.check_circle, Palette.ok, () => widget.onSet(row.required)),
                ),
              ),
          ]),
        ),
      ]),
    );
  }
}

class _QuickAction extends StatelessWidget {
  const _QuickAction(this.label, this.icon, this.color, this.onTap);

  final String label;
  final IconData icon;
  final Color color;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    return Material(
      color: color.withValues(alpha: 0.10),
      borderRadius: BorderRadius.circular(50),
      child: InkWell(
        borderRadius: BorderRadius.circular(50),
        onTap: onTap,
        child: Padding(
          padding: const EdgeInsets.symmetric(horizontal: 12, vertical: 7),
          child: Row(mainAxisSize: MainAxisSize.min, children: [
            Icon(icon, color: color, size: 16),
            const SizedBox(width: 4),
            Text(label, style: TextStyle(color: color, fontWeight: FontWeight.w600)),
          ]),
        ),
      ),
    );
  }
}
