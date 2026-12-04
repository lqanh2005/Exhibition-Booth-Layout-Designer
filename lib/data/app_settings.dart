import 'package:flutter/foundation.dart';
import 'package:shared_preferences/shared_preferences.dart';

import '../domain/validation.dart';

/// Who is using the app. The designer edits booths and layouts; the installer (setup crew)
/// sees the layout read-only and ticks off the setup checklist.
enum UserRole { designer, installer }

enum BoothSort { oldest, newest, name }

/// User preferences, saved with shared_preferences and restored when the app starts.
class AppSettings extends ChangeNotifier {
  AppSettings(this._prefs);

  final SharedPreferences _prefs;

  static const _kRole = 'role';
  static const _kSort = 'boothSort';
  static const _kGrid = 'defaultGridCm';
  static const _kAisle = 'minAisleCm';
  static const _kLabels = 'showItemLabels';
  static const _kHaptics = 'haptics';
  static const _kLastBooth = 'lastBoothId';

  UserRole get role => UserRole.values.firstWhere((r) => r.name == _prefs.getString(_kRole), orElse: () => UserRole.designer);
  bool get canEditLayout => role == UserRole.designer;

  BoothSort get boothSort =>
      BoothSort.values.firstWhere((s) => s.name == _prefs.getString(_kSort), orElse: () => BoothSort.oldest);

  /// Grid step suggested for new booths.
  int get defaultGridCm => _prefs.getInt(_kGrid) ?? 50;

  /// Gaps narrower than this between two items are flagged as a narrow aisle.
  int get minAisleCm => _prefs.getInt(_kAisle) ?? defaultMinAisleCm;

  bool get showItemLabels => _prefs.getBool(_kLabels) ?? true;
  bool get haptics => _prefs.getBool(_kHaptics) ?? true;

  /// The booth opened most recently (highlighted on the home screen); null if none.
  int? get lastBoothId => _prefs.getInt(_kLastBooth);

  Future<void> setRole(UserRole v) => _save(() => _prefs.setString(_kRole, v.name));
  Future<void> setBoothSort(BoothSort v) => _save(() => _prefs.setString(_kSort, v.name));
  Future<void> setDefaultGridCm(int v) => _save(() => _prefs.setInt(_kGrid, v));
  Future<void> setMinAisleCm(int v) => _save(() => _prefs.setInt(_kAisle, v));
  Future<void> setShowItemLabels(bool v) => _save(() => _prefs.setBool(_kLabels, v));
  Future<void> setHaptics(bool v) => _save(() => _prefs.setBool(_kHaptics, v));
  Future<void> setLastBoothId(int id) => _save(() => _prefs.setInt(_kLastBooth, id));

  Future<void> _save(Future<bool> Function() write) async {
    await write();
    notifyListeners();
  }
}
