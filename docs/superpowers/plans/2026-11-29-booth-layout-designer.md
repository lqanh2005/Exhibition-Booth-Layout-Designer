# Exhibition Booth Layout Designer Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A Compose Multiplatform app (Android and Windows desktop, with an iOS target declared) for designing an exhibition booth on a grid, validating the layout, and keeping an installation checklist that stays current as the layout changes.

**Architecture:** There is a single `composeApp` module. Everything lives in `commonMain`: the pure domain functions (geometry, validation, checklist), a repository built on SQLDelight that exposes `Flow`s, and the Compose UI with ViewModels. The platform source sets hold only the entry points and the SQLite driver.

**Tech Stack:** Kotlin 2.0.21, Compose Multiplatform 1.7.x, AGP 8.6.0, SQLDelight 2.0.2, kotlinx-serialization 1.7.x, kotlinx-coroutines 1.9.x, JetBrains `lifecycle-viewmodel-compose` 2.8.x, JetBrains `navigation-compose` 2.8.0-alpha10, JDK 17.

**Spec:** `docs/superpowers/specs/2026-11-29-booth-layout-designer-design.md`

## Global Constraints

- Package: `com.lqanh.exhibitionboothlayoutdesigner`. Module: `composeApp`.
- Targets: `androidTarget`, `jvm("desktop")`, and `iosX64`/`iosArm64`/`iosSimulatorArm64`. The iOS targets are declared only and are not built on Windows.
- Android: `minSdk 26`, `compileSdk 35`, `targetSdk 35`.
- All UI text is in Vietnamese and uses Material 3.
- There is no 3D view.
- Layout coordinates are in grid cells. `x` is the column (along the width), `y` is the row (along the depth), and `y = 0` is the TOP edge. Rectangles are half-open: `[x, x+w) × [y, y+h)`.
- Cell count = `floor(cm / gridCm)`. An item's footprint = `max(1, ceil(cm / gridCm))`. At rotation 90 or 270, width and depth swap.
- Installed quantities are stored per (booth, type). Changing the layout or restoring a version never resets them.
- Shell commands below use Windows syntax (`.\gradlew.bat`). JVM tests run with `.\gradlew.bat :composeApp:desktopTest`.

## Review Focus

1. **The grid spacing does not divide the booth size** (for example 650 cm with a 50 cm grid). The partial cell is dropped (13 columns), and an item that touches column 13 is OUT_OF_BOUNDS. Test: Task 2.
2. **The booth size or grid changes after items are placed.** Items now outside the grid are flagged OUT_OF_BOUNDS, never deleted silently. Test: Task 3.
3. **An equipment type is deleted while items of that type are placed.** Its placed items and its progress row are deleted with it, and nothing crashes. Test: Task 6.
4. **A version is restored whose snapshot references a type that has since been deleted.** Those items are skipped and the rest are restored. Test: Task 6.
5. **The installed quantity is set to a negative number.** It is clamped to 0. Test: Task 6.

---

### Task 1: Rebuild project as Compose Multiplatform

**Files:**
- Delete: `app/` (the template contains no user code)
- Modify: `settings.gradle.kts`, `build.gradle.kts`, `gradle/libs.versions.toml`, `gradle.properties`
- Create: `composeApp/build.gradle.kts`
- Create: `composeApp/src/commonMain/kotlin/com/lqanh/exhibitionboothlayoutdesigner/App.kt`
- Create: `composeApp/src/androidMain/kotlin/com/lqanh/exhibitionboothlayoutdesigner/MainActivity.kt`, `composeApp/src/androidMain/AndroidManifest.xml` (move the launcher icons and `res/` from `app/`)
- Create: `composeApp/src/desktopMain/kotlin/com/lqanh/exhibitionboothlayoutdesigner/main.kt`
- Create: `.gitignore` entries for `build/`, `.gradle/`, `local.properties`, `.idea/`, `*.db`

**Interfaces:**
- Produces: `@Composable fun App()` in `App.kt`. The Android and desktop entry points both call it.

- [ ] **Step 1:** Run `git init`, then commit the untouched template as the baseline.
- [ ] **Step 2:** Update the version catalog and plugins to the Tech Stack versions above. Plugins: `kotlinMultiplatform`, `androidApplication`, `composeMultiplatform`, `composeCompiler`, `kotlinSerialization`, `sqldelight`.
- [ ] **Step 3:** Create `composeApp` with the targets from Global Constraints and these dependencies:
  - `commonMain`: compose runtime/foundation/material3, coroutines, serialization-json, lifecycle-viewmodel-compose, navigation-compose, and the SQLDelight coroutines extensions.
  - `androidMain`: activity-compose and the sqldelight android-driver.
  - `desktopMain`: `compose.desktop.currentOs`, coroutines-swing, and the sqldelight sqlite-driver.
  - `commonTest`: kotlin-test.
  - Desktop application `mainClass = "com.lqanh.exhibitionboothlayoutdesigner.MainKt"`, window title "Exhibition Booth Layout Designer".
- [ ] **Step 4:** Make `App()` show a Material 3 `Text("Thiết kế gian hàng")`, then delete `app/`.
- [ ] **Step 5:** Run `.\gradlew.bat :composeApp:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 6:** Run `.\gradlew.bat :composeApp:run`. Expected: a desktop window opens and shows the text.
- [ ] **Step 7:** Commit with the message "build: convert to Compose Multiplatform (android, desktop, ios)".

### Task 2: Domain model and geometry

**Files:**
- Create: `composeApp/src/commonMain/kotlin/com/lqanh/exhibitionboothlayoutdesigner/domain/Model.kt`
- Create: `.../domain/Geometry.kt`
- Test: `composeApp/src/commonTest/kotlin/com/lqanh/exhibitionboothlayoutdesigner/domain/GeometryTest.kt`

**Interfaces:**
- Produces:
  - Enums:
    - `enum class EntranceSide { TOP, BOTTOM, LEFT, RIGHT }`
    - `enum class Category { TABLE, CHAIR, DISPLAY_BOARD, SCREEN, COUNTER }`
  - Data classes:
    - `data class Booth(val id: Long = 0, val name: String, val widthCm: Int, val depthCm: Int, val gridCm: Int, val entranceSide: EntranceSide, val entranceOffset: Int, val entranceWidth: Int, val clearDepth: Int)`
    - `data class EquipmentType(val id: Long = 0, val boothId: Long, val name: String, val category: Category, val widthCm: Int, val depthCm: Int, val availableQty: Int)`
    - `data class PlacedItem(val id: Long = 0, val boothId: Long, val typeId: Long, val x: Int, val y: Int, val rotation: Int)`, where rotation ∈ {0, 90, 180, 270}
    - `data class Rect(val x: Int, val y: Int, val w: Int, val h: Int) { fun intersects(o: Rect): Boolean; fun inside(cols: Int, rows: Int): Boolean }`
  - Geometry functions:
    - `val Booth.cols: Int`
    - `val Booth.rows: Int`
    - `fun cellsFor(cm: Int, gridCm: Int): Int`
    - `fun entranceZone(b: Booth): Rect`
    - `fun itemRect(item: PlacedItem, type: EquipmentType, gridCm: Int): Rect`
    - `fun firstFreeCell(b: Booth, types: Map<Long, EquipmentType>, items: List<PlacedItem>, newType: EquipmentType): Pair<Int, Int>`. This returns the first cell, scanning rows then columns, where the new item at rotation 0 is inside the grid and touches neither an item nor the entrance zone. It returns `0 to 0` if no such cell exists.
    - `fun nextRotation(r: Int): Int`, which steps 0→90→180→270→0
  - Default catalog and input checks:
    - `fun defaultCatalog(boothId: Long): List<EquipmentType>`, with these values:

      | name | category | cm | qty |
      |---|---|---|---|
      | Bàn | TABLE | 120×60 | 4 |
      | Ghế | CHAIR | 50×50 | 8 |
      | Bảng trưng bày | DISPLAY_BOARD | 100×50 | 2 |
      | Màn hình | SCREEN | 100×50 | 1 |
      | Quầy | COUNTER | 150×60 | 1 |

    - `fun boothInputErrors(b: Booth): List<String>`, which returns Vietnamese messages when:
      - any size, the grid, or the entrance width/depth is ≤ 0;
      - `entranceOffset < 0`;
      - `entranceOffset + entranceWidth` exceeds the length of the entrance side;
      - `clearDepth` exceeds the perpendicular dimension.

- [ ] **Step 1: Write failing tests.** Use the base booth `B = Booth(name="T", widthCm=600, depthCm=400, gridCm=50, BOTTOM, entranceOffset=5, entranceWidth=2, clearDepth=2)`.
  - `colsRows`: `B.cols == 12`, `B.rows == 8`. With `widthCm = 650`, `cols == 13`.
  - `footprint`: the table type (120×60) at rotation 0 gives `itemRect(...).w == 3` and `.h == 2`. At rotation 90, `w == 2` and `h == 3`. `cellsFor(10, 50) == 1`.
  - `entranceZones`:

    | side | expected zone |
    |---|---|
    | BOTTOM | `Rect(5, 6, 2, 2)` |
    | TOP | `Rect(5, 0, 2, 2)` |
    | LEFT | `Rect(0, 5, 2, 2)` |
    | RIGHT | `Rect(10, 5, 2, 2)` |

  - `rectIntersectsHalfOpen`: `Rect(0,0,2,2).intersects(Rect(2,0,2,2)) == false`, and `Rect(0,0,2,2).intersects(Rect(1,1,2,2)) == true`.
  - `partialCellDropped` (Review Focus 1): with `widthCm = 650`, a table at x=10 (w=3) gives `inside(13, 8) == true`. At x=11, `inside(13, 8) == false`.
  - `firstFreeCellSkipsOccupied`: a table already at (0,0) means a new table gets `(3, 0)`.
  - `boothInputErrors`: `B` gives an empty list. `B.copy(entranceOffset = 11)` gives a non-empty list. `B.copy(gridCm = 0)` gives a non-empty list.
- [ ] **Step 2:** Run `.\gradlew.bat :composeApp:desktopTest`. Expected: FAIL (unresolved references).
- [ ] **Step 3:** Implement `Model.kt` and `Geometry.kt` with the signatures above.
- [ ] **Step 4:** Run `.\gradlew.bat :composeApp:desktopTest`. Expected: PASS.
- [ ] **Step 5:** Commit with the message "feat(domain): booth model and grid geometry".

### Task 3: Layout validation

**Files:**
- Create: `.../domain/Validation.kt`
- Test: `.../commonTest/.../domain/ValidationTest.kt`

**Interfaces:**
- Consumes: everything from Task 2.
- Produces:
  - `enum class IssueType { OVERLAP, BLOCKED_ENTRANCE, OUT_OF_BOUNDS, OVER_STOCK }`
  - `data class Issue(val type: IssueType, val itemIds: Set<Long>, val area: Rect? = null, val message: String)`
  - `fun validate(b: Booth, types: List<EquipmentType>, items: List<PlacedItem>): List<Issue>`
  - Rules:
    - Items whose type is missing are ignored.
    - OVERLAP produces one issue per intersecting pair.
    - BLOCKED_ENTRANCE produces one issue per item, with `area = entranceZone(b)`.
    - OUT_OF_BOUNDS produces one issue per item.
    - OVER_STOCK produces one issue per type. Its `itemIds` are that type's items sorted by `id` ascending, minus the first `availableQty`.
    - Messages are Vietnamese and name the item as `"<type name> #<n>"`, where n is the 1-based position among items of that type sorted by id. Examples: "Bàn #3 chắn lối vào", "Bàn #1 chồng lên Ghế #2", "Bàn #2 nằm ngoài gian hàng", "Bàn: đặt 5, chỉ có 4".

- [ ] **Step 1: Write failing tests.** Use booth `B` from Task 2 and the default catalog with ids assigned 1..5.
  - `validLayoutHasNoIssues`: a table at (0,0) and a chair at (4,0) give an empty list.
  - `overlapFlagsBoth`: a table id=1 at (0,0) and a chair id=2 at (1,1) give one OVERLAP issue with `itemIds == setOf(1L, 2L)`.
  - `blockedEntrance`: a table id=1 at (5,6) gives one BLOCKED_ENTRANCE issue with `itemIds == setOf(1L)`, `area == Rect(5,6,2,2)`, and `message == "Bàn #1 chắn lối vào"`.
  - `outOfBounds`: a table at (10,0) gives OUT_OF_BOUNDS.
  - `shrinkingBoothFlagsInsteadOfDropping` (Review Focus 2): a table at (8,0) is valid. With `B.copy(widthCm = 500)` the same item list gives OUT_OF_BOUNDS for that item, and the item list itself is unchanged.
  - `overStockFlagsLastPlaced`: the screen type (qty 1) with items id=3 at (0,0) and id=7 at (0,4) gives one OVER_STOCK issue with `itemIds == setOf(7L)`.
  - `reducingStockFlags`: 4 tables, then set the table qty to 2. OVER_STOCK flags the two tables with the highest ids.
- [ ] **Step 2:** Run `.\gradlew.bat :composeApp:desktopTest`. Expected: FAIL.
- [ ] **Step 3:** Implement `validate`. A pairwise O(n²) check is fine because a booth holds at most tens of items.
- [ ] **Step 4:** Run the tests. Expected: PASS.
- [ ] **Step 5:** Commit with the message "feat(domain): layout validation".

### Task 4: Stock and checklist

**Files:**
- Create: `.../domain/Checklist.kt`
- Test: `.../commonTest/.../domain/ChecklistTest.kt`

**Interfaces:**
- Produces:
  - `fun remainingStock(types: List<EquipmentType>, items: List<PlacedItem>): Map<Long, Int>` (typeId → available − placed; can be negative)
  - `data class ChecklistRow(val typeId: Long, val name: String, val category: Category, val required: Int, val installed: Int, val remaining: Int, val surplus: Int)`
  - `fun buildChecklist(types: List<EquipmentType>, items: List<PlacedItem>, installed: Map<Long, Int>): List<ChecklistRow>`
  - Rules:
    - There is one row per type where `required > 0` or `installed > 0`, ordered by category and then name.
    - `remaining = max(required - installed, 0)` and `surplus = max(installed - required, 0)`.

- [ ] **Step 1: Write failing tests.**
  - `stockGoesNegative`: 5 tables against qty 4 gives `remainingStock[tableId] == -1`.
  - `groupsByType`: 3 tables and 2 chairs give two rows, with table `required == 3` and chair `required == 2`.
  - `essayScenarioAddTable`: 3 tables with installed {table: 2} give `required 3, installed 2, remaining 1`. After adding a 4th table and rebuilding, the result is `required 4, installed 2, remaining 2`.
  - `surplusWhenLayoutShrinks`: 1 table with installed 3 gives `remaining 0, surplus 2`.
  - `installedOnlyRowKept`: 0 tables with installed 1 still gives a table row with `required 0, surplus 1`.
- [ ] **Step 2:** Run the tests. Expected: FAIL.
- [ ] **Step 3:** Implement `Checklist.kt`.
- [ ] **Step 4:** Run the tests. Expected: PASS.
- [ ] **Step 5:** Commit with the message "feat(domain): stock and checklist".

### Task 5: Layout snapshot serialization

**Files:**
- Create: `.../domain/Snapshot.kt`
- Test: `.../commonTest/.../domain/SnapshotTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class LayoutSnapshot(val booth: Booth, val items: List<PlacedItem>)`. Add `@Serializable` to `Booth` and `PlacedItem` as well.
  - `fun LayoutSnapshot.encode(): String`
  - `fun decodeSnapshot(json: String): LayoutSnapshot`, using `Json { ignoreUnknownKeys = true }`.
  - `data class LayoutVersion(val id: Long, val boothId: Long, val label: String, val createdAt: Long, val snapshot: LayoutSnapshot)`

- [ ] **Step 1: Write the failing test.** `roundTrip`: `decodeSnapshot(s.encode()) == s` for a snapshot with booth `B` and two items.
- [ ] **Step 2:** Run the test. Expected: FAIL.
- [ ] **Step 3:** Implement `Snapshot.kt`.
- [ ] **Step 4:** Run the test. Expected: PASS.
- [ ] **Step 5:** Commit with the message "feat(domain): layout snapshot".

### Task 6: Database and repository

**Files:**
- Create: `composeApp/src/commonMain/sqldelight/com/lqanh/exhibitionboothlayoutdesigner/db/AppDatabase.sq`
- Create: `.../data/DriverFactory.kt` (expect), `composeApp/src/androidMain/.../data/DriverFactory.android.kt`, `composeApp/src/desktopMain/.../data/DriverFactory.desktop.kt`
- Create: `.../data/BoothRepository.kt`
- Test: `composeApp/src/desktopTest/kotlin/com/lqanh/exhibitionboothlayoutdesigner/data/BoothRepositoryTest.kt` (uses an in-memory `JdbcSqliteDriver(JdbcSqliteDriver.IN_MEMORY)`)

**Interfaces:**
- Consumes: the models from Tasks 2 and 5.
- Produces:
  - SQLDelight `databaseName = "AppDatabase"`, `packageName = "com.lqanh.exhibitionboothlayoutdesigner.db"`.
  - Tables:
    - `booth`
    - `equipment_type` (FK booth ON DELETE CASCADE)
    - `placed_item` (FK booth and FK equipment_type, both ON DELETE CASCADE)
    - `install_progress` (PK boothId+typeId, FK type ON DELETE CASCADE)
    - `layout_version` (FK booth ON DELETE CASCADE, `snapshot TEXT`)
  - Enable `PRAGMA foreign_keys = ON` in both drivers.
  - `expect class DriverFactory { fun create(): SqlDriver }`:
    - Android takes a `Context` and uses the file `booth.db`.
    - Desktop uses `${user.home}/.exhibition-booth/booth.db`. It creates the schema when the file is new.
  - `class BoothRepository(private val db: AppDatabase, private val io: CoroutineDispatcher = Dispatchers.IO)`. Every `Flow` uses `asFlow().mapToList(io)`, and every write runs in `withContext(io)`:
    - Booths:
      - `fun booths(): Flow<List<Booth>>`
      - `fun booth(id: Long): Flow<Booth?>`
      - `suspend fun createBooth(b: Booth): Long` (inserts the booth and its `defaultCatalog` in one transaction)
      - `suspend fun updateBooth(b: Booth)`
      - `suspend fun deleteBooth(id: Long)`
    - Equipment types:
      - `fun types(boothId: Long): Flow<List<EquipmentType>>`
      - `suspend fun saveType(t: EquipmentType): Long` (inserts when `id == 0`, otherwise updates)
      - `suspend fun deleteType(id: Long)`
    - Placed items:
      - `fun items(boothId: Long): Flow<List<PlacedItem>>` (ordered by id)
      - `suspend fun addItem(boothId: Long, typeId: Long, x: Int, y: Int): Long`
      - `suspend fun moveItem(id: Long, x: Int, y: Int)`
      - `suspend fun rotateItem(id: Long)` (uses `nextRotation`)
      - `suspend fun removeItem(id: Long)`
    - Install progress:
      - `fun installed(boothId: Long): Flow<Map<Long, Int>>`
      - `suspend fun setInstalled(boothId: Long, typeId: Long, qty: Int)` (stores `max(qty, 0)`)
    - Versions:
      - `fun versions(boothId: Long): Flow<List<LayoutVersion>>` (newest first)
      - `suspend fun saveVersion(boothId: Long, label: String, now: Long): Long`
      - `suspend fun restoreVersion(versionId: Long)`. In one transaction it updates the booth configuration from the snapshot, deletes all of the booth's placed items, and re-inserts the snapshot items whose `typeId` still exists for that booth. Install progress is untouched.

- [ ] **Step 1: Write failing tests** using `runTest` and `flow.first()`.
  - `createBoothSeedsCatalog`: `types(id).first().size == 5`.
  - `itemsPersistAndMove`: `addItem` then `moveItem(id, 4, 2)` gives `items().first().single().x == 4`.
  - `deleteTypeCascades` (Review Focus 3): add a table, `setInstalled(table, 1)`, then `deleteType(table)`. Expected: `items().first().isEmpty()` and `installed().first().isEmpty()`.
  - `negativeInstalledClamped` (Review Focus 5): `setInstalled(b, t, -3)` gives `installed()[t] == 0`.
  - `restoreReplacesLayoutKeepsProgress`: place 2 tables, `setInstalled(2)`, `saveVersion`, add a 3rd table, then `restoreVersion`. Expected: 2 items and installed still 2.
  - `restoreSkipsDeletedType` (Review Focus 4): place a table and a chair, `saveVersion`, `deleteType(chair)`, then `restoreVersion`. Expected: exactly 1 item, the table.
  - `restoreRestoresBoothConfig`: `saveVersion`, `updateBooth(widthCm = 800)`, then `restoreVersion`. Expected: `booth().first()!!.widthCm == 600`.
- [ ] **Step 2:** Run `.\gradlew.bat :composeApp:desktopTest`. Expected: FAIL.
- [ ] **Step 3:** Write the `.sq` schema and named queries, the driver factories, and the repository.
- [ ] **Step 4:** Run the tests. Expected: PASS. Then run `.\gradlew.bat :composeApp:assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5:** Commit with the message "feat(data): SQLDelight storage and repository".

### Task 7: App shell, booth list, booth setup

**Files:**
- Modify: `App.kt` (takes `repo: BoothRepository` and hosts the `NavHost`)
- Create: `.../ui/BoothViewModel.kt`, `.../ui/BoothListScreen.kt`, `.../ui/BoothSetupScreen.kt`, `.../ui/GridPreview.kt`
- Modify: `MainActivity.kt`, `main.kt` (build the driver and repository, then pass them to `App`)

**Interfaces:**
- Consumes: `BoothRepository`, and from the domain: `boothInputErrors`, `entranceZone`, `validate`, `remainingStock`, `buildChecklist`.
- Produces:
  - Routes:

    | Route | Owner |
    |---|---|
    | `"booths"` | this task |
    | `"booth/{id}/setup"` | this task (id 0 means a new booth) |
    | `"booth/{id}/catalog"` | Task 8 |
    | `"booth/{id}/editor"` | Task 9 |
    | `"booth/{id}/checklist"` | Task 10 |
    | `"booth/{id}/versions"` | Task 11 |

  - `class BoothViewModel(repo: BoothRepository, boothId: Long) : ViewModel`:
    - Exposes `val state: StateFlow<BoothUiState>`, where `data class BoothUiState(val booth: Booth?, val types: List<EquipmentType>, val items: List<PlacedItem>, val issues: List<Issue>, val stock: Map<Long, Int>, val checklist: List<ChecklistRow>, val versions: List<LayoutVersion>)`. It combines the repository flows and recomputes `issues`, `stock` and `checklist` on every emission.
    - Has one method per repository write: `updateBooth`, `saveType`, `deleteType`, `addItem(typeId)` (uses `firstFreeCell`), `moveItem`, `rotateItem`, `removeItem`, `setInstalled`, `saveVersion(label)`, `restoreVersion`.
    - Screens for one booth share a single `BoothViewModel` instance, scoped to the booth's nav graph.
  - `@Composable fun GridPreview(booth: Booth, modifier: Modifier)`, which draws the grid and the entrance zone with red hatching.

- [ ] **Step 1:** Build the booth list: a list of booths with a FAB "Thêm gian hàng", tap to open the editor, and long-press to delete with a confirmation dialog.
- [ ] **Step 2:** Build the setup screen:
  - Fields: name, width cm, depth cm, grid cm, entrance side (segmented buttons), offset, width, clear depth.
  - Show `GridPreview` live as the fields change, and show `boothInputErrors` under the form.
  - The "Lưu" button is disabled while there are errors. Saving a new booth calls `createBooth` and then navigates to the editor.
  - The default values for a new booth are booth `B` from Task 2, named "Gian hàng mới".
- [ ] **Step 3:** Run `.\gradlew.bat :composeApp:run`. Create the 6m×4m booth. Expected: the preview shows 12×8 cells and a red zone of 2×2 at columns 5–6 on the bottom edge. Close the window, run again. Expected: the booth is still listed.
- [ ] **Step 4:** Commit with the message "feat(ui): booth list and setup".

### Task 8: Equipment catalog screen

**Files:**
- Create: `.../ui/CatalogScreen.kt`

**Interfaces:**
- Consumes: `BoothViewModel.state.types`, `saveType`, `deleteType`.

- [ ] **Step 1:** Build a list of types that shows name, category, size in cm, and available quantity. Tapping a type opens an edit dialog. The add button opens the same dialog empty.
  - Validation in the dialog: the name must not be blank, sizes must be > 0, and quantity must be ≥ 0.
  - Deleting a type that is placed in the layout shows the warning "Sẽ xoá N vật thể đã đặt".
- [ ] **Step 2:** Run the desktop app. Change the table quantity to 5, restart the app. Expected: the quantity is still 5.
- [ ] **Step 3:** Commit with the message "feat(ui): equipment catalog".

### Task 9: Layout editor

**Files:**
- Create: `.../ui/editor/GridMath.kt`, `.../ui/editor/LayoutCanvas.kt`, `.../ui/editor/EditorScreen.kt`
- Test: `.../commonTest/.../ui/editor/GridMathTest.kt`

**Interfaces:**
- Consumes: the `BoothViewModel` state and item methods, `itemRect`, and `entranceZone`.
- Produces:
  - `fun cellSizePx(canvasW: Float, canvasH: Float, cols: Int, rows: Int): Float`, which returns `min(canvasW / cols, canvasH / rows)`.
  - `fun snapCell(px: Float, cellPx: Float): Int`, which returns `round(px / cellPx)`.

- [ ] **Step 1: Write failing tests.**
  - `cellSizePx(600f, 800f, 12, 8) == 50f`.
  - `snapCell(74f, 50f) == 1` and `snapCell(76f, 50f) == 2`.
  - `snapCell(-30f, 50f) == -1`. Negative values are allowed, so dragging off the grid produces OUT_OF_BOUNDS rather than being clamped.
- [ ] **Step 2:** Run the tests. Expected: FAIL. Then implement `GridMath.kt`, run again. Expected: PASS.
- [ ] **Step 3:** Build `LayoutCanvas`:
  - The Canvas draws the grid lines, the entrance zone (red hatching, solid red when any BLOCKED_ENTRANCE issue exists), and each item as a rounded rectangle labelled with its short type name.
  - Items in any `Issue.itemIds` get a red border. The selected item gets a thick primary-colour border.
  - Tap selects an item or clears the selection. Drag moves an item: show a ghost at the snapped cell while dragging, and call `moveItem` on release with `itemOrigin + snapCell(totalDrag)`.
  - Use `pointerInput` with `detectTapGestures` and `detectDragGestures` so mouse and touch behave the same.
- [ ] **Step 4:** Build `EditorScreen`:
  - Top bar: the booth name and the actions Thiết lập, Danh mục, Checklist, Phiên bản (with "Lưu phiên bản" in the menu).
  - Bottom stock bar: one chip per type showing `"<name> <remaining>/<available>"`, in red when negative. Tapping a chip calls `addItem`.
  - When an item is selected, show Xoay 90° and Xoá buttons.
  - Issues panel:
    - Collapsed, it shows "⚠ N lỗi" or "✓ Layout hợp lệ".
    - Expanded, it lists `Issue.message`. Tapping a row selects the first id in its `itemIds`.
  - On desktop, when the window is ≥ 900 dp wide, show the issues panel on the right.
- [ ] **Step 5:** Run the desktop app on booth B.
  - Add a table and drag it onto the bottom entrance. Expected: the table border and the entrance zone turn red, and the panel shows "Bàn #1 chắn lối vào".
  - Drag the table away. Expected: "✓ Layout hợp lệ".
  - Rotate and remove items. Expected: the stock chips update.
- [ ] **Step 6:** Commit with the message "feat(ui): layout editor with live validation".

### Task 10: Checklist screen

**Files:**
- Create: `.../ui/ChecklistScreen.kt`

**Interfaces:**
- Consumes: `state.checklist`, `state.issues`, and `setInstalled`.

- [ ] **Step 1:** Build one card per `ChecklistRow`:
  - Show the type name and the columns Cần / Đã lắp / Còn lại.
  - Đã lắp has −/+ buttons and an editable number field. Non-numeric input is ignored, and the repository clamps negative values.
  - When `surplus > 0`, show "Dư N — cần tháo" in red.
  - When `issues` is non-empty, show the banner "Layout đang có N lỗi — kiểm tra trước khi lắp".
  - Tick the row when `remaining == 0 && surplus == 0 && required > 0`.
- [ ] **Step 2:** Run the essay scenario on desktop.
  - Start with 3 tables placed and set Đã lắp to 2. Expected: Cần 3, Còn lại 1.
  - Go back, add a table, return to the checklist. Expected: Cần 4, Đã lắp 2, Còn lại 2. The stock chip for the table shows 0/4.
- [ ] **Step 3:** Commit with the message "feat(ui): installation checklist".

### Task 11: Version history screen

**Files:**
- Create: `.../ui/VersionsScreen.kt`

**Interfaces:**
- Consumes: `state.versions`, `saveVersion`, `restoreVersion`.

- [ ] **Step 1:** Build the "Lưu phiên bản" dialog. The label defaults to the current time as `dd/MM/yyyy HH:mm`.
- [ ] **Step 2:** Build the versions list:
  - Each row shows the label, the date, and an item count.
  - Each row has a small `GridPreview` thumbnail with the items drawn.
  - The "Khôi phục" button asks for confirmation ("Layout hiện tại sẽ bị thay thế. Tiến độ lắp đặt được giữ nguyên.") and then calls `restoreVersion` and navigates to the editor.
- [ ] **Step 3:** Run the desktop app.
  - Save version "V1", move a table, restore V1. Expected: the table is back at its old position and the checklist Đã lắp is unchanged.
- [ ] **Step 4:** Commit with the message "feat(ui): layout versions".

### Task 12: Acceptance on both platforms

**Files:**
- Create: `README.md`, covering how to run on Android and desktop and the two essay scenarios as step lists.

- [ ] **Step 1:** Run `.\gradlew.bat :composeApp:desktopTest`. Expected: all tests PASS.
- [ ] **Step 2:** Install on an Android emulator with `.\gradlew.bat :composeApp:installDebug`. Repeat acceptance criteria 1–3 from spec §9 by touch, and confirm that dragging works with a finger.
- [ ] **Step 3:** On desktop, run `.\gradlew.bat :composeApp:run` and repeat criteria 1–3.
- [ ] **Step 4:** Commit with the message "docs: README and acceptance run".
