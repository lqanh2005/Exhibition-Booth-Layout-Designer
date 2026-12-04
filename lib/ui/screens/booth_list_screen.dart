import 'dart:async';

import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import '../../data/app_settings.dart';
import '../../data/booth_repository.dart';
import '../../domain/planning.dart';
import '../../domain/validation.dart';
import '../booth_painter.dart';
import '../theme.dart';
import '../widgets.dart';

const _accents = [Palette.primary, Palette.teal, Palette.purple, Palette.orange];

/// Home: every booth as a card with a layout thumbnail, search, and the "Add booth" button.
class BoothListScreen extends StatefulWidget {
  const BoothListScreen({super.key});

  @override
  State<BoothListScreen> createState() => _BoothListScreenState();
}

class _BoothListScreenState extends State<BoothListScreen> {
  late final BoothRepository _repo = context.read<BoothRepository>();
  StreamSubscription<void>? _sub;
  List<BoothSummary>? _booths;
  String _query = '';
  final _search = TextEditingController();

  @override
  void initState() {
    super.initState();
    _sub = _repo.changes.listen((_) => _load());
    _load();
  }

  Future<void> _load() async {
    try {
      final all = await _repo.summaries();
      if (mounted) setState(() => _booths = all);
    } catch (e) {
      if (mounted) showErrorDialog(context, 'Could not load the booths. $e');
    }
  }

  @override
  void dispose() {
    _sub?.cancel();
    _search.dispose();
    super.dispose();
  }

  Future<void> _delete(BoothSummary s) async {
    final ok = await confirm(context,
        title: 'Delete booth?',
        body: 'Booth "${s.booth.name}" and its layout, checklist and versions will be deleted permanently.',
        action: 'Delete',
        destructive: true);
    if (!ok) return;
    try {
      await _repo.deleteBooth(s.booth.id);
    } catch (e) {
      if (mounted) showErrorDialog(context, 'Could not delete the booth. $e');
    }
  }

  @override
  Widget build(BuildContext context) {
    final settings = context.watch<AppSettings>();
    final booths = _booths;
    final designer = settings.canEditLayout;
    var shown = booths == null
        ? <BoothSummary>[]
        : booths.where((b) => _query.trim().isEmpty || b.booth.name.toLowerCase().contains(_query.trim().toLowerCase())).toList();
    shown = switch (settings.boothSort) {
      BoothSort.oldest => shown,
      BoothSort.newest => shown.reversed.toList(),
      BoothSort.name => [...shown]..sort((a, b) => a.booth.name.toLowerCase().compareTo(b.booth.name.toLowerCase())),
    };

    return Scaffold(
      appBar: gradientAppBar(
        context,
        'Booth Layout Designer',
        subtitle: designer ? 'Designer · pick a booth to edit' : 'Installer · pick a booth to set up',
        showBack: false,
        actions: [
          IconButton(
            tooltip: 'Settings',
            icon: const Icon(Icons.settings),
            onPressed: () => context.push('/settings'),
          ),
        ],
      ),
      floatingActionButton: designer
          ? FloatingActionButton.extended(
              key: const Key('addBooth'),
              onPressed: () => context.push('/new'),
              icon: const Icon(Icons.add),
              label: const Text('Add booth'),
            )
          : null,
      body: booths == null
          ? const Center(child: CircularProgressIndicator())
          : LayoutBuilder(builder: (context, box) {
              final columns = (box.maxWidth / 340).floor().clamp(1, 4);
              return CustomScrollView(slivers: [
                SliverPadding(
                  padding: const EdgeInsets.fromLTRB(16, 16, 16, 0),
                  sliver: SliverList.list(children: [
                    _Hero(booths: booths, role: settings.role),
                    const SizedBox(height: 14),
                    if (booths.isEmpty)
                      EmptyState(
                        icon: Icons.storefront,
                        title: 'No booths yet',
                        body: designer
                            ? 'Tap "Add booth" to enter the size, grid and entrance position.'
                            : 'Switch to the Designer role in Settings to create a booth.',
                      )
                    else ...[
                      TextField(
                        controller: _search,
                        decoration: InputDecoration(
                          hintText: 'Search booths',
                          prefixIcon: const Icon(Icons.search, color: Palette.primary),
                          suffixIcon: _query.isEmpty
                              ? null
                              : IconButton(
                                  tooltip: 'Clear search',
                                  icon: const Icon(Icons.close),
                                  onPressed: () => setState(() {
                                    _search.clear();
                                    _query = '';
                                  }),
                                ),
                          filled: true,
                          fillColor: Colors.white,
                          border: OutlineInputBorder(borderRadius: BorderRadius.circular(30), borderSide: BorderSide.none),
                        ),
                        onChanged: (v) => setState(() => _query = v),
                      ),
                      Padding(
                        padding: const EdgeInsets.fromLTRB(4, 14, 4, 8),
                        child: Row(children: [
                          const Text('Your booths', style: TextStyle(fontSize: 16, fontWeight: FontWeight.bold)),
                          Text('  ${shown.length} of ${booths.length}', style: const TextStyle(color: Palette.muted)),
                          const Spacer(),
                          PopupMenuButton<BoothSort>(
                            tooltip: 'Sort',
                            initialValue: settings.boothSort,
                            onSelected: settings.setBoothSort,
                            itemBuilder: (_) => const [
                              PopupMenuItem(value: BoothSort.oldest, child: Text('Oldest first')),
                              PopupMenuItem(value: BoothSort.newest, child: Text('Newest first')),
                              PopupMenuItem(value: BoothSort.name, child: Text('By name')),
                            ],
                            child: const Padding(padding: EdgeInsets.all(6), child: Icon(Icons.sort, color: Palette.muted)),
                          ),
                        ]),
                      ),
                      if (shown.isEmpty)
                        EmptyState(icon: Icons.search_off, title: 'No booth matches "${_query.trim()}"', body: 'Try another name.'),
                    ],
                  ]),
                ),
                SliverPadding(
                  padding: const EdgeInsets.fromLTRB(16, 0, 16, 96),
                  sliver: SliverGrid.builder(
                    gridDelegate: SliverGridDelegateWithFixedCrossAxisCount(
                      crossAxisCount: columns,
                      mainAxisSpacing: 14,
                      crossAxisSpacing: 14,
                      mainAxisExtent: 278,
                    ),
                    itemCount: shown.length,
                    itemBuilder: (context, i) {
                      final s = shown[i];
                      return _BoothCard(
                        summary: s,
                        accent: _accents[s.booth.id % _accents.length],
                        lastOpened: settings.lastBoothId == s.booth.id,
                        onOpen: () => context.push('/booth/${s.booth.id}'),
                        onDelete: designer ? () => _delete(s) : null,
                      );
                    },
                  ),
                ),
              ]);
            }),
    );
  }
}

class _Hero extends StatelessWidget {
  const _Hero({required this.booths, required this.role});

  final List<BoothSummary> booths;
  final UserRole role;

  @override
  Widget build(BuildContext context) {
    final area = booths.fold<int>(0, (a, s) => a + s.booth.widthCm * s.booth.depthCm) ~/ 10000;
    final items = booths.fold<int>(0, (a, s) => a + s.items.length);
    return HeroCard(children: [
      HeroHeader(
        icon: Icons.storefront,
        overline: role == UserRole.designer ? 'Designer mode' : 'Installer mode',
        title: 'Exhibition booths',
        subtitle: 'Arrange · validate · track setup',
      ),
      HeroStats([('${booths.length}', 'Booths'), ('$area m²', 'Area'), ('$items', 'Items')]),
    ]);
  }
}

/// Booth card: layout thumbnail on top (with its items), details and status below.
class _BoothCard extends StatelessWidget {
  const _BoothCard({required this.summary, required this.accent, required this.lastOpened, required this.onOpen, this.onDelete});

  final BoothSummary summary;
  final Color accent;
  final bool lastOpened;
  final VoidCallback onOpen;
  final VoidCallback? onDelete;

  @override
  Widget build(BuildContext context) {
    final b = summary.booth;
    final errors = validate(b, summary.types, summary.items);
    final cost = layoutCost(summary.types, summary.items);
    return Card(
      clipBehavior: Clip.antiAlias,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.circular(22),
        side: lastOpened ? BorderSide(color: accent, width: 2) : BorderSide.none,
      ),
      child: InkWell(
        onTap: onOpen,
        onLongPress: onDelete,
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          Expanded(
            child: Container(
              decoration: BoxDecoration(
                gradient: LinearGradient(
                  begin: Alignment.topCenter,
                  end: Alignment.bottomCenter,
                  colors: [accent.withValues(alpha: 0.16), accent.withValues(alpha: 0.04)],
                ),
              ),
              padding: const EdgeInsets.all(14),
              child: Stack(children: [
                Center(child: BoothThumbnail(booth: b, types: summary.types, items: summary.items)),
                Positioned(
                  top: 0,
                  right: 0,
                  child: Row(children: [
                    if (lastOpened) ...[TintChip('Last opened', accent, icon: Icons.history), const SizedBox(width: 6)],
                    if (summary.items.isNotEmpty)
                      errors.isEmpty
                          ? const TintChip('Valid', Palette.ok)
                          : TintChip(count(errors.length, 'issue'), Palette.error),
                  ]),
                ),
              ]),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(16, 10, 4, 12),
            child: Row(children: [
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Text(b.name, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 16, fontWeight: FontWeight.w600)),
                  const SizedBox(height: 2),
                  Text('${metres(b.widthCm)} × ${metres(b.depthCm)} · grid ${b.gridCm} cm',
                      maxLines: 1, style: const TextStyle(fontSize: 12, color: Palette.muted)),
                  const SizedBox(height: 6),
                  SingleChildScrollView(
                    scrollDirection: Axis.horizontal,
                    child: Row(children: [
                      TintChip(count(summary.items.length, 'item'), accent, icon: Icons.inventory_2),
                      const SizedBox(width: 6),
                      TintChip(b.entranceSide.label, Palette.purple, icon: Icons.meeting_room),
                      if (cost > 0) ...[const SizedBox(width: 6), TintChip(formatMoney(cost), Palette.ok)],
                    ]),
                  ),
                ]),
              ),
              if (onDelete != null)
                IconButton(tooltip: 'Delete', onPressed: onDelete, icon: const Icon(Icons.delete_outline, color: Palette.muted)),
              Icon(Icons.chevron_right, color: accent),
            ]),
          ),
        ]),
      ),
    );
  }
}
