# Favourites icons Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** The List page shows each favourite's bare icon (no frame or tile) before its name, with a Settings → Layout switch, on by default.

**Architecture:** `ThemedIcons` learns a bare render beside its framed one (cached separately); `IconLoader.bare()` exposes it; `ListPage` draws `AppImage(key, 36.dp, icons.bare())` before each name when `RewindConfig.listIcons` is on.

**Tech Stack:** Kotlin 2.2.21, Compose, kotlinx.serialization, Robolectric sdk 35, Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-06-favourites-icons-design.md`

## Global Constraints

- minSdk 30; offline; no new permissions; privacy gates clean.
- Minimal touch; existing public signatures keep working (new parameters have defaults).
- Grid pages, dock, drawer and Modules keep framed icons.
- Rows keep tap, swipe action, long-press options, drag to reorder and preview lines; TalkBack reads the name only.
- `RewindConfig.listIcons: Boolean = true`.
- Repo never names the owner's installed apps.

## Review Focus

1. A bare icon and a framed icon of the same app and size are cached apart: switching between List and Grid never shows the wrong one.
2. A pack or icon-choice change bumps `generation` for bare icons too, so List rows redraw.
3. A row with icons on still reorders by drag and opens options on long-press release (the icon is not its own touch target).
4. Retro bare icons have transparent corners (no tile colour at pixel 0,0).
5. A config without `listIcons` (an old file or backup) loads with icons on.

---

### Task 1: Bare rendering in ThemedIcons and RetroIcons

**Files:**
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/icons/ThemedIcons.kt`, `RetroIcons.kt`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/icons/ThemedIconsTest.kt`, `RetroIconsTest.kt`

**Interfaces:**
- Produces: `ThemedIcons.icon(key: AppKey, sizePx: Int, bare: Boolean = false): ImageBitmap?`; `RetroIcons.art(era, glyph, size, bare: Boolean = false)`, `RetroIcons.treated(era, own, size, bare: Boolean = false)`.

- [ ] **Step 1: Failing tests** — ThemedIconsTest: `bareRewindIconHasNoFrame` (pixel at (1,1) transparent under Neon Grid, framed one isn't), `bareAndFramedAreCachedApart` (same key+size: `icon(k,s)` ≠ `icon(k,s,bare=true)` pixels, both repeat from cache), `bareSystemChoiceDrawsTheIconAsIs`, `bareCustomRewindGlyphHasNoFrame`, `selectBumpsGenerationAndDropsBareIcons`. RetroIconsTest: `bareArtHasTransparentCorners` (80s and 90s), `bareTreatedHasTransparentCorners`.
- [ ] **Step 2:** `./gradlew :feature:theme:testDebugUnitTest --tests '*ThemedIconsTest' --tests '*RetroIconsTest'` — Expected: compile failure (no `bare` parameter).
- [ ] **Step 3: Implement.** Cache key becomes `Triple(key, size, bare)` (same byte budget; `invalidate` matches on key). Bare paths: glyph → `drawGlyph` into the `GLYPH_INNER` inset rect of a plain bitmap (the existing unframed custom-glyph code); fallbackA mono/duotone → same inset, no `renderFramed`; External / own / System → `drawn`; retro → `compose(..., bare)` where a bare tile is 0 (transparent) for every border/face cell, the art and 90s shadow cells unchanged.
- [ ] **Step 4:** same command — Expected: PASS; then `./gradlew :feature:theme:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: bare icon rendering (no frame or tile)`.

### Task 2: IconLoader.bare()

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/IconLoader.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/ThemedIconLoader.kt`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/ThemedIconLoaderTest.kt`, `feature/pages/src/test/.../IconLoaderTest.kt` (create if missing)

**Interfaces:**
- Consumes: `ThemedIcons.icon(key, sizePx, bare)`.
- Produces: `IconLoader.bare(): IconLoader` — default returns a loader with this loader's `load` and `generation` and `drawsOwnTile = true`; `ThemedIconLoader.bare()` loads `icons.icon(key, px, bare = true)` with the same `generation`.

- [ ] **Step 1: Failing tests** — `defaultBareKeepsIconsAndDropsTheFaintTile`, `themedBareLoadsBareIcons`, `themedBareSharesGeneration`.
- [ ] **Step 2:** `./gradlew :feature:pages:testDebugUnitTest --tests '*IconLoaderTest' :app:testDebugUnitTest --tests '*ThemedIconLoaderTest'` — Expected: compile failure.
- [ ] **Step 3: Implement.**
- [ ] **Step 4:** same command — Expected: PASS.
- [ ] **Step 5: Commit** `feat: IconLoader.bare()`.

### Task 3: The setting, the row and the wiring

**Files:**
- Modify: `core/model/.../model/Config.kt`, `feature/pages/.../pages/list/ListPage.kt`, `app/.../home/HomeScreen.kt`, `app/.../settings/SettingsScreen.kt`, `app/src/main/res/values/` strings (`settings_list_icons` = "Favourites icons")
- Test: `ConfigTest`, `ListPageTest`, `SettingsScreenTest`, `HomeScreen`-level test that already covers List wiring

**Interfaces:**
- Consumes: `IconLoader.bare()`.
- Produces: `RewindConfig.listIcons: Boolean = true`; `ListPage(..., icons: IconLoader = IconLoader.None, showIcons: Boolean = false)`; row tag `row-icon` on the icon.

- [ ] **Step 1: Failing tests** — ConfigTest `oldFileLoadsWithListIconsOn`, `listIconsRoundTrips`; ListPageTest `rowShowsItsIconBeforeTheName` (`row-icon` exists, its left < name's left), `noIconWhenSwitchedOff`, `rowWithIconStillReordersByDrag`, `longPressReleaseStillOpensOptions`, `badgeSitsOnTheIconWhenIconsAreOn`, `talkBackReadsOnlyTheName` (merged text = label); SettingsScreenTest `favouritesIconsSwitchTogglesListIcons` (tag `settings-list-icons`); home test `listPageGetsIconsFromConfig`.
- [ ] **Step 2:** run those classes — Expected: compile failure.
- [ ] **Step 3: Implement.** Icon 36dp, 12dp gap, `clearAndSetSemantics {}` on the icon; with icons on the badge overlays the icon's top-end corner (`ROW_BADGE_HEIGHT`), with icons off it stays after the name. `SwitchRow(R.string.settings_list_icons, "settings-list-icons", config.listIcons)` in `LayoutSection`. HomeScreen passes `icons = icons, showIcons = config.listIcons`.
- [ ] **Step 4:** same command — Expected: PASS; then `./gradlew :core:model:test :feature:pages:testDebugUnitTest :app:testDebugUnitTest` — pre-existing List goldens will change (icons on by default, approved by the spec); any other failure: STOP.
- [ ] **Step 5: Commit** `feat: Favourites icons on the List page`.

### Task 4: Goldens, docs, CI, phone check, PR

**Files:**
- Modify: `app/src/test/.../screenshots/PackScreenshotTest.kt`, goldens, `README.md`, `docs/device-checks.md`, `CHANGELOG.md` (Unreleased)
- [ ] **Step 1:** Add `listRetro90` (Neon Grid, Retro 90s) and `listNoIcons` (Neon Grid, switch off) goldens; re-record with `./gradlew :app:recordRoborazziDebug --tests '*PackScreenshotTest'`; look at every changed image.
- [ ] **Step 2:** README: On the way marks Favourites icons done and renumbers; List page text mentions the icons and the switch. device-checks gains `## Favourites icons`. CHANGELOG gains `## Unreleased` with the item.
- [ ] **Step 3:** CI line + both privacy gates — Expected: BUILD SUCCESSFUL, clean.
- [ ] **Step 4:** S25: back up config, install, screenshot List page in the owner's pack, toggle the switch off and on via adb, restore config, confirm it matches the backup.
- [ ] **Step 5:** Commit `docs: Favourites icons`, push, open PR (no merge).
