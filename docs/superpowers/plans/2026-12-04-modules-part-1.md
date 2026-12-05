# Modules drawer, part 1: Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A third drawer style, "Modules": a tree of the owner's own categories and sub-folders holding app rows, with
Other catching every unplaced app, a ⋮ menu, hold menus, search, badges and TalkBack. This is delivery step 3 of the
spec. Part 2 (shortcut and link rows, Change icon, Advanced options) gets its own plan after this merges.

**Architecture:** The tree lives in `RewindConfig.modules` (approach A) as pure Kotlin in `:core:model`. Every change is
a `ModulesEdit` applied by `RewindConfig.applyModules`, which is the only writer, so every result passes
`validationError()`. A pure function flattens the tree into display lines. `AppDrawer` renders those lines with the
shared `AppRow` when the style is MODULES, and `HomeScreen` saves the edits through the existing `actions.apply`.

**Tech Stack:** Kotlin 2.2.21, kotlinx.serialization, Jetpack Compose, Robolectric (sdk 35), Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-04-modules-drawer-design.md`

## Global Constraints

- `:core:model` stays a JVM module (`kotlin.jvm`); its test task is `:core:model:test`.
- Existing `config.json` files load unchanged: every new field has a default. `RewindJson` keeps `ignoreUnknownKeys = false`.
- Validation, in `validationError()`:
  - names are non-blank and at most 40 characters;
  - ids are unique;
  - Other is not stored as a category;
  - no sub-folder inside a sub-folder.
- Every launchable app is reachable, through its category or through Other. Other cannot be deleted or renamed.
- Uninstalls remove rows quietly, through the same clean-up as pages and the dock. An unavailable profile keeps its rows.
- Work-profile apps are separate rows (`AppKey.userSerial`).
- No network, no new permissions. The privacy gate stays green.
- Rows use the shared `AppRow` (40 dp icon tile, 16 dp gap, 18 sp regular name). Touch targets are at least 48 dp.
- Expand and collapse animate only when `RewindTheme.current.reducedMotion` is false.
- A collapsed category's badge total is capped at 999, like folders.
- No Opus artwork, layout copy or wording.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, plus `tools/privacy-gate.sh apk` on both APKs.
- Commit footer: `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, a blank line, then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **A config written by the old app, or a bad modules entry.** An old file must load with an empty Modules. No edit
   may ever produce a config that `validationError()` rejects, because a rejected file restarts Rewind fresh, which
   is the "losing the owner's layout" anti-goal. Pinned in Task 2 by `everyEditKeepsTheConfigValid`.
2. **The same app in two categories, then uninstalled.** It leaves both. Its work-profile twin stays. Pinned in
   Task 3 by `uninstallDropsTheAppFromEveryCategory` and `workTwinSurvivesPersonalUninstall`.
3. **An update renames an app's activity while it sits twice in one folder.** It must not end up as a repeated row
   in that container. Pinned in Task 3 by `remapNeverRepeatsARowInOneContainer`.
4. **Searching for an app inside a collapsed category, or by a row's custom name.** Both are found. Pinned in Task 4
   by `searchFindsAppsInsideCollapsedCategories` and `searchMatchesCustomRowNames`.
5. **A work profile that is switched off.** Its rows stay saved, are not drawn, and its apps do not reappear in
   Other. Pinned in Task 4 by `rowsOfAppsNotVisibleAreNotDrawn`.

---

### Task 1: Modules config model and validation

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Modules.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/ModulesConfigTest.kt`

**Interfaces:**
- Produces, in `Modules.kt` (package `net.cybercoretech.rewind.model`), all `@Serializable`:
  - `const val OTHER_ID = "other"` and `const val MODULE_NAME_MAX = 40`.
  - `data class ModulesConfig(val setUp: Boolean = false, val categories: List<ModuleCategory> = emptyList(), val showOther: Boolean = true)`
  - `data class ModuleCategory(val id: String, val name: String, val glyph: String? = null, val rows: List<ModuleRow> = emptyList(), val folders: List<ModuleFolder> = emptyList())`
  - `data class ModuleFolder(val id: String, val name: String, val glyph: String? = null, val rows: List<ModuleRow> = emptyList())`. A folder has no `folders` field, so "no sub-folder inside a sub-folder" holds by type.
  - `sealed interface ModuleRow { val id: String; val name: String? }`, with `@SerialName("app") data class AppModuleRow(override val id: String, val key: AppKey, override val name: String? = null) : ModuleRow`. Part 2 adds the shortcut and link subclasses. Use the same polymorphic pattern as `GridItem`.
- Produces in `Config.kt`:
  - `DrawerStyle.MODULES` with `@SerialName("modules")`;
  - `RewindConfig.modules: ModulesConfig = ModulesConfig()`, as the last field.

- [ ] **Step 1: Write the failing tests** in `ModulesConfigTest`:
  - `oldFilesLoadWithEmptyModules`: decoding a config JSON with no `modules` key gives `ModulesConfig()`.
  - `modulesRoundTrip`: a config holding one category with one folder and app rows, one with a custom name, plus `drawerStyle = MODULES`, encodes and decodes to an equal value, and the JSON contains `"type":"app"` and `"drawerStyle":"modules"`.
  - `validationRejects` (one assertion per rule, each `assertNotNull(cfg.validationError())`):
    - a blank category name (`"  "`);
    - a 41-character folder name;
    - a 41-character row custom name;
    - duplicate ids across a category and a row;
    - a category with id `"other"`.
  - `validationAccepts`: a 40-character name and a null row name both give `null`.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :core:model:test --tests '*ModulesConfigTest'`. Expected: compile failure, unresolved `ModulesConfig`.
- [ ] **Step 3: Implement the types, then add a `modulesError(): String?` that `validationError()` calls after the badges check.** Messages follow the existing style, e.g. `"modules name '<name>' is blank or over 40 characters"`, `"duplicate modules id '<id>'"`, `"modules category id 'other' is reserved"`.
- [ ] **Step 4: Run the tests.** Same command. Expected: PASS. Also run `./gradlew :core:model:test`, which must stay green (ConfigTest round-trips).
- [ ] **Step 5: Commit:** `feat: modules config model and validation`.

### Task 2: Modules edits, auto-sort and Other

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/catalog/AppEntry.kt`
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/ModulesOps.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/ModulesOpsTest.kt`

**Interfaces:**
- Consumes: Task 1 types.
- Produces:
  - `enum class AppCategory { SOCIAL, AUDIO, VIDEO, IMAGE, PRODUCTIVITY, MAPS, NEWS, GAME, ACCESSIBILITY, UNDEFINED }` in `AppEntry.kt`.
  - `AppEntry` gains `val category: AppCategory = AppCategory.UNDEFINED`, as its last parameter, so existing call sites compile.
  - `sealed interface ModulesEdit` in `ModulesOps.kt`:
    - `SetUp(val autoSort: Boolean, val apps: List<AppEntry>)`;
    - `AddCategory(val name: String)`;
    - `AddFolder(val categoryId: String, val name: String)`;
    - `Rename(val id: String, val name: String)` (a category, a folder or a row; a blank name on a row clears it to null);
    - `Move(val id: String, val delta: Int)` (among its siblings, clamped);
    - `Delete(val id: String)` (a category, a folder or a row);
    - `AddApps(val targetId: String, val keys: List<AppKey>)`;
    - `MoveRow(val rowId: String, val targetId: String)`.
  - `fun RewindConfig.applyModules(edit: ModulesEdit): RewindConfig`.
  - `fun ModulesConfig.placedKeys(): Set<AppKey>`.
  - `fun ModulesConfig.otherApps(visible: List<AppEntry>): List<AppEntry>`: the visible apps placed nowhere, in `visible` order.
  - `fun ModulesConfig.autoSorted(apps: List<AppEntry>): ModulesConfig`.

Rules the tests pin:
- **Names:** trimmed, and cut to `MODULE_NAME_MAX`. A blank category or folder name leaves the config unchanged.
- **New ids:** `ItemIds.new()`.
- **Unknown ids:** a no-op.
- **`AddApps`:** skips keys already in that target, and adds the rest in the given order.
- **Duplicates:** an app may sit in several categories.
- **`SetUp`:** sets `setUp = true`. With `autoSort` it also applies `autoSorted`.
- **`autoSorted`:**
  - only places apps found in no category, and never moves placed ones;
  - starter categories are created on demand with ids `starter-<category lowercase>`, so re-running reuses them;
  - order and names: Social, Music (AUDIO), Video, Photos (IMAGE), Productivity, Maps, News, Games (GAME), Accessibility;
  - glyphs: `messages` for Social, `music` for Music, `camera` for Video, `gallery` for Photos, `notes` for Productivity, `maps` for Maps, `browser` for News, and null for the rest;
  - UNDEFINED apps stay in Other.
- **Language:** starter names are English, stored as plain text the owner can rename.

- [ ] **Step 1: Write the failing tests** in `ModulesOpsTest`:
  - `addCategoryTrimsAndCaps`: `"  " + "x".repeat(50)` is stored as 40 `x`.
  - `blankCategoryNameIsIgnored`.
  - `addAppsSkipsDuplicatesInTheSameTarget`.
  - `anAppMaySitInTwoCategories`.
  - `otherHoldsOnlyUnplacedApps`: `otherApps` drops placed keys, and a placed personal key does not drop its work twin (same package, `userSerial = 10`).
  - `deleteCategorySendsItsAppsToOther`: after `Delete`, the category's keys are in `otherApps`.
  - `moveClampsWithinSiblings`.
  - `moveRowLeavesTheSourceAndJoinsTheTarget`.
  - `renameRowToBlankClearsTheCustomName`.
  - `autoSortPlacesTaggedAppsOnly`.
  - `autoSortNeverMovesPlacedApps`: an AUDIO app already in "Mine" stays there and is not added to Music.
  - `autoSortReusesStarterCategories`: running it twice does not repeat Music.
  - `setUpEmptyPlacesNothing`.
  - `everyEditKeepsTheConfigValid`: apply each `ModulesEdit` kind, including a 60-character name and an unknown id, to a valid config, and assert `validationError() == null` after each.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :core:model:test --tests '*ModulesOpsTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** `AppCategory`, the `AppEntry` field and `ModulesOps.kt`.
- [ ] **Step 4: Run the tests.** Run `./gradlew :core:model:test`. Expected: PASS, whole module.
- [ ] **Step 5: Commit:** `feat: modules edits, auto-sort and Other`.

### Task 3: Uninstall clean-up covers Modules

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/catalog/Reconcile.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/catalog/ReconcileTest.kt`

**Interfaces:**
- Consumes: Task 1 types.
- Produces:
  - `allAppKeys()` also returns every `AppModuleRow.key`.
  - `removeKeys` drops matching rows from categories and folders. Empty categories stay.
  - `remapKey` remaps rows. Where the new key is already in the same container, the stale row is dropped.

- [ ] **Step 1: Write the failing tests** in `ReconcileTest`:
  - `uninstallDropsTheAppFromEveryCategory`.
  - `workTwinSurvivesPersonalUninstall`.
  - `unavailableProfileKeepsItsRows`.
  - `remapFollowsARenamedActivityInModules`.
  - `remapNeverRepeatsARowInOneContainer`.
  - `pruneUninstalledCoversModuleRows`.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :core:model:test --tests '*ReconcileTest'`. Expected: the new tests FAIL, because rows are untouched.
- [ ] **Step 3: Extend** `allAppKeys`, `removeKeys` and `remapKey` in `Reconcile.kt`.
- [ ] **Step 4: Run the tests.** Run `./gradlew :core:model:test`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: uninstall clean-up covers modules rows`.

### Task 4: Display lines and search

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/modules/ModulesTree.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/modules/ModulesTreeTest.kt`

**Interfaces:**
- Consumes: Tasks 1–2 and `AppSearch.rank`.
- Produces, in package `net.cybercoretech.rewind.modules`:
  - `sealed interface ModuleLine { val id: String; val depth: Int }`, with:
    - `CategoryLine(id, name, glyph: String?, appKeys: List<AppKey>, expanded: Boolean, isOther: Boolean)`, depth 0. `appKeys` are the visible apps in it and its folders, distinct;
    - `FolderLine(id, categoryId, name, glyph: String?, appKeys: List<AppKey>, expanded: Boolean)`, depth 1;
    - `AppLine(id, key: AppKey, label: String, parentId: String, depth: Int)`. `id` is the row id, or `"other-<packageName>/<className>/<userSerial>"` in Other. `label` is the row's custom name, else the app's label.
  - `fun modulesLines(modules: ModulesConfig, visible: List<AppEntry>, expanded: Set<String>, query: String, locale: Locale): List<ModuleLine>`.

Rules:
- **Order:** categories in stored order. Inside each: its folders first, then its rows. Other comes last, only when `showOther`, and it is expanded by id `OTHER_ID`.
- **Hidden apps:** rows whose key is not in `visible` are skipped, but stay saved.
- **Search:** with a non-blank `query`, the result is a flat list of `AppLine`s at depth 0, with `parentId` equal to the containing category or `OTHER_ID`. Candidates are the visible apps, plus one entry per custom-named row carrying that name. They are ranked by `AppSearch.rank`, and each key appears once.

- [ ] **Step 1: Write the failing tests:**
  - `collapsedShowsOnlyCategoriesAndOther`.
  - `expandedCategoryShowsFoldersThenRows`.
  - `expandedFolderShowsItsRowsAtDepthTwo`.
  - `otherIsLastAndHoldsUnplacedApps`.
  - `hiddenOtherIsLeftOut`.
  - `rowsOfAppsNotVisibleAreNotDrawn`: such a key is not in Other either.
  - `categoryAppKeysIncludeFolderAppsOnce`.
  - `searchFindsAppsInsideCollapsedCategories`.
  - `searchMatchesCustomRowNames`.
  - `searchListsEachAppOnce`.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :core:model:test --tests '*ModulesTreeTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** `ModulesTree.kt`.
- [ ] **Step 4: Run the tests.** Run `./gradlew :core:model:test`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: modules display lines and search`.

### Task 5: App categories from the phone

**Files:**
- Modify: `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/AndroidAppCatalog.kt`
- Test: `core/apps/src/test/kotlin/net/cybercoretech/rewind/apps/AppCategoryTest.kt`

**Interfaces:**
- Produces: `internal fun appCategoryOf(category: Int): AppCategory`. It maps `ApplicationInfo.CATEGORY_SOCIAL`, `AUDIO`, `VIDEO`, `IMAGE`, `PRODUCTIVITY`, `MAPS`, `NEWS`, `GAME` and `ACCESSIBILITY` to the matching value, and anything else, including `CATEGORY_UNDEFINED`, to UNDEFINED. `toEntry` passes `appCategoryOf(applicationInfo.category)`.

- [ ] **Step 1: Write the failing test** `everyAndroidCategoryMaps`: all 9 constants, plus `-1` and `999` giving UNDEFINED.
- [ ] **Step 2: Run it to see it fail.** Run `./gradlew :core:apps:testDebugUnitTest --tests '*AppCategoryTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** `appCategoryOf` and use it in `toEntry`.
- [ ] **Step 4: Run the tests.** Run `./gradlew :core:apps:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: read each app's category on the phone for auto-sort`.

### Task 6: The Modules drawer body

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drawer/modules/ModulesBody.kt`
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/Surfaces.kt` (watermark alpha)
- Modify: `feature/pages/src/main/res/values/strings.xml`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/DrawerSurfaceTest.kt`, `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/drawer/modules/ModulesBodyTest.kt`

**Interfaces:**
- Consumes: Task 4 `modulesLines`, `AppRow`, `BadgeFrame`, `LocalBadges`, `drawerSurface()`.
- Produces:
  - `const val WATERMARK_ALPHA = 0.08f` in `Surfaces.kt`.
  - `@Composable internal fun ModulesBody(visible: List<AppEntry>, modules: ModulesConfig, query: String, icons: IconLoader, launch: (AppKey, Rect?) -> Unit, onEdit: (ModulesEdit) -> Unit, onMenu: (ModulesMenu) -> Unit, leftHanded: Boolean)`.
  - `sealed interface ModulesMenu { data class Category(val id: String); data class Folder(val id: String); data class Row(val line: AppLine) }` in the same file. Task 7 shows these menus.
  - Tags:
    - `modules-list`;
    - `modules-category-<id>`, `modules-folder-<id>`, `modules-row-<line id>`;
    - `modules-watermark`;
    - `modules-first-run`, `modules-first-sort`, `modules-first-empty`.

Look and behaviour:
- **Category row:** a 40 dp tile (dark tile with a 1 dp accent outline). It holds the glyph `rw_glyph_<glyph>`, or the name's first letter when the glyph is null. Then the 16 dp gap, the name at 18 sp regular, the app count at 14 sp in `surfaceText` at 0.75 alpha, and a chevron that turns when expanded.
- **Folder rows:** indented 24 dp.
- **Rows:** `AppRow`, indented 24 dp per depth.
- **Tree line:** a 1 dp vertical line in the pack accent at 0.6 alpha runs down the left of an expanded category's children.
- **Watermark:** a large letter (about 220 sp, display font, accent at `WATERMARK_ALPHA`) behind the list, showing the first letter of the most recently expanded category. With nothing expanded, it is not drawn.
- **Category badge:** shown in `BadgeFrame` on the tile only when collapsed. The total is the sum over `appKeys`, capped at 999.
- **Expansion:** expanded ids are kept with `rememberSaveable` and start empty. Expand animates with `expandVertically` unless reduced motion is on.
- **TalkBack on a category:**
  - `contentDescription` = `"<name>, category, <n> apps"`, using the plurals resource `modules_category_desc`;
  - `stateDescription` = "expanded" or "collapsed";
  - role Button; a click toggles it;
  - its hold-menu items are `customActions` (Task 7 supplies the labels; here, a long press calls `onMenu`).
- **First run:** while `!modules.setUp`, the body shows only the first-run card:
  - title "How should Modules start?";
  - "Sort my apps for me", with the hint "Starter categories from each app's own category, worked out on your phone";
  - "Start empty", with the hint "Every app starts in Other, and you build your own categories";
  - the choices send `ModulesEdit.SetUp(true, visible)` or `SetUp(false, visible)`.

- [ ] **Step 1: Write the failing tests:**
  - `DrawerSurfaceTest.watermarkKeepsNamesReadable`: for every pack, the ratio between `surfaceText` and the accent at `WATERMARK_ALPHA` over the drawer surface (itself over white and over black) is at least 4.5.
  - `ModulesBodyTest`:
    - `firstRunAsksBeforeShowingTheTree`;
    - `sortChoiceSendsSetUpWithAutoSort`;
    - `tappingACategoryExpandsAndCollapses`;
    - `tappingAnAppRowLaunchesIt`;
    - `otherIsAtTheBottom`;
    - `collapsedCategoryShowsItsBadgeTotalCappedAt999`;
    - `expandedCategoryHidesItsTotal`;
    - `categorySaysItsNameCountAndState` (asserts the exact content description "AI, category, 2 apps" and the state description "collapsed");
    - `rowsAreAtLeast48dpTall`;
    - `longPressACategoryOpensItsMenu`.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :feature:theme:testDebugUnitTest --tests '*DrawerSurfaceTest' :feature:pages:testDebugUnitTest --tests '*ModulesBodyTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** `WATERMARK_ALPHA`, `ModulesBody` and the strings.
- [ ] **Step 4: Run the tests.** Run `./gradlew :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: modules drawer tree with categories, Other, badges and first-run question`.

### Task 7: Menus, naming, picking and moving

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drawer/modules/ModulesMenus.kt`
- Modify: `feature/pages/src/main/res/values/strings.xml`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/drawer/modules/ModulesMenusTest.kt`

**Interfaces:**
- Consumes: `ItemMenu`/`MenuAction`, `ModulesMenu` and `ModulesEdit`.
- Produces: `@Composable internal fun ModulesOverlays(state: ModulesOverlayState, visible: List<AppEntry>, modules: ModulesConfig, icons: IconLoader, onEdit: (ModulesEdit) -> Unit)`, plus `class ModulesOverlayState` (open a menu, a name sheet, a target sheet, the multi-picker or a delete confirm; one at a time).

Menus (exact labels):
- **⋮ (top right, content description "Modules options"):** "Add apps", "Add category", "Edit categories". "Add apps" asks for a target first.
- **Category:** "Rename", "Add sub-folder", "Add apps", "Move up", "Move down", "Delete".
- **Folder:** the same, minus "Add sub-folder".
- **Row in a category:** "Rename", "Move to…", "Remove".
- **Row in Other:** "Move to…".
- **Other itself:** no menu.

Sheets:
- **Name sheet:** a field labelled "Name", capped at 40 characters, with "Save" (disabled while the trimmed text is blank) and "Cancel".
- **Target sheet "Choose a category":** every category, then its folders indented.
- **Multi-picker:** rows with checkboxes and a "Done" button showing "Done (n)". It sends one `AddApps` edit.
- **Delete confirm:** "Delete %1$s? Its apps go back to Other." with "Delete" and "Cancel".
- **Edit categories:** opens the target sheet. Picking an entry opens that entry's hold menu.
- **TalkBack:** every hold action is also a `customAction` on its row, with the same label.

- [ ] **Step 1: Write the failing tests:**
  - `threeDotsMenuHasItsThreeItems`;
  - `addCategoryNamesAndSends`;
  - `saveIsDisabledForBlankNames`;
  - `nameFieldStopsAt40`;
  - `categoryMenuItems`;
  - `folderMenuHasNoSubFolderItem`;
  - `otherRowsOnlyMove`;
  - `deleteAsksFirstAndSaysAppsReturnToOther`;
  - `multiPickerSendsOneAddApps`;
  - `moveToSendsMoveRow`;
  - `holdActionsAreAlsoCustomActions` (a category node's `CustomActions` labels equal its menu labels).
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :feature:pages:testDebugUnitTest --tests '*ModulesMenusTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** `ModulesMenus.kt` and the strings, and hook `ModulesBody`'s `onMenu` and `customActions` to it.
- [ ] **Step 4: Run the tests.** Run `./gradlew :feature:pages:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit:** `feat: modules menus, naming, picking and moving`.

### Task 8: Wire Modules into the drawer, home and Settings

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drawer/AppDrawer.kt`
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt`
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/SettingsScreen.kt`, plus the app strings
- Modify: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/PackScreenshotTest.kt`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeModulesTest.kt`, `SettingsScreenTest.kt`

**Interfaces:**
- Consumes: Tasks 2, 6 and 7.
- Produces:
  - `AppDrawer` gains `modules: ModulesConfig = ModulesConfig()` and `onModulesEdit: (ModulesEdit) -> Unit = {}`. These are additive defaults, so existing callers compile.
  - When the style is MODULES, the search field gets the ⋮ button beside it, and the body is `ModulesBody` plus `ModulesOverlays`.
  - `HomeScreen` passes `config.modules` and `onModulesEdit = { e -> actions.apply { it.applyModules(e) } }`.
  - Settings gains `Choice(R.string.settings_style_modules, "settings-drawer-modules", …)` with the text "Modules".

- [ ] **Step 1: Write the failing tests:**
  - `HomeModulesTest`:
    - `modulesStyleShowsTheFirstRunQuestion`;
    - `sortChoiceIsSaved` (the saved config has `setUp = true` and a Music category for an AUDIO app);
    - `addingACategoryIsSaved`;
    - `searchStillWorksInModules`;
    - `backClosesTheModulesDrawer`.
  - `SettingsScreenTest.drawerStyleOffersModules`.
  - `PackScreenshotTest` gains `modulesDrawer[<pack>]`: a set-up tree with AI (expanded, holding 3 apps), Music and Other.
- [ ] **Step 2: Run them to see them fail.** Run `./gradlew :app:testDebugUnitTest --tests '*HomeModulesTest' --tests '*SettingsScreenTest'`. Expected: FAIL or compile failure.
- [ ] **Step 3: Implement the wiring.** Record the new goldens with `./gradlew :app:recordRoborazziDebug --tests '*PackScreenshotTest*'`, then view each new `*-modules-drawer.png` before keeping it. Only the new goldens may appear in `git status`.
- [ ] **Step 4: Run the tests.** Run `./gradlew :app:testDebugUnitTest`. Expected: PASS, goldens verified.
- [ ] **Step 5: Commit:** `feat: modules drawer style in the drawer, home and Settings`.

### Task 9: Device checks, CI and phone

**Files:**
- Modify: `docs/device-checks.md` (a "## Modules" section)

- [ ] **Step 1: Write the "## Modules" checks:**
  - first-run question, both choices;
  - auto-sort result;
  - expand and collapse;
  - Other reaching every app;
  - add, rename, move and delete;
  - TalkBack reading and custom actions;
  - badge totals;
  - uninstalling a placed app.
- [ ] **Step 2: Run the CI line and the privacy gate.** Expected: BUILD SUCCESSFUL, and gate exit 0 on both APKs.
- [ ] **Step 3: Phone check on the Ultra** (`ANDROID_SERIAL=R5CY8449KZF`; check `mDreamingLockscreen` before each step). Install the debug build, switch Settings to Modules, pick "Sort my apps for me", expand a category, launch an app from it, and screenshot. Then switch back to the owner's previous drawer style and say so.
- [ ] **Step 4: Commit:** `docs: modules device checks`.
