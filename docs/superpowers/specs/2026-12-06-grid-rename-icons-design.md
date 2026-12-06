# Rename and Change icon on Grid pages — design

Approved by the owner on 2026-12-05 (folder icons: option A). A small change.

## Why

Grid pages are where the owner arranges apps by hand. Today a grid app can change its icon but not its name, a folder can be renamed but can't have an icon of its own, and an app inside an open folder can do neither. The owner wants both on every grid item.

## What exists

| Long-press on | Has | Adds |
|---|---|---|
| An app on the grid | Remove, Change icon, Reset icon, App info | **Rename**, **Reset name** |
| A folder | Open, Rename, Folder options, Remove folder | **Change icon**, **Reset icon** |
| An app in an open folder | Move left/right, Remove from folder | **Rename**, **Reset name**, **Change icon**, **Reset icon** |

## Goals

- **Rename an app on a Grid page** (on the grid or in a folder). The name belongs to **that one tile**: the drawer, List page, dock, Modules and other tiles keep the app's real name. Reset name brings the real one back. A blank name counts as Reset. *(Builder's proposal, stated to the owner.)*
- **Change icon for an app in a folder**: the existing app-wide Change icon sheet and Reset icon, as on the grid.
- **Change icon for a folder (option A):** a chosen icon **replaces the folder's previews**, drawn in the folder's own shape, colour and outline from Folder options. It can be any of Rewind's 85 glyphs (in the pack's colours; under Retro 80s/90s, the era's drawing of that glyph) or an icon from an installed icon pack. Reset icon goes back to the previews. In cover mode the chosen icon is shown too; tapping still opens the first app.
- Everything is saved in `config.json` and survives restarts, backups and restores, like the rest of the grid.

## Non-goals and anti-goals

- No app-wide rename. The drawer and search keep the real names.
- A rename never changes what launches, and never touches other tiles of the same app.
- Removing an app or a folder never loses another tile's name or icon.
- No new permissions; offline; the privacy checks stay clean.

## Approaches

- Folder icon **A (chosen):** a glyph or pack icon instead of the previews.
- Folder icon B: a small glyph in front of faint previews. Rejected by the owner.
- Rename **per tile (chosen)** against app-wide: per tile matches Modules' renames and keeps search predictable.

## Design

- **Data:**
  - `AppItem.label: String? = null`.
  - `FolderItem.labels: List<FolderLabel> = emptyList()`, where `FolderLabel(key: AppKey, label: String)`.
  - `FolderOptions.icon: FolderIcon? = null`, where `FolderIcon(source: String, name: String)` and source is `ICON_REWIND` or an icon pack's package.
  - All of these are left out of the file while unset, so untouched grids save as before.
  - Names are trimmed; blank means no name. Validation rejects a blank stored label.
- **Carrying names:**
  - Dragging a renamed app onto another to make a folder, or into a folder, keeps its name.
  - Remove from folder puts the app back on the grid with its name.
  - An uninstalled app's name goes with it.
  - Catalog renames of a package (reconcile) carry the label.
- **Menus and dialogs:** the folder Rename dialog is reused for apps, titled "Rename app". The folder icon picker reuses the Change icon sheet's glyph and icon-pack sections; it has no "own icon" option and no Reset name.
- **TalkBack:** a renamed tile reads its new name.

## Left to the builder

- How the picker's parts are shared between the app and folder sheets.
- Goldens: a renamed app and a folder with a glyph icon in each pack; one folder with an icon-pack icon.
