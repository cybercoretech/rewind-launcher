# Advanced options

Status: design, for owner approval. Labs is a separate, later PR (see the end).

## Intent

The owner wants Nova-style **Advanced options** reached from the **This page** menu: one place for the home screen's
deeper settings. They apply to the **whole home screen**: one set of choices, the same on every page ("simpler, and
it matches how layout lock, gestures, hidden apps and infinite scroll naturally work"). Rewind stays private and
offline: no INTERNET, no account, nothing that pretends to be security.

## Goals

1. **This page → Advanced options** opens a full-screen sheet, styled like the other settings sheets. Settings gets an
   **Advanced options** row that opens the same sheet.
2. **Layout lock** (on/off, default off).
3. **Icon size** (S, M, L, XL; default M = today's look) and **Label size** (S, M, L; default M).
4. **Infinite scroll** (on/off, default off).
5. **Hidden apps**: a list of apps hidden from browsing.
6. **Gestures**: an action for swipe up and for swipe down on the home pages.

## Non-goals

- Per-page settings (the owner chose whole home).
- Gestures other than swipe up / swipe down. Left and right stay page changes. A swipe from the very top edge stays
  the system's notification shade; Rewind doesn't touch it. No double-tap, pinch or two-finger gestures ("the usual
  swipes, nothing fancy").
- A PIN, password or lock on hidden apps.
- Rewind Labs (next PR).

## Anti-goals

- Hidden apps that look like a privacy feature. The sheet says plainly that it only tidies the drawer.
- A size setting that makes icons overlap or spill out of their grid cells.
- A locked layout that can't be unlocked from the home screen.

## Behaviour

### Layout lock
- **When on:** nothing on Grid pages, the List page's favourites, the Modules page or the dock can be moved, removed,
  renamed, re-iconed or added to. Pages can't be added, removed, moved or converted.
- **Holding an app or folder** still opens a menu, now with only **App info** (apps), **Open** (folders) and
  **Unlock layout**. Drag-to-move doesn't start.
- **Holding an empty spot** opens This page with only **Unlock layout**, **Advanced options**, **Wallpaper**,
  **Theme** and **Settings**.
- **What still works:** tapping, launching, opening folders, swipes and the drawer. The drawer's own menu (App info,
  Change icon, etc.) is unaffected: the lock covers the layout, not the apps.
- **Unlock layout** turns the lock off at once and shows a short message.
- TalkBack: locked items drop their move/remove custom actions.

### Icon size and label size
- **Icon steps:** S 0.85×, M 1.0×, L 1.15×, XL 1.3× of today's size. They scale Grid page tiles (the current
  `MaxIcon` and `IconFraction` rule), the dock icon, the drawer grid and list icons, folder sheet icons and Modules page
  icons.
- **Never bigger than the cell:** the grid keeps its cell-fit cap (`minOf(w * IconFraction * scale, h * …, MaxIcon *
  scale)`, with the fraction capped at 0.8), so XL on a dense grid is clipped to what fits.
- **Label steps:** S 0.9×, M 1.0×, L 1.15× of today's label text on the same surfaces. Labels stay one line with an
  ellipsis.
- **List page** favourites keep their own type size (they are text-first already).
- A preview row in the sheet shows three dock-style icons with labels at the chosen sizes.

### Infinite scroll
- **When on:** swiping past the last page goes to the first, and back past the first goes to the last. The page dots
  show the real page.
- With one page, nothing changes.
- The Home button still goes to the home page by the shortest route.

### Hidden apps
- **Hidden apps (n) ›** opens a picker (the existing `AppPickerSheet` look, with ticks) of all apps. Ticked apps are
  hidden from the drawer (all styles), drawer search, the Modules drawer and Modules page lists, and the app pickers
  (Add app etc.).
- **Already placed:** an app placed on a page, in a folder, in favourites or in the dock stays there, and stays
  launchable.
- **Seeing them again:** a switch in the Hidden apps picker, **Show a Hidden apps row in the drawer** (off by
  default), adds that row at the end of the drawer. It opens a sheet of the hidden apps, which launch from there.
- **Data:** stored as a list of `AppKey` in the config, pruned on uninstall like other app lists, and kept by backup
  and restore.
- **The wording** says this only tidies the drawer and isn't a lock.

### Gestures
- **Swipe up:** Drawer (default), Search, Notifications, Nothing.
- **Swipe down:** Search (default, today's behaviour), Notifications, Drawer, Nothing.
- **Notifications** opens the system notification shade. It needs the normal-level `EXPAND_STATUS_BAR` permission
  (granted at install, no prompt) and `StatusBarManager.expandNotificationsPanel` via reflection, as other launchers
  do. If the call fails, Rewind falls back to doing nothing and logs locally. The privacy gate must stay clean.
- **Nothing:** that swipe does nothing. If neither swipe opens the drawer, This page gains an **App drawer** entry so
  the drawer stays reachable, and the Gestures section says so.

## Data

These new fields go in `RewindConfig`. Each has a default, so older configs and backups load unchanged:
- `layoutLocked: Boolean = false`
- `iconScale: IconScale = M`, `labelScale: LabelScale = M` (enums)
- `infiniteScroll: Boolean = false`
- `hiddenApps: List<AppKey> = emptyList()`, `showHiddenRow: Boolean = false`
- `swipeUp: GestureAction = DRAWER`, `swipeDown: GestureAction = SEARCH`

`RewindJson` has `ignoreUnknownKeys=false`, so the new fields use `@EncodeDefault(NEVER)` like recent fields. Then a
config saved with defaults stays readable by 0.1.0-alpha.

## Approaches considered

- **A. One PR for all of Advanced options, Labs after (chosen by the owner).** The five options are judged together on
  one screen.
- **B. Three PRs** (lock, sizes, scroll and gestures / hidden apps / Labs). Smaller reviews, but more rounds of
  phone checks.
- **C. One PR including Labs.** The fewest merges, but a very large review, and Labs would ship empty.

## Left to the builder

- Exact copy for the sheet, rows and messages (house style: short, plain).
- The internals of the infinite pager (a large virtual page count with a modulo is acceptable).
- Where the lock check lives (one `locked` flag passed down to the pages and the dock, with edit events dropped
  centrally as a backstop).

## Later: Rewind Labs (next PR, own spec)

An opt-in corner: Settings → **Rewind Labs**, off until switched on, with a warning that things there may change or
go. It starts with no experiments; the Pixel glyph designer is its first resident.
