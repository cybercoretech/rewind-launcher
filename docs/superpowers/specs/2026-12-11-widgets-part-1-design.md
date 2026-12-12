# Widgets part 1: Android widgets on every page

Date: 2026-12-11. Queue item 3 (owner order: drag between pages, folder look, **widgets part 1**, themes, widgets part 2).

## Intent

The owner wants standard Android widgets (from other installed apps) on Rewind's home screen, and on **any** page type: "make sure widgets can be added to any screen". The owner opted out of design questions ("just dive in"); every how-call below is Claude's, approved as one outline by the owner on 2026-12-11.

## Goals

- Add any installed app widget to a **Grid**, **List** or **Modules** page.
- Grid pages: a widget is a grid item, placed in half-cells like apps and folders; moved by the existing in-page edit drag; resized from its menu.
- List and Modules pages: widgets stack full width in a **widget strip** under the page's header (the clock on List pages), above the favourites or modules. Each has Resize (height), Move up, Move down and Remove.
- Converting a page Grid ↔ List keeps its widgets.
- Survives restarts; backups keep where widgets were, and a restored widget asks to be set up again.
- Off-screen pages give their widgets no updates.

## Non-goals (this part)

- Dragging a widget to another page or into the dock or a folder (add it again there).
- Rewind's own retro widgets, the widget board page and Glance exports (widgets part 2).
- Widget stacks, a weather widget (owner: never), restoring other apps' widget data.

## Anti-goals

- A new permission in the manifest, a new dependency, or internet access in the core APK.
- A widget that blocks touches for the page around it, or eats the page swipe.
- Leaking allocated widget ids (every failed, cancelled or removed widget gives its id back).

## Constraints

- Kotlin + Compose; the project's module layout (`:core:model` pure Kotlin, `:feature:pages` for page UI, `:app` for Android wiring).
- Config schema stays at its current version: new fields are left out of the file while empty/default, so existing configs load and save byte-for-byte as before.
- Copy Ghostdeck's widget host code (`~/Devspace/Android/Ghostdeck`, branch `feat/m2-widgets`, commit 9f5b23f) rather than rewrite it; each copied file names its Ghostdeck source and commit (spec rev 1 §vendoring).
- Minimum API as the app already declares; Android 12+ extras (optional configure) are used only when present.

## Approaches

1. **Vendor Ghostdeck's host (chosen).** Its bind flow, coordinator, provider list and renderer are tested and small (~450 lines). Cost: adapting names and the model; nothing new to invent.
2. Write a fresh host. Same platform APIs, more risk, no gain.
3. Wait for Ghostdeck to extract a shared library. Blocks Rewind on Ghostdeck's M2; the spec says vendor, don't block.

## Design

### Model (`:core:model`)

- `WidgetRef(appWidgetId: Int, provider: String /* flattened ComponentName */, userSerial: Long)`. `appWidgetId == WIDGET_UNBOUND (-1)` means "needs setting up again".
- `WidgetItem(id, cell, widget: WidgetRef) : GridItem`, serial name `widget`.
- `StripWidget(id: String, widget: WidgetRef, height: Int)`: `height` in half-cells of the configured grid row height (`RewindConfig.gridRows`), so a Grid ↔ List conversion keeps a widget's height exactly. Range 1..`gridRows * 2`.
- `Page.widgets: List<StripWidget>`, left out of the file while empty. Used by List and Modules pages; a Grid page keeps its widgets as `WidgetItem`s and its `widgets` empty.
- Ops: add to a grid at the first free spot of the asked size (none free → no change, the UI says "No room for that widget on this page"); add to a strip (appended at the bottom); remove; grid resize (kept inside the grid and off other items, else unchanged); strip resize (clamped); strip move up/down; rebind (swap the ref after "set up again"); `allWidgetIds()` across every page; `forgetWidgetIds()` (every ref → unbound) for restore.
- Conversion: Grid → List turns `WidgetItem`s into strip widgets in reading order (height = cell height); List → Grid places strip widgets first, full width, stacked from the top, then the apps after them as today (overflow folder as today). Widgets that don't fit on the grid are dropped and their ids released by cleanup.
- Everything that today assumes a grid item is an app or a folder (`as AppItem` casts in conversion and catalog reconcile, exhaustive `when`s) handles `WidgetItem`. Uninstalling an app does not remove its widgets; they show as unavailable.
- Validation: provider not blank; strip heights in range; no bound id used twice.

### Hosting (`:app`, vendored)

- One `AppWidgetHost` (Rewind's own host id), started in `onStart`, stopped in `onStop`.
- Bind flow and coordinator as in Ghostdeck: allocate → `bindAppWidgetIdIfAllowed` → the system's bind dialog if needed → the provider's configure activity if it isn't optional → save. Every failure path deletes the id; one bind at a time.
- Orphan cleanup after the config loads and after each save: host ids not in `allWidgetIds()` and not in flight are deleted.
- Restore (backup import) runs `forgetWidgetIds()`; cleanup then releases the old ids.

### Drawing (`:feature:pages`)

- A `LocalWidgetHost` composition local (provided once in `MainActivity`, like `LocalIconMatch`) gives pages a way to create a view for an id and to know whether its provider exists. Tests provide a fake.
- A widget renders through `AndroidView`, told its size (min = max = its cell) when created and when the size changes. Pages not on screen set it invisible.
- Unbound (restored) widget: a frame reading **Tap to set up again**; tapping runs the bind flow for the same provider and rebinds the item.
- Missing provider: **Widget unavailable** with **Remove**.
- Long-press on a widget opens its menu; taps and scrolls reach the widget; a horizontal swipe that starts on a widget still turns the page.

### Adding

- The page edit sheet (long-press empty space) gets **Add widget** on every page type (not while the layout is locked).
- The picker lists every provider of every unlocked profile, grouped by app (app name as the group header), each row with the provider's preview image (or its app icon), name and size in cells. Search is not needed in part 1.
- Grid pages place it at the provider's minimum size in cells; strips use its minimum height.

### Menus

- Grid widget: Resize, Remove. Resize opens a sheet with width and height steppers (one cell per step, 1×1 minimum); a step that would leave the grid or overlap is disabled.
- Strip widget: Resize (height stepper), Move up, Move down, Remove.
- Locked layout: only **Unlock layout**.
- TalkBack: each widget has an "Edit widget" custom action that opens its menu.

## Left to the builder

- Exact strip spacing, picker layout and preview size, the frame drawn around the unavailable/unbound states (use the theme's tokens).
- How long-press is detected over the widget view, provided the behaviour above holds and is tested.
- Wording of messages, within the project's plain style.

## Success

- On the S25: add a clock widget to a Grid, a List and the Modules page; resize and move each; restart; it stays. Convert a page with a widget both ways. Export and re-import a backup: widgets show **Tap to set up again** and come back when tapped.
