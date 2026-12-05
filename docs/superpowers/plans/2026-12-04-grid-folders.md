# Grid folders and multi-add Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** On Grid pages, Add app adds many apps at once, "This page" gains Add folder, folders can be renamed, and apps inside an open folder can be rearranged.

**Architecture:** Four new pure ops in `core/model` `GridOps.kt`, reached through four new `GridEditEvent`s mapped in `toOp`. The UI changes stay in `feature/pages/.../grid` (picker, folder sheet, a new name sheet, GridPage menus) plus one sheet row and one piece of state in `app` (`PageEditSheet`, `HomeScreen`).

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, Robolectric (sdk 35), JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-04-grid-folders-design.md`

## Global Constraints

- Every change goes through a config op in `core/model` (`GridOps.kt`) that can't produce a config Rewind refuses to load; a folder keeps 2+ apps; no new permission; no INTERNET.
- Grid pages only (List pages have no folders or Add app picker).
- Folder names: prefilled "Folder", 40 characters max, Save disabled when blank, trimmed.
- Add app: **Add (n)**, disabled at 0; tick order; partial add with a notice saying how many didn't fit.
- Add folder: **Done (n)** enabled from 2 apps; no free 2×2 spot → page-full notice before the name box; Back/cancel at any step adds nothing.
- Folder app menu: **Move left**, **Move right** (each hidden at its end), **Remove from folder**; TalkBack gets the same three as actions; Reduce motion → no sliding.
- Public signatures stay: `GridPage`, `PageEditSheet` and `GridEditEvent.AddApp` keep their current parameters/fields; new ones are added with defaults.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. **A folder holding apps that are hidden right now** (work profile off, app disabled): the sheet shows only visible apps, but `folder.apps` keeps all of them. Moves must land next to the visible neighbour, and the hidden apps must never be lost → Task 1 `moveInFolderKeepsEveryApp`, Task 5 `moveRightSkipsAHiddenApp`.
2. **Ticking more apps than the page has room for**: the apps that fit are added in tick order, and the notice gives the exact number left out → Task 1 `placeAppsStopsWhenFull`, Task 3 `addingMoreThanFitsSaysHowManyDidNot`.
3. **Unticking and re-ticking while searching**: ticks survive a search change, and the order is the order of the last tick → Task 3 `ticksSurviveFilteringAndKeepTickOrder`.
4. **The page fills between opening Add folder and pressing Done** (e.g. a widget or another app was placed): `addFolder` is a no-op on a full page, and the page says it's full instead of failing silently → Task 1 `addFolderNeedsRoomAndTwoApps`, Task 4 `doneOnAPageThatFilledUpSaysFull`.
5. **A folder renamed to only spaces, or to more than 40 characters, through the op** (not just the UI): blank is ignored, long is capped → Task 1 `renameTrimsCapsAndIgnoresBlank`.

---

### Task 1: Model ops for multi-add, add folder, rename and move-in-folder

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/GridOps.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/GridOpsTest.kt` (use its `key(i)`, `cfg(...)`, `items()` helpers; the grid page is `pages[1]`, id as `cfg` builds it)

**Interfaces:**
- Produces:
  - `const val FOLDER_NAME_MAX = 40`
  - `fun GridContent.withAppsPlaced(keys: List<AppKey>): GridContent`: each key in order goes into `firstFreeCell(current)` as a 2×2 `AppItem` with a new id; it stops at the first key with no room.
  - `fun RewindConfig.placeApps(pageId: String, keys: List<AppKey>): RewindConfig` (= `editGrid { it.withAppsPlaced(keys) }`; unchanged when nothing fits)
  - `fun RewindConfig.addFolder(pageId: String, title: String, keys: List<AppKey>): RewindConfig`
  - `fun RewindConfig.renameFolder(pageId: String, folderId: String, title: String): RewindConfig`
  - `fun RewindConfig.moveInFolder(pageId: String, folderId: String, key: AppKey, toIndex: Int): RewindConfig`

- [ ] **Step 1: Write the failing tests** in `GridOpsTest`:

```kotlin
@Test fun placeAppsFillsFreeCellsInOrder() {
    val out = cfg().placeApps(GRID, listOf(key(1), key(2)))
    assertEquals(listOf(key(1), key(2)), out.items().map { (it as AppItem).key })
    assertEquals(listOf(Cell(0, 0, 2, 2), Cell(2, 0, 2, 2)), out.items().map { it.cell })
}
@Test fun placeAppsStopsWhenFull() { // a page with room for exactly one more 2x2 item
    val almostFull = /* cfg whose grid leaves a single free 2x2 spot */
    val out = almostFull.placeApps(GRID, listOf(key(7), key(8), key(9)))
    assertEquals(1, out.items().size - almostFull.items().size)
    assertTrue(out.items().any { it is AppItem && it.key == key(7) })
    assertNull(out.validationError())
}
@Test fun addFolderNeedsRoomAndTwoApps() {
    val out = cfg().addFolder(GRID, "  Tools  ", listOf(key(1), key(2)))
    val f = out.items().single() as FolderItem
    assertEquals("Tools", f.title); assertEquals(listOf(key(1), key(2)), f.apps); assertEquals(Cell(0, 0, 2, 2), f.cell)
    assertSame(cfg(), cfg().addFolder(GRID, "T", listOf(key(1))))              // one app: unchanged
    assertSame(cfg(), cfg().addFolder(GRID, "T", listOf(key(1), key(1))))      // duplicates count once
    assertSame(cfg(), cfg().addFolder(GRID, "   ", listOf(key(1), key(2))))    // blank name
    // full page: unchanged (reuse the full grid the existing tests use)
    assertNull(out.validationError())
}
@Test fun renameTrimsCapsAndIgnoresBlank() {
    val c = cfg(FolderItem("f", Cell(0, 0), "Folder", listOf(key(1), key(2))))
    assertEquals("AI", (c.renameFolder(GRID, "f", "  AI ").items().single() as FolderItem).title)
    assertEquals(40, (c.renameFolder(GRID, "f", "x".repeat(60)).items().single() as FolderItem).title.length)
    assertSame(c, c.renameFolder(GRID, "f", "   "))
    assertSame(c, c.renameFolder(GRID, "nope", "AI"))
}
@Test fun moveInFolderKeepsEveryApp() {
    val c = cfg(FolderItem("f", Cell(0, 0), "F", listOf(key(1), key(2), key(3))))
    fun apps(x: RewindConfig) = (x.items().single() as FolderItem).apps
    assertEquals(listOf(key(2), key(3), key(1)), apps(c.moveInFolder(GRID, "f", key(1), 2)))
    assertEquals(listOf(key(3), key(1), key(2)), apps(c.moveInFolder(GRID, "f", key(3), 0)))
    assertEquals(listOf(key(2), key(3), key(1)), apps(c.moveInFolder(GRID, "f", key(1), 99))) // clamped
    assertSame(c, c.moveInFolder(GRID, "f", key(9), 0))
}
```

Fill in `GRID` (the grid page id `cfg` uses) and the full/almost-full grids from the shapes the existing tests already build. `assertSame` stands for "returns the same config unchanged", which `editGrid` gives when the edit returns null.

- [ ] **Step 2: Run them to see them fail**

Run: `./gradlew :core:model:test --tests '*GridOpsTest'`
Expected: compile failure: `placeApps`, `addFolder`, `renameFolder`, `moveInFolder` unresolved.

- [ ] **Step 3: Implement the five declarations in `GridOps.kt`**

`addFolder`: distinct keys, needs 2 or more; title trimmed and capped at `FOLDER_NAME_MAX`, blank → null; cell = `firstFreeCell(grid)` (2×2), null → null. `renameFolder`: same title rule; a missing folder → null. `moveInFolder`: remove the key, then insert it at `toIndex.coerceIn(0, apps.size - 1)`; a missing key or folder → null; the same order → null.

- [ ] **Step 4: Run the tests**

Run: `./gradlew :core:model:test`
Expected: BUILD SUCCESSFUL.

- [ ] **Step 5: Commit**: `feat: grid ops to place many apps, add, rename and reorder folders`

---

### Task 2: Events for the new ops

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridEditEvent.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/edit/GridEditTest.kt` (its "events to config ops" section and its `config`)

**Interfaces:**
- Consumes: Task 1's ops.
- Produces: `GridEditEvent.AddApps(val keys: List<AppKey>)`, `AddFolder(val title: String, val keys: List<AppKey>)`, `RenameFolder(val folderId: String, val title: String)`, `MoveInFolder(val folderId: String, val key: AppKey, val toIndex: Int)`, each mapped in `toOp` to `placeApps`, `addFolder`, `renameFolder` and `moveInFolder` on `pageId`.

- [ ] **Step 1: Write `newEventsMapToTheirOps`**: for each of the four events, `event.toOp("g")!!(config)` equals the direct op call on `config` (e.g. `config.placeApps("g", listOf(mail))`).
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridEditTest'`. Expected: compile failure on the new event names.
- [ ] **Step 3: Add the four data classes and their `toOp` branches.**
- [ ] **Step 4: Run the same command.** Expected: PASS.
- [ ] **Step 5: Commit**: `feat: grid events for multi-add and folder edits`

---

### Task 3: The picker ticks many apps; Add (n)

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/edit/AppPickerSheet.kt`, `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` (the `if (pickerOpen)` block), `feature/pages/src/main/res/values/grid_strings.xml`
- Test: `GridEditTest.kt` (picker section)

**Interfaces:**
- Consumes: `GridEditEvent.AddApps`, `GridContent.withAppsPlaced`.
- Produces: `internal fun AppPickerSheet(apps: List<AppEntry>, icons: IconLoader, title: String, doneLabel: (Int) -> String, minimum: Int, onDone: (List<AppKey>) -> Unit, onDismiss: () -> Unit, modifier: Modifier = Modifier)`. It replaces `onPick`; Task 4 reuses it. Rows keep the `picker-<tile>` tag and become toggleable (`Role.Checkbox`, content description = the app's label, a visible check box). The bottom button is tagged `picker-done` and enabled when `ticked.size >= minimum`. `onDone` gets the keys in tick order.
- Strings: `picker_title` becomes "Add apps". New: `picker_add_n` "Add (%1$d)", `grid_some_did_not_fit` plurals: one "%d app didn't fit: this page is full", other "%d apps didn't fit: this page is full". Remove `picker_add` if nothing uses it any more.

- [ ] **Step 1: Write the failing tests** (rewrite `pickerOpenParameterShowsAndDismissReports`, `addFromPickerUsesFirstFreeCell` and `pickerSaysFullWhenNoRoom`, which tap "Add Maps", to tick-then-Add):
  - `tickingTwoAppsAndPressingAddAddsBoth`: tick Maps, then Mail; `picker-done` shows "Add (2)"; tapping it emits `[AddApps(listOf(maps, mail))]` and closes the picker (`onPickerOpenChange(false)`).
  - `addIsDisabledUntilSomethingIsTicked`: `picker-done` `assertIsNotEnabled()`; after ticking and unticking Maps, it is still not enabled.
  - `ticksSurviveFilteringAndKeepTickOrder`: tick Phone; filter "MAP"; tick Maps; clear the filter; Add → `AddApps(listOf(phone, maps))`.
  - `addingMoreThanFitsSaysHowManyDidNot`: on a grid with room for one 2×2 item, tick 3 apps and Add → emits `AddApps` with all 3 (the op stops when full), and the snackbar shows "2 apps didn't fit: this page is full".
  - `pickerSaysFullWhenNoRoom` keeps its meaning: with no room, Add emits nothing and shows "This page is full".
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridEditTest'`. Expected: FAIL (no `picker-done`).
- [ ] **Step 3: Implement.** In `GridPage`: `fits = content.withAppsPlaced(keys).items.size - content.items.size`. If `fits == 0`, call `showFull()`. Otherwise emit `AddApps(keys)`, and if `fits < keys.size` show the plural with `keys.size - fits`.
- [ ] **Step 4: Run** the grid tests and then `./gradlew :app:testDebugUnitTest`. Expected: PASS. (HomeScreenTest opens the picker through `sheet-add-app` and swipes its scrim; those tests must still pass unchanged.)
- [ ] **Step 5: Commit**: `feat: add many apps at once from the grid picker`

---

### Task 4: Add folder: name box, then pick 2+ apps

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/edit/FolderNameSheet.kt`
- Modify: `GridPage.kt`, `grid_strings.xml`, `app/src/main/kotlin/net/cybercoretech/rewind/home/PageEditSheet.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt`, `app/src/main/res/values/launcher_strings.xml`
- Test: `GridEditTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/home/PageEditSheetTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeScreenTest.kt`

**Interfaces:**
- Consumes: `AppPickerSheet` (Task 3), `GridEditEvent.AddFolder`, `FOLDER_NAME_MAX`.
- Produces:
  - `internal fun FolderNameSheet(title: String, initial: String, onSave: (String) -> Unit, onDismiss: () -> Unit)`. Its own scrim and Back. The field (tag `folder-name-field`) is capped at `FOLDER_NAME_MAX`; `folder-name-save` is disabled while the text is blank and hands over the text trimmed; `folder-name-cancel`. Modelled on `ModulesMenus.NameSheet`, which stays as it is.
  - `GridPage` gains `folderAddOpen: Boolean = false, onFolderAddOpenChange: (Boolean) -> Unit = {}`; they count towards `overlayOpen`.
  - `PageEditSheet` gains `onAddFolder: () -> Unit = {}`: a row tagged `sheet-add-folder`, "Add folder", under Add app, on grid pages only.
  - `HomeScreen`: `folderAddPageId`, handled everywhere `pickerPageId` is: overlay, reset on page change, reset on non-grid, reset on Home.
- Strings: `grid_new_folder_title` "New folder", `grid_folder_default_name` "Folder", `grid_folder_name_label` "Name", `grid_save` "Save", `grid_cancel` "Cancel", `picker_folder_title` "Choose apps for %1$s", `picker_done_n` "Done (%1$d)"; `sheet_add_folder` "Add folder".

- [ ] **Step 1: Write the failing tests**
  - GridEditTest `addFolderNamesThenPicksTwo`: with `folderAddOpen = true`, `folder-name-field` shows "Folder". Replace the text with "Tools" and Save. The picker title is "Choose apps for Tools". With Maps ticked, `picker-done` ("Done (1)") is not enabled. Tick Mail → "Done (2)" is enabled; tapping it emits `[AddFolder("Tools", listOf(maps, mail))]` and calls `onFolderAddOpenChange(false)`.
  - `blankFolderNameCannotBeSaved`: clear the field → `folder-name-save` `assertIsNotEnabled()`.
  - `cancelOrBackAddsNothing`: Cancel on the name box → no events and `onFolderAddOpenChange(false)`. Same for Back at the picker step.
  - `addFolderOnAFullPageSaysSoBeforeAskingForAName`: on the 2×1 full grid that `pickerSaysFullWhenNoRoom` uses → no `folder-name-field`, and "This page is full" is displayed.
  - `doneOnAPageThatFilledUpSaysFull`: open on a page with one free spot and reach the picker, then recompose with that spot taken (hold `content` in a `mutableStateOf`). Done emits nothing and shows "This page is full".
  - PageEditSheetTest `addFolderShowsOnGridPagesOnly`: on a grid page `sheet-add-folder` calls `onAddFolder` and dismisses; on a list page the row doesn't exist.
  - HomeScreenTest `addFolderFromThePageMenuIsSaved`: hold an empty spot on a grid page, tap `sheet-add-folder`, Save the name, tick 2 apps, Done → the config's grid has a `FolderItem` named "Folder" holding the 2 apps.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridEditTest' :app:testDebugUnitTest --tests '*PageEditSheetTest' --tests '*HomeScreenTest'`. Expected: FAIL (unknown params and tags).
- [ ] **Step 3: Implement.** In `GridPage`, a local step, remembered while `folderAddOpen`, holds Name or Pick(name). When the flag turns on: if `firstFreeCell(content) == null`, call `showFull()` and `onFolderAddOpenChange(false)`. Done re-checks `firstFreeCell(content)` before emitting.
- [ ] **Step 4: Run the same command.** Expected: PASS.
- [ ] **Step 5: Commit**: `feat: add folder from the page menu`

---

### Task 5: Rename folders; Move left/right in the folder menu

**Files:**
- Modify: `GridPage.kt` (folder hold menu, `folderMenuKey` menu), `FolderSheet.kt` (custom actions), `grid_strings.xml`
- Test: `GridEditTest.kt` (rewrite `folderMenuOnlyOffersRemoveFolderAndSaysWhatItDoes` → `folderMenuOffersRenameAndRemoveFolder`)

**Interfaces:**
- Consumes: `FolderNameSheet`, `GridEditEvent.RenameFolder`, `GridEditEvent.MoveInFolder`.
- Produces:
  - folder hold menu: `MenuAction("Rename", "menu-rename")` first, then the existing Remove folder;
  - the menu for an app in a folder: `menu-move-left`, `menu-move-right`, then `menu-remove-from-folder`;
  - `FolderSheet` gains `onMove: (AppKey, toIndex: Int) -> Unit = { _, _ -> }` and `onRemove: (AppKey) -> Unit = {}` for TalkBack actions labelled "Move left", "Move right" and "Remove from folder".
- **Neighbour rule:** moves are between visible apps. Moving left puts the app at `folder.apps.indexOf(previousVisibleKey)`; moving right puts it at `folder.apps.indexOf(nextVisibleKey)`. Left is hidden for the first visible app and right for the last.
- Strings: `grid_menu_rename` "Rename", `grid_rename_title` "Rename folder", `grid_menu_move_left` "Move left", `grid_menu_move_right` "Move right".

- [ ] **Step 1: Write the failing tests**
  - `folderMenuOffersRenameAndRemoveFolder`: hold the folder → `menu-rename` and `menu-remove` are shown and `menu-app-info` isn't; the Remove text still says "stay on your phone".
  - `renameIsPrefilledAndSaved`: `menu-rename` → `folder-name-field` shows "Tools". Change it to "AI" and Save → `[RenameFolder("f", "AI")]`.
  - `folderAppMenuOffersMovesExceptAtTheEnds`: a folder of phone, maps and mail. Holding phone shows no `menu-move-left` but does show `menu-move-right`. Holding mail is the reverse. Holding maps, `menu-move-left` → `[MoveInFolder("f", maps, 0)]`.
  - `moveRightSkipsAHiddenApp`: `folder.apps = [phone, hidden, maps]`, where `hidden` is not in `apps`. Holding phone, `menu-move-right` → `MoveInFolder("f", phone, 2)`.
  - `folderAppsOfferMoveAndRemoveToTalkBack`: maps's node in the sheet has custom actions "Move left", "Move right" and "Remove from folder"; invoking "Move left" emits `MoveInFolder("f", maps, 0)`.
  - `folderSheetLongPressOffersRemoveFromFolder` and `removeFromFolderOnAFullPageSaysSo` stay green.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridEditTest'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run the same command.** Expected: PASS.
- [ ] **Step 5: Commit**: `feat: rename folders and move apps left or right inside them`

---

### Task 6: Drag to rearrange inside an open folder

**Files:**
- Modify: `FolderSheet.kt`, `GridPage.kt` (wire `onMove`)
- Test: `GridEditTest.kt` (folder sheet section; reuse `openFolderAndLongPress`'s down/advance/up style)

**Interfaces:**
- Consumes: `FolderSheet.onMove` (Task 5); the gesture patterns in `grid/edit/EditGestures.kt` (`consumingLongPress`) for keeping a long press from also launching.
- Produces:
  - Behaviour: holding an app in the sheet (800 ms in tests) and moving past touch slop drags it. The others shift live, with `animateItem()` unless `RewindTheme.current.reducedMotion`. Letting go over another app's slot calls `onMove(key, folder.apps.indexOf(keyInThatSlot))`.
  - Holding and letting go without passing slop opens the app's menu (Task 5) and doesn't launch. A plain tap still launches. A drag released on the app's own slot emits nothing.
  - The hit testing and the drawing of the dragged icon are the builder's call. The lazy grid's `layoutInfo.visibleItemsInfo` gives slot bounds.

- [ ] **Step 1: Write the failing tests**
  - `dragInFolderReordersApps`: a folder of phone, maps and mail. Hold phone, move to mail's centre through the midpoint, release → `[MoveInFolder("f", phone, 2)]`, and no launch.
  - `holdWithoutMovingStillOpensTheMenu`: hold maps and release → `menu-remove-from-folder` is shown and no events are emitted.
  - `tapInFolderStillLaunches`: tap maps → `onLaunch(maps, _)` is called once.
  - `dragBackToItsOwnSlotChangesNothing`: hold maps, move away and back, release → no events.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridEditTest'`. Expected: `dragInFolderReordersApps` and `dragBackToItsOwnSlotChangesNothing` FAIL; the other two may already pass (they pin existing behaviour).
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit**: `feat: drag to rearrange apps inside a folder`

---

### Task 7: Docs, CI, phone check, PR

**Files:**
- Modify: `README.md` (in the Drawer/Icons area, a short "Folders" note: Add folder, Rename, drag or Move left/right, multi-add), `docs/device-checks.md` (a new "## Grid folders" section, `[S25] [Ultra]` items, one per spec Behaviour point plus TalkBack and Reduce motion)

- [ ] **Step 1: Write the docs.**
- [ ] **Step 2: Run the CI line and the privacy gate** (Global Constraints). Expected: BUILD SUCCESSFUL, gate exit 0 for both APKs.
- [ ] **Step 3: Ultra check.** Use `ANDROID_SERIAL=R5CY8449KZF`, scripted over adb, checking `mDreamingLockscreen` before each step. On a Grid page: multi-add 2 apps, Add folder with 2 apps, rename it, drag one app inside it, and use Move left. Afterwards, remove the test folder and apps so the owner's page is as it was. Screenshots go to the scratchpad only, never the repo.
- [ ] **Step 4: Commit**: `docs: grid folders in the README and device checks`
