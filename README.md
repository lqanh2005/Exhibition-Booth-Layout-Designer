# Exhibition Booth Layout Designer

<img src="docs/app-icon.png" width="96" alt="App icon">

A cross-platform app (Compose Multiplatform) for laying out an exhibition booth on a grid, checking the layout for problems, and tracking the setup checklist.

The same code runs on:
- **Android**
- **Windows desktop**
- **iOS**: the target is declared, but building it needs a Mac.

## Running the app

Requirements: JDK 17 or newer and the Android SDK (already installed if you use Android Studio).

| Purpose | Command |
|---|---|
| Run the desktop (Windows) app | `.\gradlew.bat :composeApp:run` |
| Install on an Android emulator or phone | `.\gradlew.bat :composeApp:installDebug` |
| Run all tests | `.\gradlew.bat :composeApp:desktopTest` |

In Android Studio, pick the `composeApp` configuration and press Run to start the Android app.

Where data is stored (SQLite):
- Android: the app's private storage.
- Desktop: `%USERPROFILE%\.exhibition-booth\booth.db`.

## Structure

```
composeApp/src/
  commonMain/kotlin/.../domain/   Model, grid geometry, validation, checklist (pure Kotlin, tested)
  commonMain/kotlin/.../data/     BoothRepository (SQLDelight)
  commonMain/kotlin/.../ui/       Compose screens shared by every platform
  commonMain/sqldelight/          Database schema
  androidMain/, desktopMain/, iosMain/   Per-platform entry points and SQLite drivers
  commonTest/, desktopTest/       Unit tests, end-to-end UI tests, screenshots
tools/make_icon.py                Generates the app icon (Android + desktop)
```

## Essay scenarios

### 1. Fix a blocked entrance, then generate the checklist

1. Tap **Add booth** and keep the defaults: 600 × 400 cm, 50 cm grid, entrance on the **Bottom** side, starting at cell 5, 2 cells wide, 2 cells deep. Tap **Create booth**.
2. In the bottom bar, tap the **Table** chip to add a table.
3. Drag the table into the red hatched zone at the bottom edge. The table and the entrance zone get a red outline, and the issue panel shows **"Table #1 blocks the entrance"**. *(Take a screenshot.)*
4. Drag the table somewhere else. The panel changes to **"Layout is valid"**. *(Take a screenshot.)*
5. Add a few more items, then tap the **Checklist** icon. The checklist lists each equipment type with Required / Installed / Remaining counts. *(Take a screenshot.)*

### 2. Add a table after setup has started

1. Place 3 tables in the layout. Open the **Checklist** and tap **+** twice on the Table row. The Table row shows **Required 3 · Installed 2 · Remaining 1**. *(Take a screenshot.)*
2. Go back to the layout and tap the **Table** chip to add a 4th table. The chip changes to `Table 0/4`.
3. Open the **Checklist** again. The Table row shows **Required 4 · Installed 2 · Remaining 2**: the installed count is kept and the remainder is recalculated. *(Take a screenshot.)*

Tip: if you remove tables after they were installed, the checklist warns **"N extra — remove"**.

### Layout versions

- Use **⋮ → Save version** to save the current layout.
- **⋮ → Versions** lists saved versions, each with a thumbnail and a **Restore** button.
- Restoring replaces the layout with the saved one, but **setup progress is kept**.

## Editor controls

| Action | Touch / mouse | Keyboard (desktop) |
|---|---|---|
| Undo / redo | ↶ ↷ in the top bar | Ctrl+Z / Ctrl+Y (or Ctrl+Shift+Z) |
| Zoom in / out / fit | + − ⛶ on the board, pinch, Ctrl + mouse wheel | Ctrl+= / Ctrl+− / Ctrl+0 |
| Pan when zoomed | drag an empty spot of the floor, or scroll | — |
| Rotate / delete selected | buttons on the floating bar | R / Delete |
| Clear selection | tap an empty spot | Esc |
| Move selected by one cell | arrow pad in the properties panel | Arrow keys |
| Duplicate selected | Duplicate (⋯ menu on phones) | Ctrl+D |
| Lock / unlock selected | Lock (⋯ menu on phones) | L |
| Rename selected | Rename (⋯ menu on phones) | F2 |

Undo covers adding, moving, rotating, deleting items, "Move inside" and restoring a version (last 50 steps, kept while the app is open).

## More features

- **Lock** an item so it can't be dragged, rotated or deleted by accident (a lock badge shows on the tile).
- **Rename** an item ("Info desk") — the name replaces "Table #1" everywhere, including issue messages.
- **Warnings** (amber) are advice and do not make the layout invalid:
  - *Narrow aisle*: an open gap under 90 cm between two items that face each other.
  - *Unreachable*: no free path from the entrance to the item.
- **Catalog**: set a unit cost and a custom colour per equipment type. The layout cost shows in the catalog, the editor and on each booth card.
- **Compare versions**: on a saved version, tap ⇄ to see it next to the current layout with the per-type count changes, moved items and cost difference.
- **Home**: search booths by name; cards show the layout with its items.

## Automatic screenshots

Run `.\gradlew.bat :composeApp:desktopTest`. Screenshots of every screen, including both scenarios above, are saved to `composeApp/build/screenshots/`.
