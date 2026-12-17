# Settings redesign — design

Status: approved by the owner on 2026-12-16 (builder check done; owner chose Larger touch areas scope A). Three PRs: **1. New Settings**, **2. Comfort**, **3. Pages manager**.
Mockup the owner approved ("Looks awesome, lets build it"): v2, five screens (Settings, Home screen, Comfort,
Look & feel, Search), Neon Grid. It is a reference for structure and feel, not pixel-exact; where this document and
the mockup differ, this document wins (see "Changes from the mockup").

## Why

Settings today is one long page that mixes unrelated things (drawer style, grid labels, theme, badges, folders,
motion, font, favourites limit, layout), plus a separate **Advanced options** sheet (layout lock, icon and label size,
infinite scroll, hidden apps, gestures). **Set as home**, **Wallpaper**, **Theme**, **About** and per-page **Hide
dock** live only in the page menu (long-press on the home screen). Things are hard to find.

The owner wants a categorised Settings like Nova Launcher's (used only as a structural reference: a list of
sections with an icon, a title and a one-line summary, each opening its own screen), made in Rewind's own style. The
owner has arthritis: holds, drags and small targets should be adjustable (PR 2).

## Goals

- A **Settings** screen listing sections; each opens its own screen. Every existing setting is reachable from it.
- **Rewind style:** each section row's icon is one of Rewind's own glyphs drawn in the current theme's icon frame and
  colours (the same renderer the home screen uses); text in the theme's fonts; section kickers `// your setup`,
  `// keep it safe`; every screen follows the current theme.
- **Live summaries** under each title (current values), not fixed descriptions.
- **Banner** at the top when Rewind is not the default home app; tapping it runs the existing home-role request.
- **Search** across every setting; a match opens its section with that row highlighted.
- **Reset this section to defaults** at the end of each section screen, behind a confirmation.
- **Page menu shortcuts** keep working and land in the right place.
- **PR 2 Comfort:** hold time, wobble allowance, larger touch areas, a Try it pad; Reduce motion and Plain font move
  here.
- **PR 3 Pages manager:** one list of pages to reorder, choose home, add, remove, convert, and set each page's dock.

## Non-goals

- Widgets section (owner: "No widgets").
- Rewind Labs (on hold; no Labs row).
- Changing what any existing setting does (PR 1 only moves settings; PR 2 adds the Comfort settings).
- A navigation library or a separate activity.

## Anti-goals

- Losing a setting in the move, or a setting reachable only by search.
- Reset touching the owner's content: pages, apps, dock contents, favourites, folders' contents, modules, widgets,
  icon overrides, hidden apps list, custom themes.
- Copying Nova's look, name, icons or text. Structure only.
- Comfort settings that make normal scrolling or swiping feel broken (see PR 2 trade-off).

## Constraints

- Rewind never declares `INTERNET`; no new dependency. Kotlin + Jetpack Compose; minSdk 30.
- `./gradlew :core:model:test testDebugUnitTest app:lintDebug` green (CI lint gate); Roborazzi goldens re-recorded
  where the Settings look changes (`./gradlew :app:recordRoborazziDebug`), reviewed, committed.
- Every setting row is a 48 dp+ target with a TalkBack label and state; section rows are buttons; headings are
  headings.
- Config stays backward compatible: new fields have defaults; old backups restore.
- Device checks on the S25 (`adb -s RFGL93GWEPV` only; a TCL tablet `6169efb3` may be attached for another
  project: never `gradlew installDebug`, never touch it). Never drive the owner's Spotify.

## Approaches (owner picked A, as three PRs)

| Approach | Trade-off | Decision |
|---|---|---|
| **A. Settings keeps its own back stack inside the existing overlay** (plain Compose state: a list of open screens; Back pops one) | Fits how Rewind opens Settings, Folders, Backup and Advanced today; no library; theme carries through | **Chosen** |
| B. Navigation Compose | New dependency for ~10 screens; awkward inside the home overlay | Rejected |
| C. Separate Settings activity | Home can't react live; theme must be passed across | Rejected |

Delivery: **three PRs in order** (owner's choice), each shippable and device-checked on its own.

## Current state (what the builder starts from)

- `HomeScreen.kt` holds booleans `settingsOpen`, `themeOpen`, `iconsOpen`, `badgesOpen`, `foldersOpen`,
  `advancedOpen`, `hiddenAppsOpen`, `backupOpen`, `aboutOpen` and draws each screen over home. The page menu
  (`PageEditSheet.kt`) calls `onSettings`, `onTheme`, `onAdvanced`, `onAbout`, `onWallpaper`
  (`actions.openWallpaperChooser()`), plus per-page **Hide dock** (`setShowDock`), Set as home, Add page, Remove page,
  Change to List, moving the page.
- `SettingsScreen.kt` (one long column), `AdvancedOptionsSheet.kt`, and full screens `ThemePicker`, `IconChooser`,
  `BadgeSettingsScreen`, `FolderSettingsScreen`, `BackupScreen`, `AboutScreen`, `HiddenAppsSheet`.
- Config fields: `drawerStyle, favouritesLimit, scrollerSide, showGridLabels, listIcons, packId, iconChoice,
  reducedMotion, plainFont, badges, gridColumns, gridRows, drawerColumns, dockSize, folders, layoutLocked, iconScale,
  labelScale, infiniteScroll, hiddenApps, showHiddenRow, swipeUp, swipeDown`; per page `Page.showDock`.
- Home role: `MainActivity` builds `HomeRole(this)` and passes `isHomeRoleHeld` / `requestHomeRole` down.
- Notification previews row in Settings uses `isListenerEnabled` / `onOpenListenerSettings`.

## PR 1 — New Settings

### Settings (top level)

Header: **SETTINGS** (display font), search button (Rewind's `search` glyph), close. Then:

1. **Banner** (only while Rewind isn't the default home app; re-checked on resume): "Rewind isn't your home app ·
   Tap to set it as home" → existing home-role request.
2. `// your setup`

| Row | Glyph | Summary (examples) | Opens |
|---|---|---|---|
| Home screen | `launcher` | `Grid 5×6 · 5 dock apps · Lock off` | Home screen section |
| App drawer | `devices` | `Modules · 5 columns · Scroller right` | App drawer section |
| Folders | `files` | existing folders summary | existing `FolderSettingsScreen` |
| Look & feel | `theme` | `Neon Grid · Rewind icons` | Look & feel section |
| Gestures | `adjust` | `Up: drawer · Down: search` | Gestures section |
| Notification badges | `notifications` | existing badges summary + `· Previews on/off` | existing `BadgeSettingsScreen` + previews row |

3. `// keep it safe`

| Row | Glyph | Summary | Opens |
|---|---|---|---|
| Backup & restore | `transfer` | `Save or restore your whole setup` | existing `BackupScreen` |
| Default home app | `settings` | `Rewind ✓` or `Not set` | the home-role request (or, when held, the system's default-apps page) |
| About | `help` | `Rewind <version>` | existing `AboutScreen` |

(PR 2 adds **Comfort** after Gestures. PR 3 changes the Home screen summary to include `· 3 pages`.)

### Section screens

Each: back chevron + title, kicker groups, rows, then **Reset this section to defaults** (dashed, accent-2) with
"Asks first. Your pages, apps and modules stay put." Settings rows reuse the existing controls (steppers, chips,
switches, value rows).

- **Home screen:** live **preview** at the top (see below). `// grid & dock`: Desktop grid (existing picker), Dock
  apps, Icon size, Label size, Show grid labels. `// pages`: Favourites limit, Favourites icons (`listIcons`),
  Infinite scroll, Layout lock (with its hint).
  Reset covers: `gridColumns, gridRows, dockSize, iconScale, labelScale, showGridLabels, favouritesLimit, listIcons,
  infiniteScroll, layoutLocked` (each to its `RewindConfig` default). **Grid size (my call):** `withGridSize` can add
  pages and shrink items when shrinking, so Reset leaves the desktop grid as it is whenever going back to 5×6 would
  move anything; the confirmation then says "Desktop grid stays 8×10 so nothing moves". Otherwise it resets it too.
  The confirmation lists what will change.
- **App drawer:** Drawer style (List / Grid / Modules), Drawer columns, Scroller side, **Hidden apps (n)** → existing
  `HiddenAppsSheet`. Reset covers: `drawerStyle, drawerColumns, scrollerSide, showHiddenRow` — not the hidden apps
  list.
- **Look & feel:** Theme → existing `ThemePicker`; Icons → existing `IconChooser`; **Wallpaper** → system wallpaper
  chooser (same call as the page menu; on failure the same message); Reduce motion; Plain font (both move to Comfort
  in PR 2). Reset covers: `packId` (to the default pack), `iconChoice`, `reducedMotion`, `plainFont` — never
  `customPacks` or `iconOverrides`.
- **Gestures:** Swipe up, Swipe down (existing chips and the existing "neither swipe opens the drawer" hint). Reset:
  `swipeUp, swipeDown`.
- **Folders, Notification badges, Backup & restore, About:** the existing screens, opened from the list; Badges gets
  the Notification previews row at its end. Folders and Badges get a Reset at their end covering `folders` /
  `badges` (to `FolderLook()` / `BadgeSettings()` defaults). Backup and About have no reset.

### Home screen live preview

A small, non-interactive drawing of the home page at the current grid (columns × rows, shrunk to fit), the dock at
the current dock size, icon and label scale, labels on/off, in the current theme, using the user's real first page
apps where they exist (else theme glyph placeholders). It redraws when any Home screen setting changes. It ignores
touches and TalkBack (decorative; `invisibleToUser`).

### Search

- The search button opens a search field over the Settings list; typing filters **every setting row in every
  section** by its label, hint and section name (case- and accent-insensitive, matches anywhere in the words).
- Results show the row's glyph (its section's), label, section name and current value; tapping one opens that
  section scrolled to the row, which flashes the accent colour briefly (no flash with Reduce motion).
- Rows are registered from one table (`SettingsIndex`: id, label, hint, section) that the section screens also read
  for their row order and test tags, so search can't drift from the screens.
- Empty query shows nothing; no matches shows "No settings match".
- **Scope (my call):** the index covers the rows of the new section screens **and** the settings inside the existing
  Folders and Notification badges screens (shape, colour, opacity, badge style…), so a search for "shape" finds the
  folder setting. Those two screens are reworked enough to read their rows from `SettingsIndex` and to scroll to and
  highlight a row. Theme and Icons count as one row each (their pickers' individual themes and packs are not rows).

### Navigation and the page menu

- Settings owns a small back stack (`List<SettingsRoute>`). Back (system or chevron) pops; popping the last closes
  Settings. Close (✕) closes it from any depth.
- **Advanced options is removed** as a separate sheet: its settings live in Home screen (lock, sizes, infinite
  scroll), App drawer (hidden apps) and Gestures. The page menu's **Advanced options** entry is removed; **Settings**,
  **Theme** and **About** open Settings at Settings, Look & feel → Theme picker, and About; **Wallpaper** is unchanged.
- The drawer's hidden-apps entry (`hiddenAppsLaunchOpen`) is unchanged.

### Default home app row

When Rewind is the home app: summary `Rewind ✓`; tapping opens the system default-apps settings
(`Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS`, falling back to `ACTION_HOME_SETTINGS`). When it isn't: summary
`Not set`; tapping runs the existing home-role request; the banner shows too.

## PR 2 — Comfort

New section **Comfort** (glyph `heart`) after Gestures. Summary: `Hold: normal · Wobble: normal · Big touch off`.

- **Hold time:** Short / Normal / Long = 0.35 s / system default (usually 0.5 s, shown with its real value) /
  0.8 s.
- **Wobble allowance:** Small / Normal / Big = 0.75× / 1× / 2× the system touch slop.
- **Larger touch areas (owner chose scope A):** raises the minimum touch target from 48 dp to 56 dp for Settings'
  steppers, chips and switches and for the rows of every long-press menu and sheet (page menu, app menu, folder
  options, widget menus, pickers). Nothing on the home pages themselves changes size or spacing (no Grid/Modules + tiles,
  dock or folder edges); app icon size stays under Home screen → Icon size. Rewind's own controls that set
  `heightIn(min = 48.dp)` read one shared minimum (`LocalComfortTarget` or similar) instead.
- **Try it** pad: hold it and a ring fills over the hold time; then it says **Hold** (released or still) or **Drag**
  (moved past the allowance). Uses the same gesture code paths as the launcher.
- **Reduce motion** and **Plain font** move here from Look & feel (search finds them here).
- Reset covers `holdTime, wobble, largeTouch, reducedMotion, plainFont`.

How: new config `comfort: ComfortSettings(holdTime, wobble, largeTouch)` with defaults equal to today's behaviour.
At the root of Rewind's UI, provide a `LocalViewConfiguration` that wraps the platform one with the chosen
`longPressTimeoutMillis` and `touchSlop`, and `LocalMinimumInteractiveComponentSize` for larger touch areas. Every
Compose gesture that reads `viewConfiguration` (`combinedClickable`, `detectTapGestures`, `holdOrDrag`, the reorder
helper, the folder sheet, pager and scrolling) follows it.

Trade-off the owner should know: a **Big** wobble allowance also means scrolls and page swipes need a little more
movement before they start. App widgets from other apps (`WidgetFrame`, a classic Android view) keep the system's
values.

## PR 3 — Pages manager

**Home screen → Pages** opens a list of the pages in order, each row: its type glyph and name (List / Grid n /
Modules), a **home** marker on the home page, and a **Dock** switch (`Page.showDock` — this replaces the mockup's
single "Hide dock" switch, because the dock is shown or hidden per page).

- Reorder by holding and dragging a row (existing `Reorder.kt` helper); TalkBack Move up / Move down.
- Row menu: Set as home, Change to List / Grid (existing `convertPage` rules), Remove (with the same undo snackbar as
  the page menu, and the same widget-id handling: widgets on a removed page are only released after the undo window).
- **Add page**: List, Grid, or Modules (Modules only if it isn't already there), added at the end.
- The last remaining page can't be removed; removing the home page makes the first page home (existing
  `removePage` rules).
- **Layout lock (my call):** while the layout is locked, the Pages manager shows the list read-only with a note and an
  **Unlock layout** row, the same as the page menu does today.
- Uses the existing ops in `PageOps.kt` (`addPage, removePage, movePage, setHome, setShowDock, convertPage,
  withModulesPage`); the page menu keeps its own entries.

## Changes from the mockup

- **Hide dock** is per page: it is the **Dock** switch on each page in the Pages manager (PR 3), not one switch on
  Home screen.
- **Wallpaper** shows no preview of the current wallpaper (that needs a storage permission Rewind doesn't have); the
  row opens the system chooser.
- **Backup** summary is a fixed line; Rewind keeps no last-backup time.
- Gestures' example summary used "Down: notifications"; the default is Search.

## Testing

- Unit (core/model): reset functions per section (only their fields change; content untouched), `SettingsIndex`
  search matching, `ComfortSettings` → timeout/slop mapping, page-manager ops already covered by `PageOpsTest`.
- Robolectric UI (app): every old setting is reachable from the new Settings (a test walks `SettingsIndex` and opens
  each row); back stack pops; page-menu shortcuts land where listed; banner shows only without the home role; search
  opens the right section and row; reset asks first; Comfort's hold time changes when a long press fires; Pages
  manager reorder / dock switch / remove-with-undo.
- Roborazzi goldens for Settings, one section, Search, Comfort, Pages, in two themes.
- S25 check per PR, scripted with adb; for PR 2 the owner tries the Try it pad and one real hold with their hands.

## Left to the builder

- Exact spacing, glow strength and highlight animation within the theme.
- Names of internal types beyond those fixed here (`SettingsRoute`, `SettingsIndex`, `ComfortSettings`).
- Whether the preview is drawn from the real page composables at scale or a lighter dedicated drawing, as long as it
  matches the settings and stays smooth.
