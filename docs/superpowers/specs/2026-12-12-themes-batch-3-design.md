# Themes part 2, batch 3: Y2K Chrome

**Status:** owner chose "real new effects, not just recolours", in batches, then "just build" (2026-12-12). This batch follows batches 1 (PR #49) and 2 (PR #51) the same way. No mockup round. This is the last of the six themes the README promised.

## Intent
Build one new theme, Y2K Chrome. Its look comes from a new drawn backdrop effect, not only from new colours.

## Goals
- **Y2K Chrome:** a turn-of-the-millennium look.
  - Backdrop: glossy bubbles and four-point sparkles, in ice blue, lilac and chrome grey, on deep blue.
  - Each bubble is an outlined circle with a small highlight arc at its upper left. The light always comes from the same side.
  - Dark glossy squircle tiles with a silver rim and light glyphs, silver glowing panels and Exo 2 headings.
- **New effect:** **Bubbles** (`bubbles`), which anyone can pick in the theme editor.
- **Readability:** same rule as batches 1 and 2. Every pixel of the effect keeps text and muted text at 4.5:1 and the accent at 3:1, over a pure white and a pure black wallpaper.

## Non-goals
- No motion, no new fonts and no image files.
- No real chrome gradients or reflections in the backdrop. Gloss is suggested by the highlight arcs only.
- No changes to existing themes.

## Anti-goals
- A backdrop that makes app names hard to read.
- A backdrop that reshuffles when the screen size changes.
- Highlights pointing different ways (bubbles are never rotated).

## Approaches
1. **(Chosen) Reuse the pattern layer from batches 1 and 2.** Bubbles and sparkles are new entries in the same hashed cell grid, drawn into one layer at the computed opacity. The readability proof, editor support and size stability all carry over.
2. **Gradient "liquid chrome" blobs.** These need multi-stop gradients whose colours the readability check can't bound pixel by pixel, unless every gradient stop is also checked. Rejected: more risk for one theme.
3. **Recolour an existing effect (confetti in silver).** The owner asked for real new effects. Rejected.

## How (calls I made)
- **Effect:** `SurfaceEffect.BUBBLES` joins the pattern effects (`tokensOf` → `patternLayer()`).
- **Bubbles layout:**
  - 80 dp cells, one in three left empty.
  - Three bubbles for every sparkle.
  - Radius 6–10 dp: bubbles are drawn at that radius, and sparkles reach twice it, at most 20 dp. That equals the cell margin (0.25 × 80 dp), so no mark ever leaves its cell.
  - Not rotated.
- **Bubble drawing:**
  - A 2 dp ring.
  - A highlight arc at 0.6 × radius: 1.5 dp wide, from 200° to 250°, so it sits up and to the left.
  - Both are in the shape's colour, drawn opaque into the one layer.
- **Pack (`y2k-chrome`, "Y2K Chrome"):**
  - Colours: background #0c1a2e, ice-blue accent #7fe3ff, lilac second colour #c9a7ff, chrome-grey glow #a9b8c9.
  - Silver surface #c9d3df with dark text. Tiles #1d2b44 at 0.9 with a silver #c9d3df rim, glyphs #e8f0f8 → #7fe3ff.
  - Changed after the S25 check: silver tiles washed out colourful icon packs, and dark glyphs vanished on the tile-less List page.
  - Squircle frame, glow panels, fade page transition, wave scroller, dots indicator.
  - Fonts: Exo 2 display, system body.
  - Pack schema stays 1.
- **Badge:** glow panels give the neon badge.

## Left to the builder
The exact colours. They must pass validation and give 3:1 outlines.
