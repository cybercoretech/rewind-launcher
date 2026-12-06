# Retro 80s and 90s icon packs — design

**Why:** the owner wants era icon looks built into Rewind: an 80s pixel pack and a 90s beveled pack, original art in the spirit of each era, never copies of real products' icons. Item 4c of the icon-pack work (#17 previews, #18 Change icon merged).

## Decided with the owner

- **Own fixed colours:** both packs ignore the theme's tint and frame and look the same under every theme. They are separate choices in Settings → Icons: Rewind, Retro 80s, Retro 90s, System, then installed packs.
- **Retro 80s:** 16×16 pixel icons in Rewind's own 16-colour palette on a black tile with a pixel border, scaled with hard edges.
- **Retro 90s:** 32×32 icons on a light-grey tile with a 3D bevel (light top-left, dark bottom-right) and dithered shading.
- **Uncovered apps get the era treatment:** 80s — the app's own icon shrunk to 16×16 and recoloured to the palette; 90s — the own icon on the beveled tile, reduced to the era's colours with ordered dithering.
- **Coverage:** the same 20 kinds as Rewind's glyphs, matched the same way (component, package, default-app role).
- **Change icon:** both packs are sources there too; under a retro choice, custom icons get the era treatment.
- **Storage:** two new icon choices (`retro80`, `retro90`). ⚠️ Older builds refuse a layout with one selected.

## Approaches considered

- **A. Character grids in the repo, drawn by code (chosen).** Each icon is a small text grid (one character per pixel, a palette per pack); the icon engine draws the grid cell by cell at any size with hard edges. Art stays easy to read, review and extend.
- **B. Bundled picture files.** Blurry or blocky at sizes they weren't made for, harder to edit. Rejected.

Builder's refinement of A (stated to the owner as "a script turns the grids into drawings"): the grids are read and drawn at run time instead of being converted to Android vector files first. Same source format, one fewer build step, pixel-exact at every size.

## Originality

All 40 drawings are made for Rewind: generic objects (a handset, a speech bubble, a globe, a camera…), no logos or product marks. The 80s palette is Rewind's own selection of 16 colours, not a copy of a specific machine's palette.

## Non-goals

More drawn apps (more grids later), the custom pack format, animated icons.

## Left to the builder

Exact palettes, tile corner style, grid file layout, test names, README image.
