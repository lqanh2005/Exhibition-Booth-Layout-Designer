import 'dart:io';

import 'package:flutter/material.dart';
import 'package:path/path.dart' as p;
import 'package:path_provider/path_provider.dart';
import 'package:shared_preferences/shared_preferences.dart';
import 'package:sqflite/sqflite.dart' as mobile;
import 'package:sqflite_common_ffi/sqflite_ffi.dart' as ffi;

import 'app.dart';
import 'data/app_settings.dart';
import 'data/booth_repository.dart';

Future<void> main() async {
  WidgetsFlutterBinding.ensureInitialized();

  // Android and iOS use the platform SQLite plugin; Windows (handy for development) uses the FFI build.
  final bool desktop = Platform.isWindows || Platform.isLinux || Platform.isMacOS;
  final mobile.DatabaseFactory factory;
  final String dir;
  if (desktop) {
    ffi.sqfliteFfiInit();
    factory = ffi.databaseFactoryFfi;
    dir = (await getApplicationSupportDirectory()).path;
  } else {
    factory = mobile.databaseFactory;
    dir = await mobile.getDatabasesPath();
  }
  final db = await openAppDatabase(factory, p.join(dir, 'booth.db'));
  final prefs = await SharedPreferences.getInstance();

  runApp(BoothApp(repo: BoothRepository(db), settings: AppSettings(prefs)));
}
