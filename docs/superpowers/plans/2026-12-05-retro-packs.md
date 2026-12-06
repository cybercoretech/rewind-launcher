# Retro Icon Packs Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Two built-in icon styles, Retro 80s and Retro 90s, with 20 original drawings each and era treatment for every other app.

**Architecture:** `IconChoice` gains `Retro80`/`Retro90`. Art lives as text grids in `feature/theme/src/main/assets/retro/{80s,90s}/<glyph>.txt` with a palette per pack; `RetroIcons` parses and draws them (and the era treatment of an app's own icon). `ThemedIcons` routes retro choices and retro overrides to it.

**Tech Stack:** Kotlin 2.2.21, Android Canvas, Compose, Robolectric sdk 35, Roborazzi.

**Spec:** `docs/superpowers/specs/2026-12-05-retro-packs-design.md`

## Global Constraints

- Glyph kinds = `REWIND_GLYPHS` (20 names). Every pack has a grid for each.
- 80s grids 16×16; 90s grids 32×32. `.` = transparent; other characters index the pack palette; unknown characters are an error at parse time (tests), skipped at run time.
- Hard edges: no filtering when drawing cells; cells snap to whole pixels.
- Retro choices draw their own tile (`drawsOwnTile = true`) and never use the theme frame or tint.
- Encodings: `retro80`, `retro90` (choice); override sources `retro80`, `retro90` with a glyph name.
- Strings: `icons_retro80` "Retro 80s", `icons_retro90` "Retro 90s". Commit footer as usual.
- CI line + both privacy gates.

## Review Focus

1. A grid file missing or malformed at run time → the app's era-treated own icon, no crash — Task 2 `missingArtFallsBackToTreatment`.
2. Transparent or tiny own icons (alpha, 1×1) quantise without crashing — Task 2 `treatmentHandlesTransparentIcons`.
3. Odd icon sizes (e.g. 97 px) keep hard pixel edges, no blurred cells — Task 2 `cellsHaveHardEdges`.
4. Old layouts and `pack:` choices keep parsing — Task 1 `existingChoicesStillParse`.
5. A retro override while a pack or Rewind is selected draws the retro art (not the theme frame) — Task 4 `retroOverrideUnderRewind`.

---

### Task 1: Model
**Files:** `core/model/.../Config.kt` (IconChoice), `IconOverride.kt`; test `IconChoiceRetroTest.kt`.
**Produces:** `IconChoice.Retro80`, `IconChoice.Retro90` (encode/parse); `const val ICON_RETRO80 = "retro80"`, `ICON_RETRO90 = "retro90"`; overrides with these sources need a name in `REWIND_GLYPHS` (message `"icon override for '<pkg>' glyph '<n>' is not a Rewind glyph"`).
- [ ] Tests: `retroChoicesRoundTrip`, `existingChoicesStillParse`, `retroOverridesNeedAGlyphName`. Run `:core:model:test` → FAIL, implement, PASS. Commit `feat: retro icon choices in the layout`.

### Task 2: Grid engine
**Files:** create `feature/theme/.../icons/RetroIcons.kt`; test `RetroIconsTest.kt`.
**Produces:**
- `enum class RetroEra(val cells: Int, val dir: String) { EIGHTIES(16, "80s"), NINETIES(32, "90s") }`
- `class RetroGrid(val width: Int, val height: Int, val pixels: IntArray /* ARGB, 0 = clear */)`; `fun parseRetroGrid(text: String, palette: Map<Char, Int>): RetroGrid` (throws `IllegalArgumentException` naming the bad char/row)
- `val RETRO80_PALETTE: Map<Char, Int>`, `val RETRO90_PALETTE: Map<Char, Int>`
- `class RetroIcons(private val read: (String) -> String?)` with `fun art(era: RetroEra, glyph: String, size: Int): Bitmap?` (tile + grid; cached grids) and `fun treated(era: RetroEra, own: Drawable, size: Int): Bitmap` (80s: shrink to 16×16, nearest palette colour, alpha < 128 clear; 90s: 24×24 centred on the tile, 4×4 ordered dither to the 90s palette).
- [ ] Tests: `parsesAGrid`, `badCharacterIsAnError`, `artDrawsTheGridOnItsTile` (2×2 test grid via a fake reader; centre cell colour, tile corner colour), `cellsHaveHardEdges` (97 px: every pixel is a palette or tile colour), `treatmentQuantisesToThePalette`, `treatmentHandlesTransparentIcons`, `missingArtFallsBackToTreatment` (art returns null for a missing file). Commit `feat: draw retro grids and era-treated icons`.

### Task 3: The art
**Files:** create 40 files under `feature/theme/src/main/assets/retro/80s/*.txt` and `retro/90s/*.txt`; test `RetroArtTest.kt`; screenshot test `RetroPacksScreenshotTest.kt` → `docs/screenshots/icons/retro-packs.png`.
- [ ] Tests: `everyGlyphHasArtInBothEras` (parses all 40 with the real palettes, sizes 16/32, none blank). Draw the grids (original generic objects), record the golden, review it. Commit `feat: Retro 80s and 90s art`.

### Task 4: Wiring
**Files:** `ThemedIcons.kt`, `ThemedIconLoader.kt`, `themedIconsFor` (reads assets), `IconChooser.kt`, `SettingsScreen.kt` (label), `ChangeIconSheet.kt` (sources), strings; tests in `ThemedIconsTest`, `IconChooserTest`, `ChangeIconSheetTest`.
**Consumes:** Tasks 1–3. **Produces:** `ThemedIcons(…, retro: RetroIcons? = null)`; under `Retro80/90`: matched glyph → `art`, else `treated`; overrides: retro source → `art` under any choice; own/pack override under a retro choice → `treated(that drawable)`; Rewind glyph override under a retro choice → that era's art for the same glyph.
- [ ] Tests: `retroChoiceDrawsArtForMatchedApps`, `retroChoiceTreatsOtherApps`, `retroOverrideUnderRewind`, `packOverrideUnderRetroIsTreated`; IconChooserTest `retroRowsAreListed` (`icons-retro80`, `icons-retro90` pick); ChangeIconSheetTest `retroSourcePicks` (`ci-source-retro80` → `ci-icon-phone` → `(key,"retro80","phone")`). Commit `feat: Retro 80s and 90s in Settings → Icons and Change icon`.

### Task 5: Docs, CI, phone check, PR
- [ ] README section under 🧩 Icons with the golden; device checks; CI line + gates; Ultra: back up, pick Retro 80s then 90s (screenshots), back to Rewind, config identical; push `feat/retro-packs`, open the PR (no merge).
