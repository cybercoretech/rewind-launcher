# Advanced options Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** One set of home-wide Advanced options (layout lock, icon and label size, infinite scroll, hidden apps, swipe
gestures), reached from This page and from Settings.

**Architecture:** The settings are new fields on `RewindConfig` with defaults. `AdvancedOptionsSheet` (app/settings)
edits them through `actions.apply`. The pages read them in three ways:
- a `locked` parameter on the page composables and the dock;
- a `LocalHomeScale` CompositionLocal that `AppIcon` and the icon-size rules read;
- the swipe callbacks HomeScreen passes to PageHost.

Hidden apps are filtered out once, where `HomeUiState.visible` is built, so every browsing surface inherits it.

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, kotlinx.serialization, Robolectric (sdk 35), Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-06-advanced-options-design.md`

## Global Constraints

- Whole home screen: one set of choices, no per-page settings.
- Defaults reproduce today exactly: lock off, icon M (1.0×), label M (1.0×), infinite off, no hidden apps, hidden row
  off, swipe up = DRAWER, swipe down = SEARCH.
- Icon scale: S 0.85, M 1.0, L 1.15, XL 1.3. Label scale: S 0.9, M 1.0, L 1.15. The grid icon never exceeds its cell:
  the fraction is capped at 0.8 of the cell.
- New config fields use `@EncodeDefault(NEVER)`; `RewindJson` stays `ignoreUnknownKeys=false`.
- No INTERNET; `tools/privacy-gate.sh apk` must pass. The only new permission is `android.permission.EXPAND_STATUS_BAR`.
- The hidden apps copy says it only tidies the drawer and is not a lock.
- The repo never names the owner's installed apps (tests use com.phone/com.maps style keys).
- Commits end with the footer line "👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code" and then
  "Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>".

## Review Focus

1. Lock on while a folder sheet, a picker or a rename dialog is already open: that open sheet must not be able to
   save an edit (central backstop). Test: `lockedDropsEditOpsFromAnOpenSheet` (Task 3).
2. A hidden app that is also in the dock or a folder: it stays and launches. Test:
   `hiddenAppStaysInTheDockAndFolders` (Task 6).
3. Infinite scroll with the pages changed under it (a page removed while wrapped): the current page index stays
   valid. Test: `infiniteScrollSurvivesAPageRemoval` (Task 5).
4. Both swipes set to Nothing: the drawer stays reachable from This page. Test: `appDrawerEntryWhenNoSwipeOpensIt`
   (Task 2).
5. XL icons on an 8×10 grid: the icon stays inside its cell. Test: `xlIconsFitADenseGrid` (Task 4).

---

### Task 1: Model fields

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt`
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Advanced.kt`
- Modify: the reconcile code that prunes dock/favourites on uninstall and remaps them on package rename (`Reconcile.kt`)
- Test: `core/model/src/test/.../model/ConfigTest.kt`, `ReconcileTest`, `BackupTest.kt`

**Interfaces:**
- Produces, in `Advanced.kt`:
  - `enum class IconScale(val factor: Float) { S(0.85f), M(1f), L(1.15f), XL(1.3f) }`
  - `enum class LabelScale(val factor: Float) { S(0.9f), M(1f), L(1.15f) }`
  - `enum class GestureAction { DRAWER, SEARCH, NOTIFICATIONS, NOTHING }`
- Produces, as `RewindConfig` fields, each `@EncodeDefault(NEVER)`:
  - `layoutLocked: Boolean = false`
  - `iconScale: IconScale = IconScale.M`, `labelScale: LabelScale = LabelScale.M`
  - `infiniteScroll: Boolean = false`
  - `hiddenApps: List<AppKey> = emptyList()`, `showHiddenRow: Boolean = false`
  - `swipeUp: GestureAction = GestureAction.DRAWER`, `swipeDown: GestureAction = GestureAction.SEARCH`
- Produces: `fun RewindConfig.setHidden(keys: List<AppKey>): RewindConfig` (de-duplicated, in the given order) and
  `val RewindConfig.drawerReachable: Boolean` (true if `swipeUp` or `swipeDown` is DRAWER).

- [ ] **Step 1: Write the failing tests:**
  - `ConfigTest.advancedDefaultsAreToday`: `RewindConfig(...)` has the defaults above.
  - `ConfigTest.defaultAdvancedFieldsAreNotWritten`: encoded JSON contains none of the 8 keys.
  - `ConfigTest.advancedFieldsRoundTrip`: non-default values survive encode/decode.
  - `ConfigTest.drawerReachableOnlyWhenASwipeOpensIt`: (NOTHING, NOTHING) → false; (SEARCH, DRAWER) → true.
  - `ReconcileTest.uninstallDropsAHiddenApp`.
  - `ReconcileTest.packageRenameCarriesHidden`.
  - `BackupTest.backupKeepsHiddenApps`.
- [ ] **Step 2: Run** `./gradlew :core:model:test`. **Expected:** compile failure on the unresolved `IconScale`,
  `hiddenApps` and the other new names.
- [ ] **Step 3: Implement** the enums, fields and helpers, and add `hiddenApps` to the prune and remap paths next to
  the dock.
- [ ] **Step 4: Run** `./gradlew :core:model:test :core:data:test`. **Expected:** PASS.
- [ ] **Step 5: Commit** `feat: Advanced options settings in the config`.

### Task 2: Advanced options sheet and entry points

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/AdvancedOptionsSheet.kt`
- Modify: `app/.../home/PageEditSheet.kt` (adds `sheet-advanced` and, when `!config.drawerReachable`,
  `sheet-drawer`), `app/.../settings/SettingsScreen.kt` (adds row `settings-advanced`), `app/.../home/HomeScreen.kt`
  (state `advancedOpen`), `app/src/main/res/values/launcher_strings.xml`
- Test: `app/src/test/.../settings/AdvancedOptionsSheetTest.kt`, `PageEditSheetTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 fields.
- Produces: `@Composable fun AdvancedOptionsSheet(config: RewindConfig, onApply: ((RewindConfig) -> RewindConfig) -> Unit, onHiddenApps: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier)`
- Produces: test tags `adv-lock` (switch), `adv-icon-S|M|L|XL`, `adv-label-S|M|L` (chips), `adv-infinite` (switch),
  `adv-hidden` (row showing "Hidden apps (n)"), `adv-swipe-up-<ACTION>` and `adv-swipe-down-<ACTION>` (chips), and
  `adv-preview`.
- Produces: `PageEditSheet` params `onAdvanced: () -> Unit = {}` and `onOpenDrawer: () -> Unit = {}`.
- Strings:
  - `advanced_title` "Advanced options"
  - `advanced_lock` "Layout lock", `advanced_lock_hint` "Stops moving, removing and editing on the home screen. Taps
    and launching still work."
  - `advanced_icon_size` "Icon size", `advanced_label_size` "Label size"
  - `advanced_infinite` "Infinite scroll", `advanced_infinite_hint` "Swiping past the last page goes to the first."
  - `advanced_hidden` "Hidden apps (%d)"
  - `advanced_gestures` "Gestures", `advanced_swipe_up` "Swipe up", `advanced_swipe_down` "Swipe down"
  - `gesture_drawer` "Drawer", `gesture_search` "Search", `gesture_notifications` "Notifications", `gesture_nothing`
    "Nothing"
  - `advanced_no_drawer_hint` "Neither swipe opens the drawer: hold an empty spot and pick App drawer."
  - `sheet_advanced` "Advanced options", `sheet_drawer` "App drawer"

- [ ] **Step 1: Write the failing tests:**
  - `AdvancedOptionsSheetTest`:
    - `lockSwitchSavesIt`
    - `iconAndLabelChipsSaveTheScale` (tap `adv-icon-XL` → `iconScale == XL`)
    - `infiniteSwitchSavesIt`
    - `swipeChipsSaveTheAction`
    - `hiddenRowShowsTheCountAndOpens`
    - `noDrawerHintShowsWhenNeitherSwipeOpensIt`
  - `PageEditSheetTest.advancedEntryOpensIt`.
  - `PageEditSheetTest.appDrawerEntryWhenNoSwipeOpensIt`: absent by default; present with both swipes NOTHING; taps
    `onOpenDrawer`.
  - `HomeScreenTest.thisPageOpensAdvancedOptions`.
  - `HomeScreenTest.settingsOpensAdvancedOptions`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*AdvancedOptionsSheetTest' --tests '*PageEditSheetTest' --tests '*HomeScreenTest'`.
  **Expected:** compile failure on the unresolved `AdvancedOptionsSheet`.
- [ ] **Step 3: Implement** the sheet in the layout of `FolderSettingsScreen` (title row with Close, sections with
  headings, chips like `SourceChip`). Wire it in HomeScreen next to `foldersOpen`. `onHiddenApps` opens Task 6's
  picker; until then, a no-op state flag.
- [ ] **Step 4: Run** the same command. **Expected:** PASS.
- [ ] **Step 5: Commit** `feat: Advanced options sheet`.

### Task 3: Layout lock

**Files:**
- Modify: `feature/pages/.../grid/GridPage.kt`, `.../Dock.kt`, `.../list/ListPage.kt`, `.../modules/ModulesPage.kt`
  (add `locked: Boolean = false` to each); `app/.../home/PageEditSheet.kt`; `app/.../home/HomeScreen.kt`;
  `feature/pages/src/main/res/values/grid_strings.xml`
- Test: `feature/pages/src/test/.../grid/edit/GridEditTest.kt`, `DockEditTest`, `.../list/` and `.../modules/` page
  tests, `PageEditSheetTest`, `HomeScreenTest`

**Interfaces:**
- Consumes: `config.layoutLocked`.
- Produces: menu action tag `menu-unlock` (string `menu_unlock_layout` "Unlock layout"), plus the This page tag
  `sheet-unlock`. Each locked composable gets a new callback `onUnlock: () -> Unit = {}`. `Snackbar`/message text
  `layout_unlocked` is "Layout unlocked".

**Behaviour:**
- **Locked GridPage:** an app's menu is only App info and Unlock layout; a folder's is only Open and Unlock layout.
  No drag starts. The folder sheet shows no move/remove menu (only Unlock). The TalkBack move custom actions are gone.
- **Locked Dock and ListPage favourites and ModulesPage:** no reorder, and the long-press menu offers only App info
  and Unlock layout (ListPage keeps its swipe actions, which launch things).
- **Locked PageEditSheet** shows only Unlock layout, Advanced options, Wallpaper, Theme, Settings (and App drawer
  under Task 2's rule).
- **Backstop:** in HomeScreen, while `config.layoutLocked` is on, every grid `event.toOp(...)`, `ModulesEdit`, dock
  move and favourite move is dropped before `actions.apply`.

- [ ] **Step 1: Write the failing tests:**
  - `GridEditTest.lockedAppMenuIsAppInfoAndUnlock`
  - `GridEditTest.lockedFolderMenuIsOpenAndUnlock`
  - `GridEditTest.lockedHoldAndDragMovesNothing`: no `Move` event.
  - `GridEditTest.lockedFolderSheetHasNoMoves`
  - `DockEditTest.lockedDockDoesNotReorder`
  - A ListPage test `lockedFavouritesDoNotReorder`
  - A ModulesPage test `lockedModulesPageOffersOnlyUnlock`
  - `PageEditSheetTest.lockedSheetShowsOnlySafeEntries`
  - `HomeScreenTest.unlockFromAMenuUnlocks`: `layoutLocked` becomes false and "Layout unlocked" shows.
  - `HomeScreenTest.lockedDropsEditOpsFromAnOpenSheet`: open the Rename folder sheet, set `layoutLocked = true` in
    `ui.config`, press Save, and the folder title is unchanged.
- [ ] **Step 2: Run** the pages and app suites for those classes. **Expected:** FAIL or compile failure on `locked`.
- [ ] **Step 3: Implement** the `locked` parameters, the reduced menus and the backstop.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest`. **Expected:** PASS
  (existing tests unchanged; `locked` defaults to false).
- [ ] **Step 5: Commit** `feat: layout lock`.

### Task 4: Icon and label size

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/HomeScale.kt`
- Modify: `AppIcon.kt` (label font × label factor), `grid/GridPage.kt` (icon size rule), `Dock.kt` (`DOCK_ICON` ×
  icon factor), `drawer/AppDrawer.kt` (48.dp × icon factor), `grid/FolderSheet.kt`, `modules/ModulesPage.kt`,
  `app/.../home/HomeScreen.kt` (provide it)
- Test: `feature/pages/src/test/.../grid/GridPageTest.kt`, `DockSlotStateTest` or a new `HomeScaleTest.kt`, screenshot
  test

**Interfaces:**
- Produces: `data class HomeScale(val icon: Float = 1f, val label: Float = 1f)` and
  `val LocalHomeScale = staticCompositionLocalOf { HomeScale() }`.
- Produces: `internal fun gridIconSize(w: Dp, h: Dp, scale: Float): Dp =
  minOf(w * minOf(IconFraction * scale, 0.8f), h * minOf(IconFraction * scale, 0.8f), MaxIcon * scale)`.
- Consumes: `config.iconScale.factor` and `config.labelScale.factor`, provided by HomeScreen around PageHost, the
  dock and the drawer.

- [ ] **Step 1: Write the failing tests:**
  - `HomeScaleTest.gridIconSizeScales`: at a 72×72 dp cell, M = 43.2 dp and L = 49.68 dp, and both stay ≤ 56 × scale.
  - `HomeScaleTest.xlIconsFitADenseGrid`: at a 40×36 dp cell, XL is ≤ 0.8 × 36 = 28.8 dp.
  - `HomeScaleTest.mIsTodaysSize`: equals the old formula for 3 cell sizes.
  - `GridPageTest.labelScaleChangesLabelSize`: with `LocalHomeScale(label = 1.15f)`, the tile label's text layout
    height is larger than at 1f.
  - `HomeScreenTest.iconScaleReachesTheDock`: the dock icon node's height grows with XL.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*HomeScaleTest' --tests '*GridPageTest'`.
  **Expected:** compile failure on `gridIconSize` and `LocalHomeScale`.
- [ ] **Step 3: Implement** `HomeScale.kt` and route every listed size through it. The List page is untouched.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest :app:verifyRoborazziDebug`.
  **Expected:** PASS with no golden changes (defaults are 1.0).
- [ ] **Step 5: Commit** `feat: icon and label size`.

### Task 5: Infinite scroll and gestures

**Files:**
- Modify: `feature/pages/.../PageHost.kt` (infinite pager), `app/.../home/HomeScreen.kt` (swipe actions),
  `app/src/main/AndroidManifest.xml` (`EXPAND_STATUS_BAR`)
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/home/NotificationShade.kt`
- Test: `feature/pages/src/test/.../PageHostTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Produces: `rememberPageHostState(config: RewindConfig)` keeps its signature. With `config.infiniteScroll` and more
  than one page, the pager has `pageCount = pages.size * 1000`, starts at the middle copy of the home page, and maps
  any index with `index.mod(pages.size)`.
- Produces: `fun PagerState.realPage(size: Int): Int` and `fun PagerState.realSettledPage(size: Int): Int`. Every
  `pager.currentPage` / `settledPage` use in HomeScreen goes through them. `animateToHome` takes the shortest route to
  the nearest copy of home.
- Produces: `object NotificationShade { fun open(context: Context): Boolean }`. It reflects on
  `StatusBarManager.expandNotificationsPanel`, returns false on any throwable, and logs nothing that leaves the
  device.
- Consumes: `config.swipeUp` and `config.swipeDown`. DRAWER calls `openDrawer(search = false)`, SEARCH calls
  `openDrawer(search = true)`, NOTIFICATIONS calls `NotificationShade.open`, and NOTHING does nothing.

- [ ] **Step 1: Write the failing tests:**
  - `PageHostTest.infiniteScrollWrapsPastTheLastPage`: on the last of 3 pages, swipe left and the real page is 0.
  - `PageHostTest.infiniteScrollWrapsBackPastTheFirst`
  - `PageHostTest.indicatorShowsTheRealPage`
  - `PageHostTest.onePageIgnoresInfiniteScroll`
  - `HomeScreenTest.infiniteScrollSurvivesAPageRemoval`: wrapped onto page 2 of 3, remove page 1, and the shown
    page id is valid with no crash.
  - `HomeScreenTest.swipeUpSearchOpensSearch`
  - `HomeScreenTest.swipeDownDrawerOpensTheDrawerWithoutSearch`
  - `HomeScreenTest.swipeNothingOpensNothing`
  - `HomeScreenTest.swipeNotificationsCallsTheShade`: an injectable `openShade: () -> Unit` param on HomeScreen,
    default `NotificationShade::open`.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*PageHostTest'` and the HomeScreenTest
  filter. **Expected:** FAIL.
- [ ] **Step 3: Implement** the pager, the helpers, the swipe routing and the manifest permission.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest`, then
  `./gradlew assembleDebug && tools/privacy-gate.sh apk app/build/outputs/apk/debug/app-debug.apk`. **Expected:**
  PASS and "is clean".
- [ ] **Step 5: Commit** `feat: infinite scroll and swipe gestures`.

### Task 6: Hidden apps

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/HiddenAppsSheet.kt`
- Modify: `app/.../home/HomeViewModel.kt` (`visible` drops `config.hiddenApps`; also adds `hidden: List<AppEntry>`
  to `HomeUiState`), `feature/pages/.../HomeUiState.kt`, `feature/pages/.../drawer/AppDrawer.kt` (optional trailing
  row), `app/.../home/HomeScreen.kt`, strings
- Test: `HomeViewModelTest`, `app/src/test/.../settings/HiddenAppsSheetTest.kt`, `feature/pages/src/test/.../drawer/`
  drawer test, `HomeScreenTest`, `HomeModulesTest`

**Interfaces:**
- Consumes: `RewindConfig.setHidden`, `hiddenApps`, `showHiddenRow`.
- Produces: `HomeUiState.hidden: List<AppEntry> = emptyList()` (installed hidden apps, sorted like `visible`).
- Produces: `@Composable fun HiddenAppsSheet(apps: List<AppEntry>, hidden: List<AppKey>, showRow: Boolean, icons: IconLoader, onSave: (List<AppKey>) -> Unit, onShowRow: (Boolean) -> Unit, onClose: () -> Unit)`
  - It lists every app with a tick (tags `hidden-<package>`) and a switch `hidden-show-row`, and has a note.
- Produces: `AppDrawer` param `hiddenRow: (() -> Unit)? = null`. Non-null adds a last row, tag `drawer-hidden-row`,
  text "Hidden apps", that opens a launch-only sheet of `ui.hidden`.
- Strings:
  - `hidden_title` "Hidden apps"
  - `hidden_note` "Hidden apps leave the drawer, search and pickers. They aren't locked: anyone can open them from
    here, and apps you've placed on a page or the dock stay there."
  - `hidden_show_row` "Show a Hidden apps row in the drawer"
  - `hidden_row` "Hidden apps"

- [ ] **Step 1: Write the failing tests:**
  - `HomeViewModelTest.hiddenAppsLeaveVisible`: and they appear in `hidden`.
  - `HiddenAppsSheetTest.tickingSavesTheList`
  - `HiddenAppsSheetTest.noteSaysItIsNotALock`: the text contains "aren't locked".
  - `HiddenAppsSheetTest.showRowSwitchSavesIt`
  - Drawer test `hiddenRowOnlyWhenGiven`
  - `HomeScreenTest.hiddenAppIsNotInTheDrawerOrSearch`
  - `HomeScreenTest.hiddenRowOpensAndLaunches`
  - `HomeScreenTest.hiddenAppStaysInTheDockAndFolders`: hidden `maps` in the dock and a grid folder still shows and
    launches.
  - `HomeModulesTest.hiddenAppLeavesTheModulesDrawer`
  - `HomeScreenTest.advancedHiddenRowOpensThePicker`
- [ ] **Step 2: Run** the listed classes. **Expected:** FAIL or compile failure.
- [ ] **Step 3: Implement.** Filter in HomeViewModel only, where `visible` is built. If the Modules drawer or page
  builds its lists from `apps` rather than `visible`, filter those by `config.hiddenApps` at that one call site.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest`. **Expected:** PASS.
- [ ] **Step 5: Commit** `feat: hidden apps`.

### Task 7: Goldens, docs, CI, phone check, PR

**Files:**
- Modify: `app/src/test/.../screenshots/PackScreenshotTest.kt` (new `advanced-options` sheet golden in 4 packs, and
  `grid-icons-xl` for Neon Grid); `README.md` (On the way: mark Advanced options done and renumber so Labs + glyph
  designer follows; a new "⚙️ Advanced options" section after Layout); `CHANGELOG.md` (Unreleased);
  `docs/device-checks.md` (new section)

- [ ] **Step 1:** Add the goldens and record them with `./gradlew :app:recordRoborazziDebug --tests '*PackScreenshotTest'`.
  **Expected:** only new PNGs; existing PNGs unchanged (`git status`). Look at them.
- [ ] **Step 2:** Docs.
- [ ] **Step 3:** CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`,
  then the privacy gate on the debug and release APKs. **Expected:** BUILD SUCCESSFUL and both clean.
- [ ] **Step 4:** S25 check, scripted over adb with the owner's config backed up first and restored afterwards
  (`cmp`):
  - lock on → hold an app shows only App info / Unlock; unlock;
  - XL icons and L labels look right on the grid, dock and drawer;
  - infinite scroll wraps;
  - swipe down = Notifications opens the shade;
  - hide an app → gone from the drawer and search, still in its folder;
  - all of it survives a force-stop.
- [ ] **Step 5:** Commit `docs: Advanced options goldens, README, CHANGELOG and device checks`. Push, then open the PR
  with `env -u GITHUB_TOKEN gh pr create`; the body ends with "👻 Code & Design by Darkstardevx" and "🤖 Generated
  with [Claude Code](https://claude.com/claude-code)". Never merge.
