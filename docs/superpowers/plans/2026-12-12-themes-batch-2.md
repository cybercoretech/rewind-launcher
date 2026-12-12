# Themes batch 2 (VHS, LCD Pocket, Arcade) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Three built-in themes, each with a new drawn backdrop effect.

**Architecture:**
- Three new `SurfaceEffect` values join the batch 1 pattern layer (`patternLayer()`, one saveLayer at the pattern opacity).
- Layouts are pure and deterministic, in `Patterns.kt`.
- Three bundled `pack.json` files.

**Tech Stack:** Kotlin, Compose Canvas, Robolectric NATIVE pixel tests, Roborazzi.

**Spec:** docs/superpowers/specs/2026-12-12-themes-batch-2-design.md

## Global Constraints
- **Schema and names:** pack schema stays 1. Serial names `tracking`, `lcd`, `starfield`. Pack ids `vhs`, `lcd-pocket`, `arcade`.
- **Readability:** pattern opacity ≤ 0.40. Text and muted text 4.5:1 and accent 3:1 over white and black wallpaper, at every pixel.
- **No additions:** no new fonts, images or dependencies, and no motion.
- **Commits:** end with "Project contributor" plus a Co-Authored-By line.

## Review Focus
1. A custom theme in the editor using each new effect with failing colours: it draws and never throws.
2. A tiny or zero-size canvas: no crash and no endless loop (the LCD line loops in particular).
3. Rotation: marks in the top-left 300 × 300 dp stay the same between portrait and landscape.
4. The LCD grid must not hide the wallpaper. The pattern opacity is bounded, and the coverage is pinned by a test.
5. An older build reading a backup with packId "vhs" falls back to Plain with its notice (existing path).

---

### Task 1: Model and packs
**Files:**
- `core/model/.../theme/ThemePack.kt`
- `BuiltInPacks.kt`
- `feature/theme/.../ui/RewindTheme.kt` (`PATTERN_EFFECTS`)
- Assets: `packs/{vhs,lcd-pocket,arcade}/pack.json`
- Pack-list tests: PackAssetsTest, PackCatalogTest, BadgeStyleTest, HomeContrastTest, PackScreenshotTest

**Produces:** `SurfaceEffect.TRACKING`, `LCD`, `STARFIELD`; `BuiltInPacks.IDS` gains "vhs", "lcd-pocket" and "arcade".

- [ ] Tests:
  - PackAssetsTest expects the new directories and their computed scrims.
  - `patternPacksShowTheirPattern` covers the new packs.
  - The pack lists include them.
- [ ] RED, then implement, then GREEN.
- [ ] Commit `feat: vhs, lcd pocket and arcade packs`.

### Task 2: Drawing
**Files:**
- `Patterns.kt`
- `Surfaces.kt`
- `app/.../settings/ThemeEditor.kt` plus strings: `opt_tracking` "Tape tracking", `opt_lcd` "LCD pixels", `opt_starfield` "Starfield"
- Tests: `PatternsTest`, `ThemeEditorTest`

**Tests:**
- `trackingLayoutIsDeterministicAndStable`
- `starfieldShapesAreAxisAligned`
- `lcdGridCoversAboutAThird` (between 0.25 and 0.40 of pixels before opacity)
- `newEffectsDrawSomething`
- `emptyCanvasHasNoShapes` for the new effects
- `everyPixelKeepsTextReadable` extended to the three packs
- The editor offers the three labels

**Steps:**
- [ ] RED, then implement, then GREEN.
- [ ] Commit `feat: draw tape tracking, lcd pixels and starfield`.

### Task 3: Goldens, docs and device
- [ ] PackScreenshotTest goldens for the new packs, copied to `docs/screenshots/themes/`.
- [ ] README, CHANGELOG, `docs/device-checks.md`, and the website (catalog, product, landing page, themes page, swatches).
- [ ] S25 check over adb with config backup and restore: screenshots to `docs/screenshots/s25/`, plus gfxinfo paging.
- [ ] Commit `docs: vhs, lcd pocket and arcade`.
