import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../../domain/geometry.dart';
import '../../domain/validation.dart';
import '../../state/booth_controller.dart';
import '../editor/editor_parts.dart';
import '../editor/layout_board.dart';
import '../editor/share_layout.dart';
import '../theme.dart';
import '../widgets.dart';
import 'versions_screen.dart';

/// The layout editor: the booth floor with its items, the equipment library and the issue list.
class EditorScreen extends StatefulWidget {
  const EditorScreen({super.key});

  @override
  State<EditorScreen> createState() => _EditorScreenState();
}

class _EditorScreenState extends State<EditorScreen> {
  late final BoothController _c = context.read<BoothController>();
  late final AppSettings _settings = context.read<AppSettings>();
  int? _selected;
  double _zoom = 1;
  int _lastErrorCount = 0;

  @override
  void initState() {
    super.initState();
    _settings.setLastBoothId(_c.boothId);
    _lastErrorCount = _c.state.issues.errors.length;
    _c.addListener(_onState);
  }

  @override
  void dispose() {
    _c.removeListener(_onState);
    super.dispose();
  }

  /// Buzzes when a change creates a new error; drops the selection when its item is gone.
  void _onState() {
    final s = _c.state;
    final errors = s.issues.errors.length;
    if (errors > _lastErrorCount && _settings.haptics) HapticFeedback.heavyImpact();
    _lastErrorCount = errors;
    if (_selected != null && s.item(_selected) == null && mounted) setState(() => _selected = null);
  }

  void _toast(String msg, {String? action, VoidCallback? onAction}) {
    final m = ScaffoldMessenger.of(context);
    m.hideCurrentSnackBar();
    m.showSnackBar(SnackBar(
      content: Text(msg),
      duration: const Duration(seconds: 3),
      action: action == null ? null : SnackBarAction(label: action, onPressed: onAction ?? () {}),
    ));
  }

  Future<void> _add(int typeId) async {
    final id = await _c.addItem(typeId);
    if (id != null && mounted) setState(() => _selected = id);
  }

  void _move(int id, int x, int y) {
    if (_settings.haptics) HapticFeedback.selectionClick();
    _c.moveItem(id, x, y);
  }

  void _delete(int id) {
    final s = _c.state;
    final item = s.item(id);
    if (item == null || item.locked) return;
    final name = s.labels[id] ?? 'Item';
    _c.removeItem(id);
    setState(() => _selected = null);
    _toast('$name deleted', action: 'Undo', onAction: _c.undo);
  }

  Future<void> _duplicate(int id) async {
    final newId = await _c.duplicateItem(id);
    if (newId != null && mounted) {
      setState(() => _selected = newId);
      _toast('Duplicated', action: 'Undo', onAction: _c.undo);
    }
  }

  void _toggleLock(int id) {
    final item = _c.state.item(id);
    if (item == null) return;
    _c.setLocked(id, !item.locked);
    _toast(item.locked ? 'Unlocked' : "Locked — can't be moved or deleted", action: 'Undo', onAction: _c.undo);
  }

  void _nudge(int dx, int dy) {
    final s = _c.state;
    final item = s.item(_selected);
    final type = item == null ? null : s.typeOf(item);
    if (item == null || type == null) return;
    final t = nudgeTarget(itemRect(item, type, s.booth!.gridCm), dx, dy, s.booth!.cols, s.booth!.rows);
    if (t != null) _c.moveItem(item.id, t.$1, t.$2);
  }

  Future<void> _rename(int id) async {
    final s = _c.state;
    final item = s.item(id);
    if (item == null) return;
    final text = TextEditingController(text: item.note);
    final name = await showDialog<String>(
      context: context,
      builder: (c) => AlertDialog(
        icon: const Icon(Icons.edit, color: Palette.purple),
        title: const Text('Rename item'),
        content: Column(mainAxisSize: MainAxisSize.min, children: [
          TextField(
            controller: text,
            autofocus: true,
            maxLength: 40,
            decoration: InputDecoration(labelText: 'Name or note', hintText: s.labels[id]),
          ),
          const Text('Leave empty to use the automatic name.', style: TextStyle(fontSize: 12, color: Palette.muted)),
        ]),
        actions: [
          TextButton(onPressed: () => Navigator.pop(c), child: const Text('Cancel')),
          TextButton(onPressed: () => Navigator.pop(c, text.text), child: const Text('Save')),
        ],
      ),
    );
    if (name != null) await _c.setNote(id, name);
  }

  Future<void> _saveVersion() async {
    final name = await askVersionName(context);
    if (name == null) return;
    await _c.saveVersion(name);
    if (mounted) _toast('Version "$name" saved', action: 'View', onAction: () => context.push('/booth/${_c.boothId}/versions'));
  }

  Future<void> _share() async {
    try {
      await shareLayout(_c.state);
    } catch (e) {
      if (mounted) showErrorDialog(context, 'Could not share the layout. $e');
    }
  }

  @override
  Widget build(BuildContext context) {
    final c = context.watch<BoothController>();
    final settings = context.watch<AppSettings>();
    final editable = settings.canEditLayout;
    final s = c.state;
    final b = s.booth!;
    String path(String p) => '/booth/${c.boothId}/$p';

    final board = Card(
      margin: const EdgeInsets.all(12),
      child: Padding(
        padding: const EdgeInsets.all(12),
        child: Column(children: [
          SingleChildScrollView(
            scrollDirection: Axis.horizontal,
            child: Row(children: [
              s.issues.errors.isEmpty
                  ? const TintChip('Valid', Palette.ok, icon: Icons.check_circle)
                  : TintChip(count(s.issues.errors.length, 'issue'), Palette.error, icon: Icons.warning),
              if (s.issues.warnings.isNotEmpty) ...[
                const SizedBox(width: 8),
                TintChip(count(s.issues.warnings.length, 'warning'), Palette.amber, icon: Icons.info),
              ],
              const SizedBox(width: 8),
              TintChip(count(s.items.length, 'item'), Palette.teal, icon: Icons.inventory_2),
              const SizedBox(width: 8),
              TintChip('${(floorUsage(s) * 100).round()}% floor used', Palette.orange, icon: Icons.pie_chart),
              const SizedBox(width: 8),
              TintChip('Entrance: ${b.entranceSide.label.toLowerCase()}', Palette.purple, icon: Icons.meeting_room),
            ]),
          ),
          const SizedBox(height: 10),
          Expanded(
            child: Stack(children: [
              Positioned.fill(
                child: DecoratedBox(
                  decoration: BoxDecoration(color: const Color(0xFFF2F6FC), borderRadius: BorderRadius.circular(16)),
                  child: Padding(
                    padding: const EdgeInsets.fromLTRB(8, 8, 56, 60),
                    child: LayoutBoard(
                      booth: b,
                      types: s.types,
                      items: s.items,
                      issues: s.issues,
                      labels: s.labels,
                      selectedId: _selected,
                      editable: editable,
                      showLabels: settings.showItemLabels,
                      zoom: _zoom,
                      onZoom: (z) => setState(() => _zoom = z),
                      onSelect: (id) => setState(() => _selected = id),
                      onMove: _move,
                    ),
                  ),
                ),
              ),
              Positioned(top: 8, right: 8, child: ZoomControls(zoom: _zoom, onZoom: (z) => setState(() => _zoom = z))),
              Positioned(
                left: 8,
                right: 8,
                bottom: 8,
                child: Center(
                  child: SelectionBar(
                    state: s,
                    selectedId: _selected,
                    editable: editable,
                    onRotate: c.rotateItem,
                    onDelete: _delete,
                    onMoveInside: c.moveInside,
                    onDuplicate: _duplicate,
                    onToggleLock: _toggleLock,
                    onRename: _rename,
                  ),
                ),
              ),
            ]),
          ),
        ]),
      ),
    );

    return Scaffold(
      appBar: gradientAppBar(
        context,
        b.name,
        subtitle: '${metres(b.widthCm)} × ${metres(b.depthCm)} · grid ${b.gridCm} cm · ${b.cols}×${b.rows} cells',
        actions: [
          if (editable) ...[
            IconButton(tooltip: 'Undo', onPressed: c.canUndo ? c.undo : null, icon: const Icon(Icons.undo), disabledColor: Colors.white38),
            IconButton(tooltip: 'Redo', onPressed: c.canRedo ? c.redo : null, icon: const Icon(Icons.redo), disabledColor: Colors.white38),
          ],
          IconButton(
            key: const Key('openChecklist'),
            tooltip: 'Checklist',
            onPressed: () => context.push(path('checklist')),
            icon: const Icon(Icons.checklist),
          ),
          PopupMenuButton<String>(
            key: const Key('editorMenu'),
            tooltip: 'More',
            onSelected: (v) => switch (v) {
              'save' => _saveVersion(),
              'share' => _share(),
              _ => context.push(path(v)),
            },
            itemBuilder: (_) => [
              if (editable) const PopupMenuItem(value: 'setup', child: ListTile(leading: Icon(Icons.settings), title: Text('Booth setup'))),
              const PopupMenuItem(value: 'catalog', child: ListTile(leading: Icon(Icons.category), title: Text('Equipment catalog'))),
              const PopupMenuItem(value: 'versions', child: ListTile(leading: Icon(Icons.history), title: Text('Versions'))),
              if (editable) const PopupMenuItem(value: 'save', child: ListTile(leading: Icon(Icons.save), title: Text('Save version'))),
              const PopupMenuItem(value: 'share', child: ListTile(leading: Icon(Icons.share), title: Text('Share layout'))),
            ],
          ),
        ],
      ),
      bottomNavigationBar: editable ? LibraryBar(state: s, onAdd: _add) : null,
      body: LayoutBuilder(builder: (context, box) {
        final issuePanel = IssuePanel(
          issues: s.issues,
          alwaysOpen: box.maxWidth >= 840,
          onPick: (id) => setState(() => _selected = id),
        );
        if (box.maxWidth >= 840) {
          final inspector = InspectorCard(
            state: s,
            selectedId: _selected,
            editable: editable,
            onNudge: _nudge,
            onRotate: c.rotateItem,
            onDelete: _delete,
            onDuplicate: _duplicate,
            onToggleLock: _toggleLock,
            onRename: _rename,
          );
          return Row(children: [
            Expanded(child: board),
            SizedBox(
              width: 340,
              child: ListView(padding: const EdgeInsets.fromLTRB(0, 12, 12, 12), children: [
                // errors must be fixed before setup: keep them on top
                if (s.issues.errors.isNotEmpty) ...[issuePanel, const SizedBox(height: 12), inspector]
                else ...[inspector, const SizedBox(height: 12), issuePanel],
                const SizedBox(height: 12),
                LayoutStatsCard(state: s),
              ]),
            ),
          ]);
        }
        return Column(children: [
          Expanded(child: board),
          Padding(padding: const EdgeInsets.fromLTRB(12, 0, 12, 8), child: issuePanel),
        ]);
      }),
    );
  }
}
