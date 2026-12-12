# Drag between pages (and out of folders): design

**Date:** 2026-12-11 · **Status:** draft for owner review · **Branch:** `feat/drag-between-pages`

## Why

Today a drag never leaves its page. An open folder can only reorder its own apps, and an app or folder on a grid page can only move inside that page. Taking an app out of a folder means "Remove from folder", which drops it in the first free cell of the same page, and there is no way at all to move an item to another page. The owner wants to long-press an app inside a folder, drag it out, and drop it on the current page or on any page it is dragged to.

This is item 1 of the owner's 2026-12-11 queue: drag between pages → folder look → widgets part 1 → themes → widgets part 2. Each item gets its own spec and PR, with no stacking.

## Goals

1. **Drag out of a folder.** Long-press an app in an open folder and drag it. The app leaves the folder when the finger goes past the panel's edge in any direction where there is room, **or** reaches the left or right screen edge (owner, 2026-12-11). Either way the folder closes and the app stays under the finger over the page behind; the screen-edge exit also starts the page-flip timer in the same move. This works for popup and full-screen folders alike.
2. **Drag between pages.** While anything is being dragged (an app out of a folder, or an app or folder from a grid), holding it at the left or right screen edge flips to the next page. That page can then take the drop.
3. **Drop rules on a grid page,** the same as today's in-page drop:
   - empty, fitting spot → placed there;
   - on an app → a new folder with both apps;
   - on a folder → joins it (no change if it's already inside);
   - a folder dropped on any item, or on a spot that doesn't fit → snaps back.
4. **Drop on a list page (owner):** the app is added to that page's favourites **where it is let go** (owner, 2026-12-11): while hovering, a marker line shows the slot and the other rows make room, as in today's favourites reorder. If the list is full (`favouritesLimit`, 12 by default) or the app is already a favourite, it snaps back and a snackbar says "Favourites are full" or "Already a favourite". Folders can't be dropped on a list page, so they snap back.
5. **One undo.** A move across pages or out of a folder is one config change with an Undo snackbar that restores the earlier config (the pattern `HomeScreen` already uses for page removal and page-type changes; ordinary grid edits have no Undo today). *(Claude's call.)*
6. **Accessible** *(Claude's call)*. TalkBack users get a "Move to page…" action on grid items and on apps in a folder. It places the item on the chosen page in the first free cell, or adds it at the end of the favourites on a list page.

## Non-goals

- Dragging onto or out of the **dock**, the drawer, or the Modules page. The Modules page is skipped as a drop target (snap back) but can be flipped past.
- Creating a new page by dragging past the last page.
- Dragging favourites out of a list page.
- Multi-select drags.

## Anti-goals (would count as failure even if it technically works)

- An ordinary sideways swipe over icons stops paging, or a tap or short long-press now starts a drag. The existing hold-then-move threshold stays.
- Losing an app: an app whose drop fails must always end up back where it started (still in its folder, or in its original cell).
- Pages flipping by accident while the finger is just resting near an edge. The flip needs a deliberate hold.
- With **Lock layout** on, nothing can be dragged (today's rule); the hold menu offers Unlock as it does now.

## Approaches considered

- **A. Out of the folder, same page only.** Smaller, but it can't reach other pages, which the owner asked for. Rejected by the owner.
- **B. Lift the drag to the home screen (chosen by the owner).** A single drag state lives at home level, above the pager. Pages report where their items are and resolve drops, while the home level owns the finger, the ghost, the edge-flip timer and the final config op. One mechanism serves both folder drag-outs and grid items.
- **C. Keep per-page drags, hand over at the edge.** Each page owns its drag, and at the edge it "throws" the item to the next page. Rejected: the pointer stream belongs to the composable that started the gesture, so handing it between pager pages is fragile, and folders would still need a separate path.

## Design (B)

### Pieces

1. **`HomeDrag` state (feature/pages).** Created in `PageHost` and provided to pages with a CompositionLocal. It holds:
   - the source: `FromGrid(pageId, itemId)` or `FromFolder(pageId, folderId, key)`;
   - the ghost content and its size;
   - the pointer in root (window) coordinates.

   It exposes `start`, `move`, `end` and `cancel`.
2. **The gesture stays where it starts.** The gesture is still detected by the composable that owns the touch: `editGestures` on the grid, `holdOrDrag` in `FolderSheet`. Those callbacks forward root-coordinate positions to `HomeDrag` instead of keeping private drag state. The pointer stays with the starting node even after the pager scrolls. The grid page is kept composed during the drag (see Risks).
3. **Ghost layer.** Drawn once at home level, above the pager and under the snackbar host. It reuses `DragLayer`'s look (icon at the finger, target cell outline or merge highlight). The target is computed by the page currently under the finger.
4. **Drop resolution per page.** Each page registers a drop target with `HomeDrag` while it's settled: its page id, its bounds in the root, and a resolver.
   - **Grid pages** reuse `resolveDrop` generalised to an item that isn't on this page yet: a dragged app from another page or a folder has no `dragId` in `items`, so the cell size is 1×1 for apps, or the folder's own size.
   - **List pages** answer `AddFavourite(index)`, the row slot under the finger (top half of a row = before it, bottom half = after it; below the last row = the end), or `Refuse(reason)` when full or already present. The list draws the insertion marker and opens a gap at that slot while hovered.
   - **The Modules page** always answers `Refuse`.
5. **Edge flip.** While dragging, if the finger is within 32 dp of the left or right edge of the pager for 600 ms, the pager animates one page that way. This honours `wraps`, and with wrap off the first and last pages don't flip outwards. The timer resets after each flip, so holding keeps flipping one page every 600 ms. Under Reduce motion the flip still happens but jumps (`scrollToPage`) instead of animating.
6. **Folder drag-out.**
   - In `FolderSheet`, while a drag is active, the finger leaving the panel's bounds by more than 24 dp (where the screen has room), or entering the 32 dp left/right screen-edge zone, hands the drag to `HomeDrag` with `FromFolder`. A screen-edge hand-over starts the flip timer at once.
   - The sheet then closes, and its blur clears with it.
   - Inside the panel, today's reorder behaviour is unchanged.
   - The app is not removed from the folder until the drop commits, so a cancelled or refused drop leaves the folder as it was.
7. **Commit: one pure config op.** It lives in `core:model`: `RewindConfig.dropItem(source, target): RewindConfig?`, which returns null when nothing changes (snap back). Targets:
   - `GridCell(pageId, cell)`
   - `GridMerge(pageId, targetItemId)`
   - `ListFavourite(pageId, index)`

   The op removes the item from its source and adds it at the target in one transaction:
   - an app leaving a folder uses the folder's `collapsed` rule, so a folder left with 1 app becomes that app;
   - per-folder app names (`FolderLabel`) travel with the app as the tile's label when it lands on a grid;
   - a label is dropped when the app joins a list page, which has no per-app names;
   - an app item keeps its own label when moved.

   The home screen applies it through the existing `edit` path. A cross-page move or a drag-out also shows the "Moved · Undo" snackbar. A plain in-page move keeps today's behaviour with no snackbar.
8. **Same-page drops keep today's events.** Same-page grid drops still go through `GridEditEvent.Move` / `MakeFolder`, so existing tests and behaviour are untouched. `dropItem` handles every case that crosses a page or leaves a folder.

### Edge cases

- **Item removed meanwhile** (the app is uninstalled, or the config is restored mid-drag): if the source item no longer exists at commit, `dropItem` returns null and nothing happens.
- **Duplicates:**
  - dropping an app on a grid page that already has the same app as its own tile is allowed, as today (the grid allows duplicates);
  - dropping it on that same app's tile follows today's `makeFolder` rule, which removes the dragged duplicate. For a cross-page source, that means the app leaves its source;
  - dropping an app on a folder that already contains it removes it from the source and leaves the target unchanged.
- **Paused-profile placeholders** stay obstacles and are never merge targets (the existing `drawn` rule).
- **Locked layout:** `HomeDrag.start` is never called while `layoutLocked` is on.
- **Overlays:** paging stays disabled under overlays, except that the folder sheet closes at drag-out, so the edge flip works.

### Tests (test-first, per the project's TDD rule)

- **`core:model` unit tests for `dropItem`:**
  - grid→grid on another page;
  - folder→grid on the same page and on another page;
  - folder→merge with an app (new folder) and with a folder;
  - folder→list (added at the start, middle and end; full; duplicate);
  - a folder of 2 collapsing to an app;
  - labels carried and dropped;
  - stale source → null;
  - a folder item → list page → null.
- **`feature:pages` unit tests:**
  - resolving the edge-flip zone and timer (pure function with a fake clock);
  - grid resolver for a foreign item;
  - list resolver answers, including the slot under the finger.
- **Compose UI tests (Robolectric, like `HomeScreenTest`):**
  - drag an app out of a folder and drop it on an empty cell;
  - drag to the edge, wait, see the page change, drop between two favourites → added at that slot;
  - full-screen folder: drag to the screen edge → folder closes and the page flips;
  - a drop on a full list → snackbar and no change;
  - locked layout → no drag;
  - TalkBack "Move to page…".
- **Goldens:** the ghost and insertion marker over a list page, and a folder mid-drag-out (Roborazzi, re-recorded with `./gradlew :app:recordRoborazziDebug`).
- **Device check on the S25 (RFGL93GWEPV), scripted with `adb shell input`** so the owner taps as little as possible: drag out of a folder, edge flip, drop on the list page. A new section in `docs/device-checks.md`.

### Docs

README (editing section), CHANGELOG, `docs/device-checks.md`, `AGENT_HANDOFF.md` (also fix its stale "Paused: Advanced options" note, since that work merged in PR #26), a Wiki page and a vault note per the documentation rule.

## Risks

- **Pager disposing the source page.** When the pager flips away, the grid page that started the drag can leave composition, and its gesture would be cancelled. Mitigation: while a drag is active, `beyondViewportPageCount` is widened to the distance from the starting page, so the starting page stays composed however many flips happen. *(Builder check.)*
- **The folder closes on a flip.** `GridPage` closes its open folder when its page stops being the settled page (`GridPage.kt:143`). During a drag-out that close must wait until the drag ends, or the sheet's pointer node goes with it. *(Builder check.)* If the folder sheet is the source, the sheet's pointer node must outlive the sheet's visuals: the sheet hides its panel and scrim at drag-out but stays composed (invisible, not hit-testable except for the active pointer) until the drag ends.
- **Gesture conflicts with the pager.** The pager is already blocked during an edit drag (the drag consumes the movement), and the edge flip is programmatic (`animateScrollToPage`), so there's no conflict.
- **One UI quirks:** none expected, since everything stays inside the app's window.

## Left to the builder

Exact constants (32 dp edge, 600 ms hold, 24 dp panel exit, the row split for list slots) may be tuned on the device and recorded in the PR. Internal names and file layout are open. A `PageDropTarget` interface vs. lambdas is the builder's choice.
