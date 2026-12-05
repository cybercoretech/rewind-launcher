# Icon Chooser Previews Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every row of Settings → Icons shows 5 of the owner's apps drawn in that option.

**Architecture:** `ThemedIcons` gains an uncached `preview(choice, key, sizePx)` that renders with the current theme pack and the given choice. `IconLoader.preview(choice)` exposes it to Compose (default `None`; `ThemedIconLoader` implements it). `IconChooser` draws a preview row per option from `previewApps(config, visible)`.

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, Robolectric (sdk 35), Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-04-icon-chooser-previews-design.md`

## Global Constraints

- Previews never change the selected choice, the icon cache, or `generation`.
- Same apps in every row: dock first, then the home page (List favourites; Grid apps, then folder apps), hidden skipped, no repeats, at most 5.
- Existing `IconChooser` parameters and behaviour unchanged; new parameters have defaults.
- Every new string in `launcher_strings.xml`. Commit footer: `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, blank line, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. A preview for an installed pack that fails to load (bad or uninstalled package) falls back like the home screen does (Rewind rendering), never crashes — Task 1 `previewOfABrokenPackFallsBack`.
2. Previews while the chooser is open must not evict or replace home-screen icons — Task 1 `previewLeavesCacheAndSelectionAlone`.
3. Home page that is a List page vs a Grid page with folders — Task 2 `previewAppsFromAGridHome`, `previewAppsFromAListHome`.
4. A dock or home app that is hidden or uninstalled is skipped — Task 2 `previewAppsSkipHiddenAndRepeats`.
5. No apps at all (fresh install) → rows show no preview icons and still pick — Task 2 `rowsWithoutAppsStillPick`.

---

### Task 1: Preview rendering

**Files:**
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/icons/ThemedIcons.kt`, `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/IconLoader.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/ThemedIconLoader.kt`
- Test: `feature/theme/src/test/kotlin/.../icons/ThemedIconsTest.kt`

**Interfaces:**
- Produces:
  - `fun ThemedIcons.preview(choice: IconChoice, key: AppKey, sizePx: Int): ImageBitmap?` — a fresh `Selection(selection.pack, choice, selection.roles, <pack filter for choice>)`, `render(...)`, nothing cached.
  - `IconLoader`: `fun preview(choice: IconChoice): IconLoader = None`.
  - `ThemedIconLoader.preview(choice)` → `object : IconLoader { load = icons.preview(choice, key, px); generation = icons.generation; drawsOwnTile = choice != IconChoice.System }`.

- [ ] **Step 1: Failing tests** (reuse the file's `icons(...)` helper and SENTINEL drawables)

```kotlin
@Test fun previewRendersTheGivenChoice()            // selected Rewind; preview(System, k, 32) pixels == icon() after select(System)
@Test fun previewLeavesCacheAndSelectionAlone()     // icon(k) once; preview(System, k); generation unchanged; second icon(k) returns the same cached instance
@Test fun previewOfABrokenPackFallsBack()           // External("missing.pack") with a repo whose load throws: preview == Rewind rendering, no exception
```

- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*ThemedIconsTest'` — Expected: compile FAIL (no `preview`).
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: draw icon previews in any choice without switching`

### Task 2: Chooser preview rows and wiring

**Files:**
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/IconChooser.kt`, `app/.../home/HomeScreen.kt`
- Test: `app/src/test/kotlin/.../settings/IconChooserTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Consumes: Task 1 `IconLoader.preview`.
- Produces:
  - `internal fun previewApps(config: RewindConfig, visible: Set<AppKey>, max: Int = 5): List<AppKey>`
  - `IconChooser(..., previewApps: List<AppKey> = emptyList(), icons: IconLoader = IconLoader.None)`; each row's preview strip tagged `<rowTag>-preview`, one `AppImage(key, 40.dp, icons.preview(choice))` per app; the strip is inside the selectable row and hidden from TalkBack (`clearAndSetSemantics {}` on the strip).
  - HomeScreen passes `previewApps(config, ui.apps.keys)` and `icons`.

- [ ] **Step 1: Failing tests**

```kotlin
// IconChooserTest
@Test fun everyRowShowsTheSameApps()   // previewApps = 3 keys, a recording IconLoader whose preview(c) records c: icons-rewind-preview, icons-system-preview, icons-pack-<p>-preview each exist; recorded choices == {Rewind, System, External(p)}
@Test fun rowsWithoutAppsStillPick()   // previewApps empty: clicking icons-system calls onPick(System)
// unit tests in the same file (pure function)
@Test fun previewAppsFromAGridHome()   // dock [d1, d2]; home grid AppItem a1, FolderItem(f1, f2), AppItem a2 → [d1, d2, a1, a2, f1]
@Test fun previewAppsFromAListHome()   // dock [d1]; home List favourites [l1, l2] → [d1, l1, l2]
@Test fun previewAppsSkipHiddenAndRepeats() // dock [d1, h]; home has d1 again and h hidden → h and the repeat dropped
// HomeScreenTest
@Test fun iconChooserShowsPreviews()   // open Settings → Icons: icons-rewind-preview exists with the dock apps' count of children
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*IconChooserTest' --tests '*HomeScreenTest'` — Expected: compile FAIL, then new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: icon chooser shows each option on your own apps`

### Task 3: Docs, CI, phone check, PR

- [ ] **Step 1:** If README describes Settings → Icons, add one line about previews; add `## Icon chooser previews` to `docs/device-checks.md` (each row shows the same 5 apps; packs draw their icons; uncovered apps framed; picking a row changes home icons; home icons unchanged while browsing).
- [ ] **Step 2:** CI line + both privacy gates. Expected: BUILD SUCCESSFUL, gates exit 0.
- [ ] **Step 3:** Ultra (`R5CY8449KZF`): back up config; open Settings → Icons; screenshot the previews; close without picking; confirm config identical to the backup.
- [ ] **Step 4:** Commit `docs: icon chooser previews`; push `feat/icon-chooser`; open the PR (no merge).
