# Drag Between Pages Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Drag an app out of an open folder, and drag any grid item or folder app to another page by holding it at the screen edge. Drops land on grid cells, merge into apps/folders, or join a list page's favourites at the slot under the finger.

**Architecture:** One drag state (`HomeDragState`) lives in `PageHost`, above the pager, and is handed down through `LocalHomeDrag`. The gesture is still detected where it starts: `editGestures` on the grid, `holdOrDrag` in the folder sheet. Those forward root-coordinate positions. Each settled page registers a `PageDropTarget` that turns a pointer into a `Hover` (accept with a `DropTarget`, or refuse). On release, `PageHost` reports `(source, hover)` to `HomeScreen`, which commits one pure op, `RewindConfig.dropItem`, from `core:model`.

**Tech Stack:** Kotlin, Jetpack Compose (HorizontalPager, pointerInput), kotlinx.serialization model, JUnit4, Robolectric Compose UI tests, Roborazzi goldens.

**Spec:** `docs/superpowers/specs/2026-12-11-drag-between-pages-design.md`

## Global Constraints

- The core APK has no INTERNET permission. Add no dependencies.
- Constants: edge zone **32 dp**, edge hold **600 ms**, folder-panel exit **24 dp** past the panel (tunable on device; record any change in the PR).
- Lock layout on (`config.layoutLocked`) → no drag starts. The hold menu keeps offering Unlock.
- A failed or refused drop leaves the config untouched (`dropItem` returns null). An app is never lost.
- Same-page grid drops keep today's ops (`moveItem` / `makeFolder`) and get no snackbar. Cross-page moves and folder drag-outs get one "Moved · Undo" snackbar that restores the earlier config.
- Snackbar copy, verbatim: `Favourites are full`, `Already a favourite`, `Moved`, `Undo` (existing `R.string.undo`). TalkBack action: `Move to page %1$d`.
- Reduce motion: the edge flip uses `scrollToPage` (jump) instead of `animateScrollToPage`.
- The dock, drawer and Modules page are never drop targets (Modules answers Refuse). A drag never creates a page.
- Commits end with `Project contributor` then a blank line and `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Branch `feat/drag-between-pages`, one PR, no stacking.
- Test commands: `./gradlew :core:model:test`, `./gradlew :feature:pages:testDebugUnitTest`, `./gradlew :app:testDebugUnitTest`. Re-record goldens with `./gradlew :app:recordRoborazziDebug`. CI runs `assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`.

## Review Focus

1. **The finger lifts while a page flip animation is still running.** The drop must resolve against the page the flip is landing on (the target page), not the old one, and never against a half-visible page. → Task 3 test `dropDuringFlipUsesTheLandingPage`.
2. **The source page is several flips away when the finger lifts.** The gesture must still deliver `up`, not a cancel, so `beyondViewportPageCount` must cover the distance. → Task 3 test `sourcePageStaysComposedAcrossThreeFlips`.
3. **The config changes mid-drag** (the app is uninstalled or a backup restored). Commit is a no-op, the ghost goes away, and there's no crash. → Task 1 `staleSourceIsNull`, Task 7 `configChangeMidDragDropsNothing`.
4. **Wrap off at the first or last page.** Holding at the outer edge never flips and never loops. → Task 2 `noFlipPastEndsWithoutWrap`.
5. **The system cancels the gesture** (incoming call, Home pressed). The drag ends with no commit, the folder sheet closes, and the alpha on the source tile is restored. → Task 5 `cancelAfterDragOutRestoresTheFolder`.

---

### Task 1: `dropItem` and its types (core:model)

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/DropOps.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/GridOps.kt`: make `replacing` and `withCell` `internal`, nothing else.
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/DropOpsTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  sealed interface DragSource {
      val pageId: String
      data class Grid(override val pageId: String, val itemId: String) : DragSource
      data class Folder(override val pageId: String, val folderId: String, val key: AppKey) : DragSource
  }
  sealed interface DropTarget {
      val pageId: String
      data class GridCell(override val pageId: String, val cell: Cell) : DropTarget   // x,y used; size comes from the item
      data class GridMerge(override val pageId: String, val targetItemId: String) : DropTarget
      data class ListFavourite(override val pageId: String, val index: Int) : DropTarget
  }
  enum class FavouriteRefusal { FULL, DUPLICATE }
  fun RewindConfig.favouriteRefusal(pageId: String, key: AppKey): FavouriteRefusal?
  /** The key and size the source would carry; null when the source no longer exists. */
  fun RewindConfig.dragged(source: DragSource): GridItem?
  fun RewindConfig.dropItem(source: DragSource, target: DropTarget): RewindConfig?
  /** For TalkBack "Move to page": first free cell (item's size) on a grid, or the end of a list; null when it can't go there. */
  fun RewindConfig.firstFreeTarget(pageId: String, source: DragSource): DropTarget?
  ```

**Rules `dropItem` must follow:**
- **Source removal:**
  - A Grid source removes the tile.
  - A Folder source removes the key through `FolderItem.collapsed`. A folder of 2 becomes an AppItem with the same id and cell.
- **Target add:**
  - `GridCell`:
    - an `AppItem` placed at `Cell(x, y)` (w = h = 2 for an app leaving a folder), or the moved item with its own w/h;
    - it must `fits` in the grid after the removal.
  - `GridMerge`:
    - reuses the `makeFolder` rules (app on app → new folder; app on folder → joins it; same key on an app → only the source is removed);
    - a folder source item → null;
    - a target that is the source folder itself → null.
  - `ListFavourite`:
    - inserts the key at `index.coerceIn(0, size)`;
    - a folder item → null;
    - `favouriteRefusal != null` → null.
- **Labels:**
  - a folder label (`labelOf(key)`) becomes the new AppItem's `label` on a grid;
  - an AppItem keeps its `label` across grids;
  - labels are dropped on a list.
- **Same page:** a Grid source on a GridCell or GridMerge of its own page behaves exactly like `moveItem` / `makeFolder`.
- **Anything missing** (page, item, folder, key, wrong page type) → null.
- **Nothing changes** → null.

- [ ] **Step 1: Write the failing tests** in `DropOpsTest.kt`. Use `GridOpsTest`'s helpers (`key(i)`, a config with pages `l` = list, `g` = grid, `g2` = grid). Each is one `@Test fun`:
  - `gridAppToAnotherGridCell`: A on g at (0,0) → GridCell(g2, Cell(4,2)). g has no items; g2 has one AppItem key(0) at Cell(4,2,2,2), the same id kept.
  - `gridFolderToAnotherGridKeepsItsSize`: a folder of 2 at Cell(0,0,2,2) → g2 (2,2). Cell w/h stay 2/2 and the apps stay.
  - `folderAppToEmptyCellSamePage`: folder [k0,k1,k2] → GridCell(g, (4,0)). The folder has [k0,k2] and the new AppItem k1 is at (4,0).
  - `folderOfTwoCollapsesWhenOneLeaves`: folder F [k0,k1] at (0,0) → GridCell(g2, (0,0)). g has an AppItem k0 with id F at (0,0).
  - `folderAppMergesIntoAppMakesFolder` and `folderAppJoinsAnotherFolder`.
  - `folderAppOnOwnFolderIsNull`.
  - `folderLabelTravelsToGridAndDropsOnList`: k1 labelled "Mail" in the folder → on the grid the AppItem has label "Mail"; on the list the favourites hold k1 and no label anywhere.
  - `folderAppToListAtIndex`: favourites [k5,k6] with index 0, 1 and 2 → [k1,k5,k6], [k5,k1,k6], [k5,k6,k1]; index 99 → the end.
  - `listFullIsNullAndReported`: 12 favourites → `dropItem` is null and `favouriteRefusal(l, k1) == FULL`.
  - `listDuplicateIsNullAndReported` → `DUPLICATE`.
  - `gridFolderOnListIsNull`, `gridFolderOnAppIsNull`.
  - `cellThatDoesNotFitIsNull`: an occupied cell, and a cell off the grid.
  - `staleSourceIsNull`: an unknown item id, an unknown folder id, a key not in the folder.
  - `samePageGridMoveEqualsMoveItem`: compare with `moveItem` on the items.
  - `firstFreeTargetGridAndList`: grid → `GridCell` at `firstFreeCell` with the source's size; full grid → null; list → `ListFavourite(pageId, size)`; full list → null; modules page → null.
- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*DropOpsTest*'`. Expected: compile FAIL (unresolved `DragSource`).
- [ ] **Step 3: Implement** `DropOps.kt` with the signatures above. Build it from `editGrid`, `collapsed`, `fits` and the existing `makeFolder` body, so the merge rules aren't duplicated: extract the merge part of `makeFolder` into `internal fun GridContent.mergeApp(drag: AppItem, targetId: String): GridContent?`, used by both. Removal plus add runs on one `RewindConfig` copy, so the two pages change in one value.
- [ ] **Step 4: Run** `./gradlew :core:model:test`. Expected: all PASS, including the untouched `GridOpsTest`.
- [ ] **Step 5: Commit** `feat: dropItem moves apps between pages and out of folders`.

### Task 2: Pure drag helpers (edge flip, list slot, foreign grid drop)

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drag/EdgeFlip.kt`
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drag/ListSlot.kt`
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/edit/EditController.kt` (add `resolveForeignDrop`)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/drag/EdgeFlipTest.kt`, `.../drag/ListSlotTest.kt`, `.../grid/edit/ForeignDropTest.kt`

**Interfaces:**
- Produces:
  ```kotlin
  internal class EdgeFlipTimer(private val edgePx: Float, private val holdMs: Long = 600L) {
      /** -1 (flip back), +1 (flip forward) or 0. Fires once per hold; the hold restarts after each firing or on leaving the zone. */
      fun update(x: Float, width: Float, nowMs: Long, canBack: Boolean, canForward: Boolean): Int
      fun reset()
  }
  /** Insertion index for a finger at [y] over rows given as top..bottom ranges (window px, in list order). */
  internal fun slotAt(y: Float, rows: List<ClosedFloatingPointRange<Float>>): Int
  /** Drop of an item not on this page: [w]x[h] half-cells, [isApp] decides whether landing on an item merges. */
  internal fun GridContent.resolveForeignDrop(w: Int, h: Int, isApp: Boolean, finger: Offset, pageSize: IntSize, drawn: (GridItem) -> Boolean = { true }): DropResult
  ```

- [ ] **Step 1: Write the failing tests.**
  - `EdgeFlipTest` (edgePx = 32f, width = 360f):
    - `firesAfterHoldInRightZone`: x = 350 at t = 0 → 0, t = 599 → 0, t = 600 → +1.
    - `leftZoneFlipsBack` → -1.
    - `leavingZoneResetsHold`: 350@0, 200@300, 350@400, 350@999 → 0; 350@1000 → +1.
    - `keepsFlippingWhileHeld`: +1 at 600, then +1 again at 1200.
    - `noFlipPastEndsWithoutWrap`: `canForward = false` → never +1.
  - `ListSlotTest` (rows 0..100, 100..200, 200..300):
    - y = 10 → 0; y = 60 → 1; y = 150 → 1; y = 160 → 2; y = 999 → 3; empty rows → 0; y = -5 → 0.
  - `ForeignDropTest` (5×6 grid on 360×800, one app at Cell(0,0)):
    - an app over the app's rect → `MakeFolder(id)`;
    - a folder (`isApp = false`) over it → `SnapBack`;
    - an empty spot → `Move(cell)` from `DropGeometry.cellAt`;
    - a spot that doesn't fit at the bottom-right edge for a 2×2 → `Move` with the clamped cell, or `SnapBack` if `fits` fails;
    - a placeholder (`drawn = false`) under the finger → `SnapBack`.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*EdgeFlipTest*' --tests '*ListSlotTest*' --tests '*ForeignDropTest*'`. Expected: FAIL (unresolved).
- [ ] **Step 3: Implement** the three. `resolveForeignDrop` mirrors `resolveDrop` with no `dragId`. Row split: the top half of a row → before it, the bottom half → after it.
- [ ] **Step 4: Run** the same command. Expected: PASS.
- [ ] **Step 5: Commit** `feat: edge flip timer, list slot and foreign grid drop helpers`.

### Task 3: `HomeDragState` and `PageHost` (ghost, edge flip, composition)

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drag/HomeDrag.kt`
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/PageHost.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/drag/HomeDragTest.kt`

**Interfaces:**
- Consumes: `DragSource`, `DropTarget` (Task 1); `EdgeFlipTimer` (Task 2).
- Produces:
  ```kotlin
  enum class DropRefusal { FULL, DUPLICATE, NOT_HERE }
  sealed interface Hover {
      data class Accept(val target: DropTarget) : Hover
      data class Refuse(val reason: DropRefusal) : Hover
  }
  fun interface PageDropTarget { fun hover(rootPointer: Offset, source: DragSource): Hover? }
  @Stable class HomeDragState {
      val source: DragSource?            // null when idle
      val pointer: Offset                // root px
      val hover: Hover?                  // from the settled page's target, recomputed on move and after each flip
      val hoverPageId: String?
      val active: Boolean
      fun start(source: DragSource, rootAt: Offset, ghost: @Composable (Dp) -> Unit)
      fun move(rootAt: Offset)
      fun end()                          // reports to PageHost's onDrop, then clears
      fun cancel()                       // clears, reports nothing
      fun register(pageId: String, target: PageDropTarget)
      fun unregister(pageId: String)
  }
  val LocalHomeDrag: ProvidableCompositionLocal<HomeDragState?>   // staticCompositionLocalOf { null }
  ```
  New `PageHost` parameters:
  - `onDrop: (DragSource, Hover?) -> Unit = { _, _ -> }`
  - `dragState: HomeDragState = remember { HomeDragState() }` (lets tests drive it)

**Behaviour in `PageHost`:**
- Provides `LocalHomeDrag`.
- Draws the ghost (48 dp × `LocalHomeScale.current.icon`, centred on `pointer`, test tag `home-drag-ghost`) in a `Box` over the pager column.
- While `active`, it runs `EdgeFlipTimer(32.dp)` against the pager's bounds in root on each `move`, and also on a 100 ms ticker so a still finger still flips. `canBack` / `canForward` come from `config.wraps` and `realPage`. On a flip it calls `animateScrollToPage(currentPage ± 1)`, or `scrollToPage` when `RewindTheme.current.reducedMotion`.
- `hover` is only computed once `pagerState.isScrollInProgress` is false (settled). `end()` during a flip waits for the scroll to settle (`snapshotFlow { isScrollInProgress }.first { !it }`) before resolving.
- `beyondViewportPageCount` = `abs(currentPage - sourcePageIndex)` while active, else 0.
- The pager's `userScrollEnabled` is false while active.

- [ ] **Step 1: Write the failing tests** in `HomeDragTest` (Robolectric `createComposeRule`, a config of 3 pages using simple test page content that registers a fake `PageDropTarget` returning `Accept(GridCell(page.id, Cell(0,0)))`):
  - `startShowsGhostAndEndReportsHover`: start on page 0, move, end → `onDrop` got `(source, Accept(GridCell("p0", …)))` and the ghost tag is gone.
  - `holdAtRightEdgeFlipsOnePage`: start, move to x = width − 8, advance the clock 600 ms → `currentPage == 1`; advance another 600 ms → 2.
  - `noFlipPastEndsWithoutWrap`: on the last page, hold at the right edge for 2 s → the page is unchanged.
  - `dropDuringFlipUsesTheLandingPage`: hold until a flip starts, end at 50 ms into the animation → the `onDrop` hover names p1.
  - `sourcePageStaysComposedAcrossThreeFlips`: with 4 pages, start on p0, flip ×3 → a `DisposableEffect` on p0's content hasn't disposed.
  - `cancelReportsNothing`.
  - `reducedMotionJumps`: under reduced motion the flip finishes within one frame.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*HomeDragTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement** `HomeDrag.kt` and the `PageHost` changes above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: all PASS, including `PageHostTest`.
- [ ] **Step 5: Commit** `feat: home-level drag with edge page flip`.

### Task 4: Grid page drags through `HomeDrag`

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` (callbacks at ~196–217, `DragLayer` block at ~278–295)
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/edit/EditOverlay.kt` (`DragLayer` gains a `showGhost: Boolean = true` parameter)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/GridPageTest.kt`

**Interfaces:**
- Consumes: `LocalHomeDrag`, `PageDropTarget`, `Hover`, `DropRefusal` (Task 3); `resolveDrop`, `resolveForeignDrop` (Task 2); `DragSource.Grid`, `DropTarget.GridCell` / `GridMerge` (Task 1).
- Produces: a new `GridPage` parameter, `pageId: String` (needed for registration and sources). `HomeScreen` passes `page.id`. `GridEditEvent.Move` / `MakeFolder` stay, but are now only emitted when there is no `LocalHomeDrag` (standalone use in tests and screenshots).

**Behaviour:**
- Grid coordinates go to root through the page box's `LayoutCoordinates` (`onGloballyPositioned`).
- When `LocalHomeDrag` is present:
  - `onDragStart` calls `start(DragSource.Grid(pageId, id), root, ghost)`;
  - `onDragMove` calls `move`;
  - `onDragEnd` calls `end()`;
  - `onCancel` calls `cancel()`.
- **Registers a `PageDropTarget`** while `active` (DisposableEffect keyed on `active`):
  - the source on this page → `resolveDrop` mapped Move → `Accept(GridCell)`, MakeFolder → `Accept(GridMerge)`, SnapBack → `Refuse(NOT_HERE)`;
  - otherwise `resolveForeignDrop` with the size and kind from `config.dragged(source)`. The page receives the dragged item through a new `draggedItem: (DragSource) -> GridItem?` parameter, which `HomeScreen` passes as `{ config.dragged(it) }`.
- The outline and merge highlight (`DragLayer` with `showGhost = false`) are drawn when `drag.hoverPageId == pageId`.
- The source tile keeps alpha 0.4 while `drag.source` names it.

- [ ] **Step 1: Write the failing tests** in `GridPageTest`, wrapping `GridPage` in a `PageHost`-like test host that provides a `HomeDragState` and records `onDrop`:
  - `dragOnSamePageReportsGridCell`: long-press (0,0), drag to an empty cell → `Accept(GridCell(pageId, cell))`.
  - `dragOntoAppReportsMerge`.
  - `foreignAppOverEmptyCellAccepts`: start a drag with `DragSource.Grid("other", "x")` on the state and move over this page → `hover` is `Accept(GridCell)`.
  - `lockedPageStartsNoDrag`.
  - `standaloneStillEmitsMoveEvent`: without the CompositionLocal, `GridEditEvent.Move` is emitted as before.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridPageTest*'`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement** as above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: all PASS.
- [ ] **Step 5: Commit** `feat: grid drags go through the home drag`.

### Task 5: Folder sheet drag-out

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/FolderSheet.kt` (`FolderSheet`, ~352–459)
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` (the `LaunchedEffect(active)` close at line 143, and the `FolderSheet` call at ~318)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/FolderDragOutTest.kt`

**Interfaces:**
- Consumes: `LocalHomeDrag`, `DragSource.Folder` (Task 1/3).
- Produces: a new `FolderSheet` parameter, `onDragOut: (AppKey, rootAt: Offset) -> Unit = { _, _ -> }`, and an internal `handedOff: Boolean` state. `GridPage` passes `onDragOut = { key, at -> drag.start(DragSource.Folder(pageId, folder.id, key), at, ghost) }`.

**Behaviour:**
- **Hand-off rule.** It fires once per gesture, when either:
  - the finger (in root) is more than 24 dp outside the panel's root bounds, on a side where the screen has room; or
  - the finger is inside the 32 dp left/right screen-edge zone.

  The edge case starts the flip timer at once, through the same `HomeDragState.move` that follows the start.
- **After hand-off:**
  - the in-folder reorder is reverted (`order` reset to `apps`);
  - the scrim and panel draw at alpha 0 and drop their click and semantics (`clearAndSetSemantics {}`);
  - the window blur is cleared;
  - the sheet stays composed, so `holdOrDrag` keeps forwarding `move`. Its `onDrop` calls `drag.end()`, and its cancel path calls `drag.cancel()`.
- **GridPage:**
  - skips the `active → close` effect while `drag.source` is a `DragSource.Folder` with this folder's id;
  - closes the folder (`openFolderId = null`) when that drag ends or cancels, by watching `drag.source` turn null.
- `holdOrDrag` needs a cancel callback. Add `onCancel: () -> Unit = {}` and call it where the loop exits without an up.

- [ ] **Step 1: Write the failing tests** in `FolderDragOutTest` (host with a `HomeDragState`; popup folder of 3 apps on a 360×800 screen):
  - `dragBelowThePanelHandsOff`: long-press the first app, move to y = 780 → `drag.source == DragSource.Folder(pageId, folderId, k0)` and `folder-sheet` is not displayed.
  - `dragToScreenEdgeHandsOffInFullScreenFolder`: with `FolderOpen.FULL_SCREEN`, move to x = 352 → handed off.
  - `reorderInsidePanelUnchanged`: a drag within the panel still emits the `onMove` reorder and doesn't hand off.
  - `folderStaysOpenWhilePageFlips`: hand off, flip a page (Task 3 timer) → the sheet is still composed, and it's gone after `end()`.
  - `cancelAfterDragOutRestoresTheFolder`: hand off, then a system cancel → no `onDrop`, the folder is closed, and the folder content is unchanged.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*FolderDragOutTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement** as above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: all PASS, including `GridPageTest` and the folder tests.
- [ ] **Step 5: Commit** `feat: drag an app out of an open folder`.

### Task 6: List page as a drop target

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/list/ListPage.kt`
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/modules/ModulesPage.kt` (register `PageDropTarget { _, _ -> Hover.Refuse(DropRefusal.NOT_HERE) }`)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/list/ListDropTest.kt`

**Interfaces:**
- Consumes: `slotAt` (Task 2); `PageDropTarget`, `Hover` (Task 3); `DropTarget.ListFavourite` (Task 1).
- Produces new `ListPage` parameters:
  - `pageId: String`
  - `refusal: (AppKey) -> DropRefusal? = { null }` (HomeScreen maps `config.favouriteRefusal`)
  - `draggedKey: (DragSource) -> AppKey? = { null }`, which returns null for folder items, so those are refused.

**Behaviour:**
- While `active`, the page registers a target:
  - no key → `Refuse(NOT_HERE)`;
  - a refusal → `Refuse(it)`;
  - otherwise `Accept(ListFavourite(pageId, slotAt(y, rowRanges)))`, where `rowRanges` are the favourite rows' root top..bottom ranges (collected by `onGloballyPositioned` per row).
- While `hoverPageId == pageId` and the hover is `Accept`:
  - a 2 dp accent line (test tag `list-drop-marker`) is drawn at the slot boundary;
  - the rows at or below the slot shift down by one row's height (`graphicsLayer.translationY`, animated unless reduced motion), so there's room.

- [ ] **Step 1: Write the failing tests** in `ListDropTest` (3 favourites, rows measured from the composed layout):
  - `hoverBetweenRowsAcceptsThatSlot`: a pointer in the bottom half of row 0 → `Accept(ListFavourite(pageId, 1))` and `list-drop-marker` is displayed.
  - `hoverBelowLastRowIsTheEnd` → index 3.
  - `fullListRefuses`: `refusal = { DropRefusal.FULL }` → `Refuse(FULL)` and no marker.
  - `folderItemRefused`: `draggedKey` returns null → `Refuse(NOT_HERE)`.
  - `modulesPageRefuses`.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*ListDropTest*'`. Expected: FAIL.
- [ ] **Step 3: Implement** as above.
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: all PASS, including `ReorderFavouritesTest`.
- [ ] **Step 5: Commit** `feat: drop apps into a list page's favourites`.

### Task 7: `HomeScreen` commit, snackbars, TalkBack "Move to page"

**Files:**
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt` (the `PageHost` call at ~334, and the `GridPage` / `ListPage` calls at ~353–400)
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridEditEvent.kt` (add `MoveToPage`)
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` and `FolderSheet.kt` (custom accessibility actions)
- Modify: `app/src/main/res/values/strings.xml` (`drop_favourites_full` = "Favourites are full", `drop_already_favourite` = "Already a favourite", `drop_moved` = "Moved"), and `feature/pages/src/main/res/values/grid_strings.xml` (`grid_move_to_page` = "Move to page %1$d")
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeScreenTest.kt`

**Interfaces:**
- Consumes: everything above.
- Produces:
  - `GridEditEvent.MoveToPage(val source: DragSource, val pageId: String)`. Its `toOp` returns null, because `HomeScreen` handles it.
  - `GridPage` and `FolderSheet` gain `otherPages: List<Pair<String, Int>>` (page id, 1-based number), from which they build one `CustomAccessibilityAction` per entry. The list excludes the current page and the Modules page.

**`onDrop` handling in `HomeScreen`:**
- **`Accept(target)`:**
  - when the source is `Grid` and `target.pageId == source.pageId`, it maps to today's `GridEditEvent.Move` / `MakeFolder` ops, with no snackbar;
  - otherwise it applies `edit { it.dropItem(source, target) ?: it }`. If the config changed, it shows the `drop_moved` snackbar with the `undo` action, which restores the `before` config (the pattern at line 568).
- **`Refuse(FULL)`** → `drop_favourites_full`. **`Refuse(DUPLICATE)`** → `drop_already_favourite`. **`Refuse(NOT_HERE)` or null** → nothing.
- **`MoveToPage`:** `config.firstFreeTarget(pageId, source)`, then the same commit and snackbar. Null → the existing `grid_page_full` string (or `drop_favourites_full` / `drop_already_favourite` for a list page, via `favouriteRefusal`).
- `edit` already respects `layoutLocked`.

- [ ] **Step 1: Write the failing tests** in `HomeScreenTest`. Reuse the `gridHome()` style, with a 2-page config of grid p0 (with a folder [k0,k1,k2]) and list p1 (favourites [k5,k6]):
  - `dragAppOutOfFolderOntoEmptyCell`: tap the folder, long-press k1, drag below the panel to an empty cell, lift → the p0 folder has [k0,k2] and the k1 AppItem is at that cell. A folder drag-out always shows "Moved", even on the same page (spec §7), so assert the snackbar text `Moved`.
  - `dragToEdgeFlipsAndDropsBetweenFavourites`: drag k1 out, hold at x = 352 for 700 ms (`mainClock.advanceTimeBy`), move to between rows k5 and k6, lift → p1 favourites are [k5,k1,k6] and the snackbar says `Moved`.
  - `undoRestoresTheFolder`: after the above, click `Undo` → the config equals the earlier one.
  - `fullListSnapsBackWithMessage`: 12 favourites → the drop leaves the config unchanged and the snackbar says `Favourites are full`.
  - `lockedLayoutDragsNothing`: `layoutLocked = true` → after the gesture the config is unchanged.
  - `configChangeMidDragDropsNothing`: start a drag of k1, replace the config with one where the folder is gone, lift → no crash and the config is unchanged.
  - `talkBackMoveToPage`: perform the custom action `Move to page 2` on the k0 tile in the open folder → p1 favourites end with k0.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*HomeScreenTest*'`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement** as above.
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: all PASS, including the existing goldens' verify (`roborazzi.test.verify=true` in `gradle.properties`, so goldens are compared during `testDebugUnitTest`). If an old golden changes, stop and report it; don't re-record silently.
- [ ] **Step 5: Commit** `feat: commit drops between pages with undo and TalkBack moves`.

### Task 8: Goldens, docs, device check, PR

**Files:**
- Create: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/DragScreenshotTest.kt` (goldens `drag_list_marker`, `drag_folder_handoff`)
- Modify: `README.md` (editing section: drag out of folders, edge flip, list drops), `CHANGELOG.md` (Unreleased → Added), `docs/device-checks.md` (a new "Drag between pages" section with S25 RFGL93GWEPV boxes), `AGENT_HANDOFF.md` (replace the stale "Paused: Advanced options" block, which merged in PR #26; add this branch's state and the queue: folder look → widgets 1 → themes → widgets 2)
- Outside the repo: a Wiki page `~/Wiki` (Rewind Launcher → Drag between pages) and a vault note in blackbox-notes, per the owner's documentation rule.

- [ ] **Step 1: Write the screenshot tests.** They follow `FolderLookScreenshotTest`'s setup: the ghost over a list page with the marker between rows 1 and 2, and a folder mid-hand-off (the sheet invisible, the ghost over the grid).
- [ ] **Step 2: Record** with `./gradlew :app:recordRoborazziDebug`, then check the two new PNGs by eye (Read them) and confirm that no other golden changed (`git status app/src/test/screenshots`).
- [ ] **Step 3: Run the full CI set locally:** `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Device check on the S25.** `./gradlew :app:installDebug`, then script the gestures with `adb shell input`:
  - a drag-out: `adb shell input draganddrop <x1> <y1> <x2> <y2> 1500` after a long-press via `input swipe x y x y 800`; or use `adb shell input motionevent DOWN/MOVE/UP` sequences for the hold at the edge;
  - an edge flip;
  - a list drop.

  Take a screenshot with `adb exec-out screencap -p` after each step and put them in `docs/screenshots/drag/`. Ask the owner only to confirm the feel (two taps at most).
- [ ] **Step 5: Docs commit** `docs: drag between pages in README, changelog, device checks and handoff`.
- [ ] **Step 6:** Push the branch and open a PR to `main`. Its body has the summary, the owner decisions, the constants used, test results and screenshots, and ends with `🤖 Generated with [Claude Code](https://claude.com/claude-code)`. Check that CI is green.
