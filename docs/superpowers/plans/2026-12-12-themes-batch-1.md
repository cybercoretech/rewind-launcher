# Themes batch 1 (Memphis, Mall Rat) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Two built-in themes with a new drawn pattern effect each.
**Architecture:** New `SurfaceEffect` values, a pure readability-bounded `patternAlpha()` in core model, a pure deterministic shape layout plus drawing in `Surfaces.kt`, two bundled `pack.json` files.
**Tech Stack:** Kotlin, Compose Canvas, Robolectric NATIVE pixel tests, Roborazzi.
**Spec:** docs/superpowers/specs/2026-12-12-themes-batch-1-design.md

## Global Constraints
- Pack schema stays 1; serial names `memphis`, `confetti`; ids `memphis`, `mall-rat`.
- Pattern opacity ≤ 0.40; text and muted 4.5:1, accent 3:1 over white and black wallpaper at every pixel.
- No new fonts, images or dependencies. Commits end with "Project contributor" + Co-Authored-By.

## Review Focus
1. A custom theme in the editor using Memphis shapes with colours that fail readability: preview draws, never throws (patternAlpha 0 or scrimAlphaOrMax).
2. Plain-like theme (glow black) with Confetti: black shapes still bounded by patternAlpha.
3. Tiny or zero-size canvas (widget host, preview at 0 height): no crash, no infinite loop.
4. Rotation: shapes in the top-left area unchanged between portrait and landscape sizes.
5. Older build reading a backup with packId "mall-rat": Plain fallback with notice (existing path).

---

### Task 1: Model, packs
**Files:** `core/model/.../theme/ThemePack.kt`, `PackValidation.kt`, `BuiltInPacks.kt`; assets `feature/theme/src/main/assets/packs/{memphis,mall-rat}/pack.json`; tests `core/model/.../PackValidationTest.kt`, `feature/theme/.../PackAssetsTest.kt`.
**Produces:** `SurfaceEffect.MEMPHIS`, `SurfaceEffect.CONFETTI`; `fun ThemePack.patternAlpha(): Float`; `const val PATTERN_MAX_ALPHA = 0.40f`; `BuiltInPacks.IDS` + "memphis", "mall-rat".
- [ ] Tests: `patternAlphaKeepsReadability` (for memphis-like pack: > 0, ≤ 0.40, and at that alpha every colour composite passes; at +0.01 one fails unless at max); `patternAlphaZeroWhenNothingFits`; `patternAlphaNeverThrowsOnInvalidDrawable`; PackAssetsTest expects the two new dirs with their scrims.
- [ ] RED, implement, GREEN; commit `feat: memphis and mall rat packs with pattern effects`.

### Task 2: Drawing
**Files:** `feature/theme/.../ui/Patterns.kt` (new), `Surfaces.kt`; `app/.../settings/ThemeEditor.kt` + strings (`opt_memphis` "Memphis shapes", `opt_confetti` "Confetti"); tests `feature/theme/.../PatternsTest.kt`.
**Produces:** `internal fun patternShapes(style: SurfaceEffect, width: Float, height: Float, density: Float): List<PatternShape>`.
- [ ] Tests: `layoutIsDeterministic`, `layoutIsStableAcrossSizes` (shapes with centre inside 300×300 dp equal for 360×800 and 800×360), `emptyCanvasHasNoShapes`, `memphisDrawsShapes` / `confettiDrawsShapes` (pixels differ from scrim), `everyPixelKeepsTextReadable` (both packs, white and black under, every pixel: text and muted ≥ 4.5, accent ≥ 3).
- [ ] RED, implement, GREEN; commit `feat: draw memphis shapes and confetti`.

### Task 3: Goldens, docs, device
- [ ] PackScreenshotTest goldens `memphis-list`, `mall-rat-list` (+ grid), copy to `docs/screenshots/themes/`; README, CHANGELOG, website catalog; S25 check by adb with config backup/restore; commit `docs: memphis and mall rat`.
