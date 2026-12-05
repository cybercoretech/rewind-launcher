# Per-folder Options Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Long-press a folder → Folder options: its own shape and colour, hide label, lasting A–Z sort, and cover mode (tap opens the first app, swipe up opens the folder).

**Architecture:** `FolderItem` carries a `FolderOptions` value that is left out of the saved file while default. The grid page resolves each folder's look (`FolderLook.withOptions`), its order (A–Z by label), and its face (cover or preview). The options sheet lives in the app module next to Settings → Folders (it reuses the Badges swatches); the page asks the home screen to open it through a new edit event.

**Tech Stack:** Kotlin 2.2.21, kotlinx.serialization 1.9.0, Jetpack Compose, Robolectric (sdk 35), Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-04-folder-options-design.md`

## Global Constraints

- Defaults change nothing: a folder with `FolderOptions()` looks and behaves exactly as on main, and saves with no `options` key.
- `RewindJson` keeps `ignoreUnknownKeys = false`.
- Per folder: shape and colour only; opacity, outline, effect, preview, Open as and blur stay global.
- Colour values: `null` (same as all folders), `"theme"`, or `#rrggbb`.
- Cover mode: tap opens the first app on show (in the folder's displayed order); swipe up on the folder opens it; menu gets "Open folder" first while cover is on; mark bottom-left, badge stays top-right.
- A–Z: lasting; dragging inside a sorted folder saves the sorted order with the move applied and turns `sortAz` off in one change.
- minSdk 30. Every new string in `launcher_strings.xml`. Every commit ends with the footer `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, a blank line, then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. A swipe up on an ordinary (non-cover) folder or app must still open the drawer — Task 3 `swipeUpOnPlainFolderStillReachesTheDrawer`.
2. A cover folder whose apps are all hidden falls back to the normal face, and tap opens the folder — Task 2 `coverWithEveryAppHiddenActsAsAFolder`.
3. Configs written by #15 (folders without options) load, and re-save without an `options` key — Task 1 `untouchedFolderSavesWithoutOptions`.
4. Reordering a sorted folder that holds hidden apps keeps every app (hidden ones too) — Task 1 `setFolderOrderNeedsTheSameApps`, Task 3 `dragInSortedFolderSavesSortedOrderAndTurnsSortOff`.
5. A–Z ignores case ("apple" before "Banana") — Task 2 `sortIgnoresCase`.

---

### Task 1: FolderOptions model, validation and ops

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/FolderOptions.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Pages.kt` (FolderItem), `Config.kt` (gridError), `GridOps.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/FolderOptionsTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class FolderOptions(val shape: FolderShape? = null, val color: String? = null, val hideLabel: Boolean = false, val sortAz: Boolean = false, val cover: Boolean = false)`
  - `const val FOLDER_COLOR_THEME = "theme"`
  - `FolderItem(..., @EncodeDefault(EncodeDefault.Mode.NEVER) val options: FolderOptions = FolderOptions())` (opt in to `ExperimentalSerializationApi` at the declaration)
  - `fun FolderLook.withOptions(o: FolderOptions): FolderLook` — shape replaced when set; `"theme"` → `color = THEME`; hex → `color = CUSTOM, customColor = hex`.
  - `fun RewindConfig.setFolderOptions(pageId: String, folderId: String, options: FolderOptions): RewindConfig` (unchanged → `this`)
  - `fun RewindConfig.setFolderOrder(pageId: String, folderId: String, apps: List<AppKey>): RewindConfig` — sets the order and `sortAz = false`; returns `this` unless `apps` is a permutation of the folder's apps.

- [ ] **Step 1: Write the failing tests** (`FolderOptionsTest`)

```kotlin
@Test fun untouchedFolderSavesWithoutOptions() {
    val json = RewindJson.encodeToString(RewindConfig.serializer(), configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b))))
    assertFalse(json.contains("\"options\""))
    assertEquals(configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b))), RewindJson.decodeFromString(RewindConfig.serializer(), json))
}
@Test fun optionsRoundTrip() { /* FolderOptions(FolderShape.CIRCLE, "#ff5ec8", hideLabel = true, sortAz = true, cover = true) survives encode→decode */ }
@Test fun badColorIsAnError() {
    val err = configWith(FolderItem("f", Cell(0, 0), "F", listOf(a, b), FolderOptions(color = "pink"))).validationError()
    assertTrue(err!!.contains("folder 'f'") && err.contains("color"))
}
@Test fun withOptionsReplacesOnlyShapeAndColour() {
    val g = FolderLook(opacity = 60, effect = FolderEffect.GLOW, color = FolderColor.CUSTOM, customColor = "#5ee0ff")
    assertEquals(g, g.withOptions(FolderOptions()))
    assertEquals(g.copy(shape = FolderShape.SQUARE, color = FolderColor.THEME), g.withOptions(FolderOptions(FolderShape.SQUARE, "theme")))
    assertEquals(g.copy(customColor = "#ff5ec8"), g.withOptions(FolderOptions(color = "#ff5ec8")))
}
@Test fun setFolderOptionsKeepsEverythingElse() { /* cell, title, apps unchanged; options replaced; same options → same instance */ }
@Test fun optionsSurviveMoveAndResize() { /* moveItem and withGridSize(4, 4) keep the folder's options */ }
@Test fun setFolderOrderNeedsTheSameApps() {
    // folder [a, b, c]: setFolderOrder(c, a, b) applies and turns sortAz off; (a, b) or (a, b, d) returns the config unchanged
}
```

- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*FolderOptionsTest'` — Expected: compile FAIL (FolderOptions undefined).
- [ ] **Step 3: Implement** the Interfaces above; `gridError` reports `"page '<p>' folder '<f>' color '<c>' is not theme or #rrggbb"` using the existing `isHexColor`.
- [ ] **Step 4: Run** `./gradlew :core:model:test` — Expected: PASS (all model tests, including old ones).
- [ ] **Step 5: Commit** `feat: per-folder options in the layout model`

### Task 2: Folder tile — per-folder look, hidden label, A–Z, cover face

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/FolderOrder.kt`
- Modify: `feature/pages/.../grid/FolderSheet.kt` (FolderFace, FolderTile), `GridPage.kt` (pass ordered apps; drag ghost)
- Test: `feature/pages/src/test/kotlin/.../grid/GridPageTest.kt` (new block before the class's closing brace — NOT after the trailing `onAllNodesWithTagCount` helper)

**Interfaces:**
- Consumes: Task 1 `FolderOptions`, `withOptions`.
- Produces:
  - `internal fun List<AppEntry>.inFolderOrder(sortAz: Boolean): List<AppEntry>` — unchanged when false; else sorted by label with `java.text.Collator.getInstance()` at `PRIMARY` strength.
  - `FolderFace(visible: List<AppEntry>, iconSize: Dp, icons: IconLoader, options: FolderOptions = FolderOptions())` — look = `LocalFolderLook.current.withOptions(options)`; when `options.cover && visible.isNotEmpty()` draws `AppImage(visible.first())` at `iconSize` plus a mark (tag `folder-cover-mark`, about 0.34 × iconSize, bottom-left, in the folder style's fill/outline colours); otherwise the existing face.
  - GridPage computes `visible = item.apps.mapNotNull { apps[it] }.inFolderOrder(item.options.sortAz)` once per folder and uses it for the tile, the drag ghost and the open sheet.
  - FolderTile: label hidden when `!showLabel || folder.options.hideLabel`; tap → `onTap` unless cover with visible apps, then `onLaunchFirst(visible.first().key)`; cover click label `stringResource(R.string.grid_cover_open, first.label)`, custom action "Open folder" (`R.string.grid_menu_open_folder`) → open folder.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun folderShapeOverrideWins()      // global ROUNDED, options CIRCLE: circlePreviewStaysInsideTheCircle's inset applies to this folder only
@Test fun hideLabelHidesOnlyThatFolder() // two folders, one hideLabel: onNodeWithText("Hidden") doesNotExist, "Shown" exists; contentDescription of the hidden one still contains its title
@Test fun sortIgnoresCase()              // apps labelled "banana", "Apple", "cherry" in that saved order, sortAz: open folder → labels in order Apple, banana, cherry
@Test fun sortedPreviewUsesSortedOrder() // GRID_2 with sortAz: first preview icon is the alphabetically first app (tag preview icons with the key or compare bounds order)
@Test fun coverTapLaunchesFirstApp()     // cover: tap folder-f → onLaunch got many[0]; folder-sheet does not exist; folder-cover-mark exists
@Test fun coverFirstAppSkipsHidden()     // first app hidden (absent from apps map): tap launches the second
@Test fun coverWithEveryAppHiddenActsAsAFolder() // no visible apps: no cover mark, tap opens the folder sheet
@Test fun coverSpeaksAsAFolder()        // contentDescription contains the title and "folder"; OnClick label "Open App 1"; custom action "Open folder" opens the sheet
```

- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridPageTest'` — Expected: compile FAIL (no `options` on FolderFace / no onLaunchFirst), then the new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: folders show their own look, label, A–Z order and cover`

### Task 3: Gestures and menu — swipe up on cover, Open folder, Folder options, sorted drag

**Files:**
- Modify: `feature/pages/.../grid/GridEditEvent.kt`, `GridPage.kt`, `FolderSheet.kt` (cover swipe on FolderTile)
- Test: `GridPageTest.kt`

**Interfaces:**
- Consumes: Task 1 `setFolderOrder`; Task 2 FolderTile/visible order.
- Produces:
  - `GridEditEvent.OpenFolderOptions(val folderId: String)` — `toOp` returns null (the caller handles it, like AppInfo).
  - `GridEditEvent.ReorderFolder(val folderId: String, val apps: List<AppKey>)` → `setFolderOrder(pageId, folderId, apps)`.
  - Folder menu order: `Open folder` (tag `menu-open-folder`, only while cover is on), `Rename`, `Folder options` (tag `menu-folder-options`), `Remove folder`.
  - Cover swipe: on a cover tile with visible apps, `pointerInput` that waits for an upward drag past `viewConfiguration.touchSlop` (vertical movement dominant, negative y), consumes it, and opens the folder. No change to non-cover tiles.
  - Sorted drag: when the open folder has `sortAz`, a move emits `ReorderFolder` with the displayed order after the move, hidden apps appended in their saved order; otherwise `MoveInFolder` as today.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun swipeUpOnCoverOpensTheFolder()  // GridPage inside Box(Modifier.drawerSwipe(onSwipeUp = { drawer++ }, onSwipeDown = {})): swipeUp on folder-f → folder sheet shown, drawer == 0
@Test fun swipeUpOnPlainFolderStillReachesTheDrawer() // same wrapper, cover off: swipeUp on folder-f → drawer == 1, no sheet
@Test fun openFolderMenuEntryOnlyForCover() // long-press cover folder: menu-open-folder exists and opens the sheet; plain folder: it does not exist
@Test fun folderOptionsMenuSendsEvent()   // tap menu-folder-options → events contains OpenFolderOptions("f"), menu closed
@Test fun dragInSortedFolderSavesSortedOrderAndTurnsSortOff()
// saved [c="cherry", a="Apple", h(hidden), b="banana"], sortAz; move banana before Apple in the open sheet
// → event ReorderFolder("f", [b, a, c, h]); applying toOp on a config gives sortAz == false
```

- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridPageTest'` — Expected: new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest` — Expected: PASS (existing drawer-swipe and edit-gesture tests included).
- [ ] **Step 5: Commit** `feat: cover folders open with a swipe up; Folder options in the menu`

### Task 4: Folder options sheet and home wiring

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/FolderOptionsSheet.kt`
- Modify: `app/.../home/HomeScreen.kt`, `app/src/main/res/values/launcher_strings.xml`, `feature/pages/src/main/res/values/` strings for the menu/cover labels (wherever `grid_menu_rename` lives)
- Test: `app/src/test/kotlin/.../settings/FolderOptionsSheetTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 `FolderOptions`, `setFolderOptions`; Task 2 `FolderFace` (preview through a public `FolderOptionsPreview(folder: FolderItem, apps: List<AppEntry>, icons, modifier)` added to FolderSheet.kt, tag `folder-options-preview`); Task 3 `OpenFolderOptions`; `Swatch`, `COLOR_NAMES` and the Badges colour list.
- Produces: `FolderOptionsSheet(folder: FolderItem, apps: List<AppEntry>, icons: IconLoader, onChange: (FolderOptions) -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier)`.
  - Tags: `folder-options`, `folder-options-close`, `fo-shape-global|rounded|circle|squircle|square`, `fo-color-global`, `fo-color-theme`, `fo-swatch-<i>`, `fo-cover`, `fo-sort`, `fo-hide-label` (switch rows, toggleable).
  - HomeScreen: `var folderOptions by remember { mutableStateOf<Pair<String, String>?>(null) }` (page id, folder id); `OpenFolderOptions` sets it; the sheet applies `actions.apply { it.setFolderOptions(pageId, folderId, new) }`; it counts as an overlay (drawer swipes paused); Back closes it; it closes if the folder disappears.
  - Strings: "Folder options", "Same as all folders", "Cover mode" / "Tap opens the first app, swipe up opens the folder", "Sort A–Z" / "Dragging an app turns this off", "Hide label", "Open folder", "Open %1$s".

- [ ] **Step 1: Write the failing tests**

```kotlin
// FolderOptionsSheetTest
@Test fun defaultsSelectSameAsAll()   // fo-shape-global and fo-color-global selected; switches off
@Test fun shapeAndColourChoices()     // click fo-shape-circle → onChange(shape = CIRCLE); fo-color-theme → color "theme"; fo-swatch-0 → color = first Badges colour
@Test fun switchesToggle()            // fo-cover, fo-sort, fo-hide-label each flip their field
@Test fun previewFollowsOptions()     // cover = true: folder-cover-mark inside folder-options-preview
// HomeScreenTest
@Test fun folderOptionsOpenFromTheMenuAndSave() // grid page with a folder: long-press, menu-folder-options, fo-hide-label → saved config's folder has hideLabel; Back closes the sheet
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*FolderOptionsSheetTest' --tests '*HomeScreenTest'` — Expected: compile FAIL, then the new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: Folder options sheet`

### Task 5: Screenshot, docs, CI, phone check, PR

**Files:**
- Create: `app/src/test/kotlin/.../screenshots/FolderOptionsScreenshotTest.kt` → `app/src/test/screenshots/folder-options.png`; copy to `docs/screenshots/folders/folder-options.png`
- Modify: `README.md` (under "🎨 Folder looks": a short "Per-folder options" list + image), `docs/device-checks.md` ("## Folder options")

- [ ] **Step 1:** Golden like `FolderLookScreenshotTest` (same qualifiers, neon-grid pack): a row of folders — plain, own shape + swatch colour, cover, hidden label, A–Z — then `./gradlew :app:recordRoborazziDebug --tests '*FolderOptionsScreenshotTest'`, view it, fix anything visibly wrong with a test first.
- [ ] **Step 2:** README + device-checks (each option; cover swipe vs drawer swipe; A–Z then drag turns it off; restart keeps everything).
- [ ] **Step 3:** CI line + both privacy gates. Expected: BUILD SUCCESSFUL, gates exit 0.
- [ ] **Step 4:** Ultra (`R5CY8449KZF`): back up config to the scratchpad; on one page-2 folder try own shape/colour, hide label, A–Z, cover (tap launches first app → Home; swipe up opens folder; swipe up elsewhere opens the drawer); reset the folder's options; confirm pages, dock and every other key match the backup exactly.
- [ ] **Step 5:** Commit `docs: per-folder options in the README and device checks`; push `feat/folder-options`; open the PR (no merge).
