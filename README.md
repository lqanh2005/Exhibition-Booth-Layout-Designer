# Exhibition Booth Layout Designer

<img src="docs/app-icon.png" width="96" alt="App icon">

A cross-platform mobile app (**Flutter / Dart**, one codebase for **Android and iOS**) for laying out an exhibition booth on a grid, checking the layout for problems, and tracking the setup checklist.

## Running the app

Requirements: Flutter 3.41+ (Dart 3.11), Android Studio / Android SDK for Android, Xcode on a Mac for iOS.

| Purpose | Command |
|---|---|
| Get packages | `flutter pub get` |
| Run on an Android emulator or phone | `flutter run -d <device>` (list devices with `flutter devices`) |
| Run on Windows (handy when no emulator is available) | `flutter run -d windows` |
| Run all tests | `flutter test` |
| Build an Android APK | `flutter build apk --release` |
| Build for iOS (Mac only) | `flutter build ios` |

## Packages

| Need | Package | Android | iOS |
|---|---|---|---|
| Navigation between screens | `go_router` | ✓ | ✓ |
| Local database (booths, catalog, layout, progress, versions) | `sqflite` (`sqflite_common_ffi` on Windows and in tests) | ✓ | ✓ |
| User preferences | `shared_preferences` | ✓ | ✓ |
| Device integration: system share sheet (layout image + summary) | `share_plus`, `path_provider` | ✓ | ✓ |
| Device integration: vibration on drop and on new errors | `HapticFeedback` (Flutter SDK) | ✓ | ✓ |
| State shared between screens | `provider` (`ChangeNotifier`) | ✓ | ✓ |

## Structure

```
lib/
  main.dart                 opens the SQLite database and preferences, starts the app
  app.dart                  routes (go_router), providers, one BoothController per open booth
  domain/                   pure Dart, no Flutter: the rules (fully unit-tested)
    model.dart              Booth, EquipmentType, PlacedItem, GridRect
    geometry.dart           cells, entrance zone, rotation, first free cell, booth input validation
    validation.dart         errors (overlap, blocked entrance, out of bounds, over stock) and warnings
    planning.dart           checklist, stock, cost, versions (snapshot + diff), undo history
  data/
    booth_repository.dart   SQLite schema and all reads/writes; announces every change
    app_settings.dart       preferences: role, sort order, default grid, aisle width, labels, haptics
  state/booth_controller.dart   loads a booth, recomputes issues/checklist, runs actions one at a time
  ui/                       screens, the booth painter, the editor canvas
test/
  domain_test.dart          rules: the 4 error types, warnings, checklist (incl. surplus), cost, diff, undo
  repository_test.dart      database, data kept after closing and reopening, restore keeps progress
  app_flow_test.dart        the real app on a phone-sized screen: create booth, drag into the entrance, …
```

## Screens

```
Booth list ──► New booth (setup form)
   │  └─► Settings (role, preferences)
   ▼
Layout editor ──► Checklist
   ├─► Booth setup      ├─► Equipment catalog
   └─► Versions (save, restore, compare)   └─► Share layout (system share sheet)
```

## Roles

The topic has two users; **Settings → Role** switches between them for testing (the choice is kept after a restart):
- **Designer**: creates booths, edits the catalog and the layout, saves and restores versions.
- **Installer** (setup crew): sees the layout read-only and records installed equipment on the checklist.

## Main rule (example for the essay)

Booth 600 × 400 cm with a 50 cm grid → 12 × 8 cells. Entrance on the bottom side, start cell 5, 2 cells wide, 2 deep → keep-clear zone = cells x 5–6, y 6–7.
A table is 120 × 60 cm → 3 × 2 cells (rounded up). Dropped at (4, 6) it covers x 4–6, y 6–7, which intersects the zone, so `validate()` returns **"Table #1 blocks the entrance"**; the table and the zone are outlined in red. Moved back to (0, 0) the rectangles no longer intersect and the panel shows **"Layout is valid"**.

## Essay scenarios

### 1. Fix a blocked entrance, then generate the checklist
1. Tap **Add booth**, keep the defaults (600 × 400 cm, 50 cm grid, entrance **Bottom**, start cell 5, 2 wide, 2 deep). Tap **Create booth**.
2. In the equipment library at the bottom, tap **Table**.
3. Drag the table into the red hatched zone at the bottom edge → **"Table #1 blocks the entrance"**. *(Screenshot.)*
4. Drag it away → **"Layout is valid"**. *(Screenshot.)*
5. Add a few more items and tap the **Checklist** icon. *(Screenshot.)*

### 2. Add a table after setup has started
1. Place 3 tables. In the **Checklist**, tap **+** twice on the Table row → **Required 3 · Installed 2 · Remaining 1**. *(Screenshot.)*
2. Go back and add a 4th table (the library shows `0/4`).
3. Open the **Checklist** again → **Required 4 · Installed 2 · Remaining 2**. *(Screenshot.)*

### Invalid input and exceptional cases
- Booth form: start cell 20 → *"Entrance runs past the booth side (12 cells)"*, **Create booth** is disabled.
- Grid step 5 → *"Grid step must be at least 10 cm"*.
- Placing more items than available → *"Chair: 3 placed, only 2 available"* (the extra items are outlined).
- Locked items cannot be dragged, rotated or deleted.

### Data kept after a restart
Close the app completely and open it again: booths, layout, setup progress, versions and the preferences (role, sort order, aisle width…) are all still there. The booth opened last is marked **Last opened**.

## Editor controls

| Action | How |
|---|---|
| Add an item | Tap it in the equipment library (placed at the first free cell) |
| Move | Drag the item (snaps to the grid; a ghost shows where it lands) |
| Select / clear | Tap an item / tap empty floor; tap an issue to select its item |
| Rotate, delete | Buttons on the floating bar |
| Duplicate, rename, lock | ⋯ on the floating bar |
| Zoom | Pinch, or + − ⛶; drag empty floor to pan when zoomed |
| Undo / redo | ↶ ↷ in the top bar (also the "Undo" button on delete/duplicate/lock messages) |
| Save / compare versions | ⋮ → Save version, ⋮ → Versions (⇄ compares a version with now) |
| Share | ⋮ → Share layout: PNG of the floor plan + text summary through the system share sheet |

Warnings (amber) are advice and do not make the layout invalid: *narrow aisle* (gap under the minimum aisle width set in Settings, default 90 cm) and *unreachable* (no free path from the entrance).

The optional 3D extension is not implemented.
