# Modules Page Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A Modules page type that shows the drawer's modules: names on the left, the selected module's apps on the right. Changes are shared with the Modules drawer.

**Architecture:** A new `ModulesContent` page type, with no fields of its own. It renders `RewindConfig.modules` through a new `ModulesPage` composable in `feature/pages`. Edits go through the existing `ModulesEdit`/`applyModules`. A one-time upgrade (`withModulesPage`) adds the page after the first List page at start-up and on import.

**Tech Stack:** Kotlin 2.2.21, Compose, kotlinx.serialization, Robolectric sdk 35, Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-05-modules-page-design.md`

## Global Constraints

- At most one Modules page. `"type": "modules"`. New field `modulesPageAdded: Boolean = false`.
- The upgrade runs once: it inserts after the first List page (index 1 if there's none) and sets the field to `true`. It never re-adds the page.
- "Other" never shows on the page. Uninstalled apps (not in `visible`) are hidden.
- Swiping sideways pages, and swiping up opens the drawer. Long-pressing empty space opens This page.
- Pack tokens only. Reduced motion respected. TalkBack: module names are tabs with a selected state, and menus double as custom actions.
- No new permissions. The privacy checks stay clean. Commits end with the footer line, then a blank line, then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. A config whose only page becomes Modules (removing every other page). Home, paging and This page still work. → test `onlyModulesPageStillHasThisPage` (Task 4).
2. The selected module is deleted, or modules become empty, while the page is open. The selection falls back to the first module, or the empty state. → test `deletingTheSelectedModuleSelectsTheFirst` (Task 3).
3. A module whose apps are all uninstalled. It shows only the Add apps tile, with no blank headings. → test `uninstalledAppsAndEmptyFoldersAreLeftOut` (Task 2).
4. Importing an old backup with no Modules page, after the owner removed theirs. The import adds it (the backup's field is `false`), which is expected and matches the spec. → test `importAddsTheModulesPageToAnOldBackup` (Task 1).
5. A second Modules page arriving from a hand-edited file. Validation rejects it, so the file is set aside as corrupt instead of crashing. → test `twoModulesPagesAreRejected` (Task 1).

---

### Task 1: Model — page type, rules, upgrade

**Files:**
- Modify: `core/model/.../model/Pages.kt`, `PageOps.kt`, `Config.kt`
- Modify: `core/model/.../catalog/Reconcile.kt` and `app/.../settings/IconChooser.kt` (`when` branches: a Modules page holds no app keys)
- Modify: `app/.../home/HomeViewModel.kt` (`start()` and `importConfig` apply `withModulesPage()`)
- Test: `core/model/src/test/.../model/PageOpsTest.kt`, `ConfigTest.kt`, `app/src/test/.../home/HomeViewModelTest.kt`

**Interfaces — Produces:**
- `@Serializable @SerialName("modules") data object ModulesContent : PageContent`
- `enum class PageType { LIST, GRID, MODULES }`
- `val RewindConfig.hasModulesPage: Boolean`
- `fun RewindConfig.withModulesPage(): RewindConfig`: unchanged when `modulesPageAdded`; otherwise inserts `Page(ItemIds.new(), ModulesContent)` (unless one exists) and sets `modulesPageAdded = true`
- `RewindConfig.modulesPageAdded: Boolean = false`
- `RewindConfig.modulesPageSelected: String? = null` (`@EncodeDefault(NEVER)`), the saved selected module

- [ ] **Step 1: Failing tests.**
  - PageOpsTest:
    - `addModulesPageAddsOneAfterTheGivenPage`
    - `addModulesPageDoesNothingWhenOneExists`
    - `convertLeavesAModulesPageAlone`, plus List→MODULES and Grid→MODULES are no-ops
    - `upgradeInsertsAfterTheFirstListPage`, with pages [grid, list, grid] giving the Modules page at index 2
    - `upgradeWithoutAListPageInsertsAtIndexOne`
    - `upgradeRunsOnce`: flag true and page removed means nothing is re-added
    - `upgradeKeepsAnExistingModulesPage`: sets the flag only
  - ConfigTest:
    - `modulesPageRoundTrips`: JSON contains `"type":"modules"`
    - `twoModulesPagesAreRejected`: `validationError` mentions "Modules page"
  - ReconcileTest: `reconcileLeavesTheModulesPageAlone`
  - HomeViewModelTest:
    - `startAddsTheModulesPageOnceAndSaves`: the saved file has the page and `"modulesPageAdded":true`
    - `importAddsTheModulesPageToAnOldBackup`
    - `modulesPageSurvivesARestart`: apply an AddApps edit and a selection, then build a new view model on the same store; the page, the module's apps and the selection are all back
- [ ] **Step 2: Run.** `./gradlew :core:model:test :app:testDebugUnitTest --tests '*HomeViewModelTest'`. Expected: compile FAIL (`ModulesContent` is unresolved).
- [ ] **Step 3: Implement** the Produces list.
  - `addPage(MODULES, after)` returns `this` when `hasModulesPage`.
  - `convertPage` gets an `is ModulesContent -> page` branch.
  - Validation: more than one `ModulesContent` returns `"more than one Modules page"`.
  - Every other exhaustive `when` over `PageContent` gets a no-key branch.
  - `start()` applies `withModulesPage()` to every startup config and saves if it changed. `importConfig` applies it to `cleaned`.
- [ ] **Step 4: Run** the same tests, then `./gradlew :core:model:test :core:data:test :app:testDebugUnitTest`. Expected: PASS. An existing start-up test that counts pages may be updated for the extra page (spec-approved). Ledger each one.
- [ ] **Step 5: Commit** `feat: Modules page type and one-time upgrade`.

### Task 2: Page sections (pure)

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/modules/ModulePage.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/modules/ModulePageTest.kt`

**Interfaces — Produces:**
- `data class PageApp(val rowId: String, val key: AppKey, val label: String, val parentId: String)`
- `data class PageSection(val folderId: String?, val title: String?, val apps: List<PageApp>)`. The first section is the module's own rows (`folderId == null`), then one per sub-folder.
- `fun modulePageSections(modules: ModulesConfig, visible: List<AppEntry>, categoryId: String): List<PageSection>`
- `fun ModulesConfig.selectedOrFirst(id: String?): String?`: `id` if it's still a category, otherwise the first category's id, otherwise null.

- [ ] **Step 1: Failing tests.**
  - `ownRowsComeFirstThenEachFolder`
  - `rowNameOverridesTheAppLabel`
  - `uninstalledAppsAndEmptyFoldersAreLeftOut`: a folder with no visible apps gives no section, and the own section is kept even when empty
  - `unknownCategoryGivesNothing`
  - `selectedOrFirstFallsBack`, covering three cases: kept, deleted → first, none → null
- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*ModulePageTest'`. Expected: FAIL (unresolved).
- [ ] **Step 3: Implement.** Row order stays as stored. Labels come from `row.name ?: visible entry label`.
- [ ] **Step 4: Run** the same. Expected: PASS.
- [ ] **Step 5: Commit** `feat: Modules page sections`.

### Task 3: `ModulesPage` composable

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/modules/ModulesPage.kt`
- Modify: `feature/pages/.../drawer/modules/ModulesMenus.kt`. Make `ModulesOverlays`, `ModulesOverlay`, the `open` setter and `modulesActions` usable from `pages.modules`, either by keeping them `internal` (same module) or by adding page entries. Add `ModulesOverlay.Picker` reuse for Add apps, and `Target` for Also add to and Move to.
- Modify: `feature/pages/src/main/res/values/strings.xml`. New strings: `modules_page_new`, `modules_page_empty`, `modules_page_add_apps_tile`, `modules_also_add_to`, `modules_remove_from` (`Remove from %1$s`), `modules_add_apps_to` (`Add apps to %1$s`), `menu_change_icon` (reuse if it exists in this module, else add).
- Test: `feature/pages/src/test/.../modules/ModulesPageTest.kt`

**Interfaces — Consumes:** `modulePageSections`, `selectedOrFirst` (Task 2), `ModulesEdit`, `IconLoader`, `AppIcon`, `ItemMenu`, `MenuAction`.

**Produces:**
```kotlin
@Composable fun ModulesPage(
    modules: ModulesConfig, visible: List<AppEntry>, icons: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit, onEdit: (ModulesEdit) -> Unit,
    onChangeIcon: (AppKey) -> Unit, onLongPressEmpty: () -> Unit,
    onOverlayChange: (Boolean) -> Unit, selected: String?, onSelect: (String) -> Unit,
    showLabels: Boolean = true,
    modifier: Modifier = Modifier,
)
```
- Tags:
  - `modules-page`
  - `modules-page-tab-<id>`, with `Role.Tab` and the selected state
  - `modules-page-new`
  - `modules-page-app-<rowId>`
  - `modules-page-heading-<folderId>`
  - `modules-page-add-apps`
  - `modules-page-empty`
  - First run reuses the drawer's `FirstRun` tags

- [ ] **Step 1: Failing tests** (Robolectric Compose).
  - `firstRunAsksBeforeShowingModules`
  - `firstModuleIsSelectedAndItsAppsShow`
  - `tappingAModuleShowsItsApps`
  - `folderAppsShowUnderTheirHeading`
  - `tappingAnAppLaunchesIt`
  - `newAsksForANameAndAddsAModule`: sends `AddCategory`
  - `addAppsTileOpensThePickerForTheSelectedModule`: sends `AddApps(selectedId, …)`
  - `appMenuHasTheSixEntries`: Add apps to *X*, Also add to, Move to, Change icon, Rename, Remove from *X*
  - `alsoAddToKeepsTheAppHere`: sends `AddApps(target, [key])`, not `MoveRow`
  - `removeFromModuleSendsDelete`
  - `changeIconCallsOnChangeIcon`
  - `moduleMenuHasRenameAddAppsMoveDelete`, with Delete asking first
  - `deletingTheSelectedModuleSelectsTheFirst`
  - `noModulesShowsTheEmptyState`
  - `otherNeverShows`
  - `longPressOnEmptySpaceCallsOnLongPressEmpty`
  - `talkBackSeesTabsAndCustomActions`
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*ModulesPageTest'`. Expected: FAIL (unresolved).
- [ ] **Step 3: Implement.**
  - A `Row`: on the left, a `LazyColumn` about 38% wide (glyph tile + name per module, accent highlight on the selected one, then **+ New**). On the right, a `LazyVerticalGrid(GridCells.Adaptive(76.dp))` with full-span section headings and a final Add apps tile.
  - The selection is hoisted: the page shows `modules.selectedOrFirst(selected)` and calls `onSelect(id)` on a tap. Home saves it in `modulesPageSelected`.
  - Overlays reuse `ModulesOverlays`. `onOverlayChange(state.isOpen)` lets the pager stop while a sheet is open.
  - Vertical scroll only. Horizontal drags are left to the pager (no `swallowHorizontalDrags` on the page body).
- [ ] **Step 4: Run** the same, then `./gradlew :feature:pages:testDebugUnitTest`. Expected: PASS. The drawer's own tests stay green.
- [ ] **Step 5: Commit** `feat: Modules page`.

### Task 4: Home wiring and This page

**Files:**
- Modify: `app/.../home/HomeScreen.kt`. Add an `is ModulesContent -> ModulesPage(…)` branch with `onEdit = { e -> actions.apply { it.applyModules(e) } }`, `onChangeIcon = { changeIconFor = it }`, `onLongPressEmpty = { sheetPageId = page.id }`, `selected = config.modulesPageSelected`, `onSelect = { id -> actions.apply { it.copy(modulesPageSelected = id) } }` and `onOverlayChange = { pageOverlay(page.id, it) }`.
- Modify: `app/.../home/PageEditSheet.kt`.
  - On a Modules page there's no convert row, and Add page adds `PageType.GRID`.
  - On List or Grid pages with `!config.hasModulesPage`, add the row "Add Modules page" (`sheet-add-modules`), which calls `addPage(MODULES, after = pageId)`.
- Modify: `app/src/main/res/values/launcher_strings.xml` (`sheet_add_modules`).
- Test: `app/src/test/.../home/PageEditSheetTest.kt`, `HomeModulesTest.kt`
- Screenshots: `app/src/test/.../screenshots/PackScreenshotTest.kt` (or a new `ModulesPageScreenshotTest.kt`): the page in all four packs, plus first-run and empty.

- [ ] **Step 1: Failing tests.**
  - PageEditSheetTest:
    - `modulesPageHasNoConvertRow`
    - `addPageOnModulesPageAddsAGrid`
    - `addModulesPageShowsOnlyWhenThereIsNone`
    - `onlyModulesPageStillHasThisPage`: remove disabled, Add page works
  - HomeModulesTest:
    - `modulesPageShowsAfterTheListPage`
    - `editOnThePageShowsInTheDrawer`: add an app on the page, open the Modules drawer, the row is there
    - `swipeUpOnModulesPageOpensTheDrawer`
    - `selectingAModuleIsSaved`: tap a tab, and the config holds `modulesPageSelected`
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*PageEditSheetTest' --tests '*HomeModulesTest'`. Expected: FAIL.
- [ ] **Step 3: Implement** the wiring above.
- [ ] **Step 4: Run** the same, then record the goldens with `./gradlew :app:recordRoborazziDebug --tests '*ModulesPageScreenshotTest'` and look at each one. Then run `./gradlew :core:model:test :feature:pages:testDebugUnitTest :feature:theme:testDebugUnitTest :app:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat: Modules page on home and in This page`.

### Task 5: Docs, CI, phone check, PR

- [ ] **Step 1: README.**
  - Move the Modules page out of "On the way" and renumber the rest.
  - Add a "Modules page" paragraph under the Modules section, with the Neon Grid golden (`docs/screenshots/modules/page-neon-grid.png`, copied from the golden).
  - Replace "Coming next: a **Modules page** …" with the real text.
- [ ] **Step 2: `docs/device-checks.md` → `## Modules page`.**
  - It appears after the List page after updating.
  - Removing it keeps it gone after a restart.
  - Add Modules page brings it back.
  - An app added on the page shows in the drawer.
  - Paging and swipe up work.
  - After a reboot, the page, its modules and apps, and the selected module are all unchanged.
  - TalkBack reads the tabs.
- [ ] **Step 3: CI.** Run `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on both APKs. Expected: BUILD SUCCESSFUL, both gates exit 0.
- [ ] **Step 4: S25 (`RFGL93GWEPV`).**
  - Back up `files/config.json`, then install the debug build.
  - Check that the page appears after the List page and that selecting modules works.
  - Do one add with Also add to, then check the drawer shows it.
  - Take screenshots.
  - Restore: the upgrade changes the config on purpose, so don't cmp it against the backup. Instead, undo the test edit through the UI and check that only `pages` (the new page) and `modulesPageAdded` differ from the backup.
- [ ] **Step 5: Commit** `docs: Modules page`, push `feat/modules-page`, and open the PR (no merge).
