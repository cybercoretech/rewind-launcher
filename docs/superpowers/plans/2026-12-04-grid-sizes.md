# Grid Sizes Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings → Layout sets the desktop grid size (all Grid pages), the Grid drawer's columns and the dock's app count, without ever losing an app.

**Architecture:** Four new config fields, with ranges checked by `validationError`. One resize op in `core/model` re-lays every Grid page, overflowing onto new pages. Page creation and the dock ops read the new fields. The UI side is a Settings section plus two plumbing changes (`AppDrawer` columns, `Dock` shown count).

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, kotlinx.serialization, Robolectric (sdk 35), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-04-grid-sizes-design.md`

## Global Constraints

- **Desktop:** quick picks 4×4, 4×5, 5×5, 5×6, 6×6, 6×7; steppers for columns 3–8 and rows 3–10. A size that isn't a quick pick shows as "Custom".
- **Drawer columns:** 3–7. **Dock apps:** 3–7. The dock remembers at most 7.
- **Defaults** match today: desktop 5 × 6, drawer 5, dock 5. Old `config.json` files load unchanged.
- **Resizing never loses an app:**
  - an item keeps its spot if it still fits;
  - the rest move, in reading order, to the first free spot;
  - if there's no room, they go onto new Grid pages added right after;
  - folders move as one item;
  - growing moves nothing.
- Every change goes through a config op in `core/model` that can't produce a config Rewind refuses to load. No new permission; no INTERNET; List pages untouched.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. **Shrinking a page with half-cell items (odd x/y) and folders:** no two items may overlap afterwards, and every app is still somewhere → Task 1 `shrinkKeepsEveryItemWithoutOverlaps`.
2. **Shrinking a full page:** the overflow lands on new pages placed right after it; the home page and the other pages keep their ids and order → Task 1 `overflowGoesOnNewPagesRightAfter`.
3. **A dock with remembered-but-hidden apps:**
   - `dockFull` counts the shown size;
   - removing a shown app reveals the next one;
   - a move only reorders shown positions → Task 1 `dockShowsItsFirstNAndRemembersTheRest`.
4. **An old config with none of the new keys** decodes with the defaults and is valid → Task 1 `oldConfigWithoutSizesLoadsWithDefaults`.
5. **Picking the size the pages already have:** the config is unchanged (no needless rewrite) → Task 1 `sameSizeChangesNothing`.

---

### Task 1: Model: size fields, ranges, resize op, page creation, dock

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt` (fields, ranges, validation), `.../model/PageOps.kt` (`addPage`, `ListContent.toGrid`, dock ops), `.../model/GridOps.kt` (resize op)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/GridOpsTest.kt`, `.../model/PageOpsTest.kt`, `.../model/ConfigTest.kt`

**Interfaces:**
- Produces:
  - `RewindConfig` fields: `gridColumns: Int = 5`, `gridRows: Int = 6`, `drawerColumns: Int = 5`, `dockSize: Int = 5`.
  - Public ranges: `val GRID_COLUMNS_RANGE = 3..8`, `val GRID_ROWS_RANGE = 3..10`, `val DRAWER_COLUMNS_RANGE = 3..7`, `val DOCK_SIZE_RANGE = 3..7`, `const val DOCK_MAX = 7`.
  - `validationError` rejects each field outside its range, and `dock.size > DOCK_MAX`. The existing per-page `GRID_SIZE_RANGE` (1..12) check stays as it is.
  - `fun RewindConfig.withGridSize(columns: Int, rows: Int): RewindConfig`: values are clamped into the ranges; sets `gridColumns` and `gridRows` and re-lays every Grid page; returns `this` when nothing changes.
  - `fun RewindConfig.withDockSize(n: Int): RewindConfig` and `fun RewindConfig.withDrawerColumns(n: Int): RewindConfig`: clamped copies.
  - `val RewindConfig.shownDock: List<AppKey>` = `dock.take(dockSize)`.
  - `dockFull` becomes `dock.size >= dockSize`. `setDock` keeps the first `DOCK_MAX` distinct keys. `DOCK_SIZE` stays as the default value.
  - `addPage(GRID)` and List→Grid conversion build `GridContent(gridColumns, gridRows, …)`.
- **Re-lay algorithm, per Grid page:**
  1. Walk the items in reading order (y, then x). Keep an item at its cell if the cell lies inside the new grid and overlaps no item kept so far.
  2. Place each remaining item, in reading order, with its own w × h at `firstFreeCell(grid, w, h)`.
  3. Items still unplaced go onto fresh Grid pages (new ids, same size), filled the same way. These pages are inserted directly after the source page.

- [ ] **Step 1: Write the failing tests.**
  - GridOpsTest `shrinkKeepsEveryItemWithoutOverlaps`: a 5×6 page with apps at `Cell(0, 0)`, `Cell(3, 0, 1, 2)` (half-cell wide), `Cell(8, 0)` and `Cell(8, 10)` (both outside 4 × 4), and a folder at `Cell(6, 4)` (outside). After `withGridSize(4, 4)`:
    - `fits` holds for every item;
    - no two items overlap;
    - every app key (folder contents included) is still present;
    - item ids are unchanged;
    - the folder is still one `FolderItem`.
  - `overflowGoesOnNewPagesRightAfter`: pages `[list "l", grid "g" with 30 apps filling 5×6, grid "h"]`. Then `withGridSize(4, 4)`:
    - page ids are `["l", "g", <new>, <new?>, "h"]`, with as many new pages as needed for 30 − 16 = 14 items, so exactly 1 new page holding 14;
    - every new page is `GridContent(4, 4, …)`;
    - `homePageId` is unchanged;
    - `validationError()` is null.
  - `growingMovesNothing`: `withGridSize(6, 7)` keeps every item's cell; the pages become 6 × 7.
  - `sameSizeChangesNothing`: `assertSame(c, c.withGridSize(5, 6))` on a default-sized config.
  - `sizesAreClamped`: `withGridSize(2, 20)` → 3 × 10; `withDockSize(9).dockSize == 7`; `withDrawerColumns(1).drawerColumns == 3`.
  - PageOpsTest `newGridPagesUseTheSettingsSize`: with `gridColumns = 4, gridRows = 4`, `addPage(GRID, …)` and `convertPage(…, GRID)` produce 4 × 4 content. A converted list of 20 apps puts 15 apps plus a "More" folder in the 16 cells.
  - PageOpsTest `dockShowsItsFirstNAndRemembersTheRest`: dock of 5 with `dockSize = 3`:
    - `shownDock` is the first 3;
    - `dockFull` is true;
    - `removeFromDock(dock[0])` → `shownDock` is `[d1, d2, d3]`;
    - `setDock` of 9 keys keeps 7.
  - ConfigTest `oldConfigWithoutSizesLoadsWithDefaults`: decode a JSON string of a minimal config with none of the four keys, using the same `RewindJson` the store uses → fields 5, 6, 5, 5, and `validationError()` is null.
  - ConfigTest `sizesOutsideTheirRangesAreRejected`: `gridColumns = 9`, `gridRows = 2`, `drawerColumns = 8`, `dockSize = 2` and a dock of 8 apps each give a non-null error.
- [ ] **Step 2: Run** `./gradlew :core:model:test`. Expected: compile failure on the new names.
- [ ] **Step 3: Implement** as the Interfaces block says.
- [ ] **Step 4: Run** `./gradlew :core:model:test :core:data:test`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit**: `feat: grid size, drawer columns and dock size in the config, with a lossless resize`

---

### Task 2: Settings → Layout

**Files:**
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/SettingsScreen.kt`, `app/src/main/res/values/launcher_strings.xml`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/settings/SettingsScreenTest.kt` (find it with `find app/src/test -name 'SettingsScreenTest.kt'`)

**Interfaces:**
- Consumes: Task 1's fields, ranges and `withGridSize`, `withDrawerColumns`, `withDockSize`.
- Produces:
  - A "Layout" `Section`, placed first, above Drawer style.
  - **Desktop grid** shows the current size as text (tag `settings-grid-value`, e.g. "5 × 6", or "6 × 8 (Custom)" when it isn't a quick pick).
  - Quick-pick chips tagged `settings-grid-<c>x<r>` (e.g. `settings-grid-4x4`); the chip for the current size is selected (`Modifier.selectable`).
  - Steppers tagged `settings-grid-cols-minus`/`-plus` and `settings-grid-rows-minus`/`-plus`.
  - Under it, a hint line: "Smaller grids move apps that no longer fit; nothing is removed."
  - **Drawer columns** stepper: `settings-drawer-cols-minus`/`-plus`, value `settings-drawer-cols-value`.
  - **Dock apps** stepper: `settings-dock-minus`/`-plus`, value `settings-dock-value`.
  - Each stepper is disabled at its range end (reuse the existing `Stepper`).
- Strings: `settings_layout` "Layout", `settings_desktop_grid` "Desktop grid", `settings_grid_custom` "%1$s (Custom)", `settings_grid_hint` (copy above), `settings_columns` "Columns", `settings_rows` "Rows", `settings_drawer_columns` "Drawer columns", `settings_dock_apps` "Dock apps", plus "Fewer"/"More" step descriptions per stepper (`settings_fewer_columns` "Fewer columns", `settings_more_columns` "More columns", `settings_fewer_rows` "Fewer rows", `settings_more_rows` "More rows", `settings_fewer_dock` "Fewer dock apps", `settings_more_dock` "More dock apps", `settings_fewer_drawer` "Fewer drawer columns", `settings_more_drawer` "More drawer columns").

- [ ] **Step 1: Write the failing tests** (they use the file's existing `show`/`ops` pattern; scroll with `performScrollTo()` before each tap):
  - `layoutQuickPickResizesThroughApply`: tap `settings-grid-4x4` → the applied op gives `gridColumns == 4 && gridRows == 4`.
  - `currentGridSizeIsSelectedAndShown`: config 5 × 6 → `settings-grid-5x6` `assertIsSelected()`; `settings-grid-value` shows "5 × 6".
  - `customSizeSaysCustom`: config 6 × 8 → value "6 × 8 (Custom)"; no chip is selected.
  - `gridSteppersStopAtTheirEnds`: at 8 columns `settings-grid-cols-plus` is not enabled; at 3 rows `settings-grid-rows-minus` is not enabled; `settings-grid-rows-plus` applies rows + 1.
  - `drawerAndDockSteppersApply`: `settings-drawer-cols-minus` → `drawerColumns == 4`; `settings-dock-plus` → `dockSize == 6`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*SettingsScreenTest'`. Expected: FAIL (tags missing).
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: PASS. Existing tests that tap rows lower in Settings may need `performScrollTo()`: STOP and report per the owner's rules if any existing test fails.
- [ ] **Step 5: Commit**: `feat: Layout settings for desktop grid, drawer columns and dock apps`

---

### Task 3: Drawer columns and dock count on screen

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drawer/AppDrawer.kt` (replace the `GRID_COLUMNS` use with a parameter), `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/PageHost.kt:110` (pass `config.shownDock`), `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt` (pass `config.drawerColumns`)
- Test: the existing drawer test file for the Grid style (find with `grep -rl 'drawer-grid' feature/pages/src/test`), `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeScreenTest.kt`

**Interfaces:**
- Consumes: `drawerColumns`, `shownDock`.
- Produces: `AppDrawer(…, gridColumns: Int = 5)`, added last with a default so callers keep compiling.

- [ ] **Step 1: Write the failing tests.**
  - Drawer test `gridDrawerUsesTheGivenColumns`: with `gridColumns = 3`, the 4th app (by label order) has a larger top than the 1st, and the 3rd shares the 1st's top.
  - HomeScreenTest `dockShowsOnlyItsSize`: a config whose dock holds 5 apps with `dockSize = 3` → exactly 3 dock tiles (count the dock's app nodes the way the existing dock tests do).
  - HomeScreenTest `drawerColumnsComeFromSettings`: `drawerStyle = GRID, drawerColumns = 3` → after opening the drawer, the same row check as above.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest`. Expected: the three new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run the same command.** Expected: PASS.
- [ ] **Step 5: Commit**: `feat: drawer columns and dock size follow Layout settings`

---

### Task 4: Docs, CI, phone check, PR

**Files:** `README.md` (a short "Layout" note in the Drawer section: desktop grid, drawer columns, dock apps, and that resizing never removes apps), `docs/device-checks.md` (a new "## Layout" section, `[S25] [Ultra]` items: each quick pick, a custom size, shrink a full page → a new page appears after it, drawer columns, dock 3 and 7, restart keeps all of it).

- [ ] **Step 1: Write the docs.**
- [ ] **Step 2: Run the CI line and the privacy gate.** Expected: BUILD SUCCESSFUL, gate exit 0 for both APKs.
- [ ] **Step 3: Ultra check.** Use `ANDROID_SERIAL=R5CY8449KZF`, scripted over adb, checking `mDreamingLockscreen` before each step.
  - First, back up `files/config.json` to the scratchpad with `run-as`.
  - Set the desktop to 6 × 7 (growing moves nothing), look at it, then set it back to 5 × 6. Every item still sits inside its original 5 × 6 cells, so nothing moves.
  - Drawer columns 4, then back to 5. Dock 4, then back to 5.
  - Compare `pages`, `dock` and the four fields with the backup: they must match.
  - Screenshots go to the scratchpad only.
- [ ] **Step 4: Commit**: `docs: Layout settings in the README and device checks`
