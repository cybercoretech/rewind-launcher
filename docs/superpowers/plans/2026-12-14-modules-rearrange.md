# Rearrange Apps on the Modules Page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Hold and drag an app on the Modules page to put it anywhere in the module, including into another section of the same module. Hold and release still opens the app menu.

**Architecture:**
- **Model:** a new `ModulesEdit.Place` saves a drop as "this row, in this container, before that row".
- **Page logic:** pure functions in `core/model/.../modules/` turn what is under the finger into a drop spot, and build the preview order.
- **Screen:** `ModulesPage` wires the folder gesture (`holdOrDrag`) to them, following the in-grid reorder already in `FolderSheet.kt`.

**Tech Stack:** Kotlin, Jetpack Compose (LazyVerticalGrid), JUnit 4, Robolectric Compose tests.

**Spec:** `docs/superpowers/specs/2026-12-14-modules-rearrange-design.md`

## Global Constraints

- Rewind never declares `INTERNET`; no new dependency.
- `./gradlew app:lintDebug` passes (the CI lint gate). The existing `ModulesPageTest` and `ModulesOpsTest` keep passing.
- Saying where by neighbour, not by index, so hidden apps keep their places. Unknown ids change nothing.
- Dropping into a container that already holds the same app: the row just leaves (the same rule as `MoveRow`).
- Locked Modules page (`unlock != null`): no drag; the long press offers only Unlock.
- The drag starts with movement past the normal touch slop after the hold (the owner has arthritis).
- Releasing over nothing (off the grid, or over the tabs) drops nothing.
- Device check on the S25 (`adb -s RFGL93GWEPV`) with `input swipe`; never drive the owner's Spotify. The phone is **not connected** right now: ask the owner to connect it before Task 4's device step.

## Review Focus

1. **A module with hidden apps:** dropping before a visible app keeps the hidden rows where they were. Test in Task 1 (`placeKeepsHiddenRowsInPlace`).
2. **The own section is empty but sub-folders exist:** it must still be reachable. The top half of the first sub-folder's heading means "end of the module's own apps". Test in Task 2.
3. **Dropping on the dragged app's own slot,** or before the app right after it: no change and no edit sent. Tests in Tasks 1 and 3.
4. **The same app in the module's own section and in a sub-folder:** dragging one onto the other's section merges them (the row leaves) and never duplicates. Test in Task 1.
5. **A long press with tiny finger wobble:** it still opens the menu, not a drag. This is `holdOrDrag`'s touch slop; the existing `appMenuHasTheSixEntries` test pins it.

---

## File Structure

| File | Responsibility |
|---|---|
| Modify `core/model/src/main/kotlin/net/cybercoretech/rewind/model/ModulesOps.kt` | `ModulesEdit.Place` and how it is applied |
| Create `core/model/src/main/kotlin/net/cybercoretech/rewind/modules/ModuleDrag.kt` | Pure page logic: `DropSpot`, `DragHit`, `dropSpot`, `previewSections`, `stepSpot`, `placeEdit` |
| Modify `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/modules/ModulesPage.kt` | The gesture, live preview, auto-scroll, haptic tick, accessibility actions |
| Modify `feature/pages/src/main/res/values/modules_strings.xml` | `modules_page_move_earlier`, `modules_page_move_later` |
| Tests | `ModulesOpsTest.kt`, a new `core/model/src/test/kotlin/net/cybercoretech/rewind/modules/ModuleDragTest.kt`, `ModulesPageTest.kt` |
| Modify `README.md`, `CHANGELOG.md` | The feature, under an `## Unreleased` heading |

---

### Task 1: `ModulesEdit.Place`

**Files:** Modify `ModulesOps.kt`. Test `core/model/src/test/kotlin/net/cybercoretech/rewind/model/ModulesOpsTest.kt`.

**Interfaces:**
- Produces: `data class Place(val rowId: String, val containerId: String, val beforeRowId: String?) : ModulesEdit`, documented as: "Moves a row into [containerId] (a category or sub-folder), just before [beforeRowId], or at the end when it is null. Unknown ids, or a [beforeRowId] not in that container, change nothing; if the container already holds the same app elsewhere, the row just leaves."

- [ ] **Step 1: Write the failing tests** with the file's `config`/`cat`/`edit` helpers (row ids are `"<cat>-r<i>"`):
  - `placeReordersWithinACategory`: `cat("a","A",key("one"),key("two"),key("three"))` + `Place("a-r2","a","a-r0")` → keys `three, one, two`.
  - `placeAtEndWhenBeforeIsNull`: `Place("a-r0","a",null)` → `two, three, one`.
  - `placeKeepsHiddenRowsInPlace`: rows `one, hidden, two`; `Place("a-r2","a","a-r0")` → `two, one, hidden`. The index-free rule: `hidden` stays right after `one`.
  - `placeMovesIntoASubFolder`: category `a` (own `one`) with folder `f` (`ModuleFolder("f","F", rows=listOf(AppModuleRow("f-r0", key("two"))))`); `Place("a-r0","f","f-r0")` → own rows empty, folder keys `one, two`.
  - `placeIntoAContainerHoldingTheSameAppJustLeaves`: own `one`; folder `f` holds `AppModuleRow("f-r0", key("one"))`; `Place("a-r0","f",null)` → own empty, folder has exactly 1 row.
  - `placeBeforeItselfChangesNothing`: `Place("a-r1","a","a-r1")` → equals the input config.
  - `placeWithUnknownIdsChangesNothing`: unknown rowId, unknown containerId, and a `beforeRowId` from another container → each equals the input.
- [ ] **Step 2: Run them, expecting a compile failure**

Run: `./gradlew :core:model:testDebugUnitTest --tests '*ModulesOpsTest*'` (use `:core:model:test` if the module is JVM-only; check `core/model/build.gradle.kts`).
Expected: FAIL, `Unresolved reference 'Place'`.

- [ ] **Step 3: Implement** `Place` and the `applied` branch `is ModulesEdit.Place -> place(edit.rowId, edit.containerId, edit.beforeRowId)`. In `private fun ModulesConfig.place(...)`, validate first: the row exists; the container exists; `beforeRowId` is null or a row of that container and not the row itself. Then remove the row everywhere (`everyRowList`). Then insert it into the container before `beforeRowId` (or at the end), unless the container already holds the same `AppKey`.
- [ ] **Step 4: Run the tests and see them pass.** Expected: PASS, including all existing tests.
- [ ] **Step 5: Commit:** `feat: place a Modules row before another, across sections`

### Task 2: Drop-spot logic

**Files:** Create `core/model/src/main/kotlin/net/cybercoretech/rewind/modules/ModuleDrag.kt`. Test `core/model/src/test/kotlin/net/cybercoretech/rewind/modules/ModuleDragTest.kt`.

**Interfaces** (consumes `PageApp` and `PageSection` from `ModulePage.kt`, and Task 1's `ModulesEdit.Place`):
- `data class DropSpot(val containerId: String, val beforeRowId: String?)`.
- `sealed interface DragHit { data class Tile(val rowId: String, val after: Boolean) : DragHit; data class Heading(val folderId: String, val upper: Boolean) : DragHit; data object None : DragHit }`. `after` is true when the finger is in the tile's right half; `upper` when it is in the heading's top half.
- A section's container id is `folderId ?: categoryId`, so these functions take `categoryId: String`.
- `fun dropSpot(sections: List<PageSection>, categoryId: String, draggedRowId: String, hit: DragHit): DropSpot?`:
  - **Tile:** when `after` is false, before that tile; when true, before the next app in that section that isn't the dragged one, or null (the end). Hovering the dragged tile itself → null.
  - **Heading, `upper`:** the end of the section before it (`DropSpot(previousContainer, null)`).
  - **Heading, lower half:** before the first app of that section that isn't the dragged one.
  - **None** → null. The caller keeps the last spot while dragging and drops nothing if the release is over nothing.
- `fun previewSections(sections: List<PageSection>, categoryId: String, draggedRowId: String, spot: DropSpot?): List<PageSection>`: the dragged `PageApp` moved to `spot` (with `parentId` updated), for drawing. A null spot returns `sections` unchanged.
- `fun stepSpot(sections: List<PageSection>, categoryId: String, rowId: String, delta: Int): DropSpot?`: one visible place earlier (−1) or later (+1) within the row's own section. Null at the ends.
- `fun placeEdit(sections: List<PageSection>, categoryId: String, rowId: String, spot: DropSpot): ModulesEdit.Place?`: null when the spot is where the row already is (same container, and the row is directly before `beforeRowId`, or last when `beforeRowId` is null).

- [ ] **Step 1: Write the failing tests.** Fixture: category `ai`; own section `r1 r2 r3`; folder `f1` titled "Dev" with `r4 r5`; an empty-own variant whose only section is folder `f1` (`r4`).
  - `tileLeftHalfDropsBefore`: hit `Tile("r1", after=false)` dragging `r3` → `DropSpot("ai","r1")`.
  - `tileRightHalfDropsBeforeNext`: `Tile("r1", true)` dragging `r3` → `DropSpot("ai","r2")`; `Tile("r3", true)` dragging `r1` → `DropSpot("ai", null)`.
  - `rightHalfSkipsTheDraggedTile`: `Tile("r1", true)` dragging `r2` → `DropSpot("ai","r3")`.
  - `overTheDraggedTileIsNoSpot`: `Tile("r2", false)` dragging `r2` → null.
  - `headingTopHalfMeansEndOfPreviousSection`: `Heading("f1", upper=true)` dragging `r4` → `DropSpot("ai", null)`; in the empty-own fixture, likewise `DropSpot("ai", null)`.
  - `headingLowerHalfMeansStartOfThatSection`: `Heading("f1", false)` dragging `r1` → `DropSpot("f1","r4")`; dragging `r4` → `DropSpot("f1","r5")`.
  - `noneIsNoSpot`: `DragHit.None` → null.
  - `previewMovesTheTileAcrossSections`: dragging `r1` to `DropSpot("f1","r5")` → own `r2 r3`; f1 `r4 r1 r5`; `r1`'s `parentId == "f1"`.
  - `stepSpotMovesOneVisiblePlace`: `stepSpot(…,"r2",-1)` → `DropSpot("ai","r1")`; `(…,"r2",+1)` → `DropSpot("ai", null)`; `(…,"r1",-1)` → null; `(…,"r3",+1)` → null.
  - `placeEditIsNullWhenNothingMoves`: `placeEdit(…,"r2", DropSpot("ai","r3"))` → null; `(…,"r3", DropSpot("ai", null))` → null; `(…,"r3", DropSpot("ai","r1"))` → `ModulesEdit.Place("r3","ai","r1")`.
- [ ] **Step 2: Run them, expecting a compile failure.** Run: `./gradlew :core:model:testDebugUnitTest --tests '*ModuleDragTest*'`.
- [ ] **Step 3: Implement `ModuleDrag.kt`** per the Interfaces block.
- [ ] **Step 4: Run the tests and see them pass.**
- [ ] **Step 5: Commit:** `feat: drop-spot and preview logic for the Modules page`

### Task 3: Drag on the Modules page

**Files:** Modify `ModulesPage.kt` (around lines 264–300, the grid) and `modules_strings.xml`. Test `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/modules/ModulesPageTest.kt`.

**Interfaces:** consumes Task 2's functions and Task 1's `Place` (sent through the existing `onEdit`).
- **Pattern to follow:** the in-grid reorder in `FolderSheet.kt` (about lines 520–600): `tileCoords`, the `.holdOrDrag(...)` modifier placed outside the layer that shifts the dragged tile, `animateItem()` except on the dragged tile and when motion is reduced, and `zIndex`.
- **The gesture:**
  - Each app tile gets `.holdOrDrag(onHold = { open the existing Actions menu }, onDragStart, onDrag, onDrop, onCancel)`.
  - `AppIcon` gets `onLongPress = null`, so the hold isn't handled twice.
  - When `unlock != null`, keep today's `onLongPress` (Unlock only) and no `holdOrDrag`.
- **Hit-testing:** `onDrag` converts the finger to grid coordinates and finds the item under it in `gridState.layoutInfo.visibleItemsInfo`:
  - an item key equal to a rowId → `DragHit.Tile(rowId, after = x > the tile's horizontal centre)`;
  - an item key `"heading-<id>"` → `DragHit.Heading(id, upper = y < the heading's vertical centre)`;
  - otherwise `DragHit.None`.

  A non-null result of `dropSpot` updates `var spot`.
- **Live preview:** the grid draws `previewSections(sections, category.id, draggedRowId, spot)` while dragging.
- **Drop:** `onDrop` sends `placeEdit(sections, category.id, draggedRowId, spot)` through `onEdit` when it is non-null **and** the finger was last inside the grid's bounds. `onCancel` sends nothing. Either way, clear the drag state.
- **Auto-scroll:** while the finger is within 48dp of the grid's top or bottom edge, `gridState.scrollBy` about ±12dp per frame in a `LaunchedEffect` keyed on the drag state.
- **Haptic tick:** `LocalHapticFeedback.current.performHapticFeedback(HapticFeedbackType.LongPress)` at `onDragStart`.
- **Accessibility:**
  - Add two `CustomAccessibilityAction`s to each tile's `semantics`, labelled from `modules_page_move_earlier` ("Move earlier") and `modules_page_move_later` ("Move later").
  - They send `placeEdit(sections, …, stepSpot(sections, category.id, rowId, ∓1))` when non-null.
  - Only when unlocked. List them after the existing menu actions.

- [ ] **Step 1: Write the failing tests** in `ModulesPageTest.kt`, using its `tree`. The own section of `ai` is `r1 r2`; its folder `f1` holds `r3`.
  - `dragBeforeAnotherAppSendsPlace`: `performTouchInput { down(center of r2); advanceEventTime(viewConfiguration.longPressTimeoutMillis + 100); moveTo(left quarter of r1's bounds); up() }`. Get r1's bounds via `rule.onNodeWithTag("modules-page-app-r1").fetchSemanticsNode().boundsInRoot`, and move in a few `moveBy` steps. Expect `edits == listOf(ModulesEdit.Place("r2","ai","r1"))`.
  - `dragOntoAFolderHeadingLowerHalfMovesIntoIt`: drag `r1` to the lower part of `modules-page-heading-f1` → `Place("r1","f1","r3")`.
  - `dropInPlaceSendsNothing`: hold `r1`, move only along its own right edge and back, release → `edits` empty.
  - `holdWithoutMovingStillOpensTheMenu`: hold `r1` past the long-press timeout without moving, release → `exists("modules-page-action-move-to")` and `edits` empty.
  - `moveEarlierActionSendsPlace`: run the tile `r2`'s custom action labelled "Move earlier" (`performSemanticsAction(SemanticsActions.CustomActions)`: find it by label) → `Place("r2","ai","r1")`.
  - `lockedPageDoesNotDrag`: the existing locked fixture; drag `r2` onto `r1` → `edits` empty.
- [ ] **Step 2: Run them and see them fail.** Run: `./gradlew :feature:pages:testDebugUnitTest --tests '*ModulesPageTest*'`. Expected: the new tests FAIL (no `Place` sent, or no custom action); the existing ones still pass.
- [ ] **Step 3: Implement** per the Interfaces block, and add the two strings.
- [ ] **Step 4: Run the tests and see them pass,** then `./gradlew :feature:pages:testDebugUnitTest app:lintDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit:** `feat: hold and drag to rearrange apps on the Modules page`

### Task 4: Device check and docs

**Files:** Modify `README.md` (the Modules feature text near line 62) and `CHANGELOG.md` (a new `## Unreleased` section above `## 0.2.1`).

- [ ] **Step 1: Docs.**
  - README Modules line, adding: "hold an app and drag to rearrange it, also into a sub-folder's section".
  - CHANGELOG `## Unreleased`: a "🧩 Modules" bullet describing hold-and-drag, the menu still on hold-and-release, and the Move earlier/later accessibility actions.
- [ ] **Step 2: Full check.** Run `./gradlew testDebugUnitTest app:lintDebug assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 3: Device check.** Ask the owner to connect the S25 first. Install the debug APK, open the Modules page, and pick a module that isn't Music, so Spotify can't be launched by mistake. Use `uiautomator dump` for tile bounds and drive every gesture with `adb shell input swipe x1 y1 x2 y2 <ms>`: a ~1200 ms swipe with the first 600 ms held still is done as `input motionevent DOWN` / `MOVE` / `UP` with sleeps when `swipe` can't hold. Check, reading a dump after each:
  1. Drag an app before the first app → the order changes, and stays after reopening the page.
  2. Drag an app onto a sub-folder heading's lower half → it moves into that section (use a module with a sub-folder; make one through the menu if needed, and remove it afterwards).
  3. Hold and release → the six-action menu opens; close it.
  4. Release off the grid (over the tabs) → nothing changes.
  5. `dumpsys gfxinfo net.cybercoretech.rewind.debug` janky frames during a drag are about the same as idle scrolling.

  Put the module back the way it was afterwards.
- [ ] **Step 4: Commit:** `docs: rearranging apps on the Modules page`

---

## Self-review notes

- **Spec coverage:**
  - gesture, preview, drop (Task 3);
  - between sections, including an empty own section (Tasks 2 and 3);
  - neighbour-based saving and the hidden-row rule (Task 1);
  - locked page (Task 3);
  - auto-scroll, haptic, TalkBack (Task 3);
  - release over nothing (Task 3);
  - device check with adb (Task 4).
- **Types:** `DropSpot`, `DragHit`, `dropSpot`, `previewSections`, `stepSpot`, `placeEdit`, `ModulesEdit.Place(rowId, containerId, beforeRowId)` are the same names in every task.
