# Themes part 2, batch 1: Memphis and Mall Rat

**Status:** owner chose "real new effects, not just recolours", in batches, then "just build" (2026-12-12). No mockup round.

## Intent
Two new built-in themes whose look comes from a new kind of effect, a scattered pattern drawn behind the home screen, not only from new colours. Batch 2 (VHS, LCD Pocket, Arcade) and batch 3 (Y2K Chrome) follow in their own PRs.

## Goals
- **Memphis:** bold 80s shapes on near-black: zigzag squiggles, outlined triangles, filled dots, half rings, in yellow, pink and cyan. Cream panels, round icon tiles.
- **Mall Rat:** 90s food-court confetti on deep purple: dense small strips, triangles and dots in aqua, purple and pink. Teal panels with glow.
- Two new effects anyone can pick in the theme editor: **Memphis shapes** (`memphis`) and **Confetti** (`confetti`).
- Text stays readable: every pixel of the pattern keeps text and muted text at 4.5:1 and the accent at 3:1, over a pure white or pure black wallpaper (the same worst case the scrim uses).

## Non-goals
- No motion (patterns are still), no new fonts, no image files: the app draws every shape.
- No changes to existing themes.

## Anti-goals
- A pattern that makes app names hard to read.
- A pattern that jumps around: the same screen always shows the same shapes, and a size change (rotation, split screen) does not reshuffle what was already on screen.

## How (calls I made)
- **Pattern opacity and scrim** are computed per theme: `ThemePack.patternLayer()`. Pattern colours (accent, accentAlt, glow) drawn over the scrim must keep the readability minimums over white and black. The scrim starts at the theme's normal value and rises only until the pattern fits at 20 % (`PATTERN_ALPHA`); the pattern then takes the highest opacity that fits, up to 40 %. Measured: a fixed scrim left Memphis's pattern at 1 % (invisible); 30 % needed a 0.87–0.89 scrim (wallpaper mostly hidden); 20 % needs about 0.79–0.80, close to Beveled's 0.82. Only the backdrop uses this scrim. Works on any drawable pack, so editor drafts are safe.
- **Layout:** a jittered grid anchored at the top-left; each cell holds one shape whose kind, offset, size, rotation and colour come from a fixed integer hash of the cell's column and row. Memphis cells 76 dp, confetti 26 dp (34 dp measured 1.8 % coverage, too faint). Deterministic, size-stable, no randomness at draw time.
- **Pack schema stays 1:** the two effects are new values of `SurfaceEffect`. An older Rewind given `packId` "memphis" falls back to Plain with its existing notice; an older Rewind meeting a custom theme with a new effect shows it as needing a fix (per-entry decode).
- Badge skin: both fall to the default red pill (no scanlines, bevel or glow rule matches Memphis; Mall Rat's glow panel gives the neon badge).
- Fonts from the existing set: Memphis Exo 2 display, Mall Rat Silkscreen display; system body for both.

## Left to the builder
Exact shape proportions and stroke widths, within the looks above.
