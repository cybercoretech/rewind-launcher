# Per-folder options — design

**Why:** Settings → Folders (#15) dresses every folder the same way. The owner wants single folders to stand apart and behave differently: their own colour and shape, a folder that acts like its first app (cover mode), a folder that keeps itself A–Z, and a folder with no label. This is item 3 of the agreed folder/icon-pack order.

## Decided with the owner

- **Where:** long-press a folder → **Folder options** (a new entry in the existing item menu, after Rename). It opens a sheet with a live preview of that one folder on top. Changes apply at once, like Settings → Folders.
- **Shape:** Same as all folders (default), Rounded, Circle, Squircle, Square.
- **Colour:** Same as all folders (default), Match theme, or one of the Badges swatches.
- Opacity, outline, effect, preview style, Open as and blur stay global (Settings → Folders). Only colour and shape are per folder.
- **Hide label:** on/off, per folder. Off by default.
- **Sort A–Z:** a lasting on/off switch. While on, the folder always shows its apps A–Z by label, apps added later included. Dragging an app to a new place inside the folder turns it off and keeps the order just made.
- **Cover mode:** on/off.
  - Tap opens the first app; a **swipe up on the folder** opens the folder. The drawer swipe works everywhere else.
  - While cover mode is on, the long-press menu also gets **Open folder**, first in the list (for TalkBack and as a fallback).
  - "First app" is the first app on show (hidden apps skipped), in the folder's order; with A–Z on, the first alphabetically.
  - Look: the first app's icon at full size, with a small folder mark in the bottom-left corner (the badge keeps the top-right).
- **Storage (approach A):** each folder carries its own options. Untouched folders save exactly as today.

## Approaches considered

- **A. Options on the folder (chosen).** `FolderItem` gains an `options` value. Options move with the folder, go with it when it is removed, and survive grid resizes, merges and moves because every op copies the item.
- **B. A map in RewindConfig keyed by folder id.** Every op that moves, merges, collapses or removes a folder would have to keep the map in step, and anything missed leaves stale entries. Rejected.

## Data

- `FolderOptions(shape: FolderShape? = null, color: String? = null, hideLabel = false, sortAz = false, cover = false)` in core/model. `null` means "same as all folders". `color` is `"theme"` or `#rrggbb`.
- `FolderItem.options: FolderOptions = FolderOptions()`, **left out of the saved file while it is the default**, so configs with untouched folders are byte-for-byte what #15 writes, and older builds still load them.
- Validation: a bad `color` is an error naming the page and folder.
- ⚠️ A config with any folder options set is refused by builds before this change (`ignoreUnknownKeys = false`), as with #14 and #15.

## Behaviour details

- **Style:** the folder's look is the global look with `shape` and colour replaced when set. "Match theme" means `FolderColor.THEME` even if the global colour is Custom; a swatch means `CUSTOM` with that hex. The drag ghost uses the same per-folder look.
- **A–Z:** sorting happens where labels are known (the page), not in the saved order. Sort by label, case- and accent-insensitive for the device locale. The open folder, the preview on the tile and cover mode's first app all use the sorted order. When an app is dragged inside a sorted folder, the saved order becomes the sorted order with that move applied, and `sortAz` turns off, in one change.
- **Cover mode gesture:** an upward drag that starts on the cover folder and passes the touch slop opens the folder and is consumed, so the drawer swipe (which uses only unconsumed movement) does not fire. Long press, hold-and-drag and horizontal paging keep working on that tile.
- **Accessibility:** a cover folder reads as "<name>, folder, n apps"; its click action is labelled "Open <first app>", with a custom action "Open folder". A label-less folder keeps its spoken name.
- **Hidden apps:** if every app in a cover folder is hidden, it falls back to the normal folder face and tap opens the folder.

## Non-goals

- Per-folder opacity, outline, effect, preview, Open as or blur.
- A–Z for the drawer or pages.
- Folder options on the List page or in the dock (folders exist only on Grid pages).

## Left to the builder

- The folder mark's exact drawing (small, in the folder look's colours, about a third of the icon).
- Where the options sheet's composable lives (it needs the Badges swatches in the app module), and how the page asks the home screen to open it.
- Test names and the README image.
