import 'package:flutter/material.dart';
import 'package:go_router/go_router.dart';
import 'package:provider/provider.dart';

import 'data/app_settings.dart';
import 'data/booth_repository.dart';
import 'state/booth_controller.dart';
import 'ui/screens/booth_list_screen.dart';
import 'ui/screens/booth_setup_screen.dart';
import 'ui/screens/catalog_screen.dart';
import 'ui/screens/checklist_screen.dart';
import 'ui/screens/editor_screen.dart';
import 'ui/screens/settings_screen.dart';
import 'ui/screens/versions_screen.dart';
import 'ui/theme.dart';

/// Screen map:
///   /                         booth list (home)
///   /settings                 preferences and role switch
///   /new                      new booth form
///   /booth/:id                layout editor
///   /booth/:id/setup|catalog|checklist|versions
GoRouter buildRouter() => GoRouter(
      routes: [
        GoRoute(
          path: '/',
          builder: (_, _) => const BoothListScreen(),
          routes: [
            GoRoute(path: 'settings', builder: (_, _) => const SettingsScreen()),
            GoRoute(path: 'new', builder: (_, _) => const BoothSetupScreen.create()),
            GoRoute(
              path: 'booth/:id',
              builder: (_, s) => BoothScope(id: _id(s), child: const EditorScreen()),
              routes: [
                GoRoute(path: 'setup', builder: (_, s) => BoothScope(id: _id(s), child: const BoothSetupScreen.edit())),
                GoRoute(path: 'catalog', builder: (_, s) => BoothScope(id: _id(s), child: const CatalogScreen())),
                GoRoute(path: 'checklist', builder: (_, s) => BoothScope(id: _id(s), child: const ChecklistScreen())),
                GoRoute(path: 'versions', builder: (_, s) => BoothScope(id: _id(s), child: const VersionsScreen())),
              ],
            ),
          ],
        ),
      ],
    );

int _id(GoRouterState s) => int.tryParse(s.pathParameters['id'] ?? '') ?? 0;

class BoothApp extends StatefulWidget {
  const BoothApp({super.key, required this.repo, required this.settings});

  final BoothRepository repo;
  final AppSettings settings;

  @override
  State<BoothApp> createState() => _BoothAppState();
}

class _BoothAppState extends State<BoothApp> {
  late final GoRouter _router = buildRouter();

  @override
  Widget build(BuildContext context) {
    return MultiProvider(
      providers: [
        Provider.value(value: widget.repo),
        ChangeNotifierProvider.value(value: widget.settings),
        Provider(create: (_) => BoothControllerCache(widget.repo, widget.settings), dispose: (_, c) => c.disposeAll()),
      ],
      child: MaterialApp.router(
        title: 'Booth Layout Designer',
        debugShowCheckedModeBanner: false,
        theme: buildTheme(),
        routerConfig: _router,
      ),
    );
  }
}

/// One [BoothController] per open booth, shared by all of that booth's screens
/// (editor, setup, catalog, checklist, versions) and disposed when the last one closes.
class BoothControllerCache {
  BoothControllerCache(this.repo, this.settings);

  final BoothRepository repo;
  final AppSettings settings;
  final _entries = <int, (BoothController, int)>{};

  BoothController acquire(int id) {
    final e = _entries[id];
    if (e != null) {
      _entries[id] = (e.$1, e.$2 + 1);
      return e.$1;
    }
    final c = BoothController(repo, id, minAisleCm: () => settings.minAisleCm);
    _entries[id] = (c, 1);
    return c;
  }

  void release(int id) {
    final e = _entries[id];
    if (e == null) return;
    if (e.$2 <= 1) {
      _entries.remove(id);
      e.$1.dispose();
    } else {
      _entries[id] = (e.$1, e.$2 - 1);
    }
  }

  void disposeAll() {
    for (final e in _entries.values) {
      e.$1.dispose();
    }
    _entries.clear();
  }
}

/// Provides the booth's controller to [child]; shows a spinner until loaded and a message if the booth is gone.
class BoothScope extends StatefulWidget {
  const BoothScope({super.key, required this.id, required this.child});

  final int id;
  final Widget child;

  @override
  State<BoothScope> createState() => _BoothScopeState();
}

class _BoothScopeState extends State<BoothScope> {
  late final BoothControllerCache _cache = context.read<BoothControllerCache>();
  late final BoothController _controller = _cache.acquire(widget.id);

  @override
  void initState() {
    super.initState();
    _controller.addListener(_showError);
  }

  void _showError() {
    final route = ModalRoute.of(context);
    if (route != null && !route.isCurrent) return; // only the screen on top reports it
    final e = _controller.takeError();
    if (e != null && mounted) {
      ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e), backgroundColor: const Color(0xFFD32F2F)));
    }
  }

  @override
  void dispose() {
    _controller.removeListener(_showError);
    _cache.release(widget.id);
    super.dispose();
  }

  @override
  Widget build(BuildContext context) {
    return ChangeNotifierProvider.value(
      value: _controller,
      child: Consumer<BoothController>(
        builder: (context, c, _) {
          final s = c.state;
          if (!s.loaded) return const Scaffold(body: Center(child: CircularProgressIndicator()));
          if (s.booth == null) {
            return Scaffold(appBar: AppBar(), body: const Center(child: Text('Booth not found')));
          }
          return widget.child;
        },
      ),
    );
  }
}
