# Modules page — design

Approved by the owner on 2026-12-05 (approach A and the design below). Mockup: claude.ai artifact `dc7f68dd-177b-4209-89c3-5dcf899eeafd`. The layout is confirmed: module names on the left with the selected one highlighted, and its apps to the right, in Rewind's style. It is not a copy of any other launcher.

## Why

The owner wants their modules (AI, Development, Music …) one swipe from the favourites, without opening the drawer. The page order they asked for is Favourites → Modules → Grid pages. Modules already exist: the Modules drawer (#12) stores them and can add, move, rename and delete. The page is a second view of the same data.

## Goals

- A **Modules page type**, next to List and Grid, showing the drawer's modules.
- Changes are **shared with the drawer**: adding Claude to AI on the page shows it in the drawer, and the other way round.
- Upgrading adds the page once, right after the first List page. The owner can remove it and add it back.

## Non-goals

- No new module storage and no new module features. Sub-folders can still only be created in the drawer.
- "Other" (apps placed in no module) stays in the drawer only. On a page it would be a huge list.
- No widgets, search or A–Z scroller on the page.

## Anti-goals

- The page must never lose, uninstall or reorder apps outside Modules.
- It must not break paging or the swipe up to the drawer, which work on every page.
- No copied look: the art and layout use Rewind's pack tokens.

## Approaches

- **A. A new page type "Modules" (chosen).** It lives in the page list like List and Grid, so it can be moved, removed, made home and added back.
- B. A fixed page that's always there. Simpler, but it could never be moved or hidden. Rejected for that reason.

## Design

### Data

- New `PageContent` subtype `ModulesContent`, serialised as `"type": "modules"`. It has no fields, because the content lives in `RewindConfig.modules`.
- `PageType.MODULES`. A config may hold **at most one** Modules page: `validationError` rejects a second one, and `addPage(MODULES)` does nothing when one exists.
- `convertPage` leaves a Modules page unchanged. Neither List nor Grid converts into it.
- App-catalog reconcile (removing and renaming apps) leaves a Modules page alone. Its apps live in `modules`, which already reconciles.
- **Upgrade:** new field `RewindConfig.modulesPageAdded: Boolean = false`.
  - On load, a config with `false` gets a Modules page right after its first List page (at index 1 if it has no List page) and the field set to `true`, then it is saved.
  - Once the field is `true`, the page is never re-added, even if the owner removed it.
  - New installs go through the same step: `defaultConfig` stays List (home) + Grid, and start-up adds the Modules page between them. Tests that build `defaultConfig` directly keep working.
  - Existing tests that check start-up page counts may be updated for the extra page; that's an approved test change.
  - An imported backup goes through the same upgrade.
- **Everything on the page persists across restarts and reboots**, like Favourites and Grid pages (owner, 2026-12-05). Modules, apps, renames, page position and the **selected module** are all saved in `config.json`. The selection is kept in `RewindConfig.modulesPageSelected: String? = null` (left out of the file while null). A saved id that no longer exists falls back to the first module.

### Layout

- **Left column**, about 38% of the width and scrollable: module names, each with its glyph tile. The selected one is highlighted in the pack's accent. **+ New** sits at the bottom and asks for a name.
- **Right pane**: the selected module's apps in an adaptive grid of icons with labels, in pack style with badges. An **Add apps** tile comes last.
  - Apps in sub-folders show under a small heading per sub-folder, after the module's own apps.
  - Apps that are not installed (not in `visible`) are hidden, as in the drawer.
  - An app's label is its row name inside the module, or else the app's own label.
- The pack panel, fonts and colours come from the current theme. Works in all four packs, with Reduced motion respected.
- **Empty states:**
  - With no modules at all, the page shows "No modules yet" and **+ New**.
  - A module with no apps shows only the Add apps tile.
- **First run:** if Modules has never been set up (`modules.setUp == false`), the page shows the drawer's own question: sort my apps for me, or start empty.

### Gestures and menus

- **Tap an app** to launch it. Tap a module name to select it.
- **Swiping sideways** changes pages. **Swiping up** opens the drawer. Both columns scroll vertically when they're long.
- **Long-press empty space** opens This page.
- **Long-press an app:**
  - Add apps to *module*
  - Also add to ▸ (the module or sub-folder picker): adds the app there and keeps it here
  - Move to ▸
  - Change icon: the existing app-wide sheet
  - Rename: a name inside the module only
  - Remove from *module*: removes it from the module, never uninstalls
- **Long-press a module name:** Rename, Add apps, Move up, Move down, Delete module. Delete asks first, the same as in the drawer. Deleting never uninstalls or loses apps: they show in Other.
- **TalkBack:**
  - Module names are tabs with a selected state.
  - Every long-press menu is also offered as custom actions.
  - App tiles read "Claude, AI".

### This page sheet

- On the Modules page: no "Change to …" row. **Add page** adds a Grid page after it. **Remove page** and the other rows work as usual.
- On List and Grid pages, when there's no Modules page: a new row **Add Modules page** adds one after the current page.

## Constraints

- Kotlin 2.2, Compose, minSdk 30. Offline, with no new permissions. The privacy checks must stay clean.
- Older builds can't read a config that holds a Modules page or the new field. That's the same as earlier features, and the README's device-testing note already covers it.
- Minimal touch: reuse `ModulesEdit`, `ModulesOverlays`, the drawer's sheets, `ItemMenu`, `AppIcon` and the Change icon flow.

## Left to the builder

- Exact sizes: column split, tile size, heading style. Follow the mockup and pack tokens.
- How to share the drawer's overlay code: reuse `ModulesOverlays` and `modulesActions` where possible, and add page-specific actions (Also add to, Change icon) beside them.
- Goldens: the page in all four packs, the first-run state, and the empty state.
