# Favourites icons — design

Approved by the owner on 2026-12-05. A small change.

## Why

The List page shows favourites as big names only. The owner wants each favourite's icon, **without its frame or tile**, before its name, so the page is quicker to scan and still looks like Rewind rather than a grid.

## Goals

- Each favourite row on the List page shows a **bare icon** (about 36dp) before its name.
- The icon follows the current icon choice and pack, and an app's custom icon (Change icon), drawn without the frame.
- A **Favourites icons** switch in Settings → Layout, **on by default**, brings back the text-only look.

## Non-goals and anti-goals

- No change to Grid pages, the dock, the drawer or Modules: they keep their framed icons.
- Rows must keep every gesture they have: tap to launch, the swipe action, long-press options, drag to reorder, notification preview lines. TalkBack reads the app name only, as now.
- No new permission, no network; the privacy checks stay clean.

## Approaches

- **A. A bare render of the same icon (chosen).** The icon pipeline learns to draw an icon without its frame or tile.
- B. The normal framed icon, drawn small. Rejected: the owner asked for no frame.

## Design

- **Bare icons, by icon choice:**
  - Rewind: the app's glyph in the pack's gradient (Phosphor keeps its scanlines), filling the icon square with nothing behind it. Apps without a glyph: their one-colour layer drawn as a glyph, or the two-tone version, also bare.
  - Retro 80s/90s: the pixel drawing on a transparent tile (no border, bevel or face; the 90s drop shadow stays as it is part of the drawing).
  - System and installed icon packs: the icon as the app or pack draws it, with nothing added.
  - A custom icon follows the same rules for its source.
- **Loading:** `IconLoader` gains `bare()`, a loader that returns bare icons and never draws the faint tile behind them. Bare icons are cached apart from framed ones.
- **Row:** icon, then name (30sp, unchanged), in one row. With icons on, the notification badge sits on the icon's top-end corner, as on Grid icons; with icons off, it stays after the name.
- **Setting:** `RewindConfig.listIcons: Boolean = true`, saved like the other layout settings; older builds can't read a file that has it (the same as earlier features).

## Left to the builder

- Exact icon size and gap (about 36dp, 12dp gap), and the badge size on the icon.
- Goldens: the List page in all four packs with icons, one Retro 90s List page, and one with the switch off.
