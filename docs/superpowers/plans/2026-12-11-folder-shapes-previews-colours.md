# Folder Shapes, Previews and Colours Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Seven new folder shapes plus Match icons; Fan, Line, Ring and Cascade previews; purple in the shared swatches; and a Palette/Square colour chooser behind a "+" swatch.

**Architecture:**
- The model gains enum values and pure colour helpers.
- The theme module draws the shapes as `GenericShape`s and resolves Match icons from the pack frame or the phone's mask.
- `FolderSheet` lays out the new previews.
- The app reads the phone's mask, provides it, and adds the new Settings choices and the chooser sheet.

**Tech Stack:** Kotlin, Jetpack Compose, kotlinx.serialization, Robolectric, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-11-folder-shapes-previews-colours-design.md`

## Global Constraints

- Old configs load unchanged. The saved names of the existing shapes and previews (`rounded`, `circle`, `squircle`, `square`, `grid2`, `grid3`, `stack`, `first`) don't change.
- New saved names: `pentagon`, `hexagon`, `octagon`, `diamond`, `star`, `shield`, `cloud`, `match_icons`; previews `fan`, `line`, `ring`, `cascade`.
- No new dependency, no new permission, no INTERNET. The privacy gate passes unchanged.
- Colours stay `#rrggbb` (`isHexColor`). Purple is `#9b5cff`, named "Purple", between cyan and green in `BADGE_COLORS`.
- Shapes and previews are Compose-only and static. Shape paths are built per size, not per frame. Nothing animates.
- Touch targets are at least 48 dp. The chooser opens on the Palette tab. The Square tab is reachable without dragging, via the hex field and adjustable semantics.
- Icon frames (`FrameShape`, `IconFrame.kt`) are read, never changed. Folder behaviour (open, drag, badges, labels, cover, sort) is unchanged.
- Commits use conventional prefixes, then the footer `Project contributor` and `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.

## Review Focus

1. **Match icons with no readable mask** (System icon style on a phone that returns null): the folder is drawn Rounded and nothing crashes. Covered in Task 2 (`matchFallsBackToRoundedWithoutMask`).
2. **Folders with fewer apps than a preview shows** (1 or 2 apps in Fan or Ring): the icons stay centred, with no division by zero in the angle math. Covered in Task 3 (`fanAndRingWithOneApp`).
3. **A per-folder colour that isn't a swatch** (picked in the chooser, then Folder options reopened): the "+" swatch shows that colour as the selected one. Covered in Task 5 (`plusSwatchShowsNonSwatchColour`).
4. **An invalid hex typed in the chooser** (`#12345`, `zzz`): Use is disabled and nothing is saved. Covered in Task 5 (`invalidHexDisablesUse`).
5. **Narrow shapes** (Star, Diamond, Shield) with the 3×3 preview: the icons stay inside the shape's inner area. Covered in Task 2 (`previewAreaFitsInside`) and by the Task 6 goldens.

---

### Task 1: Model — shapes, previews, purple, palette, HSV helpers

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/FolderLook.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/BadgeSettings.kt:79`
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/ColourMath.kt`
- Modify: `app/src/main/res/values/launcher_strings.xml` (`badges_color_purple`), `app/src/main/kotlin/net/cybercoretech/rewind/settings/BadgeSettingsScreen.kt:60` (`COLOR_NAMES` gains purple at index 2)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/FolderLookTest.kt`, `core/model/src/test/kotlin/net/cybercoretech/rewind/model/ColourMathTest.kt`

**Interfaces:**
- Produces:
  - `FolderShape.{PENTAGON, HEXAGON, OCTAGON, DIAMOND, STAR, SHIELD, CLOUD, MATCH_ICONS}`
  - `FolderPreview.{FAN, LINE, RING, CASCADE}`
  - `BADGE_COLORS` with `#9b5cff` at index 2
  - `val FOLDER_PALETTE: List<String>` (32 `#rrggbb`)
  - `data class Hsv(val h: Float, val s: Float, val v: Float)` (h 0..360, s and v 0..1)
  - `fun hsvToHex(hsv: Hsv): String`
  - `fun hexToHsv(hex: String): Hsv?`

- [ ] **Step 1: Write the failing tests**
  - `newShapesAndPreviewsRoundTrip`: a `FolderLook` with each new shape and each new preview encodes to its saved name and decodes back equal.
  - `oldNamesUnchanged`: `"rounded"` and `"grid2"` decode to `ROUNDED` and `GRID_2`.
  - `purpleSitsAfterCyan`: `BADGE_COLORS == listOf("#ff4fb8", "#5ee0ff", "#9b5cff", "#39ff6a", "#ffcc00", "#ff3b30", "#ffffff")`.
  - `paletteIs32DistinctHexIncludingSwatches`: size 32, all `isHexColor`, distinct ignoring case, and it contains every `BADGE_COLORS` entry.
  - `hsvRoundTrip`: for each palette colour, `hsvToHex(hexToHsv(c)!!)` equals `c`, ignoring case.
  - `hexToHsvRejectsBad`: `hexToHsv("#12345") == null` and `hexToHsv("zzz") == null`.
  - `pureHues`: `hsvToHex(Hsv(0f,1f,1f)) == "#ff0000"`, `hsvToHex(Hsv(120f,1f,1f)) == "#00ff00"`, `hsvToHex(Hsv(240f,1f,1f)) == "#0000ff"`.

- [ ] **Step 2: Run the tests and watch them fail**
  - Run: `./gradlew :core:model:test --tests '*FolderLookTest*' --tests '*ColourMathTest*'`
  - Expected: compile FAIL (unresolved `PENTAGON`, `FOLDER_PALETTE`, `hsvToHex`).

- [ ] **Step 3: Implement**
  - Add the enum values with their `@SerialName`s, after the existing ones, and update the `FolderPreview` doc line.
  - Insert purple into `BADGE_COLORS` at index 2.
  - `FOLDER_PALETTE`: 32 retro and neon colours ordered by hue, including all 7 swatches, with black and greys last.
  - `ColourMath.kt`: HSV↔RGB math rounding to the nearest byte, with lowercase hex output.
  - Add the string `badges_color_purple` ("Purple") and insert it into `COLOR_NAMES` at index 2.

- [ ] **Step 4: Run the tests and watch them pass**
  - Run the Step 2 command, plus `./gradlew :app:testDebugUnitTest --tests '*FolderSettingsScreenTest*' --tests '*FolderOptionsSheetTest*' --tests '*BadgeSettingsScreenTest*'`.
  - Expected: PASS. Swatch tests use `BADGE_COLORS[i]`, so they follow the shift. If a test hard-codes a hex at an index, fix the test to the new index and ledger a ruling.

- [ ] **Step 5: Commit** `feat: add folder shape, preview and palette values`

### Task 2: Theme — draw the new shapes, Match icons, inner areas

**Files:**
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/folders/FolderStyle.kt:53-59` and `folderBackground`
- Create: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/folders/FolderShapes.kt` (the path builders)
- Create: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/folders/IconMatch.kt`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/folders/FolderStyleTest.kt`, new `FolderShapesTest.kt`

**Interfaces:**
- Consumes: Task 1's enum values.
- Produces:
  - `fun FolderShape.toShape(size: Dp, matched: Shape? = null): Shape`. `MATCH_ICONS` returns `matched ?: RoundedCornerShape(size * 0.22f)`.
  - `fun Modifier.folderBackground(style: FolderStyle, size: Dp, matched: Shape? = null): Modifier`
  - `fun FolderShape.previewArea(): Float`: the fraction of the icon side the previews use. Circle stays 0.7, Rounded, Squircle and Square stay 1.0, and Match icons is 0.8.
  - `data class IconMatch(val choice: IconChoice, val mask: android.graphics.Path?)`
  - `val LocalIconMatch = staticCompositionLocalOf { IconMatch(IconChoice.Rewind, null) }`
  - `fun matchedFolderShape(match: IconMatch, frame: FrameShape): Shape`. System, Retro80 and Retro90 use the mask, scaled from 100 × 100 to the layout size, falling back to Rounded when the mask is null. Rewind and External use the frame: SQUIRCLE→Squircle, SQUARE→Square, CIRCLE→Circle, BEVEL→Square.
  - `@Composable fun rememberMatchedFolderShape(): Shape`: reads `LocalIconMatch` and `RewindTheme.current.pack.icons.frame`.

- [ ] **Step 1: Write the failing tests**
  - `everyShapeOutlineFitsItsBox`: for every `FolderShape` at 100×100, `createOutline(...).bounds` lies within 0..100 on both axes and is at least 80 wide or 80 tall.
  - `starContainsCentreNotCorner`: the star outline's path contains (50,50) and not (2,2).
  - `diamondExcludesCorners`: the diamond excludes (5,5) and includes (50,5).
  - `previewAreaFitsInside`: for every shape, a centred square of side `previewArea()*100` has all 4 corners inside the outline (Rounded, Squircle and Square exempt at 1.0).
  - `matchUsesFrameForRewind`: `matchedFolderShape(IconMatch(Rewind, null), FrameShape.CIRCLE)` is `CircleShape`.
  - `matchBevelIsSquare`: the BEVEL frame gives the same outline as `FolderShape.SQUARE.toShape(100.dp)`.
  - `matchUsesMaskForSystem`: a 100×100 triangle mask under System gives an outline excluding (95,5).
  - `matchFallsBackToRoundedWithoutMask`: System with a null mask gives the Rounded outline.

- [ ] **Step 2: Run the tests and watch them fail**
  - Run: `./gradlew :feature:theme:testDebugUnitTest --tests '*FolderShapesTest*' --tests '*FolderStyleTest*'`
  - Expected: compile FAIL (no `previewArea`, `IconMatch`, `matchedFolderShape`).

- [ ] **Step 3: Implement**
  - Build the polygons from points on a circle, with corners softened by a quadratic curve at each vertex (about 12 % of the side). The star is 10 points with an inner radius of about 0.5.
  - The shield has a flat top and curves to a point. The cloud has a flat base and 3 arcs.
  - Wrap each shape in a `GenericShape`.
  - `when` in `toShape` stays exhaustive.
  - Pick the inner areas so `previewAreaFitsInside` passes (roughly Diamond 0.5, Star 0.45, Shield 0.6, Pentagon 0.65, Hexagon 0.72, Octagon 0.8, Cloud 0.6).

- [ ] **Step 4: Run the tests and watch them pass**
  - Run the Step 2 command.
  - Expected: PASS.

- [ ] **Step 5: Commit** `feat: draw new folder shapes and resolve Match icons`

### Task 3: Pages — folder face uses the matched shape, inner areas and new previews

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/grid/FolderSheet.kt`. That covers the folder face (`folderBackground` calls at ~181, 183 and 202, the `area` at ~201), `CoverMark` (~254) and `FolderPreviewIcons` (~272).
- Test: create `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/grid/FolderPreviewTest.kt`

**Interfaces:**
- Consumes: `toShape(size, matched)`, `folderBackground(style, size, matched)`, `previewArea()`, `rememberMatchedFolderShape()` (Task 2).
- Produces: nothing new for other tasks.

- [ ] **Step 1: Write the failing tests** (a grid page with one folder holding 9 apps under `LocalFolderLook provides FolderLook(preview = …)`, counting `folder-preview-icon` nodes)
  - `fanShowsFive`, `lineShowsFour`, `ringShowsSix`, `cascadeShowsThree`.
  - `fanAndRingWithOneApp`: a 1-app folder shows 1 icon under Fan and under Ring, and the icon's centre is within 2 dp of the folder's centre.
  - `previewsStayInsideTheFolder`: under each new preview with the Star shape, every preview icon's bounds lie inside the folder tile's bounds.

- [ ] **Step 2: Run the tests and watch them fail**
  - Run: `./gradlew :feature:pages:testDebugUnitTest --tests '*FolderPreviewTest*'`
  - Expected: FAIL (`when` not exhaustive for the new previews, or counts wrong).

- [ ] **Step 3: Implement**
  - `val matched = rememberMatchedFolderShape()`, passed to every `folderBackground` and `toShape` call in the file.
  - `area = iconSize * look.shape.previewArea()`.
  - New `FolderPreviewIcons` branches:
    - **Fan:** up to 5 at `area*0.42`, rotated about −30°..30°, offset along an arc, the first drawn last in the middle.
    - **Line:** up to 4 at `area/4.4` in one centred `Row`.
    - **Ring:** up to 6 at `area*0.3`, on radius `area*0.32`, starting at the top. One app sits at the centre.
    - **Cascade:** up to 3 at `area*0.5`, stepping `area*0.14` down-right, centred, the first on top.
  - Every icon keeps the `folder-preview-icon` tag.

- [ ] **Step 4: Run the tests and watch them pass**
  - Run the Step 2 command, plus `./gradlew :feature:pages:testDebugUnitTest --tests '*GridPageTest*' --tests '*FolderDragOutTest*'`.
  - Expected: PASS.

- [ ] **Step 5: Commit** `feat: add fan, line, ring and cascade folder previews`

### Task 4: App — phone mask, provide Match icons, new Settings choices

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/home/SystemIconMask.kt`
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/MainActivity.kt` (mask state refreshed in `onResume`, passed down)
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt:201` (`LocalIconMatch provides …` next to `LocalFolderLook`)
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/FolderSettingsScreen.kt:52` (`SHAPES`, the preview list, the preview provider at ~97)
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/FolderOptionsSheet.kt:45` (`OPTION_SHAPES`, preview provider)
- Modify: `app/src/main/res/values/launcher_strings.xml` (shape and preview labels)
- Test: `app/src/test/.../settings/FolderSettingsScreenTest.kt`, `FolderOptionsSheetTest.kt`, new `app/src/test/.../home/SystemIconMaskTest.kt`

**Interfaces:**
- Consumes: Task 1's enums, Task 2's `IconMatch` and `LocalIconMatch`.
- Produces: `object SystemIconMask { fun read(): android.graphics.Path? }`. It builds an `AdaptiveIconDrawable` from two `ColorDrawable`s and returns a copy of `iconMask`, or null if that throws.

- [ ] **Step 1: Write the failing tests**
  - `everyShapeIsOffered` (FolderSettingsScreenTest): for each `FolderShape`, the node `folders-shape-<name lowercase>` exists. Clicking `folders-shape-star` sets `look.shape == STAR`, and clicking `folders-shape-match_icons` sets `MATCH_ICONS`.
  - `everyPreviewIsOffered`: the same with `folders-preview-<name lowercase>` for all 8 previews (use the existing preview tag pattern in that screen; if it differs, follow it and ledger).
  - `optionsOfferEveryShape` (FolderOptionsSheetTest): `fo-shape-<name>` exists for every shape, and clicking `fo-shape-hexagon` sets `folder.options.shape == HEXAGON`.
  - `maskReadsOnRobolectric` (SystemIconMaskTest): `SystemIconMask.read()` returns a non-null, non-empty path.

- [ ] **Step 2: Run the tests and watch them fail**
  - Run: `./gradlew :app:testDebugUnitTest --tests '*FolderSettingsScreenTest*' --tests '*FolderOptionsSheetTest*' --tests '*SystemIconMaskTest*'`
  - Expected: FAIL (nodes missing, `SystemIconMask` unresolved).

- [ ] **Step 3: Implement**
  - Labels for the new shapes and previews.
  - Both shape lists list every `FolderShape` in enum order, and the preview list lists every `FolderPreview`.
  - In `MainActivity`, hold `var iconMask by mutableStateOf(SystemIconMask.read())` and re-read it in `onResume`.
  - `HomeScreen` and both settings previews provide `IconMatch(IconChoice.parse(config.iconChoice) ?: IconChoice.Rewind, mask)`. Thread the mask through existing parameters the same way `homePressed` is passed; Settings previews can read it from the same state.
  - If a new parameter is needed on a public composable, add it with a default so existing callers and tests compile, and ledger it.

- [ ] **Step 4: Run the tests and watch them pass**
  - Run the Step 2 command.
  - Expected: PASS.

- [ ] **Step 5: Commit** `feat: offer new folder shapes and previews, match the icon shape`

### Task 5: App — the colour chooser and the "+" swatch

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/ColourChooserSheet.kt`
- Modify: `FolderSettingsScreen.kt:107-113` and `FolderOptionsSheet.kt:95-101` (the "+" swatch after the swatches, opening the sheet)
- Modify: `app/src/main/res/values/launcher_strings.xml` (`colour_chooser_title`, `colour_chooser_palette`, `colour_chooser_square`, `colour_chooser_hex`, `colour_chooser_use`, `colour_chooser_invalid`, `colour_more`)
- Test: create `app/src/test/kotlin/net/cybercoretech/rewind/settings/ColourChooserSheetTest.kt`; extend `FolderSettingsScreenTest.kt`, `FolderOptionsSheetTest.kt`

**Interfaces:**
- Consumes: `FOLDER_PALETTE`, `Hsv`, `hsvToHex`, `hexToHsv` (Task 1), and the existing `Swatch`.
- Produces: `@Composable fun ColourChooserSheet(initial: String, preview: @Composable (String) -> Unit, onUse: (String) -> Unit, onClose: () -> Unit)`. Test tags:
  - `cc-tab-palette`, `cc-tab-square`
  - `cc-cell-<index>`
  - `cc-square`, `cc-hue`
  - `cc-hex` (text field)
  - `cc-use`, `cc-cancel`

- [ ] **Step 1: Write the failing tests**
  - `opensOnPaletteAndUsesTappedColour`: the palette is shown first. Tap `cc-cell-5`, then `cc-use`: `onUse` gets `FOLDER_PALETTE[5]`.
  - `typedHexIsUsed`: replace `cc-hex` text with `#123abc`, then Use: `onUse("#123abc")`.
  - `invalidHexDisablesUse`: type `#12345` and `cc-use` is not enabled; `zzz` gives the same. `onUse` is never called.
  - `cancelChangesNothing`: tap a cell, then `cc-cancel`: `onUse` is not called and `onClose` is called once.
  - `squareTabSetsColour`: open `cc-tab-square`, click the right-top of `cc-square` (full saturation, full brightness), then Use: the result's `hexToHsv` has s > 0.9 and v > 0.9.
  - `hueIsAdjustableWithoutDrag`: `cc-hue` has `ProgressBarRangeInfo` and a `SetProgress` action. Calling it with 240 makes `cc-hex` show a hue near blue (h within 235..245 per `hexToHsv`).
  - `plusSwatchOpensChooserAndSaves` (FolderSettingsScreenTest): with Custom on, tap `folders-swatch-more`, tap `cc-cell-0`, then Use: `look.customColor == FOLDER_PALETTE[0]`.
  - `plusSwatchShowsNonSwatchColour` (FolderOptionsSheetTest): a folder whose `options.color = "#123abc"` has `fo-swatch-more` selected, and no `fo-swatch-<i>` is selected.

- [ ] **Step 2: Run the tests and watch them fail**
  - Run: `./gradlew :app:testDebugUnitTest --tests '*ColourChooserSheetTest*' --tests '*FolderSettingsScreenTest*' --tests '*FolderOptionsSheetTest*'`
  - Expected: compile FAIL (no `ColourChooserSheet`).

- [ ] **Step 3: Implement**
  - The sheet is drawn over the screen like the other Rewind sheets, with `BackHandler` closing it. From top to bottom:
    - the preview;
    - the tabs;
    - the Palette tab: a `LazyVerticalGrid` of 48 dp cells, each reading its hex;
    - or the Square tab: the square on the left, drawn with two gradients (dot moved by tap or drag), and a vertical hue bar on the right with `progressSemantics` and `setProgress`;
    - the hex field;
    - Cancel and Use.
  - The state is one `hex` string. Palette taps, square and hue moves, and typing all write it.
  - "+" swatch tag: `folders-swatch-more` or `fo-swatch-more`. It is selected when the current colour isn't in `BADGE_COLORS`, and it shows that colour. Its label is "More colours".

- [ ] **Step 4: Run the tests and watch them pass**
  - Run the Step 2 command.
  - Expected: PASS.

- [ ] **Step 5: Commit** `feat: add a palette and square colour chooser for folders`

### Task 6: Goldens, docs and device check

**Files:**
- Modify: `app/src/test/kotlin/net/cybercoretech/rewind/screenshots/FolderLookScreenshotTest.kt` (new tests)
- Create goldens: `folder-shapes.png`, `folder-previews.png`, `colour-chooser-palette.png`, `colour-chooser-square.png`
- Modify: `README.md`, `CHANGELOG.md` (Unreleased), `docs/device-checks.md` (a "Folder shapes, previews and colours" section)

- [ ] **Step 1: Write the screenshot tests**
  - `allShapes`: one row per shape, each a folder of 4 apps with Glow and Thin outline.
  - `allPreviews`: the 8 previews on Rounded with 9 apps, plus Star with Fan.
  - `chooserPalette`, `chooserSquare`.

- [ ] **Step 2: Record and look**
  - Run: `./gradlew :app:recordRoborazziDebug --tests '*FolderLookScreenshotTest*'`
  - Open each new PNG and check:
    - shapes are recognisable and centred;
    - no preview icon pokes outside its shape;
    - Glow follows the edge;
    - chooser text isn't clipped.
  - Existing goldens must be unchanged: `git status app/src/test/screenshots` lists only the 4 new files.

- [ ] **Step 3: Verify**
  - Run: `./gradlew :app:verifyRoborazziDebug :core:model:test :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest :app:testDebugUnitTest lint`
  - Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Docs**
  - README folder section: the new shapes, Match icons, previews and chooser.
  - CHANGELOG Unreleased entry.
  - device-checks: list what was checked by hand on the S25 (Match icons under Rewind and System styles, Square tab drag, TalkBack on the hue bar).

- [ ] **Step 5: Device check on the S25** (owner plugs it in; scripted over adb)
  - Install the debug build.
  - Back up `files/config.json` first, set shapes and previews via Settings by script, screenshot, then restore the config and compare it byte-for-byte.

- [ ] **Step 6: Commit** `docs: folder shapes, previews and colour chooser` (goldens and docs)
