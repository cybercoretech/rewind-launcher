# Folder Look Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Settings → Folders sets every folder's shape, colour, opacity, outline, effect and preview, how folders open, and blur behind an open folder.

**Architecture:**
- A `FolderLook` block lives in `RewindConfig` (validated, with defaults equal to today's look).
- A pure resolver plus a draw modifier in `feature/theme` turn the look and the pack tokens into what's drawn.
- `FolderTile` and `FolderSheet` read the look from a `LocalFolderLook` composition local, which `HomeScreen` provides, the same way `LocalBadges` works.
- A Folders settings screen mirrors `BadgeSettingsScreen`.

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, kotlinx.serialization, Robolectric (sdk 35), Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-04-folder-look-design.md`

## Global Constraints

- **Choices** (the default is listed first, and equals today's look):
  - Shape: ROUNDED, CIRCLE, SQUIRCLE, SQUARE.
  - Colour: THEME (pack text colour), CUSTOM (`BADGE_COLORS` swatches; default custom `#5ee0ff`).
  - Opacity: 12, 0, 30, 60, 100 (%).
  - Outline: NONE, THIN (1 dp), THICK (2.5 dp). Pack accent, or the custom colour when CUSTOM.
  - Effect: NONE, GLOW, SCANLINES, SHADOW, BEVEL. GLOW uses the pack glow colour, or the custom colour.
  - Preview: GRID_2 (up to 4 icons), GRID_3 (up to 9), STACK (up to 3), FIRST (1).
  - Open: POPUP (today's panel), FULL_SCREEN (the panel fills the screen, 4 columns).
  - Blur: false, true. Needs API 31+; minSdk is 30, so on API 30 the row is greyed with "Needs Android 12".
- Shape, colour, opacity, outline, effect and preview dress the folder on the grid. Open and Blur change the open folder, which keeps the pack's panel style.
- **Blur:** the grid content behind the open folder gets `Modifier.blur` (API 31+). The window also gets `setBackgroundBlurRadius` while the folder is open, reset to 0 when it closes. Blur stays on with Reduce motion.
- Old `config.json` files load with today's look (`RewindJson` keeps `ignoreUnknownKeys = false`).
- Every value is validated in `core/model` `validationError`. The custom colour must be `#rrggbb`.
- No new permission and no INTERNET. Effects are drawn with Compose only, with no per-frame bitmaps.
- Badge, label, drag and TalkBack behaviour of folders stays unchanged. Every choice is a radio button inside a `selectableGroup`.
- **CI line:**
  - `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`
  - then `tools/privacy-gate.sh apk` on the debug and release APKs.
- **Before testing on a phone:**
  - back up `files/config.json` with `run-as`;
  - script every gesture over adb;
  - leave the phone as it was;
  - put README screenshots from test goldens only, never phone shots.

## Review Focus

1. **A folder with fewer apps than the preview holds** (2 apps with GRID_3 or STACK) shows exactly those apps, with no empty frames and no crash. Pinned by Task 3 `previewShowsAtMostItsCount`.
2. **A folder with apps hidden from the drawer** previews and opens with only the visible apps, as today, in every preview style. Pinned by Task 3 `previewSkipsHiddenApps`.
3. **Opacity 0 with outline NONE and effect NONE** still leaves a tappable folder that TalkBack announces; the preview icons are the only visible part. Pinned by Task 3 `clearFolderStillTappable`.
4. **A config with an opacity outside the allowed set** (say 50), or a bad hex colour, is refused by validation, so a bad file can't render a broken folder. Pinned by Task 1 `badFolderLookIsRejected`.
5. **The folder is closed by launching an app, by Back, or by the page scrolling away** while blur is on: the window blur goes back to 0 and the grid is sharp again. Pinned by Task 3 `blurClearsWhenFolderCloses`.

---

### Task 1: Model: `FolderLook` in the config

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/FolderLook.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt` (field and validation)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/FolderLookTest.kt`

**Interfaces:**
- Produces:
  - Serializable enums with lowercase `@SerialName`s:
    - `FolderShape { ROUNDED, CIRCLE, SQUIRCLE, SQUARE }`
    - `FolderColor { THEME, CUSTOM }`
    - `FolderOutline { NONE, THIN, THICK }`
    - `FolderEffect { NONE, GLOW, SCANLINES, SHADOW, BEVEL }`
    - `FolderPreview { GRID_2, GRID_3, STACK, FIRST }`
    - `FolderOpen { POPUP, FULL_SCREEN }`
  - `val FOLDER_OPACITIES = listOf(12, 0, 30, 60, 100)`.
  - `@Serializable data class FolderLook(shape = ROUNDED, color = THEME, customColor = "#5ee0ff", opacity = 12, outline = NONE, effect = NONE, preview = GRID_2, open = POPUP, blur = false)`.
  - `fun FolderLook.folderLookError(): String?` returns null when valid.
  - `RewindConfig.folders: FolderLook = FolderLook()`.
  - `validationError` calls `folders.folderLookError()`.

- [ ] **Step 1: Write the failing tests** in `FolderLookTest`:
  - `defaultsMatchTodaysLook`: `FolderLook()` has `shape == ROUNDED`, `opacity == 12`, `outline == NONE`, `effect == NONE`, `preview == GRID_2`, `open == POPUP`, `!blur`.
  - `oldConfigWithoutFoldersLoadsWithDefaults`: decode `{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1"}` with `RewindJson`. Then `folders == FolderLook()`, and `validationError()` is null.
  - `roundTripsThroughJson`: a look with every field non-default encodes, decodes and comes back equal.
  - `badFolderLookIsRejected`: `opacity = 50`, then `customColor = "blue"`; each gives a non-null `validationError()` that contains "folders".
- [ ] **Step 2: Run** `./gradlew :core:model:test`. Expected: compile failure on `FolderLook`.
- [ ] **Step 3: Implement** as the Interfaces block says. Reuse `isHexColor`.
- [ ] **Step 4: Run** `./gradlew :core:model:test :core:data:test`. Expected: BUILD SUCCESSFUL.
- [ ] **Step 5: Commit**: `feat: FolderLook settings in the config`

---

### Task 2: Theme: resolve and draw a folder look

**Files:**
- Create:
  - `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/folders/FolderStyle.kt`
  - `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/folders/LocalFolderLook.kt`
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/Surfaces.kt`. Make `drawScanlines()` `internal` so folders can reuse it.
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/folders/FolderStyleTest.kt` (create the folder if needed)

**Interfaces:**
- Consumes: Task 1's types.
- Produces:
  - `val LocalFolderLook = staticCompositionLocalOf { FolderLook() }`.
  - `data class FolderStyle(val shape: FolderShape, val fill: Color, val outlineWidth: Dp, val outlineColor: Color, val effect: FolderEffect, val glowColor: Color)`.
  - `fun resolveFolderStyle(look: FolderLook, text: Color, accent: Color, glow: Color): FolderStyle`:
    - THEME: the fill is `text` at `opacity / 100f`, the outline is `accent`, and the glow is `glow`;
    - CUSTOM: all three use the parsed `customColor`, with the fill at that opacity;
    - outline width: NONE 0 dp, THIN 1 dp, THICK 2.5 dp.
  - `fun FolderShape.toShape(size: Dp): Shape`:
    - ROUNDED: `RoundedCornerShape(size * 0.22f)` (today's value);
    - CIRCLE: `CircleShape`;
    - SQUIRCLE: `RoundedCornerShape(size * 0.36f)`;
    - SQUARE: `RoundedCornerShape(size * 0.06f)`.
  - `fun Modifier.folderBackground(style: FolderStyle, size: Dp): Modifier` draws the effect behind (SHADOW: `shadow(6.dp, shape)`; GLOW: 3 outline strokes 2/4/6 dp wide at alpha 0.35/0.2/0.1), then the fill, then the outline. After that it draws SCANLINES clipped to the shape, or BEVEL (a 2 dp light stroke on the top-left edges, white at 0.5, and a dark one on the bottom-right, black at 0.4, clipped to the shape).

- [ ] **Step 1: Write the failing tests** in `FolderStyleTest` (plain JUnit, no Compose rule needed for the resolver):
  - `themeUsesPackColoursAtTheOpacity`: `resolveFolderStyle(FolderLook(), Color.White, Color.Red, Color.Cyan)` gives `fill == Color.White.copy(alpha = 0.12f)`, `outlineWidth == 0.dp`, `outlineColor == Color.Red`, `glowColor == Color.Cyan`.
  - `customUsesItsColourEverywhere`: `FolderLook(color = CUSTOM, customColor = "#39ff6a", opacity = 60, outline = THICK)` gives a fill of `Color(0xFF39FF6A).copy(alpha = 0.6f)`, an outline colour and a glow colour of `Color(0xFF39FF6A)`, and `outlineWidth == 2.5.dp`.
  - `clearAndSolidOpacity`: opacity 0 gives fill alpha 0f; opacity 100 gives 1f.
- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*FolderStyleTest'`. Expected: compile failure.
- [ ] **Step 3: Implement** as the Interfaces block says.
- [ ] **Step 4: Run** `./gradlew :feature:theme:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit**: `feat: resolve and draw folder looks`

---

### Task 3: Folders on the grid and open

**Files:**
- Modify:
  - `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/FolderSheet.kt` (`FolderTile`, `FolderSheet`, new public `FolderLookPreview`)
  - `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/GridPage.kt` (blur the grid while a folder is open)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/GridPageTest.kt`

**Interfaces:**
- Consumes: `LocalFolderLook`, `resolveFolderStyle`, `Modifier.folderBackground`, `toShape` (Task 2).
- Produces:
  - `FolderTile` draws `folderBackground(resolveFolderStyle(look, tokens.text, tokens.accent, tokens.glow), iconSize)` instead of today's fixed background.
  - **Preview styles:**
    - GRID_2: as today;
    - GRID_3: a 3×3 grid at `iconSize * 0.28f`;
    - STACK: up to 3 icons at `iconSize * 0.55f`, each offset by `iconSize * 0.12f` diagonally, the first on top;
    - FIRST: the first visible app at `iconSize * 0.7f`.
    - Every preview icon keeps the tag `folder-preview-icon`.
  - **`FolderSheet` open styles:**
    - FULL_SCREEN: `PackPanel` with `fillMaxSize()`, no outer padding apart from system-bar padding, and `GridCells.Fixed(4)`;
    - POPUP: unchanged.
  - **Blur:** when `look.blur && Build.VERSION.SDK_INT >= 31` and a folder is open:
    - `GridPage` adds `Modifier.blur(16.dp)` and `testTag("grid-blurred")` to the grid content (not to the sheet);
    - `FolderSheet` sets `window.setBackgroundBlurRadius(48)` in a `DisposableEffect`, putting it back to 0 on dispose. The window comes from `LocalContext` unwrapped to an `Activity`; with no Activity it does nothing.
  - `@Composable fun FolderLookPreview(apps: List<AppEntry>, icons: IconLoader, modifier: Modifier = Modifier)`, public: a non-interactive `FolderTile` (64 dp, label "Folder") for the Settings screen, tagged `folder-look-preview`.

- [ ] **Step 1: Write the failing tests** in `GridPageTest`. Wrap content in `CompositionLocalProvider(LocalFolderLook provides look)`, adding a `look` parameter to the file's show helper.
  - `previewShowsAtMostItsCount`: a folder of 2 apps under GRID_3 shows 2 `folder-preview-icon` nodes. A folder of 10 apps shows 9 under GRID_3, 3 under STACK and 1 under FIRST.
  - `previewSkipsHiddenApps`: under FIRST, with the folder's first app missing from `apps` (hidden), the one preview icon is the second app (the node is under the tile with that app's icon). Assert the count is 1 and the folder's content description says 1 app.
  - `clearFolderStillTappable`: `FolderLook(opacity = 0)`. Clicking `folder-f` opens `folder-sheet`.
  - `fullScreenFolderFillsThePage`: `FolderLook(open = FULL_SCREEN)`. After opening, `folder-sheet`'s width equals the root width, within 1 dp.
  - `blurOnlyWhileOpen`: `FolderLook(blur = true)`. `grid-blurred` doesn't exist; after opening the folder it exists; after Back it doesn't.
  - `blurClearsWhenFolderCloses`: under the activity rule, `blur = true`. Open, then launch an app from the sheet, then `rule.activity.window.attributes.blurBehindRadius == 0` (API 31 attribute). If Robolectric doesn't expose it, assert through a fake: ledger a ruling.
- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*GridPageTest'`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :feature:pages:testDebugUnitTest`. Expected: PASS. All existing folder tests stay green; if any existing test fails, STOP and report per the owner's rules.
- [ ] **Step 5: Commit**: `feat: folders draw their look, preview styles, full-screen open and blur`

---

### Task 4: Settings → Folders

**Files:**
- Create:
  - `app/src/main/kotlin/net/cybercoretech/rewind/settings/FolderSettingsScreen.kt`
  - `app/src/test/kotlin/net/cybercoretech/rewind/settings/FolderSettingsScreenTest.kt`
- Modify:
  - `app/src/main/kotlin/net/cybercoretech/rewind/settings/SettingsScreen.kt` (a `settings-folders` ValueRow after Badges, `onOpenFolders: () -> Unit = {}`)
  - `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt` (`foldersOpen` state; provide `LocalFolderLook provides config.folders` next to `LocalBadges`)
  - `app/src/main/res/values/launcher_strings.xml`
  - `app/src/test/kotlin/net/cybercoretech/rewind/settings/SettingsScreenTest.kt`
  - `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeScreenTest.kt`

**Interfaces:**
- Consumes: Task 1's model and Task 3's `FolderLookPreview`.
- Produces:
  - `FolderSettingsScreen(look: FolderLook, onApply: ((FolderLook) -> FolderLook) -> Unit, onClose: () -> Unit, apps: List<AppEntry>, icons: IconLoader, modifier: Modifier = Modifier, blurSupported: Boolean = Build.VERSION.SDK_INT >= 31)`. Its root is tagged `folder-settings` and its close button `folders-close`, with `FolderLookPreview` at the top, using the first 9 of `apps`. It renders inside `CompositionLocalProvider(LocalFolderLook provides look)`.
  - Choice tags:
    - `folders-shape-<rounded|circle|squircle|square>`
    - `folders-color-<theme|custom>`
    - swatches `folders-swatch-<i>`, shown only when CUSTOM
    - `folders-opacity-<12|0|30|60|100>`
    - `folders-outline-<none|thin|thick>`
    - `folders-effect-<none|glow|scanlines|shadow|bevel>`
    - `folders-preview-<grid2|grid3|stack|first>`
    - `folders-open-<popup|full>`
    - switch row `folders-blur`, disabled with the hint `settings_folders_blur_needs_12` when `!blurSupported`
  - Each group sits in a `Modifier.selectableGroup()` Column.
  - **Settings row summary:** "<Shape> · <Theme|Custom> · <opacity>%", e.g. "Rounded · Theme · 12%".
- **Strings** (exact copy):
  - Title and sections: `settings_folders` "Folders", `folders_shape` "Shape", `folders_color` "Colour", `folders_opacity` "Opacity", `folders_outline` "Outline", `folders_effect` "Effect", `folders_preview` "Preview", `folders_open` "Open as", `folders_blur` "Blur behind open folder", `settings_folders_blur_needs_12` "Needs Android 12".
  - Shapes: "Rounded", "Circle", "Squircle", "Square".
  - Colours: "Match theme", "Custom".
  - Opacity: "Light 12%", "Clear 0%", "Medium 30%", "Strong 60%", "Solid 100%".
  - Outline: "None", "Thin", "Thick".
  - Effects: "None", "Glow", "Scanlines", "Shadow", "Bevel".
  - Previews: "2×2 grid", "3×3 grid", "Stack", "First app".
  - Open as: "Popup", "Full screen".
  - Swatch names: reuse the Badges colour names.

- [ ] **Step 1: Write the failing tests.**
  - `FolderSettingsScreenTest`:
    - `defaultsAreSelected`: `folders-shape-rounded`, `folders-color-theme`, `folders-opacity-12`, `folders-outline-none`, `folders-effect-none`, `folders-preview-grid2` and `folders-open-popup` are all selected, `folders-blur` is off, and `folders-swatch-0` doesn't exist.
    - `eachChoiceApplies`: tapping `folders-shape-circle`, `folders-opacity-60`, `folders-effect-bevel`, `folders-preview-stack` and `folders-open-full` each applies the matching field. Scroll first, then check `ops.last()(FolderLook())`.
    - `customShowsSwatches`: with `FolderLook(color = CUSTOM)`, tapping `folders-swatch-2` sets `customColor == BADGE_COLORS[2]`.
    - `blurDisabledBelow12`: with `blurSupported = false`, `folders-blur` is not enabled and the text "Needs Android 12" exists. With `true`, tapping it sets `blur == true`.
    - `previewFollowsTheLook`: with `FolderLook(preview = FIRST)` and 5 apps, the preview has 1 `folder-preview-icon`.
  - `SettingsScreenTest` `foldersRowShowsSummaryAndOpens`: `settings-folders-value` reads "Rounded · Theme · 12%", and a click calls `onOpenFolders`.
  - `HomeScreenTest` `folderLookReachesTheGrid`: a grid home with a folder of 3 apps and `folders = FolderLook(preview = FIRST)` shows 1 `folder-preview-icon`.
- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*FolderSettingsScreenTest' --tests '*SettingsScreenTest' --tests '*HomeScreenTest'`. Expected: the new tests FAIL.
- [ ] **Step 3: Implement.**
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: PASS; STOP and report if an existing test fails.
- [ ] **Step 5: Commit**: `feat: Folders settings screen`

---

### Task 5: Screenshot, docs, CI, phone check, PR

**Files:**
- Create: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/FolderLookScreenshotTest.kt`: one Roborazzi capture of a 4×2 strip of `FolderLookPreview`s in the Neon Grid pack:
  - Default
  - Circle + Glow
  - Squircle + Scanlines
  - Square + Bevel
  - Custom + Thick
  - Shadow
  - 3×3
  - Stack
- Also create its golden, copied to `docs/screenshots/folders/folder-looks.png`.
- Modify: `README.md` (a "📁 Folder looks" note under the grid/folders section, plus the image), `docs/device-checks.md` (a "## Folder looks" section, `[S25] [Ultra]` items for each setting, blur on and off, full screen, and a restart keeping all of it).

- [ ] **Step 1: Write the screenshot test,** record it with the repo's Roborazzi record task, and copy the PNG to `docs/screenshots/folders/`.
- [ ] **Step 2: Write the docs.**
- [ ] **Step 3: Run the CI line and the privacy gate.** Expected: BUILD SUCCESSFUL, and gate exit 0 for both APKs.
- [ ] **Step 4: Ultra check** (`ANDROID_SERIAL=R5CY8449KZF`):
  - back up the config;
  - try Circle + Glow, Bevel, preview Stack, Full screen and Blur on page-2, taking screenshots into the scratchpad only;
  - set every folder setting back to its default;
  - compare `pages`, `dock` and `folders == defaults` with the backup.
- [ ] **Step 5: Commit**: `docs: folder looks in the README and device checks`. Push `feat/folder-look` and open the PR (never merge).
