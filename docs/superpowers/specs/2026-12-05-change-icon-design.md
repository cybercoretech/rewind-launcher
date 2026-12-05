# Change icon — design

**Why:** the owner wants to give single apps a different icon: one from an installed pack, one of Rewind's glyphs, or the app's own icon while a pack is on. Item 4b of the icon-pack work (4a chooser previews merged as #17). Modules part 2 reuses the picker for rows and categories.

## Decided with the owner

- **A custom icon outlasts a change of icon source** (Settings → Icons). It is undone with **Reset icon**.
- **Where:** Change icon in the four app long-press menus (drawer, favourites, dock, Grid pages); Reset icon there too once the app has one.
- **One app, everywhere:** the custom icon shows wherever the app does (home, dock, drawer, folders, chooser previews).
- **Picker:** full screen like Folder options, live preview on top. Sources: Own icon, Rewind (20 glyphs), then each installed pack. Pack icons are searched by name; the pack's own match for the app comes first as Suggested. Picking saves at once.
- **Look:** a custom icon gets the theme frame like Rewind and pack icons; under the System source everything, custom icons included, is drawn unframed. "Own icon" shows the app's real icon even while a pack is selected.
- **Pack gone:** the app falls back to its normal icon; the choice is kept and returns with the pack.
- **Storage:** one new list in the layout, left out of the file while empty. ⚠️ Older builds refuse a layout that has custom icons.

## Approaches considered

- **A. A reference in the layout, drawn by the icon engine (chosen).** Theme changes restyle it; backup stays one JSON file.
- **B. Save the chosen icon as a picture file.** Theme changes wouldn't restyle it, and backup would need files. Rejected.

## Data

- `IconOverride(app: AppKey, source: String, name: String = "")` in core/model. `source` is `own`, `rewind`, or an icon pack's package name; `name` is the glyph name (rewind) or the pack's drawable name.
- `RewindConfig.iconOverrides: List<IconOverride> = emptyList()`, encoded only when non-empty.
- Validation: one override per app; `rewind` and pack overrides need a name; `rewind` names must be one of the 20 glyphs.

## Non-goals

Modules rows and categories (part 2), new packs, the custom pack format, icons from the photo gallery.

## Left to the builder

Picker grid size and spacing, the search's exact matching (name contains the query, underscores read as spaces), test names, README image.
