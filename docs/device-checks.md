# Device checks for the owner's Galaxy S25 and Galaxy S25 Ultra

Emulator: Rewind_Smoke_API_36, API 36 only (controller ruling R19; API 30 was not run). These checks need the real phones. Tick each box after trying it. The M2 items have one box per phone (S25 / S25 Ultra) because screen size, Samsung class names and the 120 Hz behaviour can differ.

## Advanced options

Each item: `[S25] [Ultra]`.

- [ ] [ ] Layout lock prevents edits and still allows launching apps; unlocking restores edits.
- [ ] [ ] Small, Medium, Large and XL icons remain readable on Grid pages, the dock and the drawer; label sizes remain readable.
- [ ] [ ] Hiding an app removes it from the drawer, search and pickers, while leaving it on existing pages and in folders.
- [ ] [ ] The optional Hidden apps drawer row opens a launch-only list, and launching a hidden app works.
- [ ] [ ] Swipe up and down correctly perform Drawer, Search, Notifications and Nothing.
- [ ] [ ] Infinite scrolling wraps from the last page to the first and back, including after a force-stop.

## Spec section 10 checklist

- [ ] **Gesture navigation and recents:** set Rewind as home, then swipe up and hold for recents, swipe from the edges for back, and check the animations. A third-party launcher may not get the system recents animation; accept the system default if it cannot be fixed.
- [ ] **Notification access:** turn it on from onboarding, then confirm previews appear under the favourite apps on the List page.
- [ ] **Secure Folder / Private Space:** check how apps in both appear in the drawer and search (Android 15+ Private Space, Samsung Secure Folder).
- [ ] **Good Lock / Home Up:** with both installed, make sure nothing conflicts with Rewind (gestures, recents, home screen layout).
- [ ] **Battery exemption:** leave Rewind as default home for a day and confirm One UI does not kill it (check Settings, Battery, Background usage limits).
- [ ] **120 Hz scroller smoothness:** drag the wave scroller on the List page and confirm it holds 120 Hz with no dropped frames.

## Device-only items found during M1

- [ ] Haptic tick on the scroller when the finger passes a letter.
- [ ] Finger feel of the long-press versus the pager swipe on the Grid page.
- [ ] Wallpaper scrim readability on a light wallpaper (List page text, status bar).
- [ ] Keyboard show and hide in drawer search (no jump, list stays visible).
- [ ] Tapping a notification preview opens it.
- [ ] Home role prompt: the system dialog to make Rewind the default home appears and works.
- [ ] Android 12+ splash with a transparent window: no white flash when opening Rewind from recents.

## Verify after the M1 fix wave

- [ ] Edge-to-edge insets on every page under 3-button navigation (top clock and grid row 1 under the status bar, dock above the nav bar). Fixed in code and checked on the API 36 emulator (gesture navigation); confirm with 3-button navigation on the S25.

## Device-only items found during M2

Each item: `[S25] [Ultra]`.

- [ ] [ ] Confirm the Samsung class names in `feature/theme/src/main/res/xml/rewind_appfilter.xml` (Galaxy Store, Calculator, Samsung Notes, Voice Recorder, Samsung Wallet, Samsung Health, SmartThings) with `adb shell cmd package resolve-activity --brief -c android.intent.category.LAUNCHER <pkg>`. A wrong class still matches through the package fallback, so this only tidies the file.
- [ ] [ ] Each of the 20 Rewind glyphs reads clearly at the real home-grid icon size under all four packs.
- [ ] [ ] 120 Hz paging under each pack: swipe between pages under Plain, Phosphor, Neon Grid and Beveled and confirm no dropped frames (Phosphor scanlines and Neon Grid lines are drawn every frame).
- [ ] [ ] Third-party icon pack: install one free ADW/Nova icon pack, pick it under Settings, Icons, and confirm themed icons, the fallback for apps it lacks, and the switch back to Rewind.
- [ ] [ ] Neon Grid legibility: with a bright wallpaper, confirm the horizon-grid lines behind the dock do not hurt the dock icons or the page indicator.
- [ ] [ ] TalkBack: on a favourite row, Options on hold and the Move up / Move down actions; on a dock icon, Options and the Move left / Move right actions; on the page sheet, Move page left / right.
- [ ] [ ] Pack body fonts on the home pages: row labels, previews and the date use IBM Plex Mono under Phosphor and Exo 2 under Neon Grid; Plain font mode gives the system font.
- [ ] Ultra only: S Pen tap and long-press-drag behave like a finger when reordering favourites and the dock.

## Badges

Each item: `[S25] [Ultra]`.

- [ ] [ ] Each size (Small, Medium, Large) is readable on the dock and the home grid, under all four packs.
- [ ] [ ] Each corner keeps the badge clear of the grid labels, including the bottom corners at Large.
- [ ] [ ] Heat up: the pulse at 50+ is smooth, and it stops when Reduce motion is on.
- [ ] [ ] Messages shows its own number (the app's count, not the number of notifications) when the app sets one.
- [ ] [ ] TalkBack reads the count: "Messages, 7 notifications" on the dock, "7 notifications" as the state of a labelled grid icon or List row, "new notifications" for a dot.

## Modules

Each item: `[S25] [Ultra]`. Switch Settings, Drawer style to **Modules** first.

- [ ] [ ] The first time the drawer opens in Modules, it asks "How should Modules start?". **Sort my apps for me** creates starter categories (Social, Music, Video, Photos, Productivity, Maps, News, Games, Accessibility, only those with apps), and **Start empty** leaves every app in Other.
- [ ] [ ] Tapping a category opens it under its name, with the thin tree line; tapping again closes it. The faint letter of the last opened category shows behind the list and never makes a name hard to read, under all four packs.
- [ ] [ ] Tapping an app row opens the app.
- [ ] [ ] Other is at the bottom and, opened, holds every app not placed anywhere: compare its count with the phone's app count.
- [ ] [ ] ⋮ → Add category, Add apps (tick several, Done) and Edit categories all work, and the changes survive a restart of Rewind.
- [ ] [ ] Hold a category: Rename, Add sub-folder, Add apps, Move up, Move down and Delete work. Delete asks first, and its apps reappear in Other.
- [ ] [ ] Hold an app row: Rename, Move to… and Remove work. Hold an app in Other: Move to… places it.
- [ ] [ ] Search finds apps inside closed categories, and a renamed row by its new name.
- [ ] [ ] A closed category shows the badge total of its apps; opening it moves the badges onto the rows.
- [ ] [ ] TalkBack reads "AI, category, 5 apps, collapsed", double-tap opens it, and the hold-menu items are under Actions.
- [ ] [ ] Uninstalling an app that sits in two categories removes it from both, with no notice and nothing else lost.
- [ ] [ ] With Reduce motion on, categories open and close without animating.

## Grid folders

Each item: `[S25] [Ultra]`. On a Grid page.

- [ ] [ ] This page → Add app: ticking several apps and pressing Add (n) places them all, in tick order; Add is greyed out with nothing ticked.
- [ ] [ ] On a nearly full page, ticking more apps than fit adds the ones that fit and says how many didn't.
- [ ] [ ] This page → Add folder: the name box starts as "Folder"; Done unlocks at 2 apps; the folder appears with its name.
- [ ] [ ] Add folder on a full page says the page is full before asking for a name.
- [ ] [ ] Hold a folder → Rename: the box shows the current name; the new name shows under the folder.
- [ ] [ ] In an open folder, dragging an app moves it and the others slide out of the way; the order stays after closing and reopening, and after restarting Rewind.
- [ ] [ ] Holding an app in a folder without moving opens Move left / Move right / Remove from folder; a tap still opens the app.
- [ ] [ ] TalkBack: an app in a folder offers Move left, Move right and Remove from folder under Actions.
- [ ] [ ] With Reduce motion on, the other apps jump instead of sliding while dragging.

## Layout

Each item: `[S25] [Ultra]`. In Settings → Layout.

- [ ] [ ] Each quick pick (4×4 … 6×7) resizes every Grid page and shows as selected; icons scale to the new cells.
- [ ] [ ] Columns/rows steppers set a size that isn't a quick pick; it shows as "(Custom)" and no pick is selected.
- [ ] [ ] Shrinking a full page moves the overflow onto a new page right after it; no app is missing.
- [ ] [ ] Growing the grid leaves every item where it was.
- [ ] [ ] Add page → Grid uses the Layout size.
- [ ] [ ] Drawer columns 3 and 7 in the Grid drawer style.
- [ ] [ ] Dock apps 3 hides the extra dock apps; 7 lets the dock hold 7; going back up brings hidden apps back.
- [ ] [ ] After a restart, all the Layout values are kept.

## Folder looks

Each item: `[S25] [Ultra]`. In Settings → Folders, with a Grid page that has folders.

- [ ] [ ] Each shape (Rounded, Circle, Squircle, Square) shows on the grid and in the preview; Circle keeps the preview icons inside the circle.
- [ ] [ ] Custom colour: the swatches appear, and the fill, outline and glow take the colour; Match theme follows a theme change.
- [ ] [ ] Each opacity; Clear 0% folders still open with a tap and TalkBack names them.
- [ ] [ ] Outline Thin and Thick; Effects Glow, Scanlines, Shadow and Bevel; scrolling a page full of folders stays smooth.
- [ ] [ ] Preview 3×3 with a 2-app folder shows 2 icons; Stack and First app.
- [ ] [ ] Open as Full screen fills the screen with 4 apps per row; Popup is unchanged.
- [ ] [ ] Blur on: the page (and the wallpaper, where the phone allows) blurs behind an open folder and clears on Back, on launching an app and on Home.
- [ ] [ ] After a restart, every folder setting is kept.

## Folder options

Each item: `[S25] [Ultra]`. Long-press a folder on a Grid page → Folder options.

- [ ] [ ] Shape and colour change only that folder; "Same as all folders" follows Settings → Folders again.
- [ ] [ ] Hide label hides only that folder's name; TalkBack still reads it.
- [ ] [ ] Sort A–Z: the folder, its preview and an app added later are A–Z; dragging an app inside turns Sort A–Z off and keeps the new order.
- [ ] [ ] Cover mode: the first app shows with a folder mark; a tap opens that app; a swipe up on the folder opens it; a swipe up elsewhere opens the drawer; the menu offers Open folder.
- [ ] [ ] Cover mode with the first app hidden opens the next app; with every app hidden it acts as a plain folder.
- [ ] [ ] TalkBack on a cover folder: "Open <app>" on double tap, "Open folder" in actions.
- [ ] [ ] After a restart, every option is kept.

## Icon chooser previews

Each item: `[S25] [Ultra]`. Settings → Icons.

- [ ] [ ] Every row (Rewind, System, each installed pack) shows the same apps: dock first, then the home page, at most five.
- [ ] [ ] A pack's row shows that pack's icons; apps the pack lacks show in the Rewind way, framed.
- [ ] [ ] The System row shows the apps' own icons without the frame.
- [ ] [ ] While browsing, the home screen's icons don't change; tapping a row switches them.
- [ ] [ ] TalkBack reads each row as its name and selection only.

## Change icon

Each item: `[S25] [Ultra]`. Long-press an app → Change icon.

- [ ] [ ] Change icon is in the drawer, favourites, dock and Grid page menus; Reset icon shows only for apps with a custom icon.
- [ ] [ ] Rewind glyph: the app shows it in the dock, the drawer, on pages and in folders.
- [ ] [ ] A pack: Suggested shows the pack's own match; search narrows a big pack quickly; picking applies at once.
- [ ] [ ] Own icon while a pack is on: the app's real icon, framed.
- [ ] [ ] Switching Settings → Icons to System and back: the custom icon stays (unframed under System).
- [ ] [ ] Uninstalling the pack: the app falls back to its normal icon; reinstalling brings the custom one back.
- [ ] [ ] Reset icon restores the normal icon; after a restart every custom icon is kept.

## Retro 80s and 90s

Each item: `[S25] [Ultra]`. Settings → Icons.

- [ ] [ ] Retro 80s and Retro 90s rows show previews; picking one changes every icon at once.
- [ ] [ ] Apps with a drawing (dialer, messages, browser, camera ...) show it; other apps show their own icon in the era's style.
- [ ] [ ] Pixels have hard edges in the dock, drawer and pages, at every icon size.
- [ ] [ ] Switching the theme pack doesn't change the retro icons' colours.
- [ ] [ ] Change icon → Retro 80s / Retro 90s gives one app that drawing under any style.

## Backup & restore

Each item: `[S25]`. Settings → Backup & restore.

- [ ] Export opens the system Save screen; saving to Downloads shows "Backup saved." and the file is there.
- [ ] Export to one cloud app (Google Drive, OneDrive, Dropbox, MEGA, Proton Drive or pCloud) works the same way.
- [ ] Import shows the summary (date, pages, dock apps, apps not installed) and changes nothing until Replace my setup.
- [ ] After Replace, the home screen matches the backup; Undo last import puts the previous setup back.
- [ ] A file that isn't a backup is refused with "This isn't a Rewind backup." and nothing changes.
- [ ] Pressing Home while Backup & restore is open closes it.

## Glyph coverage

- [ ] In each of the four packs, every home and drawer app shows a themed icon (no untreated app icon, the dock's Gallery included).
- [ ] All gallery apps share the gallery glyph, and all browser apps share the browser glyph.
- [ ] An app with no list entry shows its one-colour icon drawn like a glyph, or a two-tone icon in the pack's colours.
- [ ] Retro 80s and 90s show art for the new glyphs (AI, terminal, bank, games ...).
- [ ] Change icon → Rewind shows group headings with an empty search, and none while searching.

## Modules page

- [ ] After updating, a Modules page sits right after the List page (once only).
- [ ] Remove it from This page, restart Rewind: it stays gone. This page → Add Modules page brings it back.
- [ ] Tapping module names switches the apps on the right; sub-folder apps show under their heading.
- [ ] An app added on the page (Add apps or Also add to) shows in the Modules drawer, and the other way round.
- [ ] Swiping sideways changes pages and swiping up opens the drawer, from either column.
- [ ] TalkBack reads module names as tabs (selected or not) and offers each menu as actions.
- [ ] After a reboot the page, its modules and apps, and the selected module are unchanged.

## Favourites icons

- [ ] Each favourite on the List page shows its icon before its name, with no frame or tile, in every pack and with Rewind, Retro 80s, Retro 90s, System and an icon pack.
- [ ] A custom icon (Change icon) shows bare here too.
- [ ] Tap launches, the swipe action, long-press options and drag to reorder all still work on a row.
- [ ] A notification badge sits on the icon's corner.
- [ ] Settings → Layout → Favourites icons off brings back names only (badge after the name); the choice survives a restart.
- [ ] TalkBack reads only the app's name on a row.

## Rename and Change icon on Grid pages

- [ ] Hold a Grid app → Rename: the new name shows on that tile only (the drawer keeps the app's name); Reset name brings it back.
- [ ] In an open folder, hold an app → Rename shows the name in the folder; Change icon and Reset icon work there too.
- [ ] Hold a folder → Change icon → a glyph: the folder shows it in its shape and colour, in all four packs; under Retro 80s/90s it's the era's drawing.
- [ ] An icon-pack icon on a folder shows; uninstalling the pack brings the previews back.
- [ ] A cover folder with an icon shows the icon, and a tap still opens its first app.
- [ ] Reset icon brings the previews back. Names and icons survive a restart and a backup round trip.
- [ ] TalkBack reads the name you gave a tile.

## Drag between pages

S25 (RFGL93GWEPV), checked 2026-12-11 by adb script, each move undone and the config compared with a backup (`docs/screenshots/drag/`):

- [x] Hold an app in a popup folder and drag it past the panel: the folder fades, the app follows the finger, memory stays flat while held.
- [x] Drop it on an empty cell: it lands there, **Moved / Undo** shows, and Undo restores the layout exactly.
- [x] Hold at the right edge: the next page slides in; drop there works and undoes.
- [x] With infinite scrolling, two edge holds wrap round to the list page; the drop line shows between two favourites and the app goes in there; Undo restores.
- [ ] By hand: the feel of the hold-then-flip timing (owner).
- [ ] Full-screen folder: dragging to a side edge leaves the folder and flips.
- [ ] Favourites full: the drop snaps back with "Favourites are full".
- [ ] TalkBack: **Move to page N** on a folder app moves it and offers Undo.

## Folder shapes, previews and colours

To check on the S25 (RFGL93GWEPV) by adb script, with the config backed up and restored:

- [ ] Each new shape and preview in Settings → Folders shows on the home grid as in `docs/screenshots/folders/`.
- [ ] Match icons follows the theme's frame under the Rewind style, and the phone's icon shape under the System style.
- [ ] More colours: a palette tap and **Use** colour every folder; a single folder's colour from Folder options shows on the "More colours" row when reopened.
- [ ] By hand: dragging in the colour square and on the hue bar (owner).
- [ ] TalkBack: the hue bar moves with volume or swipe gestures, and palette cells read their colour.

## Widgets

S25 (RFGL93GWEPV), checked 2026-12-11 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/widgets-strip.png`):

- [x] List page: long-press the clock → **Add widget**; the picker lists real widgets grouped by app with sizes; the system prompt (Create, "Always allow" left off) and the clock's own style screen follow, then the widget shows in the strip under the clock.
- [x] The letter scroller sits below the strip.
- [x] A horizontal swipe over the widget changes page.
- [x] Long-press → **Resize** one step taller: saved, and the widget re-lays out at the new size.
- [x] **Remove**: gone from the config and its host id deleted (dumpsys appwidget shows 0 widgets for host 2048).
- [ ] Grid and Modules pages on the phone; a full grid says "No room for that widget on this page".
- [ ] Cancelling a widget's configure screen adds nothing and leaves no orphan id.
- [ ] Change a page Grid ↔ List: its widgets come along.
- [ ] Backup and restore: widgets show **Tap to set up again**, and a tap binds them again.
- [ ] Uninstall a widget's app: **Widget unavailable** with Remove.
- [ ] By hand: the feel of widgets on the home screen with a few real providers (owner).

## My themes

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/my-themes.png`):

- [x] Theme picker → Neon Grid ⋮ → **Duplicate**: the editor opens on "Neon Grid copy" with the real wallpaper behind the preview (first build showed the picker and pages through it; fixed and re-checked).
- [x] Change the accent (palette), **Save**: the home screen restyles at once; the config holds the theme with `basedOn` neon-grid.
- [x] **Delete** the theme in use: falls back to Neon Grid and offers Undo; **Undo** brings back the theme and uses it again.
- [ ] Backup → export, delete the theme, import: "1 theme of yours" in the summary, and the theme is back (system Save/Open screens; by hand).
- [ ] By hand: the editor's feel with TalkBack on (owner).

## Memphis and Mall Rat

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/memphis.png`, `mall-rat.png`):

- [x] Theme picker shows both new cards in their own colours; picking one restyles home at once.
- [x] Memphis: shapes over the real wallpaper, wallpaper still visible, app names read clearly.
- [x] Mall Rat: confetti over the real wallpaper, teal dock tiles, names read clearly.
- [x] Paging cost (12 swipes, `dumpsys gfxinfo`): Plain 15.1 % / 18.0 % janky (two runs), Memphis 20.0 %, Mall Rat 17.9 %; median 9 ms vs 10 ms. Within Plain's own run-to-run spread.

## VHS, LCD Pocket and Arcade

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/vhs.png`, `lcd-pocket.png`, `arcade.png`):

- [x] VHS: tracking bands over the real wallpaper, tape counter `001/005`, names read clearly.
- [x] LCD Pocket: the pixel grid covers the screen but the wallpaper still shows; names read clearly.
- [x] Arcade: stars and sparkles over the wallpaper, round yellow-rimmed dock buttons.
- [x] Paging cost (12 swipes, `dumpsys gfxinfo`): Plain 19.5 % janky, VHS 17.7 %, LCD Pocket 19.0 %, Arcade 17.3 %; median 9–10 ms. Within Plain's run-to-run spread.
- [x] PR #50 fix on main: **Add app**, then drag the new app onto a folder: it drops in (it used to snap back).

## Y2K Chrome

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/y2k-chrome.png`):

- [x] Bubbles and sparkles over the real wallpaper; names read clearly.
- [x] First version had silver tiles: the owner's colourful icon pack washed out on them in the dock. Changed to dark tiles with a silver rim; dock icons now read clearly.
- [x] Paging cost (12 swipes, `dumpsys gfxinfo`): Plain 17.1 % janky, Y2K Chrome 15.0 %; median 9 ms.

## Rewind widgets (batch 1)

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte (`docs/screenshots/s25/retro-widgets-grid.png`, `retro-widgets-strip.png`, `retro-widget-picker.png`):

- [x] **Add widget** lists **Rewind** first with live previews (the real time and battery level), above the installed widgets.
- [x] Flip, Analog and LCD clocks added to an empty Grid page land at the first free spots, with no system prompt; the battery lands in the List page's strip, showing the charge and bolt.
- [x] The saved layout holds four unique ids from -2 to -5 with `rewind:` providers.
- [x] All three clocks move on at the minute, in step with the status bar.
- [x] Tapping the analog clock opens the alarms (this phone has two clock apps, so Android asks which one).
- [x] Page swipes (12, gfxinfo): 19.8 % janky, median 9 ms with the widgets; 16.9 %, 9 ms without them. Earlier runs on this phone ranged from 17 to 19.5 %.
- [ ] Battery tap on the phone; a 3-column page and a 3-row strip shrinking the clocks (covered by tests).
- [ ] Restore a backup with Rewind widgets into an older build: they show **Widget unavailable** and the rest of the layout loads.

## Rewind widgets (batch 2)

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script, config backed up and restored byte for byte, media volume muted during the run and set back (`docs/screenshots/s25/retro-widgets-2.png`):

- [x] A Cassette (8 x 4) and a Pager (8 x 2) on a Grid page load from the saved layout; with nothing playing the Cassette says **NO TAPE** with its buttons dimmed.
- [x] The Pager shows a real notification ("1/1") from notification access already granted for badges.
- [x] With a player active the Cassette shows its title and artist; while it plays the reels turn (two frames 0.7 s apart differ).
- [x] Page swipes (12, gfxinfo): 15.9 % janky, median 8 ms with both widgets (earlier runs on this phone: 17 to 19.8 %).
- [ ] Play, pause and skip from the widget on the phone: the only working player here is the owner's Spotify, left alone (covered by tests with a fake player). VLC would not open a test file without all-files access, which was not granted.
- [ ] Newer and Older with several messages, and a tap opening a message (covered by tests).

## Rewind widgets on other launchers

S25 (RFGL93GWEPV), checked 2026-12-12 by adb script on Fossify Home (already installed), Rewind's config backed up and restored byte for byte, 12/24-hour setting set back, Rewind home again afterwards:

- [x] All four appear in Fossify's widget list as **Rewind flip clock**, **Rewind LCD clock**, **Rewind analog clock** and **Rewind battery** (Fossify shows the app icon, not the preview layout). Adding one opens **Choose a theme**, with My themes after the built-ins.
- [x] LCD in Phosphor, analog in VHS, battery in Beveled, flip in Y2K Chrome: each drawn in its theme. The clocks matched the status bar and ticked over on their own (8:39 → 8:41 → 8:43 → 8:44).
- [x] 24-hour setting: the flip clock showed 20:45 with no AM/PM.
- [x] Battery: 100 % and charging, as the status bar; a tap opened battery usage.
- [x] Removing a widget forgot its theme; removing the last battery cancelled the refresh alarm.
- [x] `dumpsys alarm`: one Rewind alarm, RTC (non-waking), repeating every 900000 ms, inexact. Nothing each minute.
- [x] Found and fixed: the chooser's title sat under the status bar; the flip digits were small on tall cards (Fossify's 4 x 2 is 252 x 216 dp).
- [ ] **Reconfigure**: Fossify has none (only Resize and Remove); left for a launcher that offers it, to avoid changing the owner's One UI Home layout. The same chooser flow is covered by tests.
- [ ] Battery after unplugging, within 15 minutes: not waited for (covered by tests of the refresh).

## Settings hub

S25 (RFGL93GWEPV), checked 2026-12-16 by adb script, Rewind's config backed up first and restored byte for byte afterwards; Rewind home again afterwards:

- [x] Page menu has no Advanced options; Settings opens the list, and every summary matched the phone's setup (Grid 5×6 · 7 dock apps · Lock off, List · 6 columns · Scroller right, Rewind ✓ …).
- [x] Home screen, App drawer, Look & feel and Gestures each open, and Back returns to the list; Back on the list closes Settings.
- [x] Search "grid" lists Desktop grid (Home screen · 5×6), Show grid labels and Drawer style; opening Desktop grid lands on the row.
- [x] Search "blur" opens Folders at Blur behind open folder; "preview" opens Notification badges at Notification previews. Back from each returns to the list. (Both rows land at the bottom edge of the screen.)
- [x] Home screen preview drew the real home apps and dock, and dropped to 6 dock slots when the dock went 7 → 6 (set back to 7).
- [x] Reset Home screen lists the nine settings; Cancel left config.json byte-identical; Reset changed only dockSize, favouritesLimit and infiniteScroll — pages and dock apps untouched.
- [x] Page menu → Theme opens the picker; Back leaves Look & feel open.
- [x] Look & feel → Wallpaper opens the system chooser; Back returns to Look & feel.
- [x] Hidden apps from App drawer returns to App drawer.
- [ ] TalkBack announcing the highlighted row: not checked (needs TalkBack on).

## Comfort

S25 (RFGL93GWEPV), by adb script, Rewind's config backed up first and restored byte for byte afterwards:

- [x] Settings shows Comfort after Gestures with `Hold: normal · Wobble: normal · Big touch off`; Normal shows the phone's real hold time.
- [x] Each choice saves (summary follows); Reset Comfort asks first and restores the defaults.
- [x] Hold = Long: a grid app's menu doesn't open at 0.6 s and opens at 0.9 s.
- [x] Wobble = Big: page swipes and drawer scrolling still work.
- [x] Drifting on the Try it pad before the hold time says "Moved too soon".
- [x] Larger touch areas: the search button and picker rows grow to 56 dp; dock and drawer rows keep their size (uiautomator bounds).
- [x] Search "plain font" opens Comfort at the row; Look & feel no longer has Reduce motion or Plain font.
- [ ] Owner, by hand: the Try it pad (a hold, a drag, a quick tap) and one real hold on a home-screen app.

## Pages manager

S25 (RFGL93GWEPV), by adb script, Rewind's config backed up first and restored byte for byte afterwards:

- [x] Home screen → Pages lists the pages in order with names, the Home marker and Dock switches.
- [x] Dragging a page moves it; home stays on the same page.
- [x] A Dock switch hides the dock on that page only.
- [x] Set as home, Change to List / Grid, Add page (List, Grid, Modules when absent).
- [x] Remove a page, Undo: the page comes back exactly (none of the S25 pages had a widget; widgets on a removed page are covered by `holdWidgetIds` tests).
- [x] Change to List, then Undo within the snackbar time: the page is a Grid again.
- [x] Locked layout: note and Unlock layout, no Add page, a drag moves nothing and opens no menu; Unlock layout brings them back.
- [x] Add page offers only List and Grid when a Modules page exists.
