# Icon chooser previews — design

**Why:** Settings → Icons is a bare list of names; today the only way to see a pack is to pick it and go back home. The owner wants to compare icon options before choosing. Item 4a of the agreed folder/icon-pack order (4b Change icon, 4c Retro packs, 4d custom format follow).

## Decided with the owner

- Each row of the chooser (Rewind, System, every installed pack) keeps its radio and name, and shows **5 of the owner's apps drawn in that option** underneath. Tapping anywhere on the row picks it.
- **Which apps:** dock apps first, then apps on the home page (favourites on a List page; apps, then folder apps, on a Grid page), hidden apps skipped, no repeats, at most 5 — the same apps in every row. Fewer apps → fewer icons.
- Icons are drawn exactly as the home screen would draw them in that option, theme frame included; apps a pack doesn't cover get the frame, so a pack's gaps show.
- Previews load off the main thread (empty tile until ready), are not cached, and never change the current choice or the home screen's cached icons until a row is picked.
- **Search** belongs to Change icon (next part), not to the chooser.

## Approaches considered

- **A. A preview render on the existing icon engine (chosen).** `ThemedIcons` gets a call that draws one app in a given choice with the current theme pack, without touching its cache or selection.
- **B. A second icon engine per row.** Each would build its own cache and pack index: more memory, same pictures. Rejected.

## Shape of the change (builder's call within this)

- `ThemedIcons.preview(choice: IconChoice, key: AppKey, sizePx: Int): ImageBitmap?` — current theme pack, `choice` instead of the selected one; reads no cache, writes no cache, changes no selection or generation.
- `IconLoader.preview(choice: IconChoice): IconLoader` with a default returning `IconLoader.None`; `ThemedIconLoader` returns a loader over `ThemedIcons.preview` (`drawsOwnTile = choice != System`).
- `IconChooser` gains `previewApps: List<AppKey> = emptyList()` and `icons: IconLoader = IconLoader.None` (existing parameters unchanged).
- `previewApps(config, visible)` picks the apps as above; HomeScreen passes it and its `icons`.

## Non-goals

Search, Change icon, new packs, the custom pack format, pack "coverage" counts.

## Left to the builder

Preview icon size (about 40 dp), spacing, test names, a README line if Settings → Icons is described there.
