# Grid sizes — design (short)

**Owner's ask (2026-12-04):** grid size settings in Settings, like Nova (4×4, 5×5, 6×6 …), for the desktop, the app drawer and the dock.

**Why:** fit more (or fewer, bigger) icons on screen; today every size is fixed.

**Today:** each Grid page saves its own `columns` × `rows` (5 × 6 default, validation allows 1–12) with no way to change it; the Grid drawer style is fixed at 5 columns (`AppDrawer.GRID_COLUMNS`); the dock holds at most 5 apps (`DOCK_SIZE`). Grid icons already shrink to fit smaller cells.

## Approaches (desktop size)

- **A. One size for every Grid page, in Settings — chosen by the owner.** Like Nova: changing it resizes all Grid pages; new Grid pages use it.
- B. Each page its own size from "This page" — rejected for now: pages would look different as you swipe.
- C. Both — rejected for now: most to build; a per-page override can come later on top of A.

## Behaviour

1. **Settings → Layout** (a new section):
   - **Desktop grid:** quick picks 4×4, 4×5, 5×5, 5×6, 6×6, 6×7, plus steppers for columns 3–8 and rows 3–10. The current size is shown and selected (a custom size shows as "Custom").
   - **Drawer columns:** 3–7, used by the Grid drawer style.
   - **Dock apps:** 3–7.
2. **Resizing never loses an app.** On every Grid page, each item keeps its spot if it still fits; items that don't fit move, in reading order, to the first free spot; if the page is full, they go onto a new Grid page added right after it (as many as needed). Folders move as one item. Growing the grid moves nothing. *(Shrinking then growing back does not restore old spots: my call, stated in the UI hint.)*
3. **New Grid pages** (Add page, Change to Grid, the overflow pages above) use the Settings size.
4. **Dock:** the dock shows its first N apps. Lowering N keeps the extra apps remembered but hidden; raising N brings them back; removing a shown app lets the next remembered one show. The dock remembers at most 7. "Add to dock" counts the shown size.
5. **Defaults** match today: desktop 5 × 6, drawer 5 columns, dock 5 — old config files load unchanged.

## Constraints

- Every change goes through a config op in `core/model` that can't produce a config Rewind refuses to load; no new permission; no INTERNET.
- Old `config.json` files load with the defaults (new fields have defaults; validation gains the ranges above).
- A list page is untouched.

## Left to the builder

Field names, the Layout section's look (reuse the Settings Choice/stepper rows), and how the overflow pages are named in tests.
