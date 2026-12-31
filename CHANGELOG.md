# Changelog

All notable changes to Rewind. Versions follow [Semantic Versioning](https://semver.org/); `-alpha` builds are early
previews: expect rough edges, and back up your setup (Settings → Backup) before updating.

## Unreleased

### 🎨 Neon Grid
- **The grid lines behind the dock are gone,** so your wallpaper shows all the way down. The theme editor still offers **Horizon grid** as a backdrop, and themes you saved with it keep it.

### 📄 Pages manager
- **Settings → Home screen → Pages** lists every page in order with its type and a Home marker, and gives each page its own **Dock** switch.
- **Move pages** by holding and dragging them (the list scrolls near its edges); TalkBack gets **Move up** and **Move down**.
- **Tap a page** to set it as home, change it to List or Grid, or remove it. Remove and change offer the same Undo as the page menu, and a removed page's widgets come back working.
- **Add page** puts a List, Grid or Modules page (when there is none) at the end. A locked layout shows the pages read-only with **Unlock layout**.

## 0.3.0 — 2026-12-16

A new Settings you can search, Comfort settings for hands that need more time or room, and drag-to-rearrange on the Modules page.

### ⚙️ Settings
- **A new Settings:** sections for Home screen, App drawer, Folders, Look & feel, Gestures, Notification badges, Backup & restore, Default home app and About, each with a Rewind glyph and a one-line summary of what it is set to.
- **Search every setting:** find any setting by name (capitals and accents don't matter), see its current value, and jump straight to it with a short flash (no flash with Reduce motion).
- **Reset a section to defaults:** asks first and lists what will change. Your pages, apps and modules stay put, and Home screen keeps a bigger grid if going back to 5×6 would move anything.
- **Live home preview** in Home screen settings: follows the grid, dock size, icon and label size and labels as you change them.
- **Home app banner:** while Rewind isn't your home app, Settings says so and sets it in one tap.
- **Comfort:** a new section for hands that need more time or room. **Hold time** (Short 0.35 s, Normal = your phone's own, Long 0.8 s) and **Wobble allowance** (Small, Normal, Big) apply to every long press, drag, scroll and page swipe in Rewind; **Larger touch areas** grows the small buttons in Settings, menus and sheets to at least 56 dp without changing the home pages; a **Try it** pad shows your hold time filling and says Hold, Drag or Too short. Reduce motion and Plain font moved here from Look & feel.
- **Advanced options is folded in:** layout lock, icon and label size and infinite scroll are in Home screen, hidden apps in App drawer, swipes in Gestures. The page menu loses its Advanced options entry; its **Theme** now opens over Look & feel. **Wallpaper** is in Look & feel too, and Notification previews moved to Notification badges.

### 🧩 Modules
- **Rearrange apps on the Modules page:** hold an app and drag it to a new place in its module, including into a sub-folder's section. The other apps make room as you drag, the list scrolls when you hold near its top or bottom, and a light tick marks the lift. Hold and let go without moving still opens the app menu; letting go off the apps leaves everything as it was. TalkBack gets **Move earlier** and **Move later**. A locked layout doesn't drag.

## 0.2.1 — 2026-12-13

An About screen in the page menu, and List page icons that stay readable on any theme.

### ℹ️ About
- New **About** in the page menu (long-press empty space), right under Settings: the version, links to the website, source code, what's new, issues, privacy charter and F-Droid repo (opened in your browser), the contact email, the privacy promise, and the licences, with each bundled font's licence text on tap.

### 🔍 Readable List icons
- Favourites' icons on a List page (no tile behind them) now always read. Rewind's glyphs whose colours would fade into the page switch to the theme's own text or accent colours: Beveled's become yellow and white, Memphis keeps its pink and loses the faint blue, and Plain's violet becomes white. Themes that already read keep their colours, and the same rule covers My themes.
- A dark picture (an icon pack, a system icon, retro art) gets a thin halo in the theme's text colour when it would disappear on a dark page; bright icons are left alone.

## 0.2.0 — 2026-12-12

Widgets (Android and Rewind's own, also on other launchers), six new themes, My themes, folder shapes and colours, and moving apps between pages.

### 🏠 Rewind widgets on other launchers
- The **Flip clock**, **LCD clock**, **Analog clock** and **Battery** can now be added on any launcher, as **Rewind flip clock**, **Rewind LCD clock**, **Rewind analog clock** and **Rewind battery**.
- Adding one opens **Choose a theme** (built-in themes, then your own); Back cancels the add. **Reconfigure** picks another theme on Android 12 and up.
- The clocks are the phone's own clocks on Rewind's panel and follow the 12/24-hour setting. The battery shows the exact percentage and refreshes about every 15 minutes without waking the phone, so plugging in can take about 15 minutes to show (a little longer while the phone sleeps).
- Editing or deleting one of your themes redraws the widgets using it; a deleted theme becomes Plain.
- No new permission and no new library. Inside Rewind, these copies are left out of **Add widget** (Rewind's own widgets are already there).

### 🔤 Letter scroller under widgets
- On List pages with widgets, the letter scroller now starts below the widget strip. It used to overlap the strip's lower edge, so a tap there went to the scroller instead of the widget.

### 📟 Rewind widgets
- Four widgets drawn by Rewind itself, first in **Add widget** under **Rewind**: a **Flip clock**, an **LCD clock**, an **Analog clock** and a **Battery**. No permission and no extra app.
- They use the current theme's colours, fonts and panel style; a theme colour too faint on its own panel is swapped for the panel's text colour.
- The clocks follow the phone's 12/24-hour setting and time zone; tap one to open your alarms. Tap the battery to open battery usage.
- They place, move, resize and back up like any widget, shrink to fit a smaller page, and only update while their page is in sight.
- A backup with them still loads in older versions of Rewind, which show them as **Widget unavailable**.
- 📼 **Cassette player:** what the phone is playing, as a tape in your theme: title and artist on the label, reels that turn while it plays (still with reduced motion), previous, play/pause and next. Tap the tape to open the player; **NO TAPE** when nothing plays.
- 📟 **Pager:** the newest message from each app, newest first, with **Newer** and **Older** and "1/3"; tap to open that message. Apps hidden from the drawer and Private Space apps are left out.
- Both use the notification access Rewind already asks for badges (no new permission); without it they say **Allow notification access** and open the setting. They only read media and messages while in sight, and never from the widget picker.

### 💿 Y2K Chrome
- A new theme: glossy bubbles and sparkles in ice blue, lilac and chrome grey on deep blue, with dark tiles in a silver rim and silver glowing panels.
- Like the other drawn backdrops, it stays still and keeps app names readable over any wallpaper. The theme editor gets it as **Bubbles**.

### 📼 VHS, LCD Pocket and Arcade
- Three new themes. **VHS:** a paused tape, with red and cyan tracking bands and a tape-counter page indicator. **LCD Pocket:** a backlit handheld LCD in olive and lime, with a fine pixel grid. **Arcade:** a starfield of pixel stars and sparkles on navy, with round button tiles.
- Like Memphis and Mall Rat, each backdrop is drawn by Rewind, stays still and keeps app names readable over any wallpaper.
- The theme editor gets all three as backdrop effects: **Tape tracking**, **LCD pixels** and **Starfield**.

### 🫳 Dragging fixes
- An app just added with **Add app** can be dragged onto a folder or another cell straight away (it used to snap back until Rewind restarted).
- **Undo** after a move takes back only that move, not changes made just before it.

### 🕹️ Memphis and Mall Rat
- Two new themes. **Memphis:** 80s squiggles, triangles, dots and half rings over near-black, with cream panels. **Mall Rat:** 90s confetti on deep purple, with teal glowing panels.
- Their patterns are drawn by Rewind, stay still and never reshuffle, and are only as strong as app names allow over any wallpaper.
- The theme editor gets both as backdrop effects: **Memphis shapes** and **Confetti**.

### 🖌️ My themes
- **Duplicate** any theme from its card's menu in the theme picker, then edit every part of it with a live preview: colours, fonts, icon frame and tiles, backdrop, panels, motion and page indicator.
- Save is blocked while text would be hard to read; the preview keeps showing your colours and one line says what to fix.
- Saving uses the theme. Your themes are listed under **My themes** with Edit, Duplicate, Rename and Delete (with Undo), up to 20.
- Backups carry your themes ("N themes of yours" in the summary). A theme made by a newer Rewind, or one a later update finds hard to read, is kept and marked instead of dropped.

### 🧱 Widgets
- **Add widget** in the page sheet, on Grid, List and Modules pages. The picker groups widgets by app and shows each one's size in cells.
- Grid pages place a widget at its smallest size; move it with the edit drag, and Resize or Remove it from its menu.
- List and Modules pages get a full-width widget strip with Resize (height), Move up, Move down and Remove.
- Changing a page between Grid and List keeps its widgets; backups carry them, and restored ones show **Tap to set up again**.
- A widget whose app was uninstalled shows **Widget unavailable** with Remove. Widgets update only while the home screen is in view.

### 🎨 Folder shapes, previews and colours
- Seven new folder shapes: Pentagon, Hexagon, Octagon, Diamond, Star, Shield and Cloud, plus **Match icons**, which follows the theme's icon frame, or the phone's icon shape with the System icon style.
- Four new previews: Fan, Line, Ring and Cascade.
- Purple joins the colour swatches (badges get it too).
- **More colours** opens a chooser with a 32-colour palette and a colour square with a hue bar, both with a hex field. It works for all folders and in a single folder's options.

### 🫳 Moving between pages
- Drag an app out of an open folder (popup or full screen) and drop it on the page, where you let go.
- Hold a dragged item at the screen's left or right edge to flip pages, and drop it on any Grid page; wrapping pagers wrap.
- Drop an app on a list page to add it to the favourites at the line shown; a full list or an app that's already there snaps back with a message.
- Each move between pages or out of a folder offers Undo; TalkBack gets **Move to page N**.

## 0.1.0 — 2026-12-06

The first stable release of Rewind. This release keeps the beta.2 feature set
while making the signed GitHub distribution the stable public channel.

## 0.1.0-beta.2 — 2026-12-06

### 🧰 Release
- Removed the unused external Foojay toolchain resolver so F-Droid can scan and build the source offline.
- Embedded the beta version name and code in Gradle so reproducible builds report the correct release identity.

### ⚙️ Advanced options
- Added layout lock, XL icon and label sizing, hidden apps with an optional drawer launch row, configurable swipe gestures, and infinite page scrolling.

### 🏠 Home
- **Favourites icons:** each favourite on the List page shows its icon before its name, drawn without its frame or tile
  in every icon style; the badge sits on the icon. Settings → Layout → Favourites icons turns them off.
- **Rename and Change icon on Grid pages:** rename an app tile (that tile only) and reset its name; rename, reset,
  change and reset the icon of an app inside a folder; give a folder its own icon, a Rewind glyph or an icon-pack icon,
  drawn in the folder's shape and colour (under Retro, the era's drawing) instead of its previews.

## 0.1.0-alpha — 2026-12-06

The first preview release. A private, offline retro launcher with no INTERNET permission, no ads, no trackers and no
account.

### 🏠 Home
- **Mixed pages:** a one-handed **List** page with a big clock and favourites, free-placement **Grid** pages, and a
  **Modules** page with your categories down the side. Add, remove, move and convert pages from **This page** (#4, #6, #22).
- **Dock** of 3–7 apps, reorderable (#6, #14).
- **Grid folders:** add, rename, rearrange, add several apps at once (#13).
- **Layout settings:** desktop grid 3×3 to 8×10, drawer columns, dock size (#14).
- First-run onboarding (#4).

### 🗄️ Drawer
- Three styles: an A–Z **list** with a wave scroller, a **grid**, or **Modules**, your own categories, with auto-sort
  worked out on the phone (#4, #11, #12).
- See-through drawer with icon rows; search by swiping down (#11).
- Sees every app with a home-screen icon (#9).

### 🗂️ Modules page
- Module names on the left, the selected module's apps on the right; shared with the Modules drawer; everything,
  including the selected module, kept across restarts (#22).

### 🎨 Themes and icons
- **Four theme packs:** Plain, Phosphor (green CRT), Neon Grid (synthwave), Beveled (90s desktop) (#6).
- **85 original glyphs**, and every app is themed: a glyph by what the app does, or else its one-colour icon or a
  two-tone version in the pack's colours (#6, #21).
- **Retro 80s and 90s** pixel icon packs (#19), any installed ADW/Nova icon pack, or the system's icons, with previews
  on your own apps (#17).
- **Change icon** for a single app (#18).
- **Folder looks:** shape, colour, opacity, outline, effects, preview style, open style, blur (#15), plus per-folder
  options: own shape and colour, cover mode, A–Z, hidden label (#16).

### 🔴 Notification badges
- Dots or counts in the theme's style, Heat up, your own colour and shape, or retro styles (#10).

### 💾 Backup & restore
- Export your whole setup to the phone or any cloud app and import it on any phone, with a summary first and Undo (#20).

### 🔒 Privacy
- No INTERNET permission; a privacy gate in CI checks every APK for network permission and tracker code (#3).

### 🧰 Build
- Benchmark build type for on-device frame timing (#8).
