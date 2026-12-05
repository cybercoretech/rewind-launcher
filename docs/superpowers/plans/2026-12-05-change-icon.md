# Change Icon Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Long-press an app → Change icon picks its icon from its own icon, Rewind's glyphs or any installed pack; Reset icon undoes it.

**Architecture:** `RewindConfig.iconOverrides` stores references. `ThemedIcons` takes the overrides with each `select` and draws an app's override before the normal rule. `IconLoader.withOverride(o)` lets the picker draw candidates. `ChangeIconSheet` in the app module is the picker; HomeScreen opens it from the four menus.

**Tech Stack:** Kotlin 2.2.21, kotlinx.serialization 1.9.0, Compose, Robolectric sdk 35, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-05-change-icon-design.md`

## Global Constraints

- Untouched layouts save byte-for-byte as before (`@EncodeDefault(NEVER)` on the new list); `RewindJson` keeps `ignoreUnknownKeys = false`.
- Glyph names: `browser calculator calendar camera clock contacts devices files gallery health mail maps messages music notes phone recorder settings store wallet`.
- Under `IconChoice.System`, overrides draw unframed; otherwise framed like pack icons.
- Existing public signatures keep working (new parameters have defaults).
- Strings in `launcher_strings.xml` / `grid_strings.xml`. Commit footer: `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, blank line, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on debug and release.

## Review Focus

1. Pack uninstalled or drawable renamed → normal icon, no crash, choice kept — Task 2 `overrideFromAMissingPackFallsBack`.
2. Changing or resetting one app's icon must redraw it at once (cache) — Task 2 `changingOverridesRedrawsTheApp`.
3. Uninstalled app with an override: the entry stays harmless (validation passes, nothing drawn) — Task 1 `overrideForAMissingAppIsKept`.
4. Huge packs (thousands of names): search and grid stay responsive — Task 3 lazy grid; `searchFiltersByName`.
5. Picker opened for an app that disappears (uninstalled meanwhile) closes — Task 4 `changeIconClosesWhenTheAppGoes`.

---

### Task 1: Model

**Files:** Create `core/model/src/main/kotlin/net/cybercoretech/rewind/model/IconOverride.kt`; modify `Config.kt`; test `core/model/src/test/kotlin/net/cybercoretech/rewind/model/IconOverrideTest.kt`.

**Interfaces — Produces:**
- `const val ICON_OWN = "own"`, `const val ICON_REWIND = "rewind"`, `val REWIND_GLYPHS: List<String>` (the 20 names).
- `@Serializable data class IconOverride(val app: AppKey, val source: String, val name: String = "")`
- `RewindConfig.iconOverrides: List<IconOverride>` (EncodeDefault NEVER)
- `fun RewindConfig.setIconOverride(o: IconOverride): RewindConfig` (replaces the app's entry), `fun RewindConfig.resetIcon(app: AppKey): RewindConfig` (same instance when none), `fun RewindConfig.iconOverrideFor(app: AppKey): IconOverride?`
- validation messages: `"icon override for '<pkg>' is listed twice"`, `"icon override for '<pkg>' needs a name"`, `"icon override for '<pkg>' glyph '<n>' is not a Rewind glyph"`.

- [ ] **Step 1: Failing tests** — `emptyOverridesSaveAsBefore` (no `"iconOverrides"` in JSON, round-trips), `overridesRoundTrip`, `setReplacesAndResetRemoves` (set twice for one app → one entry; reset → gone; reset again → same instance), `badOverridesAreErrors` (duplicate app; pack without name; glyph `"rocket"`), `overrideForAMissingAppIsKept` (override for an app not on any page validates).
- [ ] **Step 2: Run** `./gradlew :core:model:test --tests '*IconOverrideTest'` — Expected: compile FAIL.
- [ ] **Step 3: Implement** the Interfaces.
- [ ] **Step 4: Run** `./gradlew :core:model:test` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: custom icons in the layout`

### Task 2: Drawing overrides

**Files:** modify `feature/theme/.../icons/ThemedIcons.kt`, `feature/pages/.../IconLoader.kt`, `app/.../ThemedIconLoader.kt`, `app/.../MainActivity.kt`, `core/apps/.../icons/IconPackRepository.kt`; test `ThemedIconsTest.kt`.

**Interfaces — Consumes:** Task 1. **Produces:**
- `ThemedIcons.select(pack, choice, overrides: Map<AppKey, IconOverride> = emptyMap())` — a change of overrides alone evicts and bumps `generation`.
- `ThemedIcons.render…`: override first — `own` → system icon (framed, or unframed under System); `rewind` → that glyph, framed; pack → `repo.drawable(source, name)` framed; null drawable → the normal rule. Previews use the same overrides.
- `ThemedIcons.custom(o: IconOverride, key: AppKey, sizePx: Int): ImageBitmap?` (uncached; for the picker).
- `IconLoader.withOverride(o: IconOverride): IconLoader = this` default; `ThemedIconLoader` implements it via `custom`.
- `IconPackRepository.iconNames(pack: String): List<String>` — distinct appfilter drawable names, sorted.
- MainActivity passes `ui.config.iconOverrides.associateBy { it.app }` to `select` (and the `remember` keys).

- [ ] **Step 1: Failing tests** — `overrideFromAPackIsDrawn` (Rewind selected; override p→pack "x" magenta → centre magenta), `overrideOutlastsASourceChange` (select System with same override → still magenta, unframed), `ownOverrideShowsTheAppsIconUnderAPack`, `glyphOverrideUsesThatGlyph`, `overrideFromAMissingPackFallsBack` (drawable null → equals no-override rendering), `changingOverridesRedrawsTheApp` (icon cached; select with new overrides → generation bumps and new pixels).
- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*ThemedIconsTest'` — Expected: compile FAIL.
- [ ] **Step 3: Implement** the Interfaces.
- [ ] **Step 4: Run** `./gradlew :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest :core:apps:testDebugUnitTest :app:compileDebugKotlin` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: draw each app's custom icon in every source`

### Task 3: The picker

**Files:** create `app/.../settings/ChangeIconSheet.kt`; strings; test `app/src/test/.../settings/ChangeIconSheetTest.kt`.

**Interfaces — Consumes:** Task 2 `withOverride`. **Produces:**
`ChangeIconSheet(app: AppEntry, current: IconOverride?, packs: List<IconPack>, iconNames: (String) -> List<String>, suggested: (String) -> String?, icons: IconLoader, onPick: (IconOverride) -> Unit, onReset: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier)`.
Tags: `change-icon`, `change-icon-close`, `change-icon-preview`, `ci-source-own`, `ci-source-rewind`, `ci-source-<pkg>`, `ci-search`, `ci-suggested`, `ci-icon-<name>`, `ci-reset` (only when `current != null`). Rewind source lists `REWIND_GLYPHS`; a pack lists `iconNames(pkg)` in a `LazyVerticalGrid`, Suggested first; search filters names containing the query (case-insensitive, `_` read as space). Back closes. Strings: `change_icon_title` "Change icon", `change_icon_own` "Own icon", `change_icon_search` "Search icons", `change_icon_suggested` "Suggested", `change_icon_reset` "Reset icon", `change_icon_none` "No icons match".

- [ ] **Step 1: Failing tests** — `ownIconPicks` (→ `IconOverride(key, "own")`), `rewindGlyphPicks` (source rewind → tap `ci-icon-camera` → `(key,"rewind","camera")`), `packShowsSuggestedFirst`, `searchFiltersByName` (names `brave_browser`, `camera`, `chrome`; query "brave b" → only `ci-icon-brave_browser`; "zzz" → "No icons match"), `resetOnlyWithACustomIcon`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*ChangeIconSheetTest'` — Expected: compile FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** same — Expected: PASS.
- [ ] **Step 5: Commit** `feat: change icon picker with search`

### Task 4: Menus and wiring

**Files:** modify `app/.../home/HomeScreen.kt`, `feature/pages/.../grid/GridEditEvent.kt`, `GridPage.kt`, strings; tests `HomeScreenTest.kt`, `GridEditTest.kt`.

**Interfaces — Consumes:** Tasks 1–3. **Produces:** `GridEditEvent.ChangeIcon(key: AppKey)` (toOp null) and `GridEditEvent.ResetIcon(key)` (→ `resetIcon`); GridPage takes `customIcons: Set<AppKey> = emptySet()` to show `menu-reset-icon`. Menu tags: `drawer-menu-icon`, `fav-menu-icon`, `dock-menu-icon`, `menu-change-icon`, and `…-reset-icon` twins. HomeScreen state `changeIconFor: AppKey?` (an overlay; closes if the app leaves `ui.apps`); picks go through `setIconOverride`.

- [ ] **Step 1: Failing tests** — HomeScreenTest `changeIconFromTheDockMenuSaves` (dock long-press → `dock-menu-icon` → `ci-source-rewind` → `ci-icon-phone` → config has the override), `resetIconFromTheDrawerMenu`, `changeIconClosesWhenTheAppGoes`; GridEditTest `gridMenuOffersChangeAndResetIcon`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*HomeScreenTest' :feature:pages:testDebugUnitTest --tests '*GridEditTest'` — Expected: FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest :feature:pages:testDebugUnitTest` — Expected: PASS.
- [ ] **Step 5: Commit** `feat: Change icon and Reset icon in every app menu`

### Task 5: Docs, CI, phone check, PR

- [ ] **Step 1:** Roborazzi golden `change-icon.png` → `docs/screenshots/icons/change-icon.png`; README "Change icon" under 🧩 Icons; `docs/device-checks.md` "## Change icon".
- [ ] **Step 2:** CI line + both gates — Expected: BUILD SUCCESSFUL, exit 0.
- [ ] **Step 3:** Ultra: back up config; give Brave a pack icon, then switch source to System and back (icon stays); Reset; confirm config identical to backup.
- [ ] **Step 4:** Commit `docs: change icon`; push `feat/change-icon`; open the PR (no merge).
