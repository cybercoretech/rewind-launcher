# Pages manager Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Home screen → Pages: one list of the pages to reorder, choose home, add, remove (with Undo), convert, and switch each page's dock.

**Architecture:** A new `SettingsRoute.Pages` screen inside the existing Settings back stack, reached from a **Pages** row in Home screen settings. It only calls the existing ops in `PageOps.kt`; remove and convert go through the home screen's existing Undo snackbar (widget ids held during the undo window) via a new `SettingsAccess.offerPageUndo`. Reorder uses the existing `Modifier.reorderable` helper.

**Tech Stack:** Kotlin, Jetpack Compose, Robolectric + Roborazzi (`@Config(sdk=[35])`).

**Spec:** `docs/superpowers/specs/2026-12-16-settings-redesign-design.md`, section "PR 3 — Pages manager" (plus Constraints, Testing).

## Global Constraints

- No `INTERNET`, no new dependency; Kotlin + Compose; minSdk 30.
- `./gradlew :core:model:test testDebugUnitTest app:lintDebug` green; Roborazzi goldens re-recorded, viewed, committed.
- Every row ≥ `comfortTarget` with a TalkBack label and state; the screen title is a heading.
- Config unchanged (no new fields). The page menu keeps all its own entries.
- S25 only (`adb -s RFGL93GWEPV`), never `gradlew installDebug`, never touch the TCL tablet `6169efb3`, never drive Spotify; back up and restore config.json byte for byte.

## Decisions fixed here (owner may correct)

- Type glyphs (Rewind has no list/grid/modules glyph): List → `tasks`, Grid → `launcher`, Modules → `books`.
- Names: `List`, `Grid`, `Modules`; a number is added only when more than one page has that type, counting in page order (`Grid 1`, `Grid 2`).
- Tapping a row opens its row menu; holding and dragging moves it; holding without moving also opens the menu.
- **Add page** is a row at the end opening a menu: List, Grid, Modules (Modules only when there is none). New pages go at the end.
- Locked layout: rows show without drag, menus or Add; a note and an **Unlock layout** row at the top. Dock switches are disabled too, matching the page menu, which hides Show/Hide dock while locked.

## Review Focus

1. Removing the page currently shown (or the home page) from Settings, then closing Settings: home shows a valid page, the first page is home. → test `removingTheHomePageMakesTheFirstHome` (Task 3).
2. Undo after Remove from Pages restores the page and its widgets still work (ids held until the snackbar ends). → test `removeFromPagesCanBeUndone` (Task 3, HomeScreenTest).
3. A locked layout can't be reordered by drag. → test `lockedListDoesNotDrag` (Task 4).
4. A row menu left open for a page that no longer exists closes instead of acting on another page. → test `menuClosesWhenItsPageIsGone` (Task 3).
5. Long hold / Big wobble (Comfort) still lift and drop rows — reorderable reads `viewConfiguration`; reviewer checks.

---

### Task 1: Page names and types (core/model)

**Files:** Modify `core/model/.../model/PageOps.kt`; Test `core/model/src/test/.../PageOpsTest.kt`.

**Interfaces — Produces:** `val Page.type: PageType`; `fun RewindConfig.pageNumber(id: String): Int?` (1-based place among pages of the same type; null when that type has one page or the id is unknown).

- [ ] Tests first: `pageTypeFollowsContent` (List/Grid/Modules); `pageNumberCountsOnlyItsTypeInOrder` (pages L,G,L,G,M → numbers 1,1,2,2,null); `pageNumberIsNullForASingleType`; `pageNumberIsNullForAnUnknownId`.
- [ ] Run `./gradlew -q :core:model:test --tests '*PageOpsTest*'` → FAIL (unresolved).
- [ ] Implement; rerun → PASS. Commit `feat: page type and number helpers`.

### Task 2: Pages screen (read view) and how to get there

**Files:** Create `app/.../settings/PagesManager.kt`; Modify `SettingsHost.kt` (route, header title, `when`), `SettingsSections.kt` (Pages row under `// pages` kicker), `SettingsIndex.kt` (`home("pages", R.string.settings_pages)`), `launcher_strings.xml`; Test `app/src/test/.../settings/PagesManagerTest.kt`.

**Interfaces — Produces:** `SettingsRoute.Pages` (data object); `internal fun PagesManager(config: RewindConfig, onApply: Apply, access: SettingsAccess, modifier: Modifier)`; tags `pages-row-<id>`, `pages-home-<id>`, `pages-dock-<id>`, `settings-pages` (the row in Home screen), `pages-add`.

Strings: `settings_pages` "Pages", `settings_pages_value` "%1$d pages" (plurals `settings_pages_count`), `pages_list` "List", `pages_grid` "Grid", `pages_modules` "Modules", `pages_numbered` "%1$s %2$d", `pages_home` "Home", `pages_dock` "Dock".

- The Pages route renders outside the shared `verticalScroll` column (it owns its own scroll state for Task 4's auto-scroll); header title "Pages", Back pops to Home screen.
- Search: "pages" opens Home screen at the Pages row (existing highlight path); `settingValue("pages")` = count.

- [ ] Tests first: `homeScreenHasAPagesRowThatOpensThePages`; `rowsFollowPageOrderWithNames` (texts `List`, `Grid 1`, `Grid 2`, `Modules`); `homePageIsMarked` (`pages-home-<homeId>` exists only on the home row, content description includes "Home"); `dockSwitchTogglesThatPageOnly` (`setShowDock`); `backFromPagesReturnsToHomeScreen`; `searchPagesFindsTheRow`.
- [ ] RED, implement, GREEN; run SettingsHostTest/SettingsIndexTest too. Commit `feat: Pages screen in Home screen settings`.

### Task 3: Row menu, Add page, Remove with Undo, lock

**Files:** Modify `PagesManager.kt`, `SettingsHost.kt` (`SettingsAccess.offerPageUndo: (PageChange) -> Unit = {}`), `home/HomeScreen.kt` (extract the page menu's `onUndoable` lambda into a local `offerPageUndo(change)` used by both the page menu and Settings); Tests `PagesManagerTest.kt`, `home/HomeScreenTest.kt`.

**Interfaces — Consumes:** Task 2 tags; `ItemMenu`/`MenuAction` (feature/pages), `PageChange`. **Produces:** menu tags `pages-menu-home`, `pages-menu-convert`, `pages-menu-remove`, add tags `pages-add-list|grid|modules`, `pages-unlock`, `pages-locked-note`.

- `offerPageUndo` is called **before** the op is applied (same order as the page menu, so its snapshot is the "before").
- Remove is absent when only one page is left; Set as home absent on the home page; Convert absent on Modules.
- Locked: note `pages_locked_note` "The layout is locked. Unlock it to change your pages." + Unlock row (`it.copy(layoutLocked = false)`); no menus, no Add, dock switches disabled.

- [ ] Tests first: `setAsHomeMovesTheMarker`; `convertOffersUndoThenChanges` (records `PageChange.CONVERTED` before the config changes); `removeOffersUndoThenRemoves`; `lastPageHasNoRemove`; `removingTheHomePageMakesTheFirstHome`; `addPageAddsAtTheEnd` (List, Grid); `modulesIsOfferedOnlyWithoutAModulesPage`; `lockedShowsNoteAndUnlock`; `menuClosesWhenItsPageIsGone`; in HomeScreenTest `removeFromPagesCanBeUndone` (open Settings → Home screen → Pages, remove, "Page removed", Undo → config equals before).
- [ ] RED, implement, GREEN. Commit `feat: Pages manager menus, add page and undo`.

### Task 4: Reorder by drag and TalkBack

**Files:** Modify `PagesManager.kt`; Test `PagesManagerTest.kt`.

**Interfaces — Consumes:** `rememberReorderState`, `Modifier.reorderable(index, count, Vertical, extentPx, state, onMove, onLongPressNoMove)`, `ReorderAutoScroll`; `movePage(id, toIndex)` with `to` = final index from `onMove`.

- Row semantics `customActions`: "Move up" / "Move down" (absent at the ends and while locked) → `movePage(id, i∓1)`.
- `onLongPressNoMove` opens the row menu.

- [ ] Tests first: `draggingARowDownMovesThatPage` (longPress then moveBy > one row → order changes, home follows by id); `holdWithoutMovingOpensTheMenu`; `moveDownActionMovesThePage`; `lockedListDoesNotDrag`.
- [ ] RED, implement, GREEN. Commit `feat: reorder pages by drag and TalkBack`.

### Task 5: Screenshots, docs, full check, S25

- [ ] `SettingsScreenshotTest.pages()` in neon-grid and plain; record with `./gradlew :app:recordRoborazziDebug --tests '*SettingsScreenshotTest*'`, view, copy neon to `docs/screenshots/settings/neon-grid-settings-pages.png`.
- [ ] README Home screen bullet gains **Pages**; CHANGELOG `## Unreleased` "📄 Pages manager"; `docs/device-checks.md` "Pages manager" list (reorder, home, dock, add, remove + Undo with a widget page, lock).
- [ ] `./gradlew :core:model:test testDebugUnitTest app:lintDebug assembleDebug` → exit 0. Commit `docs: Pages manager screenshots, README, changelog and device checks`.
- [ ] S25 by adb script, config backed up and restored byte for byte.
