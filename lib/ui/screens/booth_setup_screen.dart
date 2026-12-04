import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../../data/booth_repository.dart';
import '../../domain/geometry.dart';
import '../../domain/model.dart';
import '../../state/booth_controller.dart';
import '../booth_painter.dart';
import '../theme.dart';
import '../widgets.dart';

/// Form for a booth's size, grid and entrance, with a live preview and input validation.
class BoothSetupScreen extends StatefulWidget {
  const BoothSetupScreen.create({super.key}) : isNew = true;
  const BoothSetupScreen.edit({super.key}) : isNew = false;

  final bool isNew;

  @override
  State<BoothSetupScreen> createState() => _BoothSetupScreenState();
}

class _BoothSetupScreenState extends State<BoothSetupScreen> {
  late final Booth _initial;
  late final TextEditingController _name, _width, _depth, _grid, _offset, _entW, _clear;
  late EntranceSide _side;
  bool _saving = false;

  @override
  void initState() {
    super.initState();
    _initial = widget.isNew
        ? Booth(
            name: 'New booth',
            widthCm: 600,
            depthCm: 400,
            gridCm: context.read<AppSettings>().defaultGridCm,
            entranceSide: EntranceSide.bottom,
            entranceOffset: 5,
            entranceWidth: 2,
            clearDepth: 2,
          )
        : context.read<BoothController>().state.booth!;
    _name = TextEditingController(text: _initial.name);
    _width = TextEditingController(text: '${_initial.widthCm}');
    _depth = TextEditingController(text: '${_initial.depthCm}');
    _grid = TextEditingController(text: '${_initial.gridCm}');
    _offset = TextEditingController(text: '${_initial.entranceOffset}');
    _entW = TextEditingController(text: '${_initial.entranceWidth}');
    _clear = TextEditingController(text: '${_initial.clearDepth}');
    _side = _initial.entranceSide;
  }

  @override
  void dispose() {
    for (final c in [_name, _width, _depth, _grid, _offset, _entW, _clear]) {
      c.dispose();
    }
    super.dispose();
  }

  Booth get _booth => _initial.copyWith(
        name: _name.text.trim(),
        widthCm: parseIntOrZero(_width.text),
        depthCm: parseIntOrZero(_depth.text),
        gridCm: parseIntOrZero(_grid.text),
        entranceSide: _side,
        entranceOffset: parseIntOrZero(_offset.text),
        entranceWidth: parseIntOrZero(_entW.text),
        clearDepth: parseIntOrZero(_clear.text),
      );

  Future<void> _save() async {
    setState(() => _saving = true);
    final b = _booth;
    if (widget.isNew) {
      try {
        final id = await context.read<BoothRepository>().createBooth(b);
        if (mounted) context.go('/booth/$id');
      } catch (e) {
        if (!mounted) return;
        setState(() => _saving = false);
        showErrorDialog(context, 'Could not create the booth. $e');
      }
    } else {
      await context.read<BoothController>().updateBooth(b);
      if (mounted) context.pop();
    }
  }

  @override
  Widget build(BuildContext context) {
    final b = _booth;
    final errors = boothInputErrors(b);
    void changed(String _) => setState(() {});
    return Scaffold(
      appBar: gradientAppBar(context, widget.isNew ? 'New booth' : 'Booth setup'),
      body: SingleChildScrollView(
        padding: const EdgeInsets.all(16),
        child: Center(
          child: ConstrainedBox(
            constraints: const BoxConstraints(maxWidth: 720),
            child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
              HeroCard(gradient: Gradients.violet, children: [
                HeroHeader(
                  icon: Icons.storefront,
                  title: b.name.isEmpty ? 'Untitled' : b.name,
                  subtitle: widget.isNew ? 'Enter the size, grid and entrance position' : 'Adjust the size, grid and entrance',
                ),
                HeroStats([
                  (metres(b.widthCm), 'Width'),
                  (metres(b.depthCm), 'Depth'),
                  (b.gridCm > 0 ? '${b.cols}×${b.rows}' : '—', 'Cells'),
                  ('${b.widthCm * b.depthCm ~/ 10000} m²', 'Area'),
                ]),
              ]),
              const SizedBox(height: 14),
              SectionCard(title: 'Booth details', icon: Icons.straighten, children: [
                TextField(
                  key: const Key('boothName'),
                  controller: _name,
                  decoration: const InputDecoration(labelText: 'Booth name'),
                  maxLength: 40,
                  onChanged: changed,
                ),
                Row(children: [
                  Expanded(child: NumberField(label: 'Width', suffix: 'cm', controller: _width, onChanged: changed, fieldKey: const Key('width'))),
                  const SizedBox(width: 8),
                  Expanded(child: NumberField(label: 'Depth', suffix: 'cm', controller: _depth, onChanged: changed, fieldKey: const Key('depth'))),
                  const SizedBox(width: 8),
                  Expanded(child: NumberField(label: 'Grid step', suffix: 'cm', controller: _grid, onChanged: changed, fieldKey: const Key('grid'))),
                ]),
              ]),
              const SizedBox(height: 14),
              SectionCard(title: 'Entrance (keep clear)', icon: Icons.meeting_room, color: Palette.purple, children: [
                const Text('Which side is the entrance on?', style: TextStyle(color: Palette.muted)),
                Row(children: [
                  for (final s in EntranceSide.values) ...[
                    if (s != EntranceSide.top) const SizedBox(width: 8),
                    Expanded(child: _SideTile(side: s, selected: s == _side, onTap: () => setState(() => _side = s))),
                  ],
                ]),
                Row(children: [
                  Expanded(child: NumberField(label: 'Start cell', controller: _offset, onChanged: changed, fieldKey: const Key('entranceOffset'))),
                  const SizedBox(width: 8),
                  Expanded(child: NumberField(label: 'Width', suffix: 'cells', controller: _entW, onChanged: changed)),
                  const SizedBox(width: 8),
                  Expanded(child: NumberField(label: 'Depth', suffix: 'cells', controller: _clear, onChanged: changed)),
                ]),
                const Text('Cells are counted from 0, starting at the top-left corner.',
                    style: TextStyle(color: Palette.muted, fontSize: 12)),
              ]),
              const SizedBox(height: 14),
              SectionCard(title: 'Preview', icon: Icons.visibility, color: Palette.teal, children: [
                if (errors.isEmpty) ...[
                  Text('${metres(b.widthCm)} × ${metres(b.depthCm)} · ${b.cols} × ${b.rows} cells',
                      style: const TextStyle(fontWeight: FontWeight.w500)),
                  Center(
                    child: ConstrainedBox(
                      constraints: const BoxConstraints(maxWidth: 460, maxHeight: 320),
                      child: BoothThumbnail(booth: b, showEntranceText: true),
                    ),
                  ),
                ] else
                  for (final e in errors)
                    Row(children: [
                      const Icon(Icons.error_outline, color: Palette.error, size: 18),
                      const SizedBox(width: 8),
                      Expanded(child: Text(e, style: const TextStyle(color: Palette.error))),
                    ]),
              ]),
              const SizedBox(height: 14),
              SizedBox(
                height: 54,
                child: FilledButton.icon(
                  key: const Key('saveBooth'),
                  onPressed: errors.isEmpty && !_saving ? _save : null,
                  style: FilledButton.styleFrom(shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(16))),
                  icon: Icon(widget.isNew ? Icons.add_business : Icons.check),
                  label: Text(widget.isNew ? 'Create booth' : 'Save changes', style: const TextStyle(fontWeight: FontWeight.w600)),
                ),
              ),
              const SizedBox(height: 24),
            ]),
          ),
        ),
      ),
    );
  }
}

class _SideTile extends StatelessWidget {
  const _SideTile({required this.side, required this.selected, required this.onTap});

  final EntranceSide side;
  final bool selected;
  final VoidCallback onTap;

  @override
  Widget build(BuildContext context) {
    final fg = selected ? Colors.white : Palette.purple;
    return Material(
      borderRadius: BorderRadius.circular(14),
      clipBehavior: Clip.antiAlias,
      color: Colors.transparent,
      child: Ink(
        decoration: BoxDecoration(
          gradient: selected ? Gradients.violet : null,
          color: selected ? null : Palette.purple.withValues(alpha: 0.08),
        ),
        child: InkWell(
          onTap: onTap,
          child: Padding(
            padding: const EdgeInsets.symmetric(vertical: 10),
            child: Column(children: [
              Icon(side.icon, color: fg, size: 20),
              Text(side.label, style: TextStyle(color: fg, fontWeight: FontWeight.w600)),
            ]),
          ),
        ),
      ),
    );
  }
}
