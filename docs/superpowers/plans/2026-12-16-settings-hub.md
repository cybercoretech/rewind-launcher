# New Settings (PR 1 of 3) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Replace Rewind's single Settings page and the Advanced options sheet with a categorised Settings: a section list with themed glyph icons and live summaries, section screens (Home screen with a live preview, App drawer, Look & feel, Gestures), a home-app banner and row, search across every setting, and Reset per section.

**Architecture:**
- **Model (`core/model`):** pure reset functions per section and a search matcher.
- **App (`app/.../settings/`):**
  - `SettingsHost` keeps a small back stack (`SettingsRoute`) for the top list and the four new section screens.
  - The existing full screens (Theme, Icons, Folders, Badges, Backup, About, Hidden apps) stay as `HomeScreen` overlays. They are opened through callbacks and drawn above Settings, so closing them returns to the Settings screen beneath.
  - One table, `SettingsIndex`, names every searchable row and its test tag. A test keeps the screens in step with it.

**Tech Stack:** Kotlin, Jetpack Compose, JUnit 4, Robolectric, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-16-settings-redesign-design.md` (PR 1 parts only; Comfort and Pages manager are later plans).

## Global Constraints

- **No `INTERNET`, no new dependency.** Kotlin + Compose, minSdk 30.
- **Checks:** `./gradlew :core:model:test testDebugUnitTest app:lintDebug` green. Roborazzi goldens re-recorded with `./gradlew :app:recordRoborazziDebug` where Settings changes; review them before committing.
- **Accessibility:** every row is a ≥ 48 dp target with a TalkBack label and state. Section rows are buttons; titles and kickers are headings.
- **Config:** stays backward compatible. PR 1 adds **no** config fields.
- **Settings stay put:** no setting is lost in the move. Advanced options' settings move into Home screen, App drawer and Gestures.
- **Reset never touches** pages, apps, dock contents, favourites, folder contents, modules, widgets, `iconOverrides`, `hiddenApps`, `customPacks`.
- **Reset confirmation copy:** "Asks first. Your pages, apps and modules stay put." under the button, and a confirm dialog listing what will change.
- **Glyphs per row (spec):** Home screen `launcher`, App drawer `devices`, Folders `files`, Look & feel `theme`, Gestures `adjust`, Notification badges `notifications`, Backup & restore `transfer`, Default home app `settings`, About `help`; search button `search`.
- **Kickers:** `// your setup`, `// keep it safe`.
- **Device check:** S25 only, `adb -s RFGL93GWEPV`. A TCL tablet (`6169efb3`) may be attached for another project: never use `gradlew installDebug` and never touch the tablet. Never drive the owner's Spotify.

## Review Focus

1. **Theme picker over Look & feel:** opening Theme from Look & feel, then pressing Back, returns to Look & feel, not home. Test in Task 3.
2. **Search normalisation:** "GRID", "grid " and "Grïd" all find Desktop grid; a query matching nothing shows "No settings match". Tests in Task 2 and Task 4.
3. **Reset on a big grid:** on an 8×10 grid with an app at column 7, Home screen reset keeps 8×10, resets the other fields and leaves pages untouched. Test in Task 1.
4. **The banner tracks the home role:** setting Rewind as home from the banner, then returning to Settings, hides the banner and shows `Rewind ✓` on the row. The check runs again on resume. Test in Task 3.
5. **Index drift:** every `SettingsIndex` entry has a node tagged `setting-<id>` on its screen in default state, so search never opens a screen without its row. Test in Task 4.

---

## File Structure

| File | Responsibility |
|---|---|
| Create `core/model/.../model/SettingsResets.kt` | `resetHomeSection`, `homeResetKeepsGrid`, `resetDrawerSection`, `resetLookSection`, `resetGesturesSection`, `resetFoldersSection`, `resetBadgesSection` |
| Create `core/model/.../model/SettingsSearch.kt` | `settingMatches(query, texts)` |
| Create `app/.../settings/SettingsIndex.kt` | `SettingsSection`, `SettingEntry`, `SETTINGS_INDEX`, `searchSettings` |
| Create `app/.../settings/SettingsRows.kt` | Shared row composables, moved out of `SettingsScreen.kt` and made `internal`: `SectionKicker`, `ValueRow`, `SwitchRow`, `StepperRow`, chip row, `ResetSectionButton`, `settingRow(id, highlight)` modifier |
| Create `app/.../settings/SettingsSections.kt` | `HomeScreenSection`, `DrawerSection`, `LookSection`, `GesturesSection` |
| Create `app/.../settings/HomeSettingsPreview.kt` | The decorative live preview |
| Create `app/.../settings/SettingsHost.kt` | `SettingsRoute`, back stack, `SettingsHome` (top list, banner, rows), search overlay |
| Delete `SettingsScreen.kt` and `AdvancedOptionsSheet.kt` | After their tests are ported |
| Modify `home/HomeScreen.kt`, `home/PageEditSheet.kt`, `settings/FolderSettingsScreen.kt`, `settings/BadgeSettingsScreen.kt`, `MainActivity.kt` | Wiring, the page menu, highlight support, the previews row, the default-apps intent |
| Modify `feature/pages/.../drawer/modules/ModulesBody.kt` | `GlyphTile` from `internal` to public, so Settings rows use the same themed tile as the Modules tabs |
| Tests | `core/model/.../SettingsResetsTest.kt`, `SettingsSearchTest.kt`; `app/.../settings/SettingsSectionsTest.kt`, `SettingsHostTest.kt`, `SettingsIndexTest.kt`; update `HomeScreenTest`, `PageEditSheetTest`, `BadgeSettingsScreenTest`, `FolderSettingsScreenTest`, screenshot tests |

---

### Task 1: Section resets (model)

**Files:**
- Create `core/model/src/main/kotlin/net/cybercoretech/rewind/model/SettingsResets.kt`.
- Test `core/model/src/test/kotlin/net/cybercoretech/rewind/model/SettingsResetsTest.kt`.

**Interfaces:**
- **Produces**, all `RewindConfig` extensions returning `RewindConfig`, each setting only its fields to the `RewindConfig()` / data-class defaults:
  - `resetHomeSection()`: `gridColumns`/`gridRows` (via `withGridSize`, only when `!homeResetKeepsGrid()`), `dockSize`, `iconScale`, `labelScale`, `showGridLabels`, `favouritesLimit`, `listIcons`, `infiniteScroll`, `layoutLocked`.
  - `homeResetKeepsGrid(): Boolean`: true when the grid isn't already the default **and** `withGridSize(default columns, default rows)` would add a page or change any item's cell or span.
  - `resetDrawerSection()`: `drawerStyle`, `drawerColumns`, `scrollerSide`, `showHiddenRow`.
  - `resetLookSection()`: `packId` (to `BuiltInPacks.DEFAULT_ID`, `"neon-grid"`), `iconChoice`, `reducedMotion`, `plainFont`.
  - `resetGesturesSection()`: `swipeUp`, `swipeDown`.
  - `resetFoldersSection()`: `folders = FolderLook()`.
  - `resetBadgesSection()`: `badges = BadgeSettings()`.
- The defaults are read from a fresh `RewindConfig(pages = pages, homePageId = homePageId)`, not copied as literals.

- [ ] **Step 1: Write the failing tests:**
  - `homeResetRestoresItsFieldsOnly`: a config with `dockSize=3, iconScale=XL, labelScale=L, showGridLabels=false, favouritesLimit=4, listIcons=false, infiniteScroll=true, layoutLocked=true, drawerColumns=3, hiddenApps=[k]`. After reset, each home field equals its default; `drawerColumns`, `hiddenApps`, `pages` and `dock` are unchanged.
  - `homeResetKeepsABigGridThatWouldMoveApps`: an 8×10 Grid page with an app at column 7. `homeResetKeepsGrid()` is true, and after reset the columns/rows are still 8/10 and `pages` is unchanged.
  - `homeResetShrinksAGridWhenNothingMoves`: a 6×7 grid whose items all sit inside 5×6. `homeResetKeepsGrid()` is false, and after reset the grid is 5×6 with the same page count.
  - `drawerResetKeepsHiddenApps`, `lookResetKeepsCustomPacksAndOverrides`, `gesturesResetRestoresBothSwipes`, `foldersAndBadgesResetToTheirDefaults`.
- [ ] **Step 2: Run, expecting a compile failure.** Run `./gradlew :core:model:test --tests '*SettingsResetsTest*'`. Expected: FAIL, unresolved references.
- [ ] **Step 3: Implement** per the Interfaces block.
- [ ] **Step 4: Run and pass**, the same command; then the whole `:core:model:test`.
- [ ] **Step 5: Commit:** `feat: per-section settings resets that never touch content`

### Task 2: Search matching (model) and the settings index (app)

**Files:**
- Create `core/model/.../model/SettingsSearch.kt` and `app/src/main/kotlin/net/cybercoretech/rewind/settings/SettingsIndex.kt`.
- Tests `core/model/.../SettingsSearchTest.kt` and `app/src/test/.../settings/SettingsIndexTest.kt`.

**Interfaces:**
- `fun settingMatches(query: String, texts: List<String>): Boolean`:
  - trims the query;
  - an empty query is false;
  - folds case and accents (`java.text.Normalizer` NFD, then drop combining marks);
  - true when every query word is a substring of the joined texts.
- `enum class SettingsSection { HOME, DRAWER, FOLDERS, LOOK, GESTURES, BADGES, BACKUP, DEFAULT_HOME, ABOUT }`, each with `@StringRes title` and `glyph: String` (the glyph table in Global Constraints).
- `data class SettingEntry(val id: String, @StringRes val label: Int, @StringRes val hint: Int?, val section: SettingsSection)`. The row's test tag is `"setting-$id"`.
- `val SETTINGS_INDEX: List<SettingEntry>` holds:
  - **HOME:** `grid, dock, icon-size, label-size, grid-labels, favourites-limit, favourites-icons, infinite-scroll, layout-lock`.
  - **DRAWER:** `drawer-style, drawer-columns, scroller-side, hidden-apps`.
  - **LOOK:** `theme, icons, wallpaper, reduce-motion, plain-font`.
  - **GESTURES:** `swipe-up, swipe-down`.
  - **FOLDERS:** `folder-shape, folder-colour, folder-opacity, folder-effect, folder-preview, folder-blur`.
  - **BADGES:** `badges-show, badges-content, badges-look, badges-type, badges-size, previews`.
  - **BACKUP:** `backup`. **DEFAULT_HOME:** `default-home`. **ABOUT:** `about`.
  - Rows that only show for some badge looks (colour, shape, retro, corner) are left out.
- `fun searchSettings(query: String, text: (Int) -> String): List<SettingEntry>`: the entries whose label, hint or section title match, in index order.

- [ ] **Step 1: Write the failing tests:**
  - `SettingsSearchTest`:
    - `emptyOrBlankMatchesNothing`;
    - `caseAndAccentsFold`: "GRID", "grid " and "Grïd" all match `["Desktop grid"]`;
    - `everyWordMustAppear`: "dock apps" matches `["Dock apps"]`, while "dock theme" doesn't;
    - `matchesInsideWords`: "lock" matches `["Layout lock"]`.
  - `SettingsIndexTest`:
    - `idsAreUnique`;
    - `gridFindsDesktopGridAndGridLabelsAndDrawerStyle`: "grid" returns `grid`, `grid-labels`, and `drawer-style` (via its hint naming Grid);
    - `sectionTitleMatchesEveryRowInIt`: "gestures" returns `swipe-up` and `swipe-down`.
- [ ] **Step 2: Run and see them fail.** Run `./gradlew :core:model:test --tests '*SettingsSearchTest*'` and `./gradlew :app:testDebugUnitTest --tests '*SettingsIndexTest*'`.
- [ ] **Step 3: Implement both files.** Add the needed strings to `app/src/main/res/values/` as new `settings_*` names, including hints where a row has none today. Example: "List, Grid or Modules" as the drawer-style hint.
- [ ] **Step 4: Run and pass.**
- [ ] **Step 5: Commit:** `feat: settings index and accent-insensitive settings search`

### Task 3: Section screens, the Settings list and the wiring

**Files:**
- Create `SettingsRows.kt`, `SettingsSections.kt` and `SettingsHost.kt`.
- Modify `HomeScreen.kt`, `PageEditSheet.kt`, `BadgeSettingsScreen.kt`, `MainActivity.kt` and `ModulesBody.kt` (`GlyphTile` made public).
- Delete `SettingsScreen.kt` and `AdvancedOptionsSheet.kt`.
- Tests: create `SettingsSectionsTest.kt` and `SettingsHostTest.kt`; update `HomeScreenTest`, `PageEditSheetTest` and `BadgeSettingsScreenTest`; delete `SettingsScreenTest.kt` and `AdvancedOptionsSheetTest.kt` after porting.

**Interfaces:**
- `sealed interface SettingsRoute { data object Home; data class Section(val section: SettingsSection, val highlight: String? = null) }`.
- **The host:** `@Composable fun SettingsHost(config, onApply, onClose, access: SettingsAccess, initial: SettingsRoute = SettingsRoute.Home, modifier)`.
  - It keeps `stack: List<SettingsRoute>` in `rememberSaveable`.
  - Back pops one route; popping the last calls `onClose`. ✕ calls `onClose` from any depth.
- **Callbacks:** `data class SettingsAccess` holds the callbacks the host needs.
  - **Open:** `openTheme`, `openIcons`, `openFolders(highlight: String?)`, `openBadges(highlight: String?)`, `openBackup`, `openAbout`, `openHiddenApps`, `openWallpaper`.
  - **Notification previews:** `isListenerEnabled`, `onOpenListenerSettings`.
  - **Home role:** `isHomeRoleHeld: () -> Boolean`, `requestHomeRole: () -> Unit`, `openDefaultApps: () -> Unit`.
  - **Data:** `installedIconPacks: List<IconPack>?`, `icons: IconLoader`, `version: String`.
- **Section screens:** `HomeScreenSection(config, onApply, highlight, icons)`, `DrawerSection(config, onApply, highlight, onHiddenApps)`, `LookSection(config, onApply, highlight, access)`, `GesturesSection(config, onApply, highlight)`. Each:
  - ends with `ResetSectionButton(listOfChanges) { onApply { it.resetXSection() } }`;
  - tags every indexed row `setting-<id>`;
  - when `highlight` is set, scrolls that row into view and flashes it in the accent colour for 1 s (no flash with Reduce motion).
- **The top list:** `SettingsHome` shows:
  - the banner (when `!isHomeRoleHeld()`, re-checked with the existing `rememberOnResume`; tagged `settings-home-banner`);
  - the kicker `// your setup` and rows Home screen, App drawer, Folders, Look & feel, Gestures, Notification badges;
  - the kicker `// keep it safe` and rows Backup & restore, Default home app, About.

  Each row (tag `settings-section-<section>`) has its `GlyphTile` (40 dp), title and live summary:
  - Home `Grid 5×6 · 5 dock apps · Lock off`;
  - Drawer `<style> · <n> columns · Scroller <side>`;
  - Look `<pack name> · <icons label>`;
  - Gestures `Up: <action> · Down: <action>`;
  - Folders and Badges: the existing summaries, with Badges adding ` · Previews on/off` when the listener is known;
  - Default home `Rewind ✓` or `Not set`;
  - About `Rewind <version>`.
- **Default home row:** when the role is held, it calls `openDefaultApps`. `MainActivity` builds that intent: `Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS`, falling back to `Settings.ACTION_HOME_SETTINGS`. Otherwise the row calls `requestHomeRole`.
- **Badges screen:** `BadgeSettingsScreen` gains `isListenerEnabled: (() -> Boolean)? = null`, `onOpenListenerSettings: (() -> Unit)? = null` and `highlight: String? = null`. The previews row moves to its end, tagged `setting-previews`, with a Reset at its end too.
- **`HomeScreen` wiring:**
  - `settingsOpen` becomes `settingsRoute: SettingsRoute?`.
  - The page menu's Settings opens `Home`; its Theme opens `Section(LOOK)` plus `themeOpen = true`; About keeps `aboutOpen`.
  - `advancedOpen` and the page menu's `sheet-advanced` row are removed (`PageEditSheet` loses `onAdvanced`).
  - The existing overlays stay where they are in the draw order, after Settings.

- [ ] **Step 1: Port and write the failing tests.**
  - **`SettingsSectionsTest`:** port every test from `SettingsScreenTest` and `AdvancedOptionsSheetTest` to the section it now lives in, keeping their assertions and renaming tags to `setting-<id>`. The old names to port:
    - `showsTheCurrentValues`, `drawerStyleChanges`, `drawerStyleOffersModules`, `scrollerSideChanges`, `gridLabelsToggle`;
    - `limitStepsWithinTheValidatedRange`, `limitStopsAtTheEnds`, `limitStopsAtOne`;
    - `layoutQuickPickResizesThroughApply`, `currentGridSizeIsSelectedAndShown`, `customSizeSaysCustom`, `gridSteppersStopAtTheirEnds`;
    - `drawerAndDockSteppersApply`, `favouritesIconsSwitchTogglesListIcons`, `reduceMotionAndPlainFontToggleConfig`;
    - `lockSwitchSavesIt`, `iconAndLabelChipsSaveTheScale`, `infiniteSwitchSavesIt`, `swipeChipsSaveTheAction`;
    - `hiddenRowShowsTheCountAndOpens`, `noDrawerHintShowsWhenNeitherSwipeOpensIt`.

    Add `resetAsksFirstThenAppliesTheSectionReset` (no change until the dialog's confirm) and `wallpaperRowCallsOpenWallpaper`.
  - **`SettingsHostTest`:**
    - `listShowsTheNineSectionsInOrder`;
    - `sectionRowsShowLiveSummaries`: dock 4 shows `4 dock apps`;
    - `backPopsOneLevelThenCloses`;
    - `closeClosesFromAnyDepth`;
    - `bannerShowsOnlyWithoutTheHomeRole`;
    - `bannerAndRowFollowTheRoleOnResume`: flip the fake role, send `ON_RESUME`, and the banner is gone and the row says `Rewind ✓`;
    - `defaultHomeRowRequestsTheRoleOrOpensDefaultApps`;
    - `iconsRowShowsRewindForMissingPack`, `iconsRowShowsNoValueWhilePacksAreLoading`, `iconsRowShowsInstalledPackLabel` (ported to the Look & feel summary/row);
    - `themeAndIconsRowsOpenTheirScreens`, `foldersRowShowsSummaryAndOpens`, `closeButtonCloses` (ported).
  - **`BadgeSettingsScreenTest`:** port `notificationPreviewsRowShowsOffThenOnAfterResume` and `notificationPreviewsRowOpensListenerSettings` here.
  - **`HomeScreenTest`:**
    - `pageMenuThemeOpensLookAndFeelUnderThePicker`: open the page menu, tap Theme, close the picker, and you're on `setting-theme` in Look & feel;
    - `pageMenuHasNoAdvancedOptions`.
  - **`PageEditSheetTest`:** remove the `sheet-advanced` expectations.
- [ ] **Step 2: Run and see them fail.** Run `./gradlew :app:testDebugUnitTest --tests '*Settings*' --tests '*HomeScreenTest*' --tests '*PageEditSheetTest*' --tests '*BadgeSettingsScreenTest*'`. Expected: compile failures for the new types.
- [ ] **Step 3: Implement** per the Interfaces block. Move the row helpers into `SettingsRows.kt` unchanged in look. Make `GlyphTile` public. Delete `SettingsScreen.kt` and `AdvancedOptionsSheet.kt` (plus their tests) only after every listed test has a ported counterpart that passes.
- [ ] **Step 4: Run and pass,** the same command, then `./gradlew testDebugUnitTest app:lintDebug`.
- [ ] **Step 5: Commit:** `feat: categorised Settings with section screens, home-app banner and reset`

### Task 4: Search and highlight

**Files:**
- Modify `SettingsHost.kt`, `FolderSettingsScreen.kt` and `HomeScreen.kt` (pass `highlight` to Folders).
- Test: `SettingsHostTest.kt`, `SettingsIndexTest.kt` and `FolderSettingsScreenTest.kt`.

**Interfaces:**
- **The search button** (tag `settings-search`) opens a field (tag `settings-search-field`) over the list. Results come from `searchSettings`, each a row tagged `settings-hit-<id>` showing:
  - its section's `GlyphTile`;
  - the label and the section title;
  - the current value where the row has one (text only).
- **Opening a result:**
  - a HOME, DRAWER, LOOK or GESTURES hit pushes `Section(section, highlight = id)`;
  - FOLDERS and BADGES call `openFolders(id)` and `openBadges(id)`;
  - BACKUP, ABOUT and DEFAULT_HOME act like their rows.
- **Empty and no-match states:** an empty query shows nothing; no matches shows the text "No settings match" (tag `settings-search-empty`).
- **Folders screen:** `FolderSettingsScreen` gains `highlight: String? = null`, tags its groups `setting-folder-*`, and scrolls and flashes like the sections do.

- [ ] **Step 1: Write the failing tests:**
  - `searchGridOpensHomeScreenAtDesktopGrid`: type "grid", tap `settings-hit-grid`, and `setting-grid` is displayed with the highlight state. Expose the highlight as `stateDescription` "Highlighted" for the test and TalkBack.
  - `searchNoMatchSaysSo`: "zzz" shows `settings-search-empty`.
  - `searchFolderShapeOpensFolders`: "shape" then tapping `settings-hit-folder-shape` calls `openFolders("folder-shape")`.
  - `everyIndexEntryHasItsRowOnItsScreen` (`SettingsIndexTest`): render each section screen, plus `FolderSettingsScreen` and `BadgeSettingsScreen`, in default state. Every entry of that section has a node tagged `setting-<id>`. BACKUP, DEFAULT_HOME and ABOUT check their top-list row tags instead.
  - `folderHighlightScrollsToTheRow` (`FolderSettingsScreenTest`).
- [ ] **Step 2: Run and see them fail.** Run `./gradlew :app:testDebugUnitTest --tests '*Settings*' --tests '*FolderSettingsScreenTest*'`.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run and pass.**
- [ ] **Step 5: Commit:** `feat: search every setting and jump to its row`

### Task 5: Home screen live preview

**Files:**
- Create `HomeSettingsPreview.kt` and modify `SettingsSections.kt`.
- Test: `SettingsSectionsTest.kt`.

**Interfaces:**
- `@Composable fun HomeSettingsPreview(config: RewindConfig, icons: IconLoader, modifier: Modifier = Modifier)`.
- **What it draws:** a scaled, non-interactive picture of the home page. A `gridColumns × gridRows` frame holds the first page's apps in order (from its favourites or grid items), with themed glyph placeholders for empty cells up to one screen. Below it, a dock of `dockSize` icons (the dock's apps, else placeholders).
- **Settings it follows:** icon scale, label scale and `showGridLabels`, in the current theme.
- **It ignores touches.** Its semantics are `invisibleToUser()` and the tag is `settings-home-preview`.
- **Placement:** at the top of `HomeScreenSection`.

- [ ] **Step 1: Write the failing tests:**
  - `previewFollowsTheGridAndDock`: a 4×5 grid with dock 3 gives 20 cells tagged `preview-cell` and 3 tagged `preview-dock`. Use `useUnmergedTree` because the preview is hidden from TalkBack.
  - `previewHidesLabelsWhenGridLabelsAreOff`.
  - `previewIsHiddenFromTalkBack`.
- [ ] **Step 2: Run and see them fail.** Run `./gradlew :app:testDebugUnitTest --tests '*SettingsSectionsTest*'`.
- [ ] **Step 3: Implement.** Draw with the theme tokens and `IconLoader`. Don't reuse the page composables, which keeps it light.
- [ ] **Step 4: Run and pass.**
- [ ] **Step 5: Commit:** `feat: live home preview in Home screen settings`

### Task 6: Goldens, docs and device check

**Files:**
- Screenshot tests under `app/src/test/.../screenshots/`: replace the Settings and Advanced shots in `PackScreenshotTest`; add a `SettingsScreenshotTest` with Settings, the Home screen section and search for "grid", in Neon Grid and Plain.
- `README.md`: the Settings parts and the page-menu list (no Advanced options).
- `CHANGELOG.md`: an `## Unreleased` entry.
- `docs/device-checks.md`: a Settings block.

- [ ] **Step 1: Screenshots.** Update the tests, run `./gradlew :app:recordRoborazziDebug`, and review every changed PNG: no clipped text, glyphs drawn, both themes readable. Then `./gradlew :app:verifyRoborazziDebug`. Expected: PASS.
- [ ] **Step 2: Docs.**
  - **README:** describe the sections and search, drop Advanced options from the page-menu list, and say where its settings went.
  - **CHANGELOG:** "⚙️ Settings" bullets covering:
    - sections;
    - live summaries;
    - search;
    - Reset per section;
    - the home-app banner;
    - Advanced options folded in.
- [ ] **Step 3: Full check.** Run `./gradlew :core:model:test testDebugUnitTest app:lintDebug assembleDebug`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 4: Device check.** Ask the owner to connect the S25 if it isn't. Install with `adb -s RFGL93GWEPV install -r app/build/outputs/apk/debug/app-debug.apk`. Then check, with a uiautomator dump after each step:
  1. Settings opens from the page menu, and the nine rows show live summaries.
  2. Home screen → change Dock apps: the preview and the Settings summary update.
  3. Search "grid" → Desktop grid is highlighted.
  4. Reset Home screen → the dialog lists the changes; cancel it.
  5. Look & feel → Theme → Back lands on Look & feel.
  6. Wallpaper opens the system chooser; cancel it.
  7. The page menu has no Advanced options.
  8. The banner isn't shown, because Rewind debug is home.

  Save the config with `run-as` before the check, and put every value you changed back afterwards.
- [ ] **Step 5: Commit:** `docs: the new Settings`

---

## Self-review notes

- **Spec coverage (PR 1):** each requirement has a task.
  - Section list, glyphs, kickers and summaries: Task 3.
  - Banner and default home row: Task 3.
  - Section screens and their contents: Task 3.
  - Reset and its grid rule: Tasks 1 and 3.
  - Search across sections, Folders and Badges: Tasks 2 and 4.
  - Highlight: Task 4.
  - Page-menu changes and folding in Advanced: Task 3.
  - Live preview: Task 5.
  - Goldens and docs: Task 6.
- **Deviation from the spec:** the spec says screens "read their row order from the index". The plan keeps the order in each screen, and the `everyIndexEntryHasItsRowOnItsScreen` test stops the index and screens from drifting apart. Same intent, less rewiring of the Folders and Badges screens.
- **Types:** `SettingsSection`, `SettingEntry`, `SETTINGS_INDEX`, `searchSettings`, `settingMatches`, `SettingsRoute`, `SettingsAccess`, `SettingsHost`, the `reset*Section` functions and `homeResetKeepsGrid` are used under the same names in every task.
