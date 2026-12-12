# Themes part 2, batch 2: VHS, LCD Pocket and Arcade

**Status:** the owner chose "real new effects, not just recolours", in batches, then "just build" (2026-12-12). This batch follows batch 1 (PR #49) the same way. No mockup round.

## Intent
Three new built-in themes. Each one's look comes from a new drawn backdrop effect, not only from new colours. Batch 3 (Y2K Chrome) follows in its own PR.

## Goals
- **VHS:** a paused tape on a dark blue-black background. Broken tracking bands run across the screen: short red and cyan dashes, each with a colour-fringe ghost, plus a little white noise between the bands. VT323 display font and a tape-counter page indicator.
- **LCD Pocket:** a backlit handheld LCD in olive and lime. A fine pixel grid covers the whole backdrop. Square tiles, Silkscreen display font and an LED indicator.
- **Arcade:** a space-shooter starfield on deep navy. Square pixel stars from 1.5 to 4 dp and a few four-point sparkles, in yellow, magenta and cyan. Round "button" tiles and glowing panels.
- **Three new effects anyone can pick in the theme editor:** **Tape tracking** (`tracking`), **LCD pixels** (`lcd`) and **Starfield** (`starfield`).
- **Readability:** same rule as batch 1. Every pixel of the effect keeps text and muted text at 4.5:1 and the accent at 3:1, over a pure white and a pure black wallpaper.

## Non-goals
- No motion (no rolling tracking bar, no twinkling), no new fonts and no image files.
- No changes to existing themes or effects.
- No copy of any real console's or tape brand's look, name or exact palette.

## Anti-goals
- An effect that makes app names hard to read.
- A backdrop that reshuffles: the same screen always shows the same marks, and a size change does not move marks that were already on screen.
- A grid so dense that the wallpaper disappears.

## Approaches
1. **(Chosen) Reuse batch 1's pattern layer.** The three effects join `patternLayer()`, so the scrim and opacity are checked the same way. Each is drawn into one layer at the pattern opacity. Readability proof, editor support and the "never reshuffle" property all carry over.
2. **Hand-tuned fixed opacity per effect, like scanlines and the horizon grid.** Cheaper, but there's no readability guarantee for custom colours in the editor. Rejected.
3. **Bitmap textures.** This conflicts with "no image files", and textures don't scale cleanly. Rejected.

## How (calls I made)
- **Effects join the pattern effects:** `tokensOf` sets `pattern = patternLayer()` for MEMPHIS, CONFETTI, TRACKING, LCD and STARFIELD.
- **Tracking layout:**
  - Rows 20 dp tall, anchored top-left. A row is a tracking band when `hash(row) % 4 == 0` (my call while building: one in six looked likely to be too sparse; not measured).
  - A band row puts one dash in each 32 dp column. Most cells have a dash (`hash % 5 != 0`). Each dash is 8–28 dp long and 3 dp thick, red or cyan, with a ghost of the other colour 2 dp to the right.
  - Other rows get a rare white noise fleck (one cell in 9): 2–5 dp long and 1.5 dp thick.
- **LCD:** 1 dp lines every 6 dp, both ways, in the glow colour, starting at (0, 0). It covers about 31 % of pixels before opacity. A bigger canvas only adds lines.
- **Starfield:**
  - 34 dp cells, one in three left empty.
  - Kinds: square pixel stars of 1.5–4 dp (continuous, not three fixed sizes), and a sparkle (four-point star reaching 3–8 dp, one in 7 drawn shapes).
  - Nothing is rotated: pixel art stays axis-aligned.
- **Pack schema stays 1:** the new values are added to `SurfaceEffect`. Older builds fall back as in batch 1.
- **Packs:**
  - **VHS:** square frame, flat panels, flicker page transition, counter indicator.
  - **LCD Pocket:** square frame, flat panels, block scroller, LED indicator.
  - **Arcade:** circle frame, glow panels, Orbitron display font.
  - Colours are chosen to pass the pack validator. Scrims are computed by `patternLayer()` and recorded in PackAssetsTest.

## Left to the builder
Exact palettes within the looks above (must pass validation and outline 3:1), and the sparkle's exact proportions.
