# Scanline app icon

Source: `rewind-icon-preview.svg` (108x108 canvas, rendered to `rewind-icon-preview.png`).

| Part | Value |
| --- | --- |
| Background | `#040308` (`drawable/ic_launcher_background.xml`) |
| Chevrons | `M54 36 L32 53 L54 70 Z` and `M77 36 L55 53 L77 70 Z` |
| Gradient | diagonal (32,36) to (64.71,79.29), which reproduces the SVG bounding-box diagonal (t = ((x-32)/45 + (y-36)/34)/2): `#22e6ff` at 0, `#9b6bff` at 0.5, `#ff2bd6` at 1 |
| Scanlines | seven gaps, 1.1 high, starting at y = 40, 44, 48, 52, 56, 60, 64, cut out of the path geometry |
| Glow | vector drawables cannot blur: a second copy, 1.14x, 20% alpha, behind the chevrons |
| Monochrome | chevrons only, solid white (`drawable/ic_launcher_monochrome.xml`) |

Layers are wired in `mipmap-anydpi-v26/ic_launcher.xml` and `ic_launcher_round.xml`.

## Safe zone

The adaptive-icon safe zone is the central 66x66 circle-safe area (x and y 21 to 87).
The chevrons span x 32 to 77 and y 36 to 70, inside it. The 1.14x glow copy spans about x 26.5 to 82.5, y 34 to 72, also inside.
