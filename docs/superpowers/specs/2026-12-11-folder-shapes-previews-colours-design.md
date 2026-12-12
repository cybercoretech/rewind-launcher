# Folder shapes, previews and colours — design

**Owner's ask (2026-12-11):** item 2 of the approved queue, "folder look". The owner asked for more folder previews (Grid, Fan, Line, and research others), purple plus a custom colour chooser, and adaptive folder shapes.

**Decisions so far (owner):**
- Shapes: more fixed shapes ("B"), plus a **Match icons** option that follows the phone's icon shape.
- Previews: add **Fan, Line, Ring, Cascade**. No Pile ("looks messy at icon size").
- Colour chooser: **C**, a Palette tab and a Square tab.
- Shapes are drawn by Rewind itself, with no new library (approach A below).
- One spec and one PR.

**Why:** more room to make folders fit the owner's setup and Rewind's retro packs. Folder look settings (PR #15) and per-folder options (#16) already exist; this extends them and doesn't replace them.

**Today:**
- `FolderLook` (`core/model/.../FolderLook.kt`) has `shape` (Rounded, Circle, Squircle, Square), `color` (Theme or Custom + `customColor`), opacity, outline, effect, `preview` (2×2, 3×3, Stack, First), open and blur.
- `FolderOptions.shape` and `FolderOptions.color` override shape and colour per folder; the colour is `"theme"` or any `#rrggbb`.
- Shapes are mapped by `FolderShape.toShape(size)` in `feature/theme/.../folders/FolderStyle.kt`. `folderBackground` draws the fill, outline and effects from that one `Shape`, so new shapes get every effect for free.
- Previews are drawn by `FolderPreviewIcons` in `feature/pages/.../grid/FolderSheet.kt`. For Circle, the previews sit in 70 % of the icon (`area`).
- The colour swatches are `BADGE_COLORS` (`core/model/.../BadgeSettings.kt`): pink, cyan, green, yellow, red, white. Badges, Settings → Folders and Folder options all share them, with names from `COLOR_NAMES`.

## Approaches

- **A. Draw the shapes ourselves — chosen.** Each new shape is a Compose `GenericShape` built from geometry (points on a circle with softened corners) next to the existing four in `FolderStyle.kt`. No new dependency, which matches the project rule against adding libraries unasked. It costs a little more code for rounded corners.
- B. Google's `androidx.graphics:graphics-shapes` (`RoundedPolygon`, star). It gives smooth rounded corners for free, but it's a new dependency. Rejected for that reason.

## Behaviour

### Shapes

New `FolderShape` values, added after Square in Settings order:

| Shape | Saved as | Outline |
|---|---|---|
| Pentagon | `pentagon` | 5 points, one at the top |
| Hexagon | `hexagon` | 6 points, flat top and bottom |
| Octagon | `octagon` | 8 points, flat sides |
| Diamond | `diamond` | a square turned 45° |
| Star | `star` | 5 points, inner radius about half the outer |
| Shield | `shield` | flat top, sides curving to a point at the bottom |
| Cloud | `cloud` | a flat base with three bumps on top |
| Match icons | `match_icons` | the phone's adaptive icon mask |

- Corners of the polygons, the star and the shield are softened, so they look like icons rather than hard vector shapes. Every shape fills its icon cell, centred.
- **Match icons** follows the shape Rewind actually draws app icons in (owner's choice "B"):
  - **When a pack frame applies** (`PackIcons.frame`, used by `renderFramed` in `IconFrame.kt` under the Rewind style, icon packs and custom icons): folders take the frame's shape. `FrameShape` SQUIRCLE, SQUARE and CIRCLE map to the folder shapes of the same name. BEVEL maps to Square; the Bevel *effect* stays a separate folder choice.
  - **When no frame applies** (icon style System, or a retro style that draws its own art): folders take the phone's adaptive icon mask, read with `AdaptiveIconDrawable(...).iconMask` (API 26+; Rewind's minSdk is 30) and scaled from its 100 × 100 space to the folder size. If no mask can be read, the folder is drawn Rounded.
  - It updates when the pack or icon style changes. The phone's mask is re-read each time Rewind comes back to the front (resume), so a changed system icon shape shows without a restart.
  - The app resolves the shape and hands it to the theme module (for example a CompositionLocal). `toShape(size)` and `folderBackground` are plain functions today, so the resolved mask is passed in (a changed signature, not a new API). Their callers today are the folder face, the chosen-icon branch and `CoverMark`. Icon frames are only read, never changed.
- Every shape works everywhere a shape is chosen today: all folders (Settings → Folders) and per folder (Folder options → Shape). Glow, Scanlines, Shadow, Bevel, the outline and the folder-mark border all follow the new edge.
- **Previews inside a shape:** each shape has an inner area, the share of the icon the previews sit in (Circle's 70 % works this way today), so icons don't poke past narrow shapes. Diamond, Star and Shield need the smallest. The values are the builder's call, checked on screenshots.

### Previews

New `FolderPreview` values, after First in Settings order:

| Preview | Saved as | Apps shown | Layout |
|---|---|---|---|
| Fan | `fan` | up to 5 | icons spread in an arc like a hand of cards, the first app in the middle on top |
| Line | `line` | up to 4 | small icons in one centred row |
| Ring | `ring` | up to 6 | icons evenly round a circle, the first at the top |
| Cascade | `cascade` | up to 3 | stepping down-right diagonally like overlapping windows, the first on top |

- A folder with fewer apps shows what it has, still centred. Fan and Ring spread whatever count they have evenly.
- Each preview icon keeps the `folder-preview-icon` test tag, as today.
- Previews are static: nothing animates, and Reduce motion changes nothing.

### Colours

- **Purple** `#9b5cff` joins the shared swatch row between cyan and green, named "Purple". It shows up for badges too; the owner was told and didn't object. Saved colours are hex, so existing configs are unaffected. Swatch test tags use the index and shift for the colours after cyan.
- **"+" swatch** at the end of the folder swatch row, in Settings → Folders (when Custom is on) and in Folder options → Colour:
  - When the current colour isn't one of the swatches, the "+" swatch shows that colour and is the selected one.
  - Tapping it opens the **colour chooser**.
- **Colour chooser** (a sheet like the other Rewind sheets):
  - A live folder preview at the top, in the colour being picked and with the folder's shape.
  - Two tabs: **Palette** (opens first) and **Square**.
  - **Palette:** 32 hand-picked retro and neon colours in a grid of large tap targets (at least 48 dp). One tap picks.
  - **Square:** a saturation × brightness square with a draggable dot, and a hue bar beside it.
  - Under both tabs, a **hex field** (`#rrggbb`) that shows the picked colour and accepts typing. An invalid entry is shown as an error and can't be saved.
  - **Use** saves the colour. Cancel or back leaves things unchanged.
  - In Settings → Folders, Use sets `customColor` (with Custom on). In Folder options, it sets that folder's `color`.
- The chooser is folders-only in this PR. Badges keep their swatches (they gain purple).

### Accessibility

- Shape and preview choices are radio buttons in their groups, as today.
- Swatches and palette cells read their colour name (palette cells read the name or the hex).
- The Square tab has a no-drag way in: the hex field. TalkBack reads the hue bar and square as adjustable values (`progressSemantics` or `setProgress`), so they can be moved by swipes.
- Touch targets are at least 48 dp. The owner has arthritis, so the Palette tab, which is taps only, opens first.

## Constraints

- Old config files load unchanged: the defaults and the four old shapes and previews keep their saved names. Builds from before this PR can't read a file that uses a new shape or preview (unknown enum value), the same caveat as earlier settings PRs.
- Validation stays in `core/model`. The custom and per-folder colours are still `#rrggbb` (`isHexColor`).
- No new permission, no INTERNET, no new dependency. The privacy gate passes unchanged.
- Shapes and previews are drawn with Compose only (no bitmap per frame). The grid must not drop frames with 30 folders. Shape paths are built once per size, not per frame.
- Folder behaviour (open, drag, badges, labels, cover, sort) is unchanged.
- Icon frames (`FrameShape` in `IconFrame.kt`, for app icons) are not changed; Match icons only reads them.

## Calls I made (owner to check)

- Purple `#9b5cff` sits between cyan and green, in the shared row (badges get it too).
- The "+" swatch and the chooser are folders-only. Badges keep their swatches.
- Match icons re-reads the phone's mask on resume, not only once per launch.
- Bevel frames map to Square for Match icons.
- The hue bar is vertical, right of the square.

## Left to the builder

- Exact corner softening, star inner radius, shield and cloud curves, and each shape's inner preview area.
- Fan angle and Cascade step.
- The 32 palette colours: retro and neon, including the 7 swatches, ordered by hue, with black and greys at the end.
- Hue bar orientation (my call: vertical, to the right of the square).
- Where the "+" swatch's selected state is drawn.
- Screenshot goldens for each new shape and preview, plus the chooser's two tabs.
