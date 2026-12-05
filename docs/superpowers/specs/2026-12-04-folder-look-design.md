# Folder look settings — design

**Owner's ask (2026-12-04):** settings for how every folder looks — shape, colour, opacity, outline, effects, preview, how it opens. Effects: Glow, Scanlines, Shadow and Bevel, plus blur behind an open folder ("yes, all four plus blur").

**Why:** make folders fit the owner's setup and Rewind's retro packs, the way Nova-style launchers allow. Per-folder overrides are the next item (not this one).

**Today:** a folder on the grid is a rounded square (corner = 22% of the icon) in the pack's text colour at 12% opacity with a 2×2 preview of up to four apps (`FolderTile` in `feature/pages/.../grid/FolderSheet.kt`). Opening it shows the pack's `PackPanel` centred over a 55% scrim (`FolderSheet`).

## Approaches

- **A. A `FolderLook` block in the config, drawn by one shared folder-background modifier — chosen (my call; the owner handed me the how).** Mirrors Badges (`BadgeSettings` + its own Settings screen): stored with the config, validated, defaults equal today's look.
- B. Folder looks inside each theme pack's JSON — rejected: packs are fixed files, and the owner wants their own choices that survive switching packs.

## Behaviour

**Settings → Folders** (a row showing a short summary, like Badges) opens a Folders screen with a live preview folder at the top, then:

| Setting | Choices (default first = today's look) |
|---|---|
| Shape | Rounded, Circle, Squircle, Square |
| Colour | Match theme (pack text colour), Custom (the Badges swatches) |
| Opacity | Light 12%, Clear 0%, Medium 30%, Strong 60%, Solid 100% (one-tap chips, no slider) |
| Outline | None, Thin (1 dp), Thick (2.5 dp) — in the pack accent, or the custom colour when Custom |
| Effect | None, Glow (halo in the pack glow colour, or custom), Scanlines (CRT lines over the folder), Shadow (soft drop shadow), Bevel (raised light/dark edges, 90s style) |
| Preview | 2×2 grid, 3×3 grid, Stack (up to three icons fanned), First app (one large icon) |
| Open as | Popup (today's panel), Full screen (the panel fills the screen, apps in a larger grid) |
| Blur behind | Off / On — Android 12+ only; below 12 the row is shown greyed with "Needs Android 12". |

- Shape, colour, opacity, outline, effect and preview dress the folder **on the grid**. Open as and Blur change the **open folder**; the open panel keeps the pack's panel style.
- **Blur:** the home screen content behind the open folder is blurred (Compose `Modifier.blur`, API 31+); the wallpaper is blurred too where the system allows cross-window blur (`Window.setBackgroundBlurRadius`), otherwise only the dim shows. Blur is skipped while Reduce motion is on? **No** — blur is static; Reduce motion only drops animations.
- Old config files load with today's look (new block has defaults; unknown keys stay refused, so pre-PR builds can't read new files — same note as #14).
- TalkBack: every choice is a radio button in a group; the preview folder reads its current look.

## Constraints

- All values validated in `core/model` (`validationError`); custom colour `#rrggbb` like badges.
- No new permission, no INTERNET. Effects drawn with Compose only (no bitmaps per frame); the grid must not drop frames with 30 folders.
- Badge, label and drag behaviour of folders unchanged.

## Left to the builder

Exact corner radii and bevel colours, the summary text on the Settings row, the full-screen open layout's column count (my call: 4), and how the preview icons size inside a circle.
