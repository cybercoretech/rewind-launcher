# Rewind Launcher M2 Implementation Plan: themes, icons, reordering

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Picking a theme pack changes the whole look of Rewind (colours, fonts, surfaces, page motion, scroller, indicator, icons). M2 ships Plain plus three retro packs (Phosphor, Neon Grid, Beveled), the Rewind icon pack v1 with an icon frame for every other app, support for third-party icon packs, and the reordering M1 deferred: favourites, the dock, and pages.

**Architecture:**
- **`:core:model`** holds the pure pack schema and its validation. The contrast rules from spec §6.4 are checked here, and the scrim each pack needs is computed from them.
- **`:feature:theme`** (new module, spec §4.1) holds:
  - the pack assets and bundled fonts;
  - a Compose `RewindTheme` that provides the tokens;
  - the surface and panel modifiers;
  - the icon renderer: the Rewind glyphs, icon frames, a cache, and a source switch between Rewind, System and an external pack.
- **`:core:apps`** gains the vendored third-party icon-pack reader and a role resolver that maps glyphs to the phone's default apps.
- **`:feature:pages`** and **`:app`** stop hard-coding colours. They read `RewindTheme.current` instead, which defaults to Plain so every M1 test keeps passing unwrapped.

**Tech Stack:** as M1: Kotlin 2.2.21, AGP 9.4.1, Compose BOM 2025.10.00, kotlinx-serialization-json 1.9.0, JUnit 4.13.2, Robolectric 4.16.1. New, test only: Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md` (rev 3): §5.1, §5.3, §6.1–6.5, §8 (icon packs), §9 (fonts, icon frame generator), §11 M2 row, §12.

## Global Constraints

- **Unchanged from M1:**
  - `compileSdk 36`, `targetSdk 36`, `minSdk 30`, JVM 17, buildTools 36.0.0.
  - CI line `./gradlew assembleDebug testDebugUnitTest lint assembleRelease`, with lint warnings as errors.
  - The privacy gate passes on both APKs, the R8 mapping and both runtime classpaths.
- **No `android.permission.INTERNET`**, no network code, no Google Play Services. Fonts are downloaded once at development time and committed. The build never fetches them.
- **Original assets only.** Every font, glyph and pack is listed in `ASSETS.md` at the repo root, with its source and licence.
  - Glyphs are drawn for Rewind. Nothing is copied from Material Symbols, other icon packs, Nova, Niagara or any real product.
  - Pack names and styles are era-inspired. None recreates a real OS or device.
- **Vendored files.** Files copied from Ghostdeck `main` at **34bb178** start with `// Vendored from Ghostdeck 34bb178:<path>` (plus `// Adapted: …` when they are changed).
- **Contrast (§6.4).** A pack is valid only if all of these hold:
  - Over pure white and pure black at the pack's scrim: body text and muted text are ≥ 4.5:1, and the accent is ≥ 3:1.
  - On the opaque `surface`: `surfaceText` is ≥ 4.5:1, and so is `surfaceText` at 75 % opacity.
  - For packs with the `bevel` panel: `text` on `accentAlt` (the title bar) is ≥ 4.5:1.
  - An invalid pack is never applied, even partly. Plain applies instead, with a notice.
- **Scrim.** The scrim alpha is the lowest value in 0.60–0.95 (0.01 steps) that meets the over-wallpaper rules above. The 0.60 floor is M1's ruling R15.
- **No idle animation (§3 anti-goals).** Effects are drawn statically. The only timed motion is the Phosphor cursor: it blinks 3 times (500 ms on, 500 ms off) when its page becomes current, then stays solid.
- **No AGSL in M2.** Shaders come with the M4 live wallpapers.
- **Reduced motion (§6.4)** is on when the in-app toggle is set or the system animator scale is 0. It means:
  - page transition `slide`;
  - scroller `block`;
  - no cursor blink.
- **Plain font (§6.4).** The plain-font toggle swaps both pack fonts for `FontFamily.Default` and keeps everything else in the pack.
- **Config.** `config.json` stays schema 1. New fields carry defaults, so M1 files still decode. Defaults:
  - `packId = "neon-grid"`
  - `iconChoice = "rewind"`
  - `reducedMotion = false`
  - `plainFont = false`
- **Branch and commits.**
  - Branch `feat/m2-themes` off `main` at 077f0cb. One PR. The controller pushes.
  - Every commit ends with `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, then the `Co-Authored-By` trailer.
- **Robolectric tests** run with animations disabled. Emulator runs are headless (`-no-window -gpu swiftshader_indirect`) on the throwaway AVD `Rewind_Smoke_API_36`. Never touch `Blackbox_API_36`.

## Out of scope here

- **M3:** widget skins.
- **M4:** sounds, haptic patterns per pack, wallpapers, live wallpapers.
- **M5:** boot splash.
- **M6:** importing pack zips and add-on APK packs, together with the theme maker site. M2 packs are built in.
- **No plan yet:**
  - a per-app icon override;
  - a per-page dock;
  - dragging grid apps onto the dock;
  - a page overview for drag-reordering pages.
- **After M2, in a separate "power layer" plan:** gesture remapping, hidden apps, and backup/export (spec §8).

## Review Focus

1. **A pack fails to parse or validate, or its asset is missing** → Plain applies in full, the home notice names the pack, and nothing is half-themed. Pinned by the Task 2 test `brokenPackFallsBackToPlain`.
2. **The chosen external icon pack is uninstalled, or its appfilter is unreadable** → icons render as the Rewind source, nothing crashes, and Settings shows Rewind as selected. Pinned by the Task 5 test `missingExternalPackRendersRewind`.
3. **An app updates or is uninstalled while its icon is cached** → its cached icons are evicted and the tile redraws. Pinned by the Task 5 test `catalogEventEvictsPackage`.
4. **System animations are off (animator scale 0)** → no cursor blink, the `block` scroller and the `slide` transition, whatever the pack says. Pinned by the Task 3 test `systemAnimatorOffForcesReducedMotion`.
5. **A favourite is dragged past either end of the list, or long-pressed and released without moving** → the index is clamped to the list, and an unmoved release opens the options menu instead of reordering. Pinned by the Task 7 tests `dragPastEndClamps` and `longPressWithoutMoveOpensMenu`.

---

### Task 1: Pack schema, validation and config fields (`:core:model`)

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/theme/ThemePack.kt`, `theme/PackValidation.kt`, `theme/BuiltInPacks.kt`
- Modify: `core/model/.../theme/Contrast.kt` (add `scrimAlpha`), `core/model/.../model/Config.kt` (new fields and validation)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/theme/ThemePackTest.kt`, `PackValidationTest.kt`; extend `model/ConfigTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class ThemePack(val schema: Int, val id: String, val name: String, val palette: Palette, val fonts: PackFonts, val icons: PackIcons, val surface: PackSurface, val motion: PackMotion, val indicator: IndicatorStyle)`
  - `Palette(background, surface, surfaceText, text, textMuted, accent, accentAlt, glow: String)`. All are `#rrggbb`.
  - `PackFonts(display: PackFont, body: PackFont)`, where `enum PackFont { SYSTEM, VT323, IBM_PLEX_MONO, ORBITRON, EXO2, SILKSCREEN }`. Serial names: `system`, `vt323`, `ibm-plex-mono`, `orbitron`, `exo-2`, `silkscreen`.
  - `PackIcons(frame: FrameShape, tile: String, tileAlpha: Float, border: String? = null, glyph: List<String>, scanlines: Boolean)`, where `enum FrameShape { SQUIRCLE, SQUARE, CIRCLE, BEVEL }`.
  - `PackSurface(effect: SurfaceEffect, panel: PanelStyle)`, where `enum SurfaceEffect { NONE, SCANLINES, HORIZON_GRID }` and `enum PanelStyle { FLAT, GLOW, BEVEL }`.
  - `PackMotion(page: PageTransition, scroller: ScrollerStyle, cursor: Boolean)`, where `enum PageTransition { SLIDE, FADE, FLICKER }` and `enum ScrollerStyle { WAVE, BLOCK }`.
  - `enum IndicatorStyle { DOTS, LED, COUNTER }`.
  - Every enum's serial name is its lower-case name, with `_` written as `-`.
  - `fun parsePack(json: String): Result<ThemePack>`. Uses strict JSON: unknown keys fail.
  - `fun ThemePack.validationError(): String?`.
  - `fun ThemePack.scrimAlpha(): Float`. Valid packs only.
  - `fun Contrast.scrimAlpha(background: Int, text: List<Pair<Int, Double>>, floor: Float = 0.6f): Float?`.
  - `object BuiltInPacks { val PLAIN: ThemePack; const val DEFAULT_ID = "neon-grid"; val IDS = listOf("plain", "phosphor", "neon-grid", "beveled") }`.
  - On `RewindConfig`:
    - `packId: String = "neon-grid"`
    - `iconChoice: String = "rewind"`
    - `reducedMotion: Boolean = false`
    - `plainFont: Boolean = false`
  - `sealed interface IconChoice { Rewind; System; data class External(val packageName: String) }`, with `IconChoice.parse(s): IconChoice?` and `IconChoice.encode(): String`. The forms are `"rewind"`, `"system"` and `"pack:<packageName>"`.

- [ ] **Step 1: Write failing tests**
  - `PackValidationTest.plainIsValidWithScrim063`:
    - `BuiltInPacks.PLAIN.validationError()` is null.
    - `scrimAlpha()` is `0.63f` (±0.001).
    - PLAIN's palette: background `#000000`, surface `#0b0b10`, surfaceText `#ffffff`, text `#ffffff`, textMuted `#d9d9d9`, accent `#ffffff`, accentAlt `#9b6bff`, glow `#000000`.
    - PLAIN's other fields: fonts `system/system`; icons squircle, tile `#ffffff` at `0.08`, glyph `#22e6ff, #9b6bff, #ff2bd6`, scanlines false; surface `none/flat`; motion `slide/wave/false`; indicator `dots`.
  - `PackValidationTest.lowContrastTextFails`: PLAIN with text `#333333` gives an error that contains `"text"`.
  - `PackValidationTest.bevelTitleBarChecked`: PLAIN with panel `BEVEL` and accentAlt `#ffffff` gives an error that contains `"title bar"`.
  - `PackValidationTest.badHexAndIdRejected`:
    - text `"fff"` gives an error.
    - id `"Neon Grid"` gives an error. Ids must match `^[a-z0-9-]{1,32}$`.
    - a glyph list of size 1 or 4 gives an error. It must have 2..3 stops.
    - `tileAlpha` 1.5 gives an error. It must be in 0..1.
  - `PackValidationTest.schemaMustBe1`: schema 2 gives `"pack schema 2 is not supported"`.
  - `ThemePackTest.roundTripsAndRejectsUnknownKeys`: encode PLAIN, then parse it back, and it is equal. Adding a key `"sounds": {}` makes parse fail.
  - `ConfigTest.m1FileDecodesWithM2Defaults`: an M1 JSON without the new keys decodes to `packId == "neon-grid"`, `iconChoice == "rewind"`, `reducedMotion == false`, `plainFont == false`.
  - `ConfigTest.badIconChoiceIsInvalid`: `iconChoice = "pack:"` and `"bogus"` each give a `validationError()` that contains `"iconChoice"`.
- [ ] **Step 2:** `./gradlew :core:model:test` → FAIL (types missing).
- [ ] **Step 3:** Implement. `scrimAlpha` is the algorithm in Global Constraints, reusing `Contrast.composite` and `ratio`.
- [ ] **Step 4:** `./gradlew :core:model:test` → PASS.
- [ ] **Step 5:** Commit `feat(model): theme pack schema, contrast validation, M2 config fields`.

### Task 2: `:feature:theme` module, the three retro packs, fonts and the pack catalog

**Files:**
- Modify: `settings.gradle.kts` (include `:feature:theme`)
- Create: `feature/theme/build.gradle.kts`. Copy `feature/pages/build.gradle.kts`: namespace `net.cybercoretech.rewind.theme.ui`, `api(project(":core:model"))`, `api(project(":core:apps"))`, the same Compose and test dependencies.
- Create: `feature/theme/src/main/assets/packs/{phosphor,neon-grid,beveled}/pack.json`
- Create: `feature/theme/src/main/res/font/{vt323.ttf, ibm_plex_mono_regular.ttf, ibm_plex_mono_bold.ttf, orbitron.ttf, exo2.ttf, silkscreen.ttf}` and `feature/theme/src/main/assets/licenses/OFL-{VT323,IBMPlexMono,Orbitron,Exo2,Silkscreen}.txt`
- Create: `ASSETS.md` (repo root)
- Create: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/PackCatalog.kt`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/PackAssetsTest.kt`, `PackCatalogTest.kt`
- Modify: `feature/pages/build.gradle.kts` and `app/build.gradle.kts` (`implementation(project(":feature:theme"))`)

**Interfaces:**
- Consumes: Task 1.
- Produces:
  - `class PackCatalog(private val read: (path: String) -> String?)`, with:
    - `fun load(id: String): PackLoad`
    - `fun all(): List<ThemePack>`: Plain first, then the valid bundled packs in `BuiltInPacks.IDS` order.
  - `sealed interface PackLoad { data class Ok(val pack: ThemePack); data class Fallback(val pack: ThemePack /* PLAIN */, val failedId: String, val reason: String) }`.
  - `fun assetReader(context: Context): (String) -> String?`. It reads `packs/<id>/pack.json` and returns null when the asset is missing.

- [ ] **Step 1: Pack files.** Values are exactly these (verified against §6.4 before writing the plan):
  - **phosphor:**
    - palette: background `#020a04`, surface `#04140a`, surfaceText `#7dff9b`, text `#7dff9b`, textMuted `#4fd16e`, accent `#b6ff3d`, accentAlt `#ffb000`, glow `#39ff6a`
    - fonts `vt323` / `ibm-plex-mono`
    - icons: frame `square`, tile `#04140a` at `0.9`, border `#39ff6a`, glyph `#7dff9b, #39ff6a`, scanlines `true`
    - surface `scanlines` / `glow`; motion `flicker` / `block` / cursor `true`; indicator `led`
    - name "Phosphor"; expected scrim `0.74`
  - **neon-grid:**
    - palette: background `#0a0418`, surface `#140a2a`, surfaceText `#f4ecff`, text `#f4ecff`, textMuted `#c9b8ef`, accent `#22e6ff`, accentAlt `#ff2bd6`, glow `#9b6bff`
    - fonts `orbitron` / `exo-2`
    - icons: frame `squircle`, tile `#140a2a` at `0.85`, border `#9b6bff`, glyph `#22e6ff, #9b6bff, #ff2bd6`, scanlines `true`
    - surface `horizon-grid` / `glow`; motion `fade` / `wave` / cursor `false`; indicator `dots`
    - name "Neon Grid"; expected scrim `0.71`
  - **beveled:**
    - palette: background `#004c4c`, surface `#c0c0c0`, surfaceText `#000000`, text `#ffffff`, textMuted `#e0e0e0`, accent `#ffff00`, accentAlt `#000080`, glow `#000000`
    - fonts `silkscreen` / `system`
    - icons: frame `bevel`, tile `#c0c0c0` at `1.0`, no border, glyph `#000080, #008080`, scanlines `false`
    - surface `none` / `bevel`; motion `slide` / `block` / cursor `false`; indicator `counter`
    - name "Beveled"; expected scrim `0.82`
- [ ] **Step 2: Fonts.** Download once from `google/fonts` at commit `ea38d571f5afd617cab890d5e86377c75ced3e99`:

  | Path in `google/fonts` | Saved as |
  |---|---|
  | `ofl/vt323/VT323-Regular.ttf` | `vt323.ttf` |
  | `ofl/ibmplexmono/IBMPlexMono-Regular.ttf` | `ibm_plex_mono_regular.ttf` |
  | `ofl/ibmplexmono/IBMPlexMono-Bold.ttf` | `ibm_plex_mono_bold.ttf` |
  | `ofl/orbitron/Orbitron[wght].ttf` | `orbitron.ttf` |
  | `ofl/exo2/Exo2[wght].ttf` | `exo2.ttf` |
  | `ofl/silkscreen/Silkscreen-Regular.ttf` | `silkscreen.ttf` |

  Save each folder's `OFL.txt` as the matching licence file. Write a table in `ASSETS.md` with the font, file, source URL with the commit, and `OFL-1.1`. Add a "Glyphs" section that Task 5 fills in.
- [ ] **Step 3: Write failing tests**
  - `PackAssetsTest.everyBundledPackParsesAndValidates`: read each `src/main/assets/packs/*/pack.json` from disk. Parse it, check `validationError()` is null, check the folder name equals `id`, and check the scrim equals the expected value above.
  - `PackAssetsTest.everyPackFontHasAFile`: every `PackFont` except `SYSTEM` maps to an existing `res/font` file.
  - `PackAssetsTest.assetsMdListsEveryFont`: `ASSETS.md` names each `.ttf` in `res/font`.
  - `PackCatalogTest.brokenPackFallsBackToPlain`: each of a missing file, `{}`, valid JSON failing contrast, and a folder/id mismatch gives `Fallback(PLAIN, id, reason)`. `reason` is non-empty.
  - `PackCatalogTest.allListsPlainFirstAndSkipsBroken`: with neon-grid broken, `all()` returns plain, phosphor, beveled.
  - `PackCatalogTest.unknownIdFallsBack`: `load("nope")` gives a `Fallback`.
- [ ] **Step 4:** `./gradlew :feature:theme:testDebugUnitTest` → FAIL, then implement, then PASS.
- [ ] **Step 5:** Run `./gradlew assembleRelease` and the privacy gate (APK, mapping, classpaths) → clean. Commit `feat(theme): theme module, Phosphor / Neon Grid / Beveled packs, OFL fonts, pack catalog`.

### Task 3: Theme engine: tokens, fonts, surfaces, panels, motion policy

**Files:**
- Create in `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/`: `RewindTheme.kt` (tokens, CompositionLocal, fonts), `Surfaces.kt` (backdrop effects), `Panels.kt` (sheet, menu and drawer chrome), `MotionPolicy.kt`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/RewindThemeTest.kt`, `SurfacesTest.kt`, `MotionPolicyTest.kt`

**Interfaces:**
- Produces:
  - `data class RewindTokens(val background: Color, val scrimAlpha: Float, val surface: Color, val surfaceText: Color, val text: Color, val textMuted: Color, val accent: Color, val accentAlt: Color, val glow: Color)`
  - `data class RewindThemeState(val pack: ThemePack, val tokens: RewindTokens, val display: FontFamily, val body: FontFamily, val reducedMotion: Boolean)`
  - `val LocalRewindTheme`: a `staticCompositionLocalOf` whose default is the PLAIN state. It is not an error.
  - `object RewindTheme { val current: RewindThemeState @Composable get }`
  - `@Composable fun RewindTheme(pack: ThemePack, plainFont: Boolean, reducedMotion: Boolean, content: @Composable () -> Unit)`. It also sets the `MaterialTheme` colour scheme (background, surface, onSurface = surfaceText, primary = accent), so snackbars and Material controls follow the pack.
  - `fun RewindThemeState.pageTransition(): PageTransition`, `scrollerStyle(): ScrollerStyle` and `cursorBlinks(): Boolean`. Each applies reduced motion.
  - `fun Modifier.packBackdrop(state: RewindThemeState): Modifier`. It draws the scrim (`background` at `scrimAlpha`), then the effect:
    - `SCANLINES`: 1 dp black lines at 18 % alpha every 3 dp.
    - `HORIZON_GRID`: static lines in the bottom 35 % of the height, in `glow` at 25 % alpha. 8 horizontal lines spaced geometrically (each gap ×1.35, the smallest at the horizon), and 11 lines converging on the horizon centre.
  - `@Composable fun PackPanel(modifier: Modifier = Modifier, title: String? = null, content: @Composable ColumnScope.() -> Unit)`. Its chrome depends on the panel style:
    - `FLAT`: surface with a 16 dp corner.
    - `GLOW`: surface with a 16 dp corner and a 1 dp `accent` border at 60 %.
    - `BEVEL`: square corners and 2 dp bevel edges: light is surface mixed 50 % with white, dark is surface mixed 50 % with black. When `title` is non-null, a 28 dp title bar in `accentAlt` shows `title` in `text` with the display font.
  - `fun systemReducedMotion(context: Context): Boolean`. True when `Settings.Global.ANIMATOR_DURATION_SCALE` is `0f`.
  - `@Composable fun rememberReducedMotion(configFlag: Boolean): Boolean`. It re-reads the system value on `ON_RESUME`.

- [ ] **Step 1: Write failing tests** (Robolectric, `@GraphicsMode(NATIVE)` for the pixel tests)
  - `RewindThemeTest.defaultIsPlainWithoutProvider`: reading `RewindTheme.current` with no provider gives the PLAIN pack and `scrimAlpha` 0.63.
  - `RewindThemeTest.plainFontSwapsBothFamilies`: the phosphor pack with `plainFont = true` gives `display == body == FontFamily.Default`.
  - `RewindThemeTest.materialSchemeFollowsPack`: with beveled, `MaterialTheme.colorScheme.surface` equals `#c0c0c0`.
  - `SurfacesTest.scanlinesDarkenEveryThirdDp`: a 100×30 dp box with the phosphor backdrop, captured with `captureToImage()`. At density 1, the pixel row at y = 0 is darker than the row at y = 1.
  - `SurfacesTest.horizonGridOnlyInBottom35Percent`: the neon-grid backdrop on 100×100 dp. Every pixel above y = 64 equals the scrim colour, and at least one pixel below y = 66 differs.
  - `SurfacesTest.bevelPanelHasTitleBar`: `PackPanel(title = "Settings")` under beveled shows the text node `"Settings"`, and the pixel at (4 dp, 4 dp) is the light bevel colour.
  - `MotionPolicyTest.systemAnimatorOffForcesReducedMotion`: Robolectric `Settings.Global` animator scale 0, with phosphor and the config flag false. The result is `pageTransition() == SLIDE`, `scrollerStyle() == BLOCK` and `cursorBlinks() == false`.
  - `MotionPolicyTest.configFlagForcesReducedMotion`: the same result with system scale 1 and the flag true.
- [ ] **Step 2:** Run → FAIL. Implement. Run → PASS. Run lint for the module.
- [ ] **Step 3:** Commit `feat(theme): RewindTheme tokens, pack fonts, backdrop effects, panels, reduced motion`.

### Task 4: Theme the pages and screens

**Files:**
- Modify (`:feature:pages`):
  - `AppIcon.kt` (label colour, shadow and font from tokens)
  - `PageHost.kt` (backdrop, transition `graphicsLayer`, notice)
  - `PageIndicator.kt` (styles)
  - `Dock.kt`
  - `list/ListHeader.kt` (display font, glow, cursor)
  - `list/ListPage.kt`
  - `list/WaveScroller.kt` (`style` parameter)
  - `list/LetterPopup.kt`
  - `grid/GridPage.kt`, `grid/FolderSheet.kt`
  - `grid/edit/{ItemMenu,AppPickerSheet,EditOverlay}.kt`
  - `drawer/{AppDrawer,SearchField}.kt`
- Modify (`:app`):
  - `home/HomeScreen.kt` (`RewindTheme` wrapper, `packBackdrop` instead of the fixed scrim)
  - `home/PageEditSheet.kt` (`PackPanel`)
  - `settings/SettingsScreen.kt`, `onboarding/OnboardingScreen.kt`
  - `home/HomeViewModel.kt` (pack loading)
  - `MainActivity.kt` (`PackCatalog`)
  - `app/src/main/res/values/launcher_strings.xml` (notice string)
- Modify: `feature/pages/.../HomeUiState.kt` (add `pack: ThemePack = BuiltInPacks.PLAIN`)
- Test: new `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/ThemedPagesTest.kt`; extend `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeViewModelTest.kt` and `HomeContrastTest.kt`

**Interfaces:**
- Consumes: Task 2 (`PackCatalog`, `PackLoad`) and Task 3 (everything).
- Produces:
  - `HomeViewModel(…, packs: (String) -> PackLoad)` sets `HomeUiState.pack`.
  - On `Fallback`, `notice` is `R.string.pack_fallback_notice` filled with `failedId`. The string's text is `Theme "%1$s" couldn't be loaded, so Plain is used.`
  - `PageIndicator(count, current, style: IndicatorStyle = DOTS, modifier)`. Styles:
    - `DOTS`: as in M1.
    - `LED`: 10×4 dp bars; the current one is `accent` with a `glow` shadow, the others `textMuted` at 40 %.
    - `COUNTER`: the text `"%03d/%03d"` (current + 1, count) in the display font.
  - `WaveScroller(…, style: ScrollerStyle = WAVE)`. With `BLOCK`, nothing is displaced. The letter under the finger is drawn inverted: `background`-coloured text on an `accent` block.
  - `ListPage(…, active: Boolean = true)` passes `active` to `ListHeader`, the same way `GridPage` takes `active` today. `HomeScreen` passes `page.id == current page id`. The cursor blink restarts each time `active` turns true.
  - `PageHost` transitions, with `o = pagerState.getOffsetDistanceInPages(index)`:
    - `SLIDE`: nothing extra.
    - `FADE`: `alpha = 1 - |o|`.
    - `FLICKER`: `alpha = 1 - ceil(|o| * 4) / 4`.

- [ ] **Step 1: Write failing tests**
  - `ThemedPagesTest.labelsUseTokenText`: under beveled, the text colour of an AppIcon label is `#ffffff`. Under phosphor it is `#7dff9b`. Assert the colour of the `TextLayoutResult` via `SemanticsProperties.TextLayoutResult` (`getTextLayoutResult`).
  - `ThemedPagesTest.counterIndicatorReadsPosition`: COUNTER with count 3 and current 1 shows the text `"002/003"`.
  - `ThemedPagesTest.blockScrollerDoesNotDisplace`: with style BLOCK and a touch at the letter M, every letter's `translationX` is 0, so every letter node's bounds are unchanged from before the touch.
  - `ThemedPagesTest.cursorBlinksThreeTimesThenSolid` (phosphor, ListHeader, mainClock paused):
    - at t = 0 the cursor node `header-cursor` is displayed;
    - at 500 ms it is not displayed;
    - after 3000 ms it stays displayed through 6000 ms.
  - `ThemedPagesTest.noCursorUnderReducedMotion`: the same setup with reduced motion on. The cursor stays displayed at every sample.
  - `HomeViewModelTest.brokenPackFallsBackWithNotice`: `packs` returns `Fallback(PLAIN, "phosphor", "x")`. Then `state.pack` is PLAIN and `state.notice` contains `phosphor`.
  - `HomeContrastTest`: replace the fixed `HomeScrimAlpha` check with a loop over `PackCatalog.all()` packs, asserting `scrimAlpha()` ≥ 0.6 and `validationError() == null`.
  - The existing M1 tests in `:feature:pages` and `:app` must still pass unchanged. The Plain default keeps the M1 colours: white text, the drawer `#0b0b10`, a scrim of 0.63 instead of 0.6. Delete the `HomeScrimAlpha` constant if nothing uses it.
- [ ] **Step 2:** Run `./gradlew :feature:pages:testDebugUnitTest :app:testDebugUnitTest` → the new tests FAIL.
- [ ] **Step 3:** Implement:
  - Replace every hard-coded `Color.White`, `Color.Black`, `Color(0x…)` and corner shape in the files above with tokens or `PackPanel`.
  - Keep the existing test tags.
  - Wrap `HomeScreen`'s root in `RewindTheme(ui.pack, config.plainFont, rememberReducedMotion(config.reducedMotion))`.
  - Use the display font for: the clock, drawer section letters, the letter popup, sheet titles, the COUNTER indicator.
  - Use the body font everywhere else.
- [ ] **Step 4:** Run the full CI line → PASS. Commit `feat(pages): every page, sheet and screen follows the active pack`.

### Task 5: Icons: Rewind glyph pack, icon frames, external icon packs, cache

**Files:**
- Create in `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/icons/`:
  - `AppFilterParser.kt`: vendored from `app/src/main/kotlin/net/cybercoretech/ghostdeck/icons/AppFilterParser.kt`, returning `Map<Pair<String, String>, String>` instead of `ComponentName` (Adapted).
  - `IconPackRepository.kt`: vendored, with `fun drawable(pack: String, name: String): Drawable?` added (Adapted).
  - `RoleApps.kt`
- Modify: `core/apps/src/main/AndroidManifest.xml` (`<queries>`: the two icon-pack actions `org.adw.launcher.THEMES` and `com.novalauncher.THEME`, plus the role intents below)
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/icons/GlyphMatch.kt`
- Create in `feature/theme/src/main/`:
  - `res/drawable/rw_glyph_{phone,messages,contacts,camera,gallery,browser,settings,clock,calendar,mail,maps,music,files,store,calculator,notes,recorder,wallet,health,devices}.xml`
  - `res/xml/rewind_appfilter.xml`
  - `kotlin/.../theme/ui/icons/{IconFrame.kt, ThemedIcons.kt}`
- Modify: `feature/pages/.../IconLoader.kt` (add `val generation: StateFlow<Int>` with a constant default getter) and `AppIcon.kt` (`AppImage` collects `generation` and keys `produceState` on it)
- Test:
  - `core/model/src/test/.../icons/GlyphMatchTest.kt`
  - `core/apps/src/test/.../icons/AppFilterParserTest.kt` (vendored test; copy its fixture to `core/apps/src/test/resources/appfilter.xml`)
  - `core/apps/src/test/.../icons/RoleAppsTest.kt`
  - `feature/theme/src/test/.../icons/{IconFrameTest.kt, ThemedIconsTest.kt, GlyphAssetsTest.kt}`

**Interfaces:**
- Consumes: Task 1 (`IconChoice`, `PackIcons`, `FrameShape`) and Task 3 (`RewindThemeState`).
- Produces:
  - `fun matchDrawable(pkg: String, cls: String, filter: Map<Pair<String, String>, String>): String?`. The exact component wins. Otherwise it takes the first entry with the same package, in file order.
  - `fun matchGlyph(pkg: String, cls: String, filter: Map<Pair<String, String>, String>, roles: Map<String, String>): String?`. It tries `matchDrawable` first. Otherwise it returns the glyph whose role package equals `pkg`. In both cases the glyph's drawable name has its `rw_glyph_` prefix stripped.
  - `fun interface RoleApps { fun resolve(): Map<String /* glyph */, String /* package */> }`, with `class AndroidRoleApps(context)`. Each glyph resolves through `pm.resolveActivity`, falling back to the first non-`android` match of `queryIntentActivities`. The intents:

    | Glyph | Intent |
    |---|---|
    | phone | `ACTION_DIAL` |
    | messages | `SENDTO smsto:` |
    | contacts | `MAIN` + `CATEGORY_APP_CONTACTS` |
    | camera | `MediaStore.ACTION_IMAGE_CAPTURE` |
    | gallery | `CATEGORY_APP_GALLERY` |
    | browser | `VIEW http` + `BROWSABLE` |
    | settings | `android.settings.SETTINGS` |
    | clock | `android.intent.action.SHOW_ALARMS` |
    | calendar | `CATEGORY_APP_CALENDAR` |
    | mail | `CATEGORY_APP_EMAIL` |
    | maps | `CATEGORY_APP_MAPS` |
    | music | `CATEGORY_APP_MUSIC` |
    | files | `CATEGORY_APP_FILES` |

  - `rewind_appfilter.xml`, standard `<item component="ComponentInfo{pkg/cls}" drawable="rw_glyph_x"/>` format. At least these entries:

    | Glyph | Component |
    |---|---|
    | store | `com.android.vending/com.android.vending.AssetBrowserActivity` |
    | store | `com.sec.android.app.samsungapps/.SamsungAppsMainActivity` |
    | calculator | `com.sec.android.app.popupcalculator/.Calculator` |
    | notes | `com.samsung.android.app.notes/.memolist.MemoListActivity` |
    | recorder | `com.sec.android.app.voicenote/.main.VNMainActivity` |
    | wallet | `com.samsung.android.spay/.common.SpayLauncherActivity` |
    | health | `com.sec.android.app.shealth/.home.HomeActivity` |
    | devices | `com.samsung.android.oneconnect/.ui.SCMainActivity` |
    | settings | `com.android.settings/com.android.settings.Settings` |

    The Samsung class names are best-effort. A wrong class still matches through the package fallback, and `docs/device-checks.md` gets a line to confirm them on the S25.
  - `fun renderFramed(icons: PackIcons, size: Int, content: (Canvas, Rect) -> Unit): Bitmap`. It draws the frame shape filled with `tile` at `tileAlpha`, plus the `border` (1/48 of the size) when present, then calls `content` with the inner rectangle:
    - 62 % of the size for a glyph;
    - 72 % for a system icon.

    `BEVEL` uses square corners and 1/24-of-the-size light and dark edges, as in Task 3. `SQUIRCLE` uses a 22 % corner, `SQUARE` an 8 % corner, `CIRCLE` a circle.
  - `fun drawGlyph(canvas, rect, glyph: Drawable, stops: List<Int>, scanlines: Boolean)`. It fills the glyph with a top-left → bottom-right linear gradient over `stops`. With `scanlines`, it clears 1/48-high lines every 1/12 of the size (`DST_OUT`), like the app icon.
  - `class ThemedIcons(system: (AppKey, Int) -> Drawable?, glyphDrawable: (String) -> Drawable?, filter: Map<Pair<String, String>, String>, roles: () -> Map<String, String>, external: IconPackRepository?, maxBytes: Int = 16 * 1024 * 1024)`. Methods:
    - `fun select(pack: ThemePack, choice: IconChoice)`. On a change it evicts everything and bumps `generation`.
    - `fun icon(key: AppKey, sizePx: Int): ImageBitmap?`
    - `fun invalidate(userSerial: Long, packageName: String?)`, which bumps `generation`.
    - `fun invalidateFor(event: CatalogEvent)`, with the Ghostdeck mapping.
    - `val generation: StateFlow<Int>`
  - Icon rules by choice:
    - **Rewind:** the matched glyph via `drawGlyph` in the frame; otherwise the system icon at 72 % in the frame.
    - **System:** the system icon drawn full size with no frame (the M1 look).
    - **External(pkg):** the pack's drawable at 72 % in the frame. When that pack isn't installed, or its filter is empty, every icon renders as Rewind.
    - **All choices:** a null system drawable returns null and is not cached.

- [ ] **Step 1: Draw the glyphs.**
  - Each is an original 24×24-viewport vector, one solid white path or a few, at least 2 units from every edge, bold and flat in the Scanline icon style.
  - Fill in the `ASSETS.md` "Glyphs" section: the 20 names, "original, drawn for Rewind, GPL-3.0-or-later".
  - `GlyphAssetsTest.everyGlyphExistsAndIsListed`: each of the 20 names has a drawable and appears in `ASSETS.md`, and every `drawable=` in `rewind_appfilter.xml` names one of them.
- [ ] **Step 2: Write failing tests**
  - `GlyphMatchTest.exactThenPackageThenRole`:
    - `filter = {("a","A1")→"rw_glyph_x", ("a","A2")→"rw_glyph_y"}`, `roles = {"phone"→"b"}`.
    - `("a","A2")` gives `"y"`, `("a","Zzz")` gives `"x"`, `("b","B")` gives `"phone"`, `("c","C")` gives null.
  - `AppFilterParserTest`: vendored. It also asserts that a malformed component is skipped.
  - `RoleAppsTest.resolvesDialerAndSkipsAndroid`: Robolectric `ShadowPackageManager` registers a dialer activity in `com.example.dialer` plus an `android` resolver activity for the gallery category. The result maps `phone → com.example.dialer`, and `gallery` is absent.
  - `IconFrameTest.squircleCornerIsTransparent`: a 96 px squircle under the plain icons. Pixel (0, 0) is transparent and the centre is opaque.
  - `IconFrameTest.bevelEdgesLightTopDarkBottom`: the beveled frame. The top-left edge pixel is lighter than the tile, and the bottom-right edge pixel is darker.
  - `IconFrameTest.scanlinesCutGlyph`: drawGlyph of a solid square glyph with scanlines on. The rows at y = k·size/12 are transparent within the glyph rectangle.
  - `ThemedIconsTest.rewindChoiceUsesGlyphForRoleApp`: roles `phone → p`. The icon for `p/Main` is not the system bitmap (assert via a sentinel system drawable colour absent at the centre), while `q/Main` (unmatched) has the sentinel colour at the centre.
  - `ThemedIconsTest.systemChoiceIsUnframed`: with `IconChoice.System`, pixel (0, 0) has the sentinel colour.
  - `ThemedIconsTest.missingExternalPackRendersRewind`: `External("gone")` with a repository whose `load` returns empty. The `p/Main` icon equals the Rewind-choice icon, and nothing throws.
  - `ThemedIconsTest.catalogEventEvictsPackage`:
    - `icon(k)` twice calls the system source once.
    - `invalidateFor(PackageUpserted(serial, pkg, …))` calls it again on the next `icon(k)` and bumps `generation` by 1.
  - `ThemedIconsTest.selectingNewPackEvictsAll`: `select(neon)` then `select(phosphor)` bumps `generation`, and the next `icon(k)` re-renders.
  - `ThemedIconsTest.nullSystemDrawableNotCached`: the source returns null, then a drawable. The first call gives null, the second a bitmap.
- [ ] **Step 3:** Run → FAIL. Implement. Run `./gradlew testDebugUnitTest lint` → PASS. The privacy gate is clean.
- [ ] **Step 4:** Commit `feat(icons): Rewind glyph pack v1, pack icon frames, third-party icon packs, themed icon cache`.

### Task 6: Theme and icon settings, wiring

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/ThemePicker.kt`, `settings/IconChooser.kt`
- Modify:
  - `settings/SettingsScreen.kt`: rows "Theme", "Icons", "Reduce motion" (switch), "Plain font" (switch).
  - `home/PageEditSheet.kt`: a row "Theme" after "Wallpaper", tag `sheet-theme`.
  - `home/HomeScreen.kt`: the picker overlay.
  - `MainActivity.kt`: create `ThemedIcons`; call `select` on every state change; adapt it to `IconLoader` and pass its `generation`; forward catalog events to `invalidateFor`.
  - `home/HomeViewModel.kt`: expose catalog events, or a `onCatalogEvent` hook.
  - `app/src/main/res/values/launcher_strings.xml`
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/settings/ThemePickerTest.kt`, `IconChooserTest.kt`; extend `SettingsScreenTest.kt` and `PageEditSheetTest.kt`

**Interfaces:**
- Consumes: Tasks 2–5.
- Produces:
  - `@Composable fun ThemePicker(packs: List<ThemePack>, selectedId: String, onPick: (String) -> Unit, onClose: () -> Unit)`.
    - One card per pack, each rendered inside `RewindTheme(pack, plainFont = false, reducedMotion = true)`.
    - A card shows the name in the display font, five swatches (background, surface, text, accent, accentAlt) and one framed phone glyph.
    - Tags `pack-<id>`. The selected card has `stateDescription` "Selected".
  - `@Composable fun IconChooser(installed: List<IconPack>, choice: IconChoice, onPick: (IconChoice) -> Unit, onClose: () -> Unit)`. Rows: "Rewind", "System", then the installed packs by label. Tags `icons-rewind`, `icons-system`, `icons-pack-<package>`.
  - The Settings row label for `IconChoice.External(p)` is the pack's label, or "Rewind" when `p` isn't installed.
  - New strings:

    | Key | Text |
    |---|---|
    | `settings_theme` | "Theme" |
    | `settings_icons` | "Icons" |
    | `settings_reduce_motion` | "Reduce motion" |
    | `settings_plain_font` | "Plain font" |
    | `icons_rewind` | "Rewind" |
    | `icons_system` | "System" |
    | `sheet_theme` | "Theme" |
    | `pack_selected` | "Selected" |

- [ ] **Step 1: Write failing tests**
  - `ThemePickerTest.listsFourPacksPlainFirstAndMarksSelected`: tags in order `pack-plain`, `pack-phosphor`, `pack-neon-grid`, `pack-beveled`. `pack-neon-grid` has stateDescription "Selected".
  - `ThemePickerTest.pickAppliesPackId`: clicking `pack-beveled` calls `onPick("beveled")`.
  - `IconChooserTest.externalPackRowsAndPick`: installed `[IconPack("com.x.pack","X Pack")]`. Clicking `icons-pack-com.x.pack` gives `External("com.x.pack")`.
  - `SettingsScreenTest.iconsRowShowsRewindForMissingPack`: choice `External("gone")` with nothing installed. The Icons row shows "Rewind".
  - `SettingsScreenTest.reduceMotionAndPlainFontToggleConfig`: toggling each switch applies `reducedMotion = true` and `plainFont = true`.
  - `PageEditSheetTest.themeRowOpensPicker`: `sheet-theme` calls `onTheme()`.
- [ ] **Step 2:** Run → FAIL. Implement. Run the full CI line → PASS.
- [ ] **Step 3:** Commit `feat(settings): theme picker, icon chooser, reduce motion and plain font`.

### Task 7: Reorder favourites

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/reorder/Reorder.kt`
- Modify: `feature/pages/.../list/ListPage.kt` (FavouriteRow gesture, TalkBack actions, `onMoveFavourite`), `app/.../home/HomeScreen.kt` (wire `moveFavourite`), `feature/pages/src/main/res/values/` strings
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/list/ReorderFavouritesTest.kt`

**Interfaces:**
- Consumes: `RewindConfig.moveFavourite(pageId, from, to)` (exists).
- Produces:
  - `fun Modifier.reorderable(index: Int, count: Int, axis: Orientation, itemExtentPx: Float, state: ReorderState, onMove: (from: Int, to: Int) -> Unit, onLongPressNoMove: () -> Unit): Modifier`
  - `class ReorderState { val dragging: Int?; fun offsetFor(index: Int): Float }`, with `@Composable fun rememberReorderState(): ReorderState`.
  - Behaviour:
    - A long press lifts the item: scale 1.03, a `surface` background at 85 %.
    - While dragging, the target is `(from + round(delta / itemExtentPx)).coerceIn(0, count - 1)`. Items between the two indices shift by one extent.
    - On release, a target different from `from` calls `onMove`. A release with `|delta| <` touch slop calls `onLongPressNoMove`.
  - `ListPage(…, onMoveFavourite: (from: Int, to: Int) -> Unit = { _, _ -> })`.
  - The row's long press now opens the options menu on release (through `onLongPressNoMove`) instead of on the long press itself.
  - TalkBack custom actions "Move up" and "Move down" are added next to "Options". "Move up" is absent on the first row and "Move down" on the last.
  - Strings: `move_up` "Move up", `move_down` "Move down".

- [ ] **Step 1: Write failing tests**
  - `ReorderFavouritesTest.dragDownOneAndAHalfRowsMovesByTwo`: favourites A, B, C, D. Long press A, then drag 1.5 row heights down. The callback is `onMoveFavourite(0, 2)`; `round(1.5)` is 2.
  - `ReorderFavouritesTest.dragPastEndClamps`: drag A 10 rows down → `(0, 3)`. Drag D 10 rows up → `(3, 0)`.
  - `ReorderFavouritesTest.longPressWithoutMoveOpensMenu`: long press and release → the options callback fires once, and `onMoveFavourite` doesn't fire.
  - `ReorderFavouritesTest.swipesStillWork`: a right swipe on a row with a right action still calls that action, and no reorder starts. This protects ruling R9.
  - `ReorderFavouritesTest.talkBackMoveActions`: row 0 has "Move down" and no "Move up". Performing "Move down" on row 1 calls `(1, 2)`.
- [ ] **Step 2:** Run → FAIL. Implement. Run `:feature:pages:testDebugUnitTest :app:testDebugUnitTest` → PASS. The existing ListPage and HomeScreen favourite-menu tests are updated only where the menu now opens on release.
- [ ] **Step 3:** Commit `feat(list): drag to reorder favourites, with TalkBack move actions`.

### Task 8: Dock editing

**Files:**
- Modify: `core/model/.../model/PageOps.kt` (dock ops), `feature/pages/.../Dock.kt` (`reorderable` horizontally, long press), `app/.../home/HomeScreen.kt` (dock menu, drawer "Add to dock"), strings
- Test: extend `core/model/src/test/.../model/PageOpsTest.kt`; create `app/src/test/kotlin/net/cybercoretech/rewind/home/DockEditTest.kt`

**Interfaces:**
- Consumes: Task 7 (`reorderable`), `ItemMenu`/`MenuAction` (exist), the drawer menu in `HomeScreen`.
- Produces:
  - `fun RewindConfig.addToDock(key: AppKey): RewindConfig`. It appends the key. It is a no-op when the key is present or the dock already holds 5.
  - `fun RewindConfig.removeFromDock(key: AppKey): RewindConfig`.
  - `fun RewindConfig.moveInDock(from: Int, to: Int): RewindConfig`. Indices are clamped.
  - `Dock(…, onMove: (Int, Int) -> Unit = { _, _ -> }, onOptions: (AppKey) -> Unit = {})`.
  - Dock menu: "Remove from dock" (tag `dock-menu-remove`) and "App info" (tag `dock-menu-info`).
  - Drawer app menu: "Add to dock" (tag `drawer-menu-dock`). It is hidden when the app is already in the dock. When the dock is full, it shows the snackbar `dock_full` "The dock is full (5 apps)".
  - Strings: `menu_add_dock`, `menu_remove_dock`, `dock_full`.

- [ ] **Step 1: Write failing tests**
  - `PageOpsTest.dockOps`:
    - `addToDock` on a full dock is unchanged.
    - Adding a present key is unchanged.
    - `removeFromDock` of an absent key is unchanged.
    - `moveInDock(0, 9)` moves to the last index.
  - `DockEditTest.longPressDockAppRemoves`: long press the dock app, then `dock-menu-remove` → the dock no longer contains it.
  - `DockEditTest.drawerAddToDockAndFull`:
    - Add from the drawer → the app is appended.
    - With 5 apps, the action shows "The dock is full (5 apps)" and leaves the dock unchanged.
    - An app already in the dock has no `drawer-menu-dock`.
  - `DockEditTest.dragReordersDock`: drag the first dock icon right by 2 icon widths → order B, C, A, D, E.
- [ ] **Step 2:** Run → FAIL. Implement. Run → PASS.
- [ ] **Step 3:** Commit `feat(dock): add, remove and reorder dock apps`.

### Task 9: Page reordering

**Files:**
- Modify: `app/.../home/PageEditSheet.kt` (rows "Move page left" `sheet-move-left`, "Move page right" `sheet-move-right`, each disabled at its end), `app/.../home/HomeScreen.kt` (after a move, `pagerState.scrollToPage(newIndex)` so the moved page stays on screen), strings `sheet_move_left`, `sheet_move_right`
- Test: extend `PageEditSheetTest.kt`, `HomeScreenTest.kt`

**Interfaces:**
- Consumes: `RewindConfig.movePage(id, toIndex)` (exists); the pager already uses page-id keys (M1 fix wave).

- [ ] **Step 1: Write failing tests**
  - `PageEditSheetTest.moveRowsDisabledAtEnds`: on the first page, `sheet-move-left` is not enabled. On the last page, `sheet-move-right` is not enabled.
  - `HomeScreenTest.movePageRightKeepsItOnScreen`: pages L (home), G1, G2, with the sheet opened on G1. After "Move page right", the order is L, G2, G1, the pager's `currentPage` is 2, and G1's content is displayed.
  - `HomeScreenTest.movingHomeKeepsHome`: moving L right leaves `homePageId` on L.
- [ ] **Step 2:** Run → FAIL. Implement. Run → PASS.
- [ ] **Step 3:** Commit `feat(pages): move pages left and right from the page sheet`.

### Task 10: Screenshot tests, device checks, docs

**Files:**
- Modify: root `build.gradle.kts` (plugin `io.github.takahirom.roborazzi` version `1.81.0`, `apply false`), `app/build.gradle.kts` (apply the plugin; `testImplementation("io.github.takahirom.roborazzi:roborazzi:1.81.0")`, `roborazzi-compose`, `roborazzi-junit-rule`), `gradle.properties` (`roborazzi.test.verify=true`)
- Create: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/PackScreenshotTest.kt`, goldens under `app/src/test/screenshots/`
- Modify: `docs/device-checks.md`, `README.md`, `ASSETS.md`, the spec status line, `docs/screenshots/m2/*.png`
- Modify (local only, never committed): `AGENT_HANDOFF.md`

**Interfaces:**
- Consumes: everything above.

- [ ] **Step 1: Write the screenshot test.**
  - `PackScreenshotTest` is parameterised over the 4 packs × {list page, grid page, drawer, page sheet}, giving 16 images named `<pack>-<screen>.png`.
  - Setup:
    - `@GraphicsMode(NATIVE)`, `@Config(qualifiers = "w411dp-h891dp-xxhdpi")`, animations off.
    - A fixed clock at 10:42.
    - 12 fake apps. One is labelled "A very long application name" to catch truncation in the wide fonts.
    - `ThemedIcons` with solid-colour fake system drawables and fake roles that map three of the apps to phone, camera and browser.
  - `RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F))`.
- [ ] **Step 2: Record the goldens.**
  - Run `./gradlew :app:recordRoborazziDebug`, then open all 16 images and check by eye that:
    - each pack looks distinct;
    - no text is clipped except the long label's ellipsis;
    - icons are framed.
  - Run `./gradlew :app:testDebugUnitTest` → PASS, which verifies the goldens.
  - If CI later fails only on these images, with diffs under 2 %, raise `changeThreshold` to `0.02F`. Record that as a ledger ruling.
- [ ] **Step 3: Emulator.**
  - On `Rewind_Smoke_API_36`, install the debug build and make it home.
  - Switch to each pack and take `adb exec-out screencap` shots of the list, grid and drawer for each into `docs/screenshots/m2/`.
  - Turn on Reduce motion and confirm the cursor doesn't blink.
  - Kill the emulator afterwards.
- [ ] **Step 4: Docs.**
  - `device-checks.md` gains these S25 checks:
    - 120 Hz paging under each pack;
    - the Samsung appfilter class names, using `adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER <pkg>`;
    - third-party icon packs, tested with one free installed pack;
    - the Neon Grid lines' legibility over a bright wallpaper.
  - README gains a 🎨 Themes section with the pack table and a 🧩 Icons section.
  - Handoff (local): packs, rulings and next steps.
  - Spec status line: "M2 implemented".
- [ ] **Step 5:** Run the full CI line and the privacy gate → green and clean. Commit `test(screenshots): every pack × page type; docs and device checks for M2`.
