# Rewind Launcher M0 + M1 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** A Rewind build the owner can set as the default home on the Galaxy S25 and use daily: mixed List and Grid pages, dock, drawer, search, inline notifications, onboarding, the Scanline app icon, all behind the privacy gate.

**Architecture:** Pure-Kotlin `:core:model` (config, pages, catalog, ops, search, alphabet index) and `:core:data` (atomic JSON store) are unit-tested on the JVM. `:core:apps` holds the Android adapters (LauncherApps catalog, launching, home role, notifications). `:feature:pages` renders the page host and the page types in Compose; `:app` wires it together. Foundations are vendored from Ghostdeck `main` at **34bb178**; every copied file starts with `// Vendored from Ghostdeck 34bb178:<path>` and is renamed into `net.cybercoretech.rewind.*`.

**Tech Stack:** Kotlin 2.2.21, AGP 9.4.1, Compose BOM 2025.10.00, kotlinx-serialization-json 1.9.0, coroutines 1.10.2, JUnit 4.13.2, Robolectric 4.16.1 (same versions as Ghostdeck).

**Spec:** `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md` (rev 3)

## Global Constraints

- `compileSdk 36`, `targetSdk 36`, `minSdk 30`, JVM 17, buildTools 36.0.0.
- applicationId `net.cybercoretech.rewind` (debug suffix `.debug`), package root `net.cybercoretech.rewind`.
- **No `android.permission.INTERNET`**, no Google Play Services, Firebase or proprietary dependencies; `tools/privacy-gate.sh` must pass on debug and release APKs and both runtime classpaths.
- **Never use AccessibilityService.** No Device Admin. No lock-screen gesture, no weather, no Nova import (spec rev 2 non-goals).
- No names, assets or layouts from Nova, Niagara or any real product; original work only.
- GPL-3.0-or-later. Vendored files keep the provenance header above.
- Portrait only in M0/M1 (`android:screenOrientation="portrait"` on the home activity, with `tools:ignore="DiscouragedApi,LockedOrientationActivity"` so CI lint passes).
- Config is one JSON document, `files/config.json`, schema `1`.
- Robolectric tests run with animations disabled (Ghostdeck lesson). Emulator runs are headless: `-no-window -gpu swiftshader_indirect`.
- Every commit message ends with the footer line `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code` followed by the `Co-Authored-By` trailer. Branch + PR per milestone; **M1 starts only after the M0 PR is merged** (no stacked PRs).

## Out of scope here (later milestones)

Theme engine, packs, fonts, icon packs and the Rewind icon pack (M2); widgets, widget board, Glance (M3); wallpapers, sounds, showcase page (M4); gesture remapping, hidden apps, backup/export (planned with M2, spec §8); screensavers, pet, Easter eggs (M5).

## Review Focus

1. **An app is uninstalled while it is a favourite, on a grid, in a folder and in the dock** → it disappears everywhere, nothing crashes, and folders left with one app become that app (Task 5 test `uninstallRemovesEverywhere`).
2. **Work profile paused or Private Space locked** → its apps vanish from lists, drawer and search, but their layout slots return untouched when unlocked (Task 5 test `unavailableProfileKeepsSlots`).
3. **Corrupt or newer-schema `config.json`** → the file is moved aside (never deleted), defaults load, and the user sees a one-line notice on next open (Task 4 tests + Task 13 test `corruptConfigShowsNotice`).
4. **App labels that don't start with A–Z** (digits, emoji, accented or non-Latin letters) → sorted with the locale collator; accented Latin letters go under their base letter, everything else under `#`; the scroller never shows an empty letter (Task 6 test `nonLatinLabelsGoToHash`).
5. **Removing the home page, removing the last page, or converting a full grid to a list and back** → the last page can't be removed, removing home moves home to the first page, and list↔grid conversion keeps every app in reading order (Task 5 tests).

---

## M0 (branch `feat/m0-scaffold`)

### Task 1: Gradle scaffold, app shell, HOME role, Scanline app icon

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/*`, `gradlew`, `gradlew.bat` (copy wrapper from Ghostdeck), `LICENSE` (GPL-3.0 text from Ghostdeck), `.gitignore`
- Create: `core/model/build.gradle.kts`, `core/data/build.gradle.kts`, `core/apps/build.gradle.kts`, `feature/pages/build.gradle.kts`, `app/build.gradle.kts`, `app/proguard-rules.pro`
- Create: `app/src/main/AndroidManifest.xml`, `app/src/main/kotlin/net/cybercoretech/rewind/MainActivity.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/RewindApp.kt`
- Create: `app/src/main/res/drawable/ic_launcher_background.xml`, `ic_launcher_foreground.xml`, `ic_launcher_monochrome.xml`, `app/src/main/res/mipmap-anydpi/ic_launcher.xml`, `ic_launcher_round.xml`, `design/icon/README.md`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/HomeIntentTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/LauncherIconTest.kt`

**Interfaces:**
- Produces: module paths `:app`, `:core:model`, `:core:data`, `:core:apps`, `:feature:pages`; `MainActivity` (exported, `HOME` + `DEFAULT` + `LAUNCHER` filters, `launchMode="singleTask"`, portrait).

- [ ] **Step 1:** Copy Ghostdeck's wrapper, root `build.gradle.kts` plugin versions, `settings.gradle.kts` (rootProject.name = "Rewind", the five modules above) and module build files; rename signing env vars to `REWIND_RELEASE_*` and version properties to `rewindVersionCode`/`rewindVersionName` (`1` / `0.0.1`). `:core:model`, `:core:data` = Kotlin JVM; `:core:apps`, `:feature:pages` = Android library (namespace `net.cybercoretech.rewind.apps` / `.pages`).
- [ ] **Step 2: Write failing tests**
  - `HomeIntentTest.homeIntentResolvesToMainActivity`: `Intent(ACTION_MAIN).addCategory(CATEGORY_HOME)` resolved by Robolectric's PackageManager → `MainActivity`.
  - `LauncherIconTest.adaptiveIconHasMonochromeLayer`: parse `mipmap-anydpi/ic_launcher.xml` as XML; assert it has `background`, `foreground` and `monochrome` children.
  - `LauncherIconTest.manifestHasNoInternet`: merged manifest permissions don't contain `android.permission.INTERNET`.
- [ ] **Step 3:** Run `./gradlew :app:testDebugUnitTest` → FAIL (classes/resources missing).
- [ ] **Step 4:** Implement `MainActivity` showing an empty black Compose surface; manifest with the comment `<!-- Privacy Charter: this APK must never declare android.permission.INTERNET. -->`. Build the icon as vector drawables from `design/icon/rewind-icon-preview.svg` on the 108×108 canvas: background `#040308`; foreground = the two chevron paths (`M54 36 L32 53 L54 70 Z`, `M77 36 L55 53 L77 70 Z`) with the diagonal gradient `#22e6ff` → `#9b6bff` → `#ff2bd6` and seven scanline gaps (1.1 high at y = 40, 44 … 64) cut out as path subtraction; the glow is approximated with a second, 20 % alpha, slightly larger copy of the chevrons (vector drawables have no blur). Monochrome = the chevrons only, solid white. `design/icon/README.md` records the colours and safe-zone check (chevrons span x 32–77, y 36–70, inside 21–87).
- [ ] **Step 5:** Run `./gradlew :app:testDebugUnitTest assembleDebug` → PASS. Render a check: `rsvg-convert` the preview next to a screenshot of the installed icon on the emulator (headless `adb exec-out screencap`), eyeball that they match.
- [ ] **Step 6:** Commit `build: scaffold Rewind modules, home activity and Scanline app icon`.

### Task 2: Privacy rails and CI

**Files:**
- Create (vendored): `tools/privacy-gate.sh`, `tools/trackers.txt`, `tools/update-trackers.sh`, `tools/tests/test-privacy-gate.sh`, `tools/tests/test-workflow.sh`
- Create: `PRIVACY.md`, `.github/workflows/android.yml`
- Test: the two `tools/tests/*.sh` scripts

**Interfaces:**
- Produces: `tools/privacy-gate.sh {perms|dex|deps|mapping|apk <path>|gradle [cfg]}` (exit 0 clean, 1 violation, 2 usage), CI job `check`.

- [ ] **Step 1:** Copy the files; replace "Ghostdeck" with "Rewind" in messages, keep behaviour identical. Drop Ghostdeck-only tests (`test-sync-themes.sh`, `test-charter-sync.sh`, `test-extraction-rules.sh`, `test-docs.sh`).
- [ ] **Step 2:** Run `bash tools/tests/test-privacy-gate.sh` → PASS (vendored tests carry over).
- [ ] **Step 3:** Write `.github/workflows/android.yml` from Ghostdeck's, minus the dropped self-tests; artifact name `rewind-debug`. `test-workflow.sh` asserts the workflow runs the gate on both APKs, the mapping and both classpaths.
- [ ] **Step 4:** Run `bash tools/tests/test-workflow.sh && ./gradlew assembleDebug assembleRelease && tools/privacy-gate.sh apk app/build/outputs/apk/debug/app-debug.apk` → all exit 0.
- [ ] **Step 5:** `PRIVACY.md`: the charter in five lines (no INTERNET, no trackers, no account, no analytics, packs only from files you pick).
- [ ] **Step 6:** Commit `ci: privacy gate, tracker scan and Android workflow`.

### Task 3: Core model: keys, catalog, Rewind config and pages

**Files:**
- Create (vendored): `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Keys.kt`, `.../catalog/AppEntry.kt`, `.../catalog/CatalogState.kt`, `.../theme/Contrast.kt`
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt`, `.../model/Pages.kt`, `.../model/DefaultConfig.kt`
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/ConfigTest.kt` (+ vendored `CatalogStateTest.kt`, `ContrastTest.kt`)

**Interfaces:**
- Produces:
  - `data class AppKey(packageName: String, className: String, userSerial: Long)`; `object ItemIds { fun new(): String }`
  - `AppEntry`, `ProfileKind`, `CatalogEvent` (Snapshot, PackageUpserted, PackageRemoved, PackagesUnavailable, ProfileAvailability), `interface AppCatalog { val events: Flow<CatalogEvent> }`, `CatalogState.reduce(event)`, `CatalogState.visibleApps(locale)` — unchanged from Ghostdeck.
  - `@Serializable data class RewindConfig(val schema: Int = 1, val pages: List<Page>, val homePageId: String, val dock: List<AppKey> = emptyList(), val drawerStyle: DrawerStyle = DrawerStyle.LIST, val favouritesLimit: Int = 12)`
  - `@Serializable data class Page(val id: String, val content: PageContent, val showDock: Boolean = true)`
  - `@Serializable sealed interface PageContent` with `ListContent(val favourites: List<AppKey>)` and `GridContent(val columns: Int = 5, val rows: Int = 6, val items: List<GridItem>)` (Widget board and Showcase arrive in M3/M4).
  - `@Serializable sealed interface GridItem { val id: String; val cell: Cell }` with `AppItem(id, cell, key: AppKey)` and `FolderItem(id, cell, title: String, apps: List<AppKey>)`; `@Serializable data class Cell(val x: Int, val y: Int, val w: Int = 2, val h: Int = 2)` in **half-cells** (SUB = 2, as Ghostdeck §6.1).
  - `enum class DrawerStyle { LIST, GRID }`
  - `val RewindJson: Json` (ignoreUnknownKeys = false, classDiscriminator = "type", encodeDefaults = true)
  - `fun RewindConfig.validationError(): String?` — null when valid.
  - `fun defaultConfig(defaults: List<AppKey>): RewindConfig` — page 1 List (home) with the first `favouritesLimit` defaults, page 2 empty Grid, dock = first 5 defaults.

- [ ] **Step 1:** Vendor the four files + their Ghostdeck tests; run `./gradlew :core:model:test` → PASS.
- [ ] **Step 2: Write failing tests** in `ConfigTest`:
  - `roundTripsThroughJson`: a config with one List and one Grid page (an AppItem and a FolderItem) encodes and decodes to an equal value.
  - `validationRejects`: each returns non-null — no pages; `homePageId` not among page ids; duplicate page ids; grid item outside `columns*2 × rows*2`; two overlapping grid items; folder with fewer than 2 apps; `favouritesLimit` outside 1..30; `schema != 1`.
  - `defaultConfigIsValid`: `defaultConfig(List(20) { key(it) })` has 2 pages, home = page 1, 12 favourites, dock of 5, `validationError() == null`.
- [ ] **Step 3:** Run `./gradlew :core:model:test --tests '*ConfigTest*'` → FAIL.
- [ ] **Step 4:** Implement `Config.kt`, `Pages.kt`, `DefaultConfig.kt`.
- [ ] **Step 5:** Run the tests → PASS.
- [ ] **Step 6:** Commit `feat(model): Rewind config with list and grid pages`.

### Task 4: Config store

**Files:**
- Create (vendored): `core/data/src/main/kotlin/net/cybercoretech/rewind/data/ConfigStore.kt`
- Test (vendored + adapted): `core/data/src/test/kotlin/net/cybercoretech/rewind/data/ConfigStoreTest.kt`

**Interfaces:**
- Consumes: `RewindConfig`, `RewindJson`, `validationError()` (Task 3).
- Produces: `sealed interface LoadResult { Loaded(config) ; Missing ; Corrupt(movedTo: File?, reason: String) ; Unreadable(reason: String) }`; `class ConfigStore(dir: File, clock: () -> Long = System::currentTimeMillis) { val file: File; fun load(): LoadResult; fun save(config: RewindConfig) }` — same contract as Ghostdeck: atomic tmp + fsync + rename; corrupt files moved to `config.corrupt-<stamp>.json`, never deleted.

- [ ] **Step 1:** Vendor and rename types (`GhostdeckConfig` → `RewindConfig`).
- [ ] **Step 2:** Adapt the tests; they must include `newerSchemaIsMovedAside` (`"schema": 2` → `Corrupt`, original file renamed), `invalidJsonIsMovedAside`, `missingFileIsMissing`, `saveIsAtomic` (no `.tmp` left behind; a failing write leaves the old file intact).
- [ ] **Step 3:** Run `./gradlew :core:data:test` → PASS.
- [ ] **Step 4:** Commit `feat(data): atomic config store`.

### Task 5: Page and layout operations + catalog reconcile

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/PageOps.kt`, `.../model/GridOps.kt`, `.../catalog/Reconcile.kt` (adapted from Ghostdeck's)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/PageOpsTest.kt`, `GridOpsTest.kt`, `.../catalog/ReconcileTest.kt`

**Interfaces:**
- Consumes: Task 3 types.
- Produces (all pure, returning a new `RewindConfig`; invalid operations return the input unchanged):
  - `addPage(type: PageType, after: String?)`, `removePage(id)`, `movePage(id, toIndex)`, `setHome(id)`, `convertPage(id, to: PageType)`, `setShowDock(id, show)`; `enum class PageType { LIST, GRID }`
  - `addFavourite(pageId, key)`, `removeFavourite(pageId, key)`, `moveFavourite(pageId, from, to)` (respects `favouritesLimit`)
  - `placeApp(pageId, key, cell)`, `moveItem(pageId, itemId, cell)`, `removeItem(pageId, itemId)`, `makeFolder(pageId, dragItemId, targetItemId)`, `removeFromFolder(pageId, folderId, key)`, `firstFreeCell(content: GridContent, w: Int = 2, h: Int = 2): Cell?`
  - `setDock(keys)` (max 5)
  - `RewindConfig.reconcile(event: CatalogEvent, state: CatalogState): RewindConfig`

- [ ] **Step 1: Write failing tests**
  - `PageOpsTest.cannotRemoveLastPage`, `removingHomeMovesHomeToFirst`, `moveKeepsHome`.
  - `PageOpsTest.listToGridKeepsOrder`: 7 favourites → grid items fill reading order from (0,0) in 2×2 cells across 5 columns; `gridToListKeepsReadingOrder`: grid sorted by (y, x), folders flattened in place; converting a list with more apps than grid cells keeps the overflow in a final folder titled `"More"`.
  - `PageOpsTest.favouritesRespectLimit`: adding a 13th with limit 12 is a no-op.
  - `GridOpsTest.moveOntoOccupiedIsNoop`, `firstFreeCellNullWhenFull`, `makeFolderMergesTwoApps`, `folderOfOneBecomesApp`.
  - `ReconcileTest.uninstallRemovesEverywhere`: `PackageRemoved` deletes the key from favourites, grid, folders (a 2-app folder becomes an AppItem in the same cell) and dock.
  - `ReconcileTest.unavailableProfileKeepsSlots`: `ProfileAvailability(serial, false)` changes nothing in the config; `visibleApps` hides that profile.
  - `ReconcileTest.componentRenameFollowsPackage` (Ghostdeck `resolveStale` behaviour: same package and user, new class → key updated).
- [ ] **Step 2:** Run `./gradlew :core:model:test` → the new tests FAIL.
- [ ] **Step 3:** Implement the three files.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(model): page, grid and dock operations with catalog reconcile`.

### Task 6: Android adapters, alphabet index and search

**Files:**
- Create (vendored): `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/AndroidAppCatalog.kt`, `AppLauncher.kt`, `HomeRole.kt`, `DefaultApps.kt`, `SystemBars.kt`
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/search/AlphabetIndex.kt`, `.../search/AppSearch.kt`
- Test: vendored adapter tests under `core/apps/src/test/...`; `core/model/src/test/kotlin/net/cybercoretech/rewind/search/AlphabetIndexTest.kt`, `AppSearchTest.kt`

**Interfaces:**
- Produces:
  - `AndroidAppCatalog(context): AppCatalog`, `interface AppLauncher { launch(key, bounds); appInfo(key); uninstall(key); shortcuts(key) }` + `AndroidAppLauncher`, `HomeRole(activity) { isHeld(); request(launcher) }`, `fun interface DefaultAppsResolver { fun resolve(): List<AppKey> }` + Android impl — as in Ghostdeck (drop `launchShortcut` and `ShortcutItem`; shortcuts list stays for the long-press menu).
  - `data class Section(val letter: Char, val apps: List<AppEntry>)`; `object AlphabetIndex { fun build(apps: List<AppEntry>, locale: Locale): List<Section> }` — letter = first char of the label, accent-stripped (`Normalizer` NFD, drop marks) and upper-cased; anything not `A..Z` → `'#'`; `'#'` section first; sections never empty.
  - `fun waveOffset(index: Int, touchIndex: Float, amplitude: Float, radius: Float): Float` = `amplitude * exp(-((index - touchIndex)^2) / (2 * radius^2))`.
  - `object AppSearch { fun rank(query: String, apps: List<AppEntry>, locale: Locale): List<AppEntry> }` — tiers: label prefix > word-start > substring > fuzzy (Damerau–Levenshtein ≤ 1, only when the query has ≥ 4 chars); ties by collator order; blank query → empty list.

- [ ] **Step 1:** Vendor the adapters with their Robolectric tests; `./gradlew :core:apps:testDebugUnitTest` → PASS.
- [ ] **Step 2: Write failing tests**
  - `AlphabetIndexTest.groupsByFirstLetter`, `accentsGoToBaseLetter` ("Élan" → E), `nonLatinLabelsGoToHash` ("Яндекс", "1Password", "😀Fun" → `#`), `noEmptySections`, `hashSectionFirst`.
  - `AlphabetIndexTest.waveIsPeakAtTouch`: `waveOffset(5, 5f, 24f, 2f) == 24f`; `waveOffset(9, 5f, 24f, 2f) < 3f`.
  - `AppSearchTest.prefixBeatsSubstring` ("ca": Camera before "Vacation"), `wordStartCounts` ("store" finds "Play Store"), `typoFound` ("gmial" finds "Gmail"), `shortQueryNoFuzzy` ("gnai", 4 chars, finds "Gmail"; "gna", 3 chars, returns nothing), `blankQueryEmpty`.
- [ ] **Step 3:** Run `./gradlew :core:model:test` → FAIL; implement `AlphabetIndex.kt`, `AppSearch.kt`; run → PASS.
- [ ] **Step 4:** Commit `feat(apps): vendored Android adapters, alphabet index and app search`.
- [ ] **Step 5:** Update `README.md` (status: M0) and `AGENT_HANDOFF.md`; push `feat/m0-scaffold`, open the M0 PR, check CI is green. **Stop here until the owner merges.**

---

## M1 (branch `feat/m1-home`, cut from `main` after M0 merges)

### Task 7: Home view model and page host

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeViewModel.kt`, `HomeUiState.kt`; `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/PageHost.kt`, `PageIndicator.kt`, `Dock.kt`, `AppIcon.kt` (vendored from Ghostdeck, Spectral styling removed: plain system icon in a rounded tile)
- Modify: `MainActivity.kt`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeViewModelTest.kt`, `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/PageHostTest.kt`

**Interfaces:**
- Consumes: `ConfigStore`, `AppCatalog`, `CatalogState`, ops from Task 5, `DefaultAppsResolver`.
- Produces: `data class HomeUiState(val config: RewindConfig, val apps: Map<AppKey, AppEntry>, val visible: List<AppEntry>, val notice: String?)`; `HomeViewModel(store, catalog, defaults, launcher) { val state: StateFlow<HomeUiState>; fun apply(op: (RewindConfig) -> RewindConfig); fun launch(key: AppKey, bounds: Rect?); fun dismissNotice() }` — every `apply` saves through the store. `@Composable fun PageHost(state: HomeUiState, pageContent: @Composable (Page) -> Unit)` — `HorizontalPager` starting at the home page, dock below when `page.showDock`, `PageIndicator` above the dock.

- [ ] **Step 1: Write failing tests**
  - `HomeViewModelTest.missingConfigCreatesDefault` (store returns `Missing` → `defaultConfig(defaults)` saved), `corruptConfigShowsNotice` (`Corrupt` → defaults + `notice` = "Your layout file couldn't be read, so Rewind started fresh. The old file was kept."), `catalogEventsReconcile` (a `PackageRemoved` reaches the saved config).
  - `PageHostTest.startsOnHomePage` (home = page 2 → pager's current page is 1), `dockHiddenWhenPageHidesIt`.
- [ ] **Step 2:** Run `./gradlew :app:testDebugUnitTest :feature:pages:testDebugUnitTest` → FAIL.
- [ ] **Step 3:** Implement; show `notice` as a dismissible line at the top of the home page.
- [ ] **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(home): view model and page host with dock and indicator`.

### Task 8: List page with the wave scroller

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/list/ListPage.kt`, `ListHeader.kt`, `WaveScroller.kt`, `LetterPopup.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/list/ListPageTest.kt`

**Interfaces:**
- Consumes: `ListContent`, `AlphabetIndex.build`, `waveOffset`, `HomeViewModel.launch`.
- Produces: `@Composable fun ListPage(content: ListContent, apps: Map<AppKey, AppEntry>, visible: List<AppEntry>, previews: Map<String, NotificationPreview>, onLaunch: (AppKey, Rect?) -> Unit, onSwipeAction: (AppKey, SwipeDir) -> Unit)`; `enum class SwipeDir { LEFT, RIGHT }`.

Behaviour (spec §5, §5.3): header with time and date; favourites as large text rows (no icons by default, matching the Niagara feel; icons are a later setting); the scroller sits on the right edge (left-handed setting in Task 12) and lists the letters of the current sections. While dragging: letters shift left by `waveOffset(i, touch, 24.dp, 2.5)`, a `HapticFeedbackType.SegmentTick` fires on each letter change, and `LetterPopup` shows that letter's apps next to the thumb; lifting on an app launches it, lifting elsewhere closes the popup. Swiping a favourite row left or right calls `onSwipeAction` (actions themselves are configured later; M1 maps RIGHT → app info, LEFT → none).

- [ ] **Step 1: Write failing tests** (Robolectric Compose, animations off): `showsFavouritesInOrder`, `hiddenProfileAppsNotShown`, `scrollerShowsOnlyNonEmptyLetters`, `dragToLetterShowsItsApps` (drag to "C" → popup lists Calendar, Camera), `liftOnAppLaunches` (onLaunch called with Camera's key), `previewShownUnderApp` (preview text for Messages appears under its row).
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(pages): Niagara-style list page with wave scroller`.

### Task 9: Inline notification previews

**Files:**
- Create: `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/notifications/NotificationPreviews.kt`, `PreviewListenerService.kt` (adapted from Ghostdeck's `BadgeListenerService`)
- Modify: `app/src/main/AndroidManifest.xml` (service with `BIND_NOTIFICATION_LISTENER_SERVICE`)
- Test: `core/apps/src/test/kotlin/net/cybercoretech/rewind/apps/notifications/NotificationPreviewsTest.kt`

**Interfaces:**
- Produces: `data class PreviewSource(val sbnKey: String, val packageName: String, val userSerial: Long, val title: String, val text: String, val postedAt: Long, val isOngoing: Boolean, val isGroupSummary: Boolean, val canShowBadge: Boolean)`; `data class NotificationPreview(val sbnKey: String, val title: String, val text: String, val count: Int)`; `object NotificationPreviews { val previews: StateFlow<Map<String, NotificationPreview>>; fun key(pkg: String, userSerial: Long): String; fun recompute(active: List<PreviewSource>); fun open(sbnKey: String); fun dismiss(sbnKey: String) }`.

- [ ] **Step 1: Write failing tests:** `latestNonOngoingWins` (ongoing and group-summary notifications ignored; newest `postedAt` per app is shown; `count` = number of eligible ones), `respectsCanShowBadge`, `emptyWhenListenerDisconnected`.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement; `open` sends the notification's `contentIntent` (with `ActivityOptions` allowing background activity start where required on API 34+), `dismiss` calls `cancelNotification(key)`. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(apps): inline notification previews`.

### Task 10: Grid page: render, launch, folders

**Files:**
- Create (vendored + adapted): `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` (from `PageGrid.kt`), `FolderSheet.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/GridPageTest.kt`

**Interfaces:**
- Consumes: `GridContent`, `Cell` (half-cells), `AppIcon`.
- Produces: `@Composable fun GridPage(content: GridContent, apps: Map<AppKey, AppEntry>, editing: Boolean, onLaunch: (AppKey, Rect?) -> Unit, onOpenFolder: (String) -> Unit, onEditEvent: (GridEditEvent) -> Unit)`; `sealed interface GridEditEvent { Move(itemId, cell); Remove(itemId); MakeFolder(dragId, targetId); LongPressEmpty }`.

- [ ] **Step 1: Write failing tests:** `itemsDrawnAtTheirCells` (bounds of an item at Cell(4,2,2,2) on a 5×6 grid match the computed rect), `labelsHiddenWhenSetToOff` (uses a `showLabels` parameter, default true), `tapLaunches`, `folderOpensSheet`, `unavailableAppsHiddenSlotKept`.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(pages): Nova-style grid page with folders`.

### Task 11: Grid editing and adding apps

**Files:**
- Create (vendored + adapted): `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/edit/DropGeometry.kt`, `EditGestures.kt`, `EditOverlay.kt`, `ItemMenu.kt`, `AppPickerSheet.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/edit/DropGeometryTest.kt`, `GridEditTest.kt`

**Interfaces:**
- Consumes: `GridEditEvent`, `firstFreeCell`, Task 5 ops.
- Produces: `object DropGeometry { fun cellAt(offset: Offset, pageSize: IntSize, columns: Int, rows: Int, w: Int, h: Int): Cell }` (snaps to half-cells, clamped inside the grid).

- [ ] **Step 1: Write failing tests:** `DropGeometryTest.snapsToHalfCells`, `clampsAtEdges`; `GridEditTest.dragMovesItem`, `dropOnAppMakesFolder`, `menuRemove`, `addFromPickerUsesFirstFreeCell`, `pickerSaysFullWhenNoRoom` (snackbar "This page is full").
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(pages): grid editing, folders and app picker`.

### Task 12: Drawer, search and page edit mode

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/drawer/AppDrawer.kt`, `SearchField.kt`; `app/src/main/kotlin/net/cybercoretech/rewind/home/PageEditSheet.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/settings/SettingsScreen.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/drawer/AppDrawerTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/home/PageEditSheetTest.kt`

**Interfaces:**
- Consumes: `AppSearch.rank`, `AlphabetIndex`, `WaveScroller` (Task 8), `DrawerStyle`, Task 5 page ops.
- Produces: `@Composable fun AppDrawer(visible: List<AppEntry>, style: DrawerStyle, onLaunch, onLongPress: (AppKey) -> Unit)`; settings keys added to `RewindConfig` in this task: `scrollerSide: Side = Side.RIGHT` (`enum class Side { LEFT, RIGHT }`), `showGridLabels: Boolean = true` — update Task 3's tests for the new defaults.

Behaviour: swipe up anywhere on a page opens the drawer (list style uses the wave scroller; grid style is a 5-column grid); swipe down opens the drawer with the search field focused; typing filters with `AppSearch.rank`; Enter launches the first result. Long-press empty space on any page opens `PageEditSheet`: change page type (List/Grid, via `convertPage`), add page, remove page (disabled on the last page), make home, show/hide dock, wallpaper (system picker intent), settings.

- [ ] **Step 1: Write failing tests:** `AppDrawerTest.listStyleIsAlphabetical`, `gridStyleShowsGrid`, `searchFiltersAndEnterLaunchesFirst`, `noResultsShowsMessage` ("No apps match"); `PageEditSheetTest.removeDisabledOnLastPage`, `convertCallsConvertPage`, `makeHomeSetsHome`.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(home): drawer, search, page edit sheet and settings`.

### Task 13: Onboarding

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/onboarding/OnboardingScreen.kt` (adapted from Ghostdeck's)
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/onboarding/OnboardingTest.kt`

**Interfaces:**
- Consumes: `HomeRole`, notification listener settings intent `Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS`.
- Produces: `RewindConfig.onboarded: Boolean = false` (update Task 3 tests).

Three steps, each skippable: (1) "Make Rewind your home screen" → `HomeRole.request`; (2) "Show notifications under your apps" → listener settings, with the sentence "Rewind reads notifications only to show them on your home screen. Nothing leaves your phone."; (3) "You're set" → shows that page 1 is the list and page 2 the grid. Dock and favourites come from `DefaultAppsResolver` (default phone, messages, browser, camera, gallery, settings…). *Deviation from spec §5.2 ("most used apps"): usage stats need a special permission; defaults by role need none.*

- [ ] **Step 1: Write failing tests:** `showsUntilOnboarded`, `skipAllStillFinishes`, `homeRoleStepHiddenWhenHeld`.
- [ ] **Step 2:** Run → FAIL. **Step 3:** Implement. **Step 4:** Run → PASS.
- [ ] **Step 5:** Commit `feat(onboarding): home role and notification access`.

### Task 14: Emulator smoke test, S25 checklist, docs, PR

**Files:**
- Create: `docs/device-checks.md`
- Modify: `README.md`, `AGENT_HANDOFF.md`, spec §11 status line

- [ ] **Step 1:** Run the full suite: `./gradlew assembleDebug testDebugUnitTest lint assembleRelease` → BUILD SUCCESSFUL; `tools/privacy-gate.sh apk` on both APKs → exit 0.
- [ ] **Step 2:** Headless emulator (API 36 and API 30, `-no-window -gpu swiftshader_indirect`): install, set as home via `adb shell cmd role add-role-holder android.app.role.HOME net.cybercoretech.rewind.debug`, then screenshot: list page, scroller mid-drag, grid page, drawer, search, edit sheet. Uninstall an app that's a favourite and on the grid; confirm it vanishes (Review Focus 1).
- [ ] **Step 3:** `docs/device-checks.md`: the spec §10 checklist as checkboxes for the owner's S25 (gesture nav + recents, notification access, Secure Folder/Private Space, Good Lock, battery exemption, 120 Hz scroller smoothness).
- [ ] **Step 4:** README status → M1 with screenshots; handoff → next = M2 plan; Wiki page and vault note per the documentation rule.
- [ ] **Step 5:** Commit `docs: M1 device checklist, screenshots and handoff`, push `feat/m1-home`, open the M1 PR, check CI.
