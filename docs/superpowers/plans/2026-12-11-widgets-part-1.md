# Widgets part 1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Standard Android widgets on Grid, List and Modules pages: add, place, resize, move, remove, and survive restarts, conversions and restores.

**Architecture:** `:core:model` gets widget refs, a grid `WidgetItem`, a per-page widget strip and pure ops. `:app` vendors Ghostdeck's tested host (bind flow, coordinator, providers) and wires it in `MainActivity`. `:feature:pages` draws widgets through a `LocalWidgetViews` composition local, so pages stay testable with a fake.

**Tech Stack:** Kotlin, Jetpack Compose, kotlinx.serialization, AppWidgetHost/AppWidgetManager, Robolectric + Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-11-widgets-part-1-design.md`

## Global Constraints

- No new manifest permission, no new dependency, no INTERNET in the core APK.
- Config schema version unchanged; new fields use `@EncodeDefault(EncodeDefault.Mode.NEVER)` so existing configs encode exactly as before.
- Vendored files carry a header comment: `Vendored from Ghostdeck <path> @ 9f5b23f (branch feat/m2-widgets).`
- `WIDGET_UNBOUND = -1`; strip `height` in half-cells of `RewindConfig.gridRows`, range `1..gridRows * 2`.
- Host id: `REWIND_HOST_ID = 2048` (Ghostdeck uses 1024; distinct only for clarity, both apps have their own host namespace).
- Copy: **Add widget**, **Widgets** (picker title), **Tap to set up again**, **Widget unavailable**, **Remove**, **Resize**, **Move up**, **Move down**, **No room for that widget on this page**, **Edit widget** (TalkBack action), **Width**, **Height**, **Done**.
- Commit footer: `Project contributor` then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. A provider that throws when its view is created or sized (buggy third-party widget): the widget shows **Widget unavailable**, the launcher keeps running. → Task 4 test `throwingViewShowsUnavailable`.
2. The bind dialog answered after the activity was recreated (rotation, process kept): the widget still lands, or its id is released; never a leaked id. → Task 3 test `coordinatorSurvivesRecreation` (vendored coordinator test kept).
3. A grid with no free spot for the provider's size: nothing is added, the id is released, the message shows. → Task 6 test `noRoomReleasesIdAndSays`.
4. Converting a List page whose strip widgets don't fit the grid: the rest of the page converts, dropped widgets' ids are released by cleanup. → Task 2 test `listToGridDropsWidgetsThatDontFit`.
5. A widget on a page the user isn't looking at keeps getting updates (battery): off-screen pages set the view invisible. → Task 4 test `offscreenWidgetIsInvisible`.

---

### Task 1: Widget model

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Widgets.kt`
- Modify: `core/model/.../model/Pages.kt` (Page.widgets, WidgetItem registered as GridItem), `Config.kt` (validation), `PageOps.kt:141-145` (`toList` cast), `catalog/Reconcile.kt:25,90,116,121` (casts/whens), `GridOps.kt:213` (`withCell`), `feature/pages/.../grid/GridPage.kt` whens (temporary `is WidgetItem -> Unit`/empty menu, replaced in Task 4)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/WidgetModelTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class WidgetRef(val appWidgetId: Int, val provider: String, val userSerial: Long)` with `val bound: Boolean get() = appWidgetId != WIDGET_UNBOUND`
  - `const val WIDGET_UNBOUND = -1`
  - `@Serializable @SerialName("widget") data class WidgetItem(override val id: String, override val cell: Cell, val widget: WidgetRef) : GridItem`
  - `@Serializable data class StripWidget(val id: String, val widget: WidgetRef, val height: Int)`
  - `Page.widgets: List<StripWidget> = emptyList()` (EncodeDefault NEVER)

- [ ] **Step 1: Write the failing tests** in `WidgetModelTest`:
  - `oldConfigEncodesUnchanged`: `DefaultConfig` (or a config with list/grid/modules pages and no widgets) encodes to the same JSON before and after (assert no `"widgets"` key and no `"widget"` text).
  - `widgetItemRoundTrips`: a GridContent holding `WidgetItem("w1", Cell(0,0,4,2), WidgetRef(7, "a/.B", 0))` encodes with `"type":"widget"` and decodes equal.
  - `stripRoundTrips`: a List page with `widgets = listOf(StripWidget("s1", WidgetRef(8,"a/.B",0), 4))` round-trips.
  - `validationRejectsBlankProvider`, `validationRejectsStripHeightOutOfRange` (0 and `gridRows*2+1`), `validationRejectsDuplicateBoundIds` (same id 7 on two pages), `validationAllowsManyUnbound` (two `WIDGET_UNBOUND` refs pass).
  - `gridToListKeepsAppsWithWidgetPresent`: converting a grid holding an app and a widget to a list doesn't throw and keeps the app (widgets handled in Task 2; here only no crash).
  - `reconcileIgnoresWidgets`: catalog reconcile on a grid with a widget and an uninstalled app removes the app, keeps the widget.
- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*WidgetModelTest*'` — Expected: compile FAIL (types missing).
- [ ] **Step 3: Implement** the types and fixes above; every `as AppItem` / two-branch `when` handles `WidgetItem` (skip it for app lists; `withCell` copies it). In GridPage add the temporary branches so `:feature:pages` compiles.
- [ ] **Step 4: Run** `./gradlew :core:model:test :feature:pages:testDebugUnitTest :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: add widget items and page widget strips to the model`

### Task 2: Widget ops and conversions

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/WidgetOps.kt`
- Modify: `core/model/.../model/PageOps.kt` (conversion keeps widgets)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/WidgetOpsTest.kt`

**Interfaces:**
- Consumes: Task 1 types.
- Produces (all on `RewindConfig`, returning a new config; "unchanged" means `this`):
  - `fun addGridWidget(pageId: String, ref: WidgetRef, w: Int, h: Int): RewindConfig?` — half-cells; first free spot in reading order; null when none fits.
  - `fun addStripWidget(pageId: String, ref: WidgetRef, height: Int): RewindConfig` — appended, height clamped to `1..gridRows*2`.
  - `fun removeWidget(pageId: String, itemId: String): RewindConfig` — grid item or strip widget.
  - `fun resizeGridWidget(pageId: String, itemId: String, w: Int, h: Int): RewindConfig` — unchanged if outside grid, overlapping, or below 2×2 half-cells (one cell).
  - `fun canResizeGridWidget(pageId: String, itemId: String, w: Int, h: Int): Boolean`
  - `fun resizeStripWidget(pageId: String, itemId: String, height: Int): RewindConfig` — clamped.
  - `fun moveStripWidget(pageId: String, itemId: String, delta: Int): RewindConfig` — clamped at ends.
  - `fun rebindWidget(pageId: String, itemId: String, ref: WidgetRef): RewindConfig`
  - `fun allWidgetIds(): Set<Int>` — bound ids only.
  - `fun forgetWidgetIds(): RewindConfig` — every ref → `WIDGET_UNBOUND`.
  - `fun widgetRef(pageId: String, itemId: String): WidgetRef?`

- [ ] **Step 1: Write the failing tests**:
  - `addGridWidgetTakesFirstFreeSpot`: 5×6 grid, app at Cell(0,0) (2×2); add 4×2 → first spot in reading order: `Cell(2,0,4,2)`.
  - `addGridWidgetFullReturnsNull`.
  - `addStripWidgetAppendsAndClamps`: height 99 on gridRows 6 → 12.
  - `removeWidgetFromGridAndStrip`.
  - `resizeGridWidgetRefusesOverlapAndEdge`, `resizeGridWidgetGrows`.
  - `moveStripWidgetUpDownAndClamps`.
  - `rebindSwapsRef`, `allWidgetIdsSkipsUnbound`, `forgetWidgetIdsUnbindsAll`.
  - `gridToListMovesWidgetsToStripInReadingOrder`: widgets at Cell(0,4,4,2) and Cell(0,0,10,4) → strip [second, first] with heights [4, 2]; apps kept.
  - `listToGridPlacesStripWidgetsFirstFullWidth`: strip heights [4,2] on 5×6 → Cell(0,0,10,4), Cell(0,4,10,2); first app at Cell(0,6).
  - `listToGridDropsWidgetsThatDontFit` (Review Focus 4): strip heights [12, 4] on gridRows 6 → only the first is kept; apps go to the overflow folder as today; `allWidgetIds()` no longer holds the dropped id.
  - `modulesPageTakesStripWidgets`: `addStripWidget` on the Modules page works.
- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*WidgetOpsTest*'` — Expected: FAIL (unresolved).
- [ ] **Step 3: Implement** `WidgetOps.kt` and conversion changes (conversion moves from `ListContent`/`GridContent` helpers to the page level so `Page.widgets` travels).
- [ ] **Step 4: Run** `./gradlew :core:model:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: add widget ops and keep widgets across page conversion`

### Task 3: Vendored widget host

**Files:**
- Create in `app/src/main/kotlin/net/cybercoretech/rewind/widgets/host/`: `RewindWidgetHost.kt` (from `GhostdeckWidgetHost.kt`), `WidgetBindFlow.kt`, `WidgetBindCoordinator.kt`, `WidgetProviders.kt`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/widgets/host/WidgetBindFlowTest.kt`, `WidgetBindCoordinatorTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/testutil/WidgetFakes.kt` (vendored from Ghostdeck `app/src/test/.../widgets/host/` and `testutil/WidgetFakes.kt`)

**Interfaces:**
- Produces:
  - `class RewindWidgetHost(context: Context) : WidgetHostOps, WidgetViews` with `start()`, `stop()`, `deleteOrphans(liveIds, inFlight)`, `managerOps(): WidgetManagerOps`, `host: AppWidgetHost`; `companion { const val REWIND_HOST_ID = 2048 }`.
  - `WidgetBindFlow` as Ghostdeck, but `BindStep.Done(val ref: WidgetRef)` (no item id; the caller makes the item).
  - `WidgetBindCoordinator(flow, launchBind, launchConfigure, addWidget: (ref: WidgetRef, entry: ProviderEntry, onCommitted: (Boolean) -> Unit) -> Unit, onFailed: (String) -> Unit)`; `start(entry)`, `onBindResult(ok)`, `onConfigureResult(ok)`, `busy`, `pendingEntry`.
  - `data class ProviderEntry(provider: ComponentName, user: UserHandle, label: String, appLabel: String, userSerial: Long, minWidthDp: Int, minHeightDp: Int)` and `interface WidgetProviderSource { fun list(): List<ProviderEntry>; fun preview(entry: ProviderEntry, sizePx: Int): Bitmap? }`.
  - `fun ProviderEntry.cells(cellWidthDp: Float, cellHeightDp: Float): Pair<Int, Int>` — whole cells, at least 1×1.
  - `WidgetViews` comes from Task 4's interface (Task 3 implements it after Task 4 lands; in this task `RewindWidgetHost` exposes `hasProvider(id)` and `createView(context, id)` as plain members).

- [ ] **Step 1: Copy the Ghostdeck tests**, renamed to Rewind packages and types; keep every case, including the recreation case (Review Focus 2, named `coordinatorSurvivesRecreation` if Ghostdeck's name differs). Add `doneCarriesProviderAndSerial` asserting `BindStep.Done.ref == WidgetRef(id, "pkg/.Cls", serial)`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*WidgetBind*'` — Expected: compile FAIL.
- [ ] **Step 3: Copy and adapt** the four host files with the vendoring header.
- [ ] **Step 4: Run** the same command — Expected: PASS.
- [ ] **Step 5: Commit** `feat: vendor Ghostdeck's widget host`

### Task 4: Drawing widgets and grid widgets

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/widgets/WidgetViews.kt` (interface + `LocalWidgetViews` + `WidgetEvent`), `WidgetFrame.kt` (the composable), `WidgetResizeSheet.kt`
- Modify: `feature/pages/.../grid/GridPage.kt` (render `WidgetItem`, menu, no cross-page drag for widgets), `PageHost.kt` (pass `onWidgetEvent`, page visibility), `res/values/strings.xml` of `:feature:pages`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/widgets/WidgetFrameTest.kt`, `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/GridWidgetTest.kt`, fake `FakeWidgetViews` in the test tree

**Interfaces:**
- Produces:
  - `interface WidgetViews { fun hasProvider(id: Int): Boolean; fun createView(context: Context, id: Int): View; fun setSize(view: View, size: DpSize) }`
  - `val LocalWidgetViews = staticCompositionLocalOf<WidgetViews?> { null }` (null draws the unavailable frame).
  - `sealed interface WidgetEvent { val pageId: String; val itemId: String }` with `SetUp`, `Remove`, `ResizeGrid(w: Int, h: Int)`, `ResizeStrip(height: Int)`, `Move(delta: Int)`.
  - `@Composable fun WidgetFrame(ref: WidgetRef, visible: Boolean, onSetUp: () -> Unit, onRemove: () -> Unit, onLongPress: () -> Unit, modifier: Modifier)` — tags `widget-<itemId>` set by callers, inner states tagged `widget-setup`, `widget-unavailable`, `widget-remove`.
  - `GridPage(..., onWidgetEvent: (WidgetEvent) -> Unit = {})`.

- [ ] **Step 1: Write the failing tests**:
  - `WidgetFrameTest`: `boundWidgetShowsView` (fake view's tag present), `unboundShowsSetUpAndTaps` (tap `widget-setup` → onSetUp), `missingProviderShowsUnavailableAndRemove`, `throwingViewShowsUnavailable` (fake `createView` throws; Review Focus 1), `offscreenWidgetIsInvisible` (visible=false → fake view `visibility == View.INVISIBLE`; Review Focus 5), `sizeSentOnceForSameSize` (fake counts `setSize` calls: 1 after two recompositions at one size, 2 after a size change), `longPressOpensMenu` (long-press over the frame → onLongPress; a tap reaches the fake view's click listener).
  - `GridWidgetTest`: `widgetDrawsAtItsCell` (bounds = 4×2 half-cells of the page), `menuOffersResizeAndRemove` (tags `menu-widget-resize`, `menu-remove`), `lockedMenuOnlyUnlocks`, `resizeSheetDisablesOverlap` (`resize-width-plus` disabled when an app sits to the right), `resizeEmitsEvent`, `widgetHasNoMoveToPageAction` (custom actions hold "Edit widget" only), `removeEmitsEvent`.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*Widget*'` — Expected: FAIL.
- [ ] **Step 3: Implement.** `WidgetFrame` wraps `AndroidView` in `runCatching`-guarded factory/update (a throw switches to the unavailable state); long-press is detected on the Compose side at `PointerEventPass.Initial` without consuming until the timeout fires. Grid widgets stay out of the home (cross-page) drag; the in-page edit drag moves them like apps and never makes folders.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: draw widgets on grid pages with resize and remove`

### Task 5: Widget strip on List and Modules pages

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/widgets/WidgetStrip.kt`
- Modify: `list/ListPage.kt` (strip between `ListHeader` and the `LazyColumn`), `modules/ModulesPage.kt` (strip above the modules), `PageHost.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/widgets/WidgetStripTest.kt`

**Interfaces:**
- Consumes: Task 4 `WidgetFrame`, `WidgetEvent`, `LocalWidgetViews`.
- Produces: `@Composable fun WidgetStrip(pageId: String, widgets: List<StripWidget>, halfCellHeight: Dp, visible: Boolean, locked: Boolean, onEvent: (WidgetEvent) -> Unit, onUnlock: () -> Unit, modifier: Modifier = Modifier)`; `ListPage(..., widgets: List<StripWidget> = emptyList(), onWidgetEvent: (WidgetEvent) -> Unit = {})`, same two params on `ModulesPage`.

- [ ] **Step 1: Write the failing tests**: `stripStacksFullWidthUnderHeader` (two widgets, heights 4 and 2 half-cells, full width, below `list-header`), `stripMenuOffersResizeMoveRemove` (`menu-strip-resize`, `menu-strip-up` disabled on the first, `menu-strip-down`, `menu-remove`), `stripResizeEmitsHeight`, `moveEmitsDelta`, `lockedStripMenuOnlyUnlocks`, `modulesPageShowsStrip`, `emptyStripTakesNoSpace` (list rows start right under the header).
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*WidgetStrip*'` — Expected: FAIL.
- [ ] **Step 3: Implement**; half-cell height = page height ÷ (`gridRows` × 2), passed from PageHost.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: add a widget strip to list and modules pages`

### Task 6: Wiring: add, set up again, cleanup, restore

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/widgets/WidgetPickerSheet.kt`
- Modify: `MainActivity.kt` (host start/stop, `LocalWidgetViews`, bind + configure launchers, coordinator, cleanup), `home/HomeScreen.kt` (picker state, `WidgetEvent` handling, "No room" notice), `home/PageEditSheet.kt` (**Add widget** row, tag `sheet-add-widget`, every page type, hidden when locked), `home/HomeViewModel.kt` (`importConfig` runs `forgetWidgetIds()`; cleanup hook after load/save), `app/src/main/res/values/launcher_strings.xml`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/widgets/WidgetPickerSheetTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeWidgetsTest.kt`, `PageEditSheetTest.kt`

**Interfaces:**
- Consumes: Tasks 2–5.
- Produces: `HomeActions.addWidget: (pageId: String, entry: ProviderEntry) -> Unit`, `HomeActions.setUpWidget: (pageId: String, itemId: String) -> Unit`, `HomeActions.widgetProviders: () -> List<ProviderEntry>` (blocking, off main thread), `HomeActions.widgetPreview: (ProviderEntry, Int) -> Bitmap?`.

- [ ] **Step 1: Write the failing tests**:
  - `PageEditSheetTest`: `addWidgetOnEveryPageType` (grid, list, modules), `noAddWidgetWhenLocked`.
  - `WidgetPickerSheetTest`: `groupsByApp` (headers in app-name order), `rowShowsNameAndCells` ("2 × 1"), `tapCallsAdd`, `busyDisablesRows`.
  - `HomeWidgetsTest` (fake host via `WidgetHostOps`/`WidgetManagerOps` fakes): `addToGridPlacesAtMinSize`, `addToListAppendsToStrip`, `addToModulesAppendsToStrip`, `noRoomReleasesIdAndSays` (Review Focus 3: full grid → host id deleted, notice "No room for that widget on this page"), `setUpAgainRebinds` (unbound item → after Done, ref has the new id), `importForgetsIds`, `cleanupDeletesOrphans` (host holds 3, 5; config holds 5 → 3 deleted), `removeReleasesId`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*Widget*' --tests '*PageEditSheetTest*'` — Expected: FAIL.
- [ ] **Step 3: Implement.** The coordinator's `addWidget` turns the ref into a grid item (`addGridWidget` with `entry.cells(...)` × 2) or a strip widget (`addStripWidget` with the height in half-cells); `null` from `addGridWidget` → `onCommitted(false)` and the notice. Set up again starts the coordinator for the item's provider/user and calls `rebindWidget` on Done.
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: add widgets from any page and set restored ones up again`

### Task 7: Goldens, docs, device check

**Files:**
- Create: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/WidgetScreenshotTest.kt`; goldens `widgets-grid.png`, `widgets-list.png`, `widget-picker.png` (fake views drawing a labelled block)
- Modify: `README.md` (widgets section), `CHANGELOG.md` (Unreleased), `docs/device-checks.md` ("Widgets"), copy goldens to `docs/screenshots/widgets/`
- Test: the screenshot test

- [ ] **Step 1: Write** the screenshot tests and record: `./gradlew :app:recordRoborazziDebug --tests '*WidgetScreenshotTest*'` — Expected: 3 PNGs; view them.
- [ ] **Step 2: Docs** as listed.
- [ ] **Step 3: Verify** `./gradlew :app:verifyRoborazziDebug :core:model:test :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest :app:testDebugUnitTest lint` — Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Device check** on the S25 by adb script if plugged in (back up and restore `files/config.json`); else the checklist stays to-do.
- [ ] **Step 5: Commit** `docs: widgets on every page`
