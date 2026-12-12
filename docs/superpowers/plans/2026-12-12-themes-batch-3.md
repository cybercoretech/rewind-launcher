# Themes batch 3 (Y2K Chrome) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** One built-in theme with a new drawn bubbles effect.

**Architecture:** A new `SurfaceEffect.BUBBLES` in the batch 1 pattern layer, with new `ShapeKind.BUBBLE`. `SPARKLE` is reused.

**Tech Stack:** Kotlin, Compose Canvas, Robolectric NATIVE pixel tests, Roborazzi.

**Spec:** docs/superpowers/specs/2026-12-12-themes-batch-3-design.md

## Global Constraints
- **Schema and names:** pack schema stays 1. Serial name `bubbles`; pack id `y2k-chrome`.
- **Readability:** pattern opacity ≤ 0.40. Text and muted text 4.5:1 and accent 3:1 over white and black wallpapers, at every pixel.
- **No additions:** no new fonts, images or dependencies, and no motion.
- **Commits:** end with "Project contributor" plus a Co-Authored-By line.

## Review Focus
1. A custom theme with Bubbles and failing colours: draws and never throws.
2. A zero or tiny canvas: no shapes and no crash.
3. Rotation: bubbles in the top-left 300 × 300 dp are unchanged.
4. Bubbles and sparkles stay inside their cell, so they never touch.
5. An older build given packId "y2k-chrome" falls back to Plain with its notice.

---

### Task 1: Model and pack
**Files:**
- `ThemePack.kt` (`BUBBLES`)
- `BuiltInPacks.kt`
- `RewindTheme.kt` (`PATTERN_EFFECTS`)
- `Surfaces.kt` (branch)
- Asset: `packs/y2k-chrome/pack.json`
- Pack lists in PackAssetsTest, PackCatalogTest, BadgeStyleTest (`NEON`), HomeContrastTest and PackScreenshotTest

**Steps:**
- [ ] RED (pack lists), then implement, then GREEN.
- [ ] Commit `feat: y2k chrome pack`.

### Task 2: Drawing and editor
**Files:**
- `Patterns.kt`
- ThemeEditor plus string `opt_bubbles` "Bubbles"
- Tests: PatternsTest, ThemeEditorTest

**Tests:**
- BUBBLES added to the determinism, stability and empty-canvas tests
- `bubblesAreUnrotatedBubblesAndAFewSparklesInsideTheirCells`
- `y2kChromeDrawsBubblesOverItsScrim`
- `y2kChromeKeepsTextReadableAtEveryPixel`
- The editor names "Bubbles"

**Steps:**
- [ ] RED, then implement, then GREEN.
- [ ] Commit `feat: draw y2k bubbles`.

### Task 3: Goldens, docs and device
- [ ] Goldens for the new pack only.
- [ ] Docs: `docs/screenshots/themes`, README (ten packs, roadmap line), CHANGELOG, device-checks, and the website (catalog, product, counts, swatch).
- [ ] S25 screenshot and gfxinfo, with config backup and restore.
- [ ] Commit `docs: y2k chrome`.
