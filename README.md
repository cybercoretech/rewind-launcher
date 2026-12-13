# 📼 Rewind Launcher

> A home screen that feels like your favourite old machine, with the control of a modern power launcher.

<p align="center">
  <img src="docs/screenshots/s25/home.png" width="200" alt="List home page with a big clock and favourites, Neon Grid theme">
  <img src="docs/screenshots/s25/grid.png" width="200" alt="Grid page full of folders">
  <img src="docs/screenshots/s25/drawer.png" width="200" alt="App drawer with search and the A to Z scroller">
  <img src="docs/screenshots/s25/retro90.png" width="200" alt="Retro 90s icons in the dock">
</p>
<p align="center"><sub>Running on a Galaxy S25 in the Neon Grid theme. The last shot uses the Retro 90s icons.</sub></p>
<p align="center">
  <a href="docs/screenshots/live/rewind-launcher-demo.mp4">▶️ Watch the live launcher walkthrough</a>
</p>

> **Status: 0.1.0**, the first stable release. Download the [signed GitHub release](https://github.com/cybercoretech/rewind-launcher/releases/tag/0.1.0), see [CHANGELOG.md](CHANGELOG.md) for what's in it, and back up your setup (Settings → Backup) before updating.

## ✨ What it does

- 📃 **Mixed pages:** a one-handed **List** page with a big clock and your favourites (each with its icon, no frame), free-placement **Grid** pages, and a **Modules** page with your categories down the side. Every page picks its own layout.
- 🕹️ **Ten theme packs:** Plain, Phosphor (green CRT), Neon Grid (synthwave), Beveled (90s desktop), Memphis (80s shapes), Mall Rat (90s confetti), VHS (paused tape), LCD Pocket (handheld LCD), Arcade (starfield) and Y2K Chrome (bubbles and chrome). Each pack changes colours, fonts, panels, page dots, backdrop and icon frames together.
- 🧩 **Icons your way:** 85 original glyphs, and every app is themed: a glyph by what the app does, or else its one-colour icon or a two-tone version in the pack's colours. Or pick the Retro 80s and 90s pixel packs, the system's icons, or any installed icon pack. You can also change the icon of a single app.
- 📁 **Folders with style:** eight looks, plus per-folder colour, shape, cover mode, A–Z sorting and hidden labels.
- 🗄️ **A drawer three ways:** an A–Z list with a wave scroller, a grid, or **Modules**, your own categories of apps.
- 🔴 **Notification badges:** dots or counts in the theme's style, Heat up, your own colour and shape, or retro LED digits.
- 📐 **Layout control:** desktop grid from 3×3 to 8×10, drawer columns, dock size.
- ⚙️ **Advanced options:** lock the layout, scale icons and labels, hide apps, configure swipe gestures, and enable infinite page scrolling.
- 💾 **Backup & restore:** save your whole setup to the phone or any cloud app, then load it back on any phone.
- 🔒 **Private:** no INTERNET permission, no ads, no trackers, no account. Badges and Modules' auto-sort are worked out on the phone.
- 📦 **Signed stable release:** 0.1.0 publishes a signed APK and AAB, checksums, and an F-Droid-compatible `rewind.apk` asset; the reproducible F-Droid metadata is tracked in [`docs/fdroid-metadata.yml`](docs/fdroid-metadata.yml).

All themes and icons are original styles inspired by an era. None copies a real product.

## 🛣️ On the way

✅ **Glyph coverage** is done: 85 original glyphs and every app themed in every pack.
✅ **Modules page** is done: your modules on a page of their own, right after the favourites.
✅ **Favourites icons** are done: each favourite on the List page shows its icon, without its frame, before its name (Settings → Layout → Favourites icons turns them off).
✅ **Rename and Change icon on Grid pages** is done: rename any app tile, rename or re-icon apps inside folders, and give a folder its own icon.
✅ **Advanced options** are done: lock the layout, resize icons and labels, hide apps, configure swipe gestures, and enable infinite page scrolling.
✅ **Widgets, part 1** is done: Android widgets on every page type.
✅ **Rewind widgets, batch 1** is done: a flip clock, an LCD clock, an analog clock and a battery, drawn in your theme.
✅ **Rewind widgets, batch 2** is done: a cassette player for whatever is playing, and a pager for your latest messages.
✅ **Rewind widgets on other launchers** are done: the three clocks and the battery, in the theme you pick, on any launcher.

1. 🧩 **Pixel glyph designer:** draw your own glyphs on a 16, 24 or 32 grid, starting from any of Rewind's, with live previews in every pack (first in Rewind Labs).
2. 🧪 **Rewind Labs:** an opt-in corner for experiments, starting with the pixel glyph designer.
3. ⏱️ **Automatic backups** to a folder you choose.

Further out: Widget board and Showcase pages, sound packs and live wallpapers.

## 🎨 Themes

Pick a pack in Settings or from the page sheet's Theme row. A pack changes colours, fonts, panels, page indicator, backdrop and icon frame together. Packs are plain JSON plus fonts (`feature/theme/src/main/assets/packs/`); a pack that fails validation falls back to Plain with a notice.

| Pack | Look | Indicator | Icon frame |
|---|---|---|---|
| **Plain** | The M1 look: dark, system fonts, soft shadows | Dots | Rounded tile |
| **Phosphor** | Green CRT terminal: scanlines, glow, VT323 and IBM Plex Mono, blinking block cursor | LED bars | Dark tile with a green outline and scanline-cut glyph |
| **Neon Grid** | Synthwave: Orbitron and Exo 2, violet glow, horizon grid behind the dock | Dots | Dark rounded tile with a violet rim and a gradient glyph |
| **Beveled** | 90s desktop: teal backdrop, grey 3D panels, navy title bars, Silkscreen | `001/002` counter | Raised grey bevel |
| **Memphis** | 80s shapes: squiggles, triangles, dots and half rings in yellow, pink and cyan; cream panels, Exo 2 | Dots | Round cream tile with a dark rim |
| **Mall Rat** | 90s food-court confetti on deep purple; teal glowing panels, Silkscreen | Dots | Teal rounded tile |
| **VHS** | Paused tape: red and cyan tracking bands with a colour fringe, a little noise, VT323 | `001/005` tape counter | Dark square tile with a cyan rim |
| **LCD Pocket** | Backlit handheld LCD: olive and lime, a fine pixel grid over everything, Silkscreen | LED bars | Olive square tile with a lime rim |
| **Arcade** | Space-shooter starfield: pixel stars and sparkles in yellow, magenta and cyan on navy, Orbitron | Dots | Round navy "button" with a yellow rim |
| **Y2K Chrome** | Millennium gloss: bubbles with a highlight and sparkles in ice blue, lilac and chrome grey on deep blue; silver glowing panels, Exo 2 | Dots | Dark squircle with a silver rim |

Memphis and Mall Rat draw their pattern themselves (no images). The pattern never moves or reshuffles, and its strength is worked out per theme so app names stay readable over any wallpaper: the backdrop gets a little darker if the pattern needs room. Both patterns are also in the theme editor as **Memphis shapes** and **Confetti**.

VHS, LCD Pocket and Arcade work the same way, each with its own drawn backdrop: **Tape tracking**, **LCD pixels** and **Starfield**, also in the theme editor. Y2K Chrome adds **Bubbles**.

<table>
<tr><th>Memphis</th><th>Mall Rat</th></tr>
<tr><td><img src="docs/screenshots/themes/memphis-list.png" width="170" alt="Memphis list page"></td><td><img src="docs/screenshots/themes/mall-rat-list.png" width="170" alt="Mall Rat list page"></td></tr>
<tr><td><img src="docs/screenshots/themes/memphis-grid.png" width="170" alt="Memphis grid page"></td><td><img src="docs/screenshots/themes/mall-rat-grid.png" width="170" alt="Mall Rat grid page"></td></tr>
<tr><th colspan="2">On the S25, over a real wallpaper</th></tr>
<tr><td><img src="docs/screenshots/s25/memphis.png" width="170" alt="Memphis home screen on the S25"></td><td><img src="docs/screenshots/s25/mall-rat.png" width="170" alt="Mall Rat home screen on the S25"></td></tr>
</table>

<table>
<tr><th>VHS</th><th>LCD Pocket</th><th>Arcade</th></tr>
<tr><td><img src="docs/screenshots/themes/vhs-list.png" width="170" alt="VHS list page"></td><td><img src="docs/screenshots/themes/lcd-pocket-list.png" width="170" alt="LCD Pocket list page"></td><td><img src="docs/screenshots/themes/arcade-list.png" width="170" alt="Arcade list page"></td></tr>
<tr><td><img src="docs/screenshots/themes/vhs-grid.png" width="170" alt="VHS grid page"></td><td><img src="docs/screenshots/themes/lcd-pocket-grid.png" width="170" alt="LCD Pocket grid page"></td><td><img src="docs/screenshots/themes/arcade-grid.png" width="170" alt="Arcade grid page"></td></tr>
<tr><th colspan="3">On the S25, over a real wallpaper</th></tr>
<tr><td><img src="docs/screenshots/s25/vhs.png" width="170" alt="VHS home screen on the S25"></td><td><img src="docs/screenshots/s25/lcd-pocket.png" width="170" alt="LCD Pocket home screen on the S25"></td><td><img src="docs/screenshots/s25/arcade.png" width="170" alt="Arcade home screen on the S25"></td></tr>
</table>

<table>
<tr><th colspan="3">Y2K Chrome</th></tr>
<tr><td><img src="docs/screenshots/themes/y2k-chrome-list.png" width="170" alt="Y2K Chrome list page"></td><td><img src="docs/screenshots/themes/y2k-chrome-grid.png" width="170" alt="Y2K Chrome grid page"></td><td><img src="docs/screenshots/s25/y2k-chrome.png" width="170" alt="Y2K Chrome home screen on the S25"></td></tr>
</table>

<table>
<tr><th>Plain</th><th>Phosphor</th><th>Neon Grid</th><th>Beveled</th></tr>
<tr><td><img src="docs/screenshots/m2/plain-list.png" width="170" alt="Plain list page"></td><td><img src="docs/screenshots/m2/phosphor-list.png" width="170" alt="Phosphor list page"></td><td><img src="docs/screenshots/m2/neon-grid-list.png" width="170" alt="Neon Grid list page"></td><td><img src="docs/screenshots/m2/beveled-list.png" width="170" alt="Beveled list page"></td></tr>
<tr><td><img src="docs/screenshots/m2/plain-drawer.png" width="170" alt="Plain drawer"></td><td><img src="docs/screenshots/m2/phosphor-drawer.png" width="170" alt="Phosphor drawer"></td><td><img src="docs/screenshots/m2/neon-grid-drawer.png" width="170" alt="Neon Grid drawer"></td><td><img src="docs/screenshots/m2/beveled-drawer.png" width="170" alt="Beveled drawer"></td></tr>
</table>

Grid pages for each pack are in `docs/screenshots/m2/` (API 36 emulator).

Settings also has **Plain font** (system font in any pack) and **Reduce motion** (no cursor blink or other motion). The goldens for every pack and page type are in `app/src/test/screenshots/` and are checked by `PackScreenshotTest`.

### 🖌️ My themes

Tune a look of your own on the phone. In the theme picker, open a card's **⋮** menu (or long-press it) and pick **Duplicate**: a copy named "<name> copy" opens in the editor.

- **Edit everything** with a live preview pinned at the top: the 8 colours, icon tile, border and glyph colours (through the colour chooser), display and body fonts (each written in its own font), icon frame, tile opacity, scanlines, backdrop effect, panels, page change, letter scroller, cursor and page indicator.
- **Readable or not saved.** While text is hard to read, the preview still shows your colours, one line says what to fix, and **Save** stays off.
- **Save uses the theme** at once. Your themes sit under **My themes** with **Edit**, **Duplicate**, **Rename** and **Delete** (with Undo); up to 20.
- Built-in themes never change. Your themes live in the config, so **backups carry them**; one that a newer Rewind made, or that a later update finds hard to read, is kept and marked on its card instead of being dropped.

<table>
<tr><th>Editor</th><th>Picker</th></tr>
<tr><td><img src="docs/screenshots/themes/theme-editor-neon.png" width="200" alt="Theme editor on a copy of Neon Grid"></td><td><img src="docs/screenshots/themes/theme-picker-mine.png" width="200" alt="Theme picker with My themes"></td></tr>
</table>

## 🗄️ Drawer

Swipe up on any page (or down, to start typing a search). The drawer is the pack's panel colour at 85 %, so the wallpaper shows through a little; a pack whose colours would make names hard to read over a bright or dark wallpaper is drawn more solid instead. The home page hides while the drawer is open.

Settings, Drawer style picks one of three:

- **List:** every app A to Z, each row its icon then its name, with the wave scroller on the side you choose.
- **Grid:** five columns of icons.
- **Modules:** your own directory of categories (see below).

<table>
<tr><th>Plain</th><th>Phosphor</th><th>Neon Grid</th><th>Beveled</th></tr>
<tr><td><img src="docs/screenshots/m3/plain-drawer.png" width="170" alt="Plain list drawer"></td><td><img src="docs/screenshots/m3/phosphor-drawer.png" width="170" alt="Phosphor list drawer"></td><td><img src="docs/screenshots/m3/neon-grid-drawer.png" width="170" alt="Neon Grid list drawer"></td><td><img src="docs/screenshots/m3/beveled-drawer.png" width="170" alt="Beveled list drawer"></td></tr>
</table>

## 📁 Grid pages and folders

Hold an empty spot on a Grid page for **This page**:

- ➕ **Add app:** tick as many apps as you like, then press **Add (n)**. They fill the free spots in the order you ticked them; if the page runs out of room, the ones that fit go in and Rewind says how many didn't.
- 📁 **Add folder:** name it (it starts as "Folder", up to 40 characters), tick at least 2 apps and press **Done**. Dragging one app onto another still makes a folder too.

Hold an app for **Rename** (that tile only; **Reset name** puts the app's own name back), **Change icon**, **App info** or **Remove**. Hold a folder for **Rename**, **Change icon** (one of Rewind's glyphs or an icon-pack icon, drawn in the folder's shape and colour instead of its previews; **Reset icon** brings the previews back), **Folder options** or **Remove folder**. In an open folder, hold an app and drag it to rearrange; hold and let go for **Move left**, **Move right**, **Remove from folder**, **Rename** (inside this folder only) or **Change icon**. TalkBack offers the same moves as actions and reads the name you gave.

### 🫳 Moving between pages

- 📤 **Out of a folder:** in an open folder, hold an app and drag it past the panel's edge (or to a side of the screen). The folder fades away and the app follows your finger: let go on the page to put it where you let go. A folder left with one app turns back into that app.
- ↔️ **To another page:** while dragging any Grid app, folder or folder app, hold it at the left or right edge for a moment and the next page slides in. Keep holding to go further; with infinite scrolling on it wraps round.
- ⭐ **Onto a list page:** a line shows where it will go in your favourites. If the favourites are full it goes back with "Favourites are full"; an app that's already there says "Already a favourite". The Modules page doesn't take drops.
- ↩️ Every move between pages or out of a folder shows **Moved** with **Undo**. TalkBack offers **Move to page N** on Grid apps, folders and folder apps. Nothing moves while the layout is locked.

### 🎨 Folder looks

**Settings → Folders** dresses every folder, with a live preview on top:

- 🔷 **Shape:** Rounded, Circle, Squircle, Square, Pentagon, Hexagon, Octagon, Diamond, Star, Shield or Cloud, or **Match icons**: the shape your app icons are drawn in (the theme's frame, or your phone's icon shape with the System style).
- 🌈 **Colour and opacity:** match the theme or pick a custom colour from the swatches or **More colours**: a 32-colour palette, or a colour square with a hue bar and a hex field; Light 12%, Clear, Medium 30%, Strong 60% or Solid.
- ✏️ **Outline:** none, thin or thick.
- ✨ **Effect:** Glow, Scanlines, Shadow or Bevel.
- 🔍 **Preview:** 2×2 grid, 3×3 grid, Stack, First app, Fan, Line, Ring or Cascade.
- 📂 **Open as:** a popup or full screen, with **Blur behind open folder** on Android 12+.

<p align="center"><img src="docs/screenshots/folders/folder-looks.png" width="480" alt="Eight folder looks in the Neon Grid theme"></p>

<p align="center">
  <img src="docs/screenshots/folders/folder-shapes.png" width="300" alt="All twelve folder shapes with a glow">
  <img src="docs/screenshots/folders/folder-previews.png" width="300" alt="All eight folder previews, and Fan on a star">
  <img src="docs/screenshots/folders/colour-chooser-palette.png" width="200" alt="The colour chooser's palette tab">
</p>

A single folder's **Folder options** offer the same shapes and **More colours**.

**Per-folder options:** long-press a folder → **Folder options** to set one folder apart:

- 🔷 **Its own shape and colour**, or the same as all folders.
- 🎴 **Cover mode:** a tap opens the first app, a swipe up opens the folder (the drawer swipe works everywhere else).
- 🔤 **Sort A–Z:** stays sorted as apps are added; dragging an app inside turns it off and keeps your order.
- 🏷️ **Hide label.**

<p align="center"><img src="docs/screenshots/folders/folder-options.png" width="480" alt="Per-folder options: plain, own look, cover, A–Z and a hidden label"></p>

## 🧱 Widgets

Long-press empty space on any page → **Add widget**. The picker lists your installed widgets under their app, each with its size in cells. Pick one and Android asks once for permission (and the widget may ask to be set up).

- 🔲 **Grid pages:** the widget lands at its smallest size in the first free spot. Move it with the usual edit drag; long-press → **Resize** (width and height) or **Remove**. A page with no room says "No room for that widget on this page" before anything is asked.
- 📜 **List and Modules pages:** widgets stack full width in a strip under the clock (List) or above the modules. Long-press → **Resize** (height), **Move up**, **Move down** or **Remove**. The letter scroller stays below the strip.
- 🔁 **Change to Grid / List** keeps the page's widgets.
- 💾 **Backups** carry your widgets; after a restore each shows **Tap to set up again**. A widget whose app is gone shows **Widget unavailable** with **Remove**.
- 🔒 A locked layout offers only **Unlock layout** from a widget's menu. Widgets update only while the home screen is in view. No new permissions.

<p align="center">
  <img src="docs/screenshots/widgets/widgets-grid.png" width="200" alt="A widget and a restored widget on a Grid page">
  <img src="docs/screenshots/widgets/widgets-list.png" width="200" alt="A widget strip under the clock on a List page">
  <img src="docs/screenshots/widgets/widget-picker.png" width="200" alt="The widget picker grouped by app">
</p>

### 📟 Rewind widgets

Rewind draws six widgets of its own, first in **Add widget** under **Rewind**. They need no extra app, and they take on the current theme's colours, fonts and panel style. The clocks and battery need no permission; the cassette player and pager use the notification access you may already have given Rewind for badges.

- 🗓️ **Flip clock:** hour and minute cards that fold over when the time changes (no fold with reduced motion).
- 📟 **LCD clock:** seven-segment digits with faint unlit segments; a soft glow on dark themes.
- 🕰️ **Analog clock:** a round dial with twelve ticks.
- 🔋 **Battery:** ten segments filled to the level, the second accent at 15 % or less, and a bolt while charging.
- 📼 **Cassette player:** whatever your phone is playing, as a tape: the title and artist on its label, reels that turn while it plays (still with reduced motion), and previous, play/pause and next buttons. Tap the tape to open the player. With nothing playing it says **NO TAPE**.
- 📟 **Pager:** the newest message from each app, newest first: the app, the sender and the start of the text, with **Newer** and **Older** arrows and "1/3". Tap it to open that message. Apps you hid from the drawer and Private Space apps never show here.

The clocks follow your 12/24-hour setting and time zone. Tap a clock to open your alarms, or the battery to open battery usage. TalkBack reads each one as its value ("10:42 PM", "Battery 76 %, charging"). They place, move, resize and back up like any widget and shrink to fit a smaller page. They only update while their page is in sight. Without notification access, the cassette player and pager say **Allow notification access**; tap to open the setting. TalkBack reads the tape ("Now playing: Take On Me, a-ha"), each button by name, and the message ("Chat, Ann: On my way, 1 of 3").

<p align="center">
  <img src="docs/screenshots/widgets/retro-widgets-grid-plain.png" width="200" alt="Flip, LCD and analog clocks and a battery on a Grid page in Plain">
  <img src="docs/screenshots/widgets/retro-widgets-grid-phosphor.png" width="200" alt="The same widgets in Phosphor">
  <img src="docs/screenshots/widgets/retro-widgets-grid-beveled.png" width="200" alt="The same widgets in Beveled">
  <img src="docs/screenshots/widgets/retro-widget-picker.png" width="200" alt="The Rewind group first in the widget picker">
</p>

<p align="center">
  <img src="docs/screenshots/widgets/retro2-grid-plain.png" width="200" alt="A cassette player playing Take On Me and a pager with three messages on a Grid page in Plain">
  <img src="docs/screenshots/widgets/retro2-grid-vhs.png" width="200" alt="The same widgets in VHS">
  <img src="docs/screenshots/widgets/retro2-list.png" width="200" alt="The cassette player and pager in a List page's strip">
  <img src="docs/screenshots/widgets/retro2-picker.png" width="200" alt="Cassette player and Pager in the widget picker">
</p>

#### 🏠 On another launcher

Using a different launcher? The flip clock, LCD clock, analog clock and battery are in its widget list too, as **Rewind flip clock**, **Rewind LCD clock**, **Rewind analog clock** and **Rewind battery**. When you add one, Rewind asks **Choose a theme**: any built-in theme or one of your own. On Android 12 and up, long-press the widget and choose **Reconfigure** to pick another. Back out of the list and the widget isn't added.

- 🕰️ The clocks are your phone's own clocks drawn on Rewind's panel, so they keep time with no work from Rewind and follow your 12/24-hour setting.
- 🔋 The battery shows the exact percentage and checks again about every 15 minutes, without waking your phone, so a plug-in or unplug can take up to 15 minutes to show.
- 🎨 Edit or delete one of your themes and the widgets using it redraw at once (a deleted theme becomes Plain).
- 🔒 No new permission and no extra app. The cassette player and pager stay inside Rewind (they need notification access).

<p align="center">
  <img src="docs/screenshots/widgets/export-plain.png" width="200" alt="The four Rewind widgets as another launcher shows them, in Plain">
  <img src="docs/screenshots/widgets/export-phosphor.png" width="200" alt="The same widgets in Phosphor">
  <img src="docs/screenshots/widgets/export-vhs.png" width="200" alt="The same widgets in VHS">
  <img src="docs/screenshots/widgets/export-chooser.png" width="200" alt="Choose a theme, with a preview of each theme">
</p>

## 📐 Layout

**Settings → Layout** sizes things the way you like, Nova-style:

- 🔲 **Desktop grid:** quick picks 4×4, 4×5, 5×5, 5×6, 6×6 and 6×7, or set columns (3–8) and rows (3–10) yourself. Every Grid page uses it, and so do new ones.
- 🧮 **Drawer columns:** 3–7 for the Grid drawer style.
- ⚓ **Dock apps:** 3–7. A smaller dock hides the extra apps without forgetting them; raise it and they come back.

Making the grid smaller never removes an app: items that still fit stay put, the rest move to the first free spot, and if a page is full they go onto a new page right after it.

## ⚙️ Advanced options

Open **Settings → Advanced** to:

- 🔒 Lock the layout while keeping apps launchable.
- 🔍 Choose icon sizes from Small through XL and label sizes from Small through Large.
- 🕶️ Hide apps from the drawer, search and pickers without removing them from pages or folders. Hidden apps remain launchable from the optional **Hidden apps** drawer row.
- 👆 Set swipe-up and swipe-down actions to open the drawer, focus search, open notifications, or do nothing.
- ♾️ Enable infinite page scrolling so swiping past the last page wraps to the first.

The hidden-app picker explains that hiding is an organization feature, not an access-control feature.

## 🗂️ Modules drawer

A drawer that works as your own directory of quick-access categories: AI, Music, Video, Development, GitHub and anything else.

- 🌳 **A tree:** categories, each with optional sub-folders (one level), holding apps. Tap a category to open it under its name; tap an app to open the app. An app can sit in more than one category.
- 🧭 **First run asks:** **Sort my apps for me** builds starter categories from each app's own Android category tag, worked out on the phone with no network; **Start empty** lets you build your own.
- 📥 **Other** at the bottom always holds every app you haven't placed, so nothing is ever lost. Deleting a category sends its apps back there.
- ⋮ **Menu:** Add apps (tick several at once), Add category, Edit categories.
- ✋ **Hold menus:** a category offers Rename, Add sub-folder, Add apps, Move up, Move down and Delete; an app row offers Rename, Move to… and Remove. TalkBack offers the same items as actions, so nothing needs a long press.
- 🔎 **Search** covers the whole tree, including renamed rows. Closed categories show their apps' badge total.
- 🔤 A big faint letter of the category you opened last sits behind the list, kept faint enough that names stay readable in every pack.

<table>
<tr><th>Plain</th><th>Phosphor</th><th>Neon Grid</th><th>Beveled</th></tr>
<tr><td><img src="docs/screenshots/m3/plain-modules.png" width="170" alt="Plain Modules drawer"></td><td><img src="docs/screenshots/m3/phosphor-modules.png" width="170" alt="Phosphor Modules drawer"></td><td><img src="docs/screenshots/m3/neon-grid-modules.png" width="170" alt="Neon Grid Modules drawer"></td><td><img src="docs/screenshots/m3/beveled-modules.png" width="170" alt="Beveled Modules drawer"></td></tr>
</table>

### 🗂️ Modules page

The same modules on a page of their own, one swipe from the favourites. Module names run down the left, with the one you picked highlighted and **+ New** at the bottom; its apps sit on the right, sub-folders under small headings, then an **Add apps** tile. Changes are shared with the drawer both ways, and everything (the page, its modules and apps, and the module you picked) stays put across restarts.

- **Long-press an app:** Add apps to the module, Also add to (keeps it here too), Move to, Change icon, Rename (inside the module only), Remove from the module.
- **Long-press a module name:** Rename, Add apps, Move up, Move down, Delete (asks first; apps go back to Other).
- **Where it lives:** updating adds it once, right after your List page. Remove it from **This page** and it stays gone; **Add Modules page** in This page brings it back. Swiping sideways and up works as on every page. "Other" stays in the drawer.

<p align="center"><img src="docs/screenshots/modules/page-neon-grid.png" width="240" alt="Modules page in Neon Grid: AI selected, its apps and a Tools sub-folder on the right"></p>

## 🔴 Notification badges

With notification access on, icons, folders and List rows show how many notifications are waiting. Settings, Badges sets:

- **What it shows:** a dot, a number, or a dot that grows into a number.
- **Look:** the theme pack's own style, **Heat up** (blue, purple, then a hot pink pulse at 50+), **My colour and shape**, or a retro style (LED digits, Terminal `[7]`, 8-bit).
- **Type, size and corner:** a corner bubble, a ring, a ribbon or an under-bar; small, medium or large; any corner.

TalkBack reads "Messages, 7 notifications". Badges never need the internet: counts come from the notifications already on the phone.

<p align="center"><img src="docs/screenshots/m3/badges-neon-grid.png" width="480" alt="Badge settings preview in Neon Grid"></p>

## 🧩 Icons

Settings, Icons picks one of these sources:

- **Rewind:** 85 original glyphs, shared by kind of app (phone, browser, AI, terminal, bank ...), tinted by the pack inside the pack's frame. An app is matched by Rewind's list of 600+ apps, then the role it plays (the default dialer, camera, browser ...), then the category it declares (game, video, social ...). An app with no match shows its one-colour icon drawn like a glyph, or else a two-tone version of its icon in the pack's colours.
- **System:** each app's own icon, with no pack frame, only a faint tile behind it.
- **Icon pack:** any installed ADW/Nova-style icon pack. Anything the pack lacks falls back to the Rewind rule.

<p align="center"><img src="docs/screenshots/icons/glyph-sheet.png" width="520" alt="All 85 Rewind glyphs in the Neon Grid colours"></p>

In Change icon the glyphs are grouped under headings (People, Office, AI and search, Safety ...); searching shows matches without the headings.

Each choice shows up to five of your own apps (dock first, then the home page) drawn the way it would draw them, so you can compare before you pick. Nothing changes on the home screen until you tap a row.

### 🕹️ Retro 80s and 90s

Two built-in styles in Settings → Icons, in their own fixed colours under every theme:

- **Retro 80s:** chunky 16×16 pixel icons in a 16-colour palette on black tiles.
- **Retro 90s:** 32×32 icons on grey beveled tiles with outlines and dithered shading.

Both draw the same 85 kinds of apps as Rewind's glyphs; every other app's own icon is put in the era's style (80s pixels in the palette, 90s dithered on the tile). They're also sources in Change icon. All the art is original, written as character grids in `feature/theme/src/main/assets/retro/`.

<p align="center"><img src="docs/screenshots/icons/retro-packs.png" width="520" alt="Retro 80s and 90s: the 85 drawings each, then three apps without one"></p>
<p align="center"><img src="docs/screenshots/s25/retro80.png" width="200" alt="Retro 80s icons on the S25"> <img src="docs/screenshots/s25/retro90.png" width="200" alt="Retro 90s icons on the S25"></p>

### 🎭 Change icon

Long-press any app (drawer, favourites, dock or a Grid page) → **Change icon** to give just that app a different icon:

- **Own icon:** the app's real icon, even while a pack is on.
- **Rewind:** one of the 85 original glyphs.
- **Any installed pack:** search its icons by name; the pack's own match for the app comes first as Suggested.

A custom icon shows everywhere the app does and outlasts a change of icon source. **Reset icon**, in the same menu, takes it away. If its pack is uninstalled, the app shows its normal icon until the pack returns.

<p align="center"><img src="docs/screenshots/icons/change-icon.png" width="260" alt="The Change icon picker on Rewind's glyphs"></p>

Re-record the goldens after a look change with `./gradlew :app:recordRoborazziDebug`; `./gradlew :app:testDebugUnitTest` compares them with a 1 % threshold.

## 💾 Backup & restore

**Settings → Backup & restore** keeps your whole setup safe: pages, dock, modules, folders, custom icons, theme and every setting.

- 📤 **Export backup:** Android's Save screen opens. Save to the phone, or to any cloud app it offers, such as Google Drive, OneDrive, Dropbox, MEGA, Proton Drive or pCloud. Rewind itself never goes online.
- 📥 **Import backup:** pick a file and Rewind shows what's in it first: when it was made, how many pages and dock apps, and which apps aren't installed on this phone (those are left out). Nothing changes until you tap **Replace my setup**.
- ↩️ **Undo last import:** your previous setup is kept, so one tap puts it back.
- 🛡️ **Safe by design:** a file that isn't a Rewind backup, a damaged one, or one made by a newer Rewind is refused, and your setup stays as it is.

The file is plain text: anyone who has it can see your layout and which apps you use, so keep it somewhere private.

<p align="center"><img src="docs/screenshots/s25/backup.png" width="240" alt="Backup and restore screen showing a backup summary before replacing"></p>

## 📸 Screenshots and checks

- Phone shots above are from a Galaxy S25 (`docs/screenshots/s25/`). Older emulator shots from the first milestones are in `docs/screenshots/m1/` to `m3/`.
- Every pack and page type has a golden image in `app/src/test/screenshots/`, checked by the Roborazzi tests.
- Phone checks for the owner: [`docs/device-checks.md`](docs/device-checks.md).

## 📚 Docs

- Changelog: [`CHANGELOG.md`](CHANGELOG.md)
- Design spec: [`docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`](docs/superpowers/specs/2026-12-02-rewind-launcher-design.md)
- Favourites icons: [`docs/superpowers/specs/2026-12-06-favourites-icons-design.md`](docs/superpowers/specs/2026-12-06-favourites-icons-design.md)
- Modules design: [`docs/superpowers/specs/2026-12-04-modules-drawer-design.md`](docs/superpowers/specs/2026-12-04-modules-drawer-design.md); Modules page: [`docs/superpowers/specs/2026-12-05-modules-page-design.md`](docs/superpowers/specs/2026-12-05-modules-page-design.md)
- Badges design: [`docs/superpowers/specs/2026-12-04-notification-badges-design.md`](docs/superpowers/specs/2026-12-04-notification-badges-design.md)
- Retro packs design: [`docs/superpowers/specs/2026-12-05-retro-packs-design.md`](docs/superpowers/specs/2026-12-05-retro-packs-design.md)
- Backup design: [`docs/superpowers/specs/2026-12-05-backup-restore-design.md`](docs/superpowers/specs/2026-12-05-backup-restore-design.md)
- Website: https://rewind-launcher.pages.dev
- Contributing: [`CONTRIBUTING.md`](CONTRIBUTING.md)
- Security: [`SECURITY.md`](SECURITY.md)

## 🧱 Built with

Kotlin · Jetpack Compose · AGSL shaders · Jetpack Glance · minSdk 30. Sister project of [Ghostdeck](https://github.com/cybercoretech/ghostdeck).

## 📜 License

GPL-3.0-or-later.
