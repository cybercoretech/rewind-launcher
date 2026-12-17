<h1 align="center">📼 Rewind Launcher</h1>

<p align="center"><b>A home screen that feels like your favourite old machine, with the control of a modern power launcher.</b></p>

<p align="center">
  <a href="https://github.com/cybercoretech/rewind-launcher/releases/latest"><img src="https://img.shields.io/github/v/release/cybercoretech/rewind-launcher?style=flat-square&label=release&color=8b5cf6" alt="Latest release"></a>
  <a href="#-install"><img src="https://img.shields.io/badge/F--Droid-Cybercore_repo-1976d2?style=flat-square" alt="F-Droid (Cybercore repo)"></a>
  <img src="https://img.shields.io/badge/Android-11%2B-3ddc84?style=flat-square" alt="Android 11+">
  <a href="PRIVACY.md"><img src="https://img.shields.io/badge/INTERNET_permission-none-e11d48?style=flat-square" alt="No INTERNET permission"></a>
  <a href="LICENSE"><img src="https://img.shields.io/badge/license-GPL--3.0--or--later-64748b?style=flat-square" alt="GPL-3.0-or-later"></a>
</p>

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/s25/my-themes.png" width="190" alt="List home page with a big clock and favourites over a wallpaper"><br><sub>List page</sub></td>
    <td align="center"><img src="docs/screenshots/s25/retro-widgets-grid.png" width="190" alt="A Grid page with Rewind's flip clock, analog clock and LCD clock"><br><sub>Rewind widgets</sub></td>
    <td align="center"><img src="docs/screenshots/s25/retro-widgets-2.png" width="190" alt="The cassette player and pager widgets"><br><sub>Cassette and pager</sub></td>
    <td align="center"><img src="docs/screenshots/s25/lcd-pocket.png" width="190" alt="The LCD Pocket theme on a List page"><br><sub>LCD Pocket theme</sub></td>
  </tr>
</table>

<p align="center"><sub>On a Galaxy S25 over a real wallpaper.</sub> · <a href="docs/screenshots/live/rewind-launcher-demo.mp4">▶️ Watch the walkthrough</a> · <a href="https://rewind-launcher.pages.dev">🌐 Website</a></p>

> [!NOTE]
> **Latest release: [0.3.0](https://github.com/cybercoretech/rewind-launcher/releases/tag/0.3.0)** (16 December 2026): a new searchable Settings, Comfort settings for hold time, wobble and larger touch areas, and rearranging apps on the Modules page. What changed in each version is in the [CHANGELOG](CHANGELOG.md). Back up your setup (Settings → Backup & restore) before updating.

## 📑 Contents

[Highlights](#-highlights) · [Install](#-install) · [Pages](#-pages) · [Folders](#-folders) · [Drawer](#️-drawer) · [Widgets](#-widgets) · [Themes](#-themes) · [Icons](#-icons) · [Badges](#-notification-badges) · [Layout and advanced](#-layout-and-advanced-options) · [Backup](#-backup--restore) · [Privacy](#-privacy) · [Roadmap](#️-roadmap) · [For developers](#️-for-developers)

## ✨ Highlights

- 📃 **Mixed pages:** a one-handed **List** page with a big clock and your favourites, free-placement **Grid** pages, and a **Modules** page with your categories down the side.
- 🕹️ **Ten themes:** Plain, Phosphor, Neon Grid, Beveled, Memphis, Mall Rat, VHS, LCD Pocket, Arcade and Y2K Chrome. Each changes colours, fonts, panels, page dots, backdrop and icon frames together, and **My themes** lets you make your own on the phone.
- 📟 **Rewind widgets:** flip, LCD and analog clocks, a battery, a cassette player for whatever is playing and a pager for your latest messages, all drawn in your theme. The clocks and battery also work **on other launchers**.
- 🧱 **Android widgets** on every page type.
- 🧩 **Icons your way:** 85 original glyphs with every app themed, Retro 80s and 90s pixel packs, the system's icons or any installed icon pack, plus a custom icon for any single app.
- 📁 **Folders with style:** 12 shapes, 8 previews, colours, effects, cover mode and A–Z sorting, per folder if you like.
- 🗄️ **A drawer three ways:** an A–Z list with a wave scroller, a grid, or **Modules**, your own categories of apps.
- 🔴 **Notification badges:** dots or counts in the theme's style, Heat up, your own colour and shape, or retro LED digits.
- ⚙️ **Power-launcher control:** grid sizes, icon and label sizes, hidden apps, swipe gestures, infinite scrolling and a layout lock.
- 💾 **Backup & restore** of your whole setup, to the phone or any cloud app.
- 🔒 **Private by design:** no INTERNET permission, no ads, no trackers, no account.

All themes and icons are original styles inspired by an era. None copies a real product.

## 📦 Install

| Where | How |
|---|---|
| 🐙 **GitHub** | Download `rewind.apk` from the [latest release](https://github.com/cybercoretech/rewind-launcher/releases/latest). The release also has the signed AAB and SHA-256 checksums. |
| 🤖 **F-Droid** | Add the Cybercore repo in F-Droid (or Droid-ify, Neo Store): `https://cybercoretech.github.io/fdroid/repo`, fingerprint `DE3718769E4C4BE6E26344C7031B88FA9671AF25EA957981552EC420E34FF3C3`. Metadata: [`docs/fdroid-metadata.yml`](docs/fdroid-metadata.yml). |

Then open Rewind and pick it as your home app. Android 11 or newer.

## 📃 Pages

Every page picks its own layout; swipe sideways between them and up for the drawer.

- **List:** a big clock and your favourites, each with its icon (Settings → Home screen → Favourites icons turns them off), and a letter scroller.
- **Grid:** free placement of apps, folders and widgets on a grid you size yourself.
- **Modules:** your modules on a page of their own, one swipe from the favourites; hold an app and drag to rearrange it, also into a sub-folder's section (see [Modules](#️-modules)).

Hold an empty spot on a Grid page for **This page**:

- ➕ **Add app:** tick as many apps as you like, then press **Add (n)**. They fill the free spots in the order you ticked them; if the page runs out of room, the ones that fit go in and Rewind says how many didn't.
- 📁 **Add folder:** name it (it starts as "Folder", up to 40 characters), tick at least 2 apps and press **Done**. Dragging one app onto another still makes a folder too.
- Plus **Add widget**, **Change to List**, **Add page**, **Add Modules page**, **Remove page**, **Set as home**, moving the page, **Hide dock**, **Wallpaper**, **Theme**, **Settings** and **About**.

Hold an app for **Rename** (that tile only; **Reset name** puts the app's own name back), **Change icon**, **App info** or **Remove**. Hold a folder for **Rename**, **Change icon**, **Folder options** or **Remove folder**. TalkBack offers the same moves as actions and reads the name you gave.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/themes/neon-grid-list.png" width="190" alt="List page in Neon Grid"><br><sub>List page</sub></td>
    <td align="center"><img src="docs/screenshots/themes/neon-grid-grid.png" width="190" alt="Grid page in Neon Grid"><br><sub>Grid page</sub></td>
    <td align="center"><img src="docs/screenshots/modules/page-neon-grid.png" width="190" alt="Modules page: AI selected, its apps on the right"><br><sub>Modules page</sub></td>
    <td align="center"><img src="docs/screenshots/settings/neon-grid-sheet.png" width="190" alt="The This page sheet"><br><sub>This page</sub></td>
  </tr>
</table>

### 🫳 Moving between pages

- 📤 **Out of a folder:** in an open folder, hold an app and drag it past the panel's edge (or to a side of the screen). The folder fades away and the app follows your finger: let go on the page to put it where you let go. A folder left with one app turns back into that app.
- ↔️ **To another page:** while dragging any Grid app, folder or folder app, hold it at the left or right edge for a moment and the next page slides in. Keep holding to go further; with infinite scrolling on it wraps round.
- ⭐ **Onto a List page:** a line shows where it will go in your favourites. If the favourites are full it goes back with "Favourites are full"; an app that's already there says "Already a favourite". The Modules page doesn't take drops.
- ↩️ Every move between pages or out of a folder shows **Moved** with **Undo**. TalkBack offers **Move to page N**. Nothing moves while the layout is locked.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/drag/02-drag-out.png" width="190" alt="An app dragged out of a folder"><br><sub>Out of a folder</sub></td>
    <td align="center"><img src="docs/screenshots/drag/05-flipped-page.png" width="190" alt="The next page slides in while dragging"><br><sub>Hold at the edge</sub></td>
    <td align="center"><img src="docs/screenshots/drag/07-list-marker.png" width="190" alt="A line marks the drop spot in the favourites"><br><sub>Into the favourites</sub></td>
    <td align="center"><img src="docs/screenshots/drag/08-dropped-3.png" width="190" alt="Moved, with Undo"><br><sub>Moved, with Undo</sub></td>
  </tr>
</table>

## 📁 Folders

**Settings → Folders** dresses every folder, with a live preview on top:

- 🔷 **Shape:** Rounded, Circle, Squircle, Square, Pentagon, Hexagon, Octagon, Diamond, Star, Shield or Cloud, or **Match icons**: the shape your app icons are drawn in.
- 🌈 **Colour and opacity:** match the theme or pick a colour from the swatches or **More colours** (a 32-colour palette, or a colour square with a hue bar and a hex field); Light 12 %, Clear, Medium 30 %, Strong 60 % or Solid.
- ✏️ **Outline:** none, thin or thick. ✨ **Effect:** Glow, Scanlines, Shadow or Bevel.
- 🔍 **Preview:** 2×2 grid, 3×3 grid, Stack, First app, Fan, Line, Ring or Cascade.
- 📂 **Open as:** a popup or full screen, with **Blur behind open folder** on Android 12+.

**Per-folder options** (long-press a folder → **Folder options**) set one folder apart: its own shape and colour, **cover mode** (a tap opens the first app, a swipe up opens the folder), **Sort A–Z** (dragging an app inside turns it off and keeps your order) and **Hide label**. **Change icon** gives a folder one of Rewind's glyphs or an icon-pack icon instead of its previews.

In an open folder, hold an app and drag it to rearrange; hold and let go for **Move left**, **Move right**, **Remove from folder**, **Rename** (inside this folder only) or **Change icon**.

<p align="center"><img src="docs/screenshots/folders/folder-looks.png" width="720" alt="Eight folder looks in the Neon Grid theme"></p>

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/folders/folder-shapes.png" width="300" alt="All twelve folder shapes with a glow"><br><sub>12 shapes</sub></td>
    <td align="center"><img src="docs/screenshots/folders/folder-previews.png" width="300" alt="All eight folder previews, and Fan on a star"><br><sub>8 previews</sub></td>
    <td align="center"><img src="docs/screenshots/folders/colour-chooser-palette.png" width="160" alt="The colour chooser's palette tab"><br><sub>More colours</sub></td>
  </tr>
</table>

<p align="center"><img src="docs/screenshots/folders/folder-options.png" width="720" alt="Per-folder options: plain, own look, cover, A–Z and a hidden label"></p>

## 🗄️ Drawer

Swipe up on any page (or down, to start typing a search). The drawer is the theme's panel colour at 85 %, so the wallpaper shows through a little; a theme whose colours would make names hard to read over a bright or dark wallpaper is drawn more solid instead. **Settings → App drawer → Drawer style** picks one of three:

- **List:** every app A to Z, each row its icon then its name, with the wave scroller on the side you choose.
- **Grid:** icons in 3 to 7 columns.
- **Modules:** your own directory of categories (below).

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/m3/plain-drawer.png" width="190" alt="Plain list drawer"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/m3/phosphor-drawer.png" width="190" alt="Phosphor list drawer"><br><sub>Phosphor</sub></td>
    <td align="center"><img src="docs/screenshots/m3/neon-grid-drawer.png" width="190" alt="Neon Grid list drawer"><br><sub>Neon Grid</sub></td>
    <td align="center"><img src="docs/screenshots/m3/beveled-drawer.png" width="190" alt="Beveled list drawer"><br><sub>Beveled</sub></td>
  </tr>
</table>

### 🗂️ Modules

A directory of quick-access categories: AI, Music, Video, Development, GitHub and anything else. The same modules show in the drawer and on the Modules page, and changes are shared both ways.

- 🌳 **A tree:** categories, each with optional sub-folders (one level), holding apps. An app can sit in more than one category.
- 🧭 **First run asks:** **Sort my apps for me** builds starter categories from each app's own Android category tag, worked out on the phone with no network; **Start empty** lets you build your own.
- 📥 **Other** at the bottom always holds every app you haven't placed, so nothing is ever lost. Deleting a category sends its apps back there.
- ✋ **Hold menus:** a category offers Rename, Add sub-folder, Add apps, Move up, Move down and Delete; an app offers Rename, Move to… and Remove (on the page also **Also add to** and **Change icon**). TalkBack offers the same items as actions.
- 🔎 **Search** covers the whole tree, including renamed rows. Closed categories show their apps' badge total.
- 📌 **The Modules page** is added once, right after your List page, with module names down the left and their apps on the right. Remove it from **This page** and it stays gone; **Add Modules page** brings it back. The page, its modules and the one you picked stay put across restarts.
- ↕️ **Rearrange on the page:** hold an app and drag it where you want it, in the module's own apps or into a sub-folder's section; the others make room as you go and the list scrolls at the edges. Hold and let go without moving still opens the menu, and letting go off the apps puts it back. TalkBack offers **Move earlier** and **Move later**.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/m3/plain-modules.png" width="190" alt="Plain Modules drawer"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/m3/phosphor-modules.png" width="190" alt="Phosphor Modules drawer"><br><sub>Phosphor</sub></td>
    <td align="center"><img src="docs/screenshots/m3/neon-grid-modules.png" width="190" alt="Neon Grid Modules drawer"><br><sub>Neon Grid</sub></td>
    <td align="center"><img src="docs/screenshots/m3/beveled-modules.png" width="190" alt="Beveled Modules drawer"><br><sub>Beveled</sub></td>
  </tr>
</table>

## 🧱 Widgets

Long-press empty space on any page → **Add widget**. Rewind's own widgets come first, then your installed widgets under their app, each with its size in cells. Pick one and Android asks once for permission (and the widget may ask to be set up).

- 🔲 **Grid pages:** the widget lands at its smallest size in the first free spot. Move it with the usual edit drag; long-press → **Resize** or **Remove**. A page with no room says so before anything is asked.
- 📜 **List and Modules pages:** widgets stack full width in a strip under the clock (List) or above the modules. Long-press → **Resize** (height), **Move up**, **Move down** or **Remove**.
- 💾 **Backups** carry your widgets; after a restore each shows **Tap to set up again**. A widget whose app is gone shows **Widget unavailable** with **Remove**.
- 🔒 Widgets update only while the home screen is in view, and a locked layout offers only **Unlock layout**. No new permissions.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/widgets/widgets-grid.png" width="190" alt="A widget and a restored widget on a Grid page"><br><sub>On a Grid page</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/widgets-list.png" width="190" alt="A widget strip under the clock on a List page"><br><sub>In a List page's strip</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/widget-picker.png" width="190" alt="The widget picker grouped by app"><br><sub>The picker</sub></td>
  </tr>
</table>

### 📟 Rewind widgets

Six widgets drawn by Rewind itself, in the current theme's colours, fonts and panel style. No extra app; the clocks and battery need no permission, and the cassette player and pager use the notification access you may already have given Rewind for badges.

| Widget | What it shows |
|---|---|
| 🗓️ **Flip clock** | Hour and minute cards that fold over when the time changes (no fold with reduced motion). |
| 📟 **LCD clock** | Seven-segment digits with faint unlit segments; a soft glow on dark themes. |
| 🕰️ **Analog clock** | A round dial with twelve ticks. |
| 🔋 **Battery** | Ten segments filled to the level, the second accent at 15 % or less, and a bolt while charging. |
| 📼 **Cassette player** | Whatever is playing, as a tape: title and artist on the label, reels that turn while it plays, and previous, play/pause and next. Tap the tape to open the player; **NO TAPE** when nothing plays. |
| 📟 **Pager** | The newest message from each app, newest first, with **Newer**, **Older** and "1/3". Tap to open that message. Hidden and Private Space apps never show. |

The clocks follow your 12/24-hour setting and time zone; tap one for your alarms, or the battery for battery usage. TalkBack reads each as its value ("10:42 PM", "Battery 76 %, charging", "Now playing: Take On Me, a-ha"). Without notification access the cassette player and pager say **Allow notification access**; tap to open the setting.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-grid-plain.png" width="190" alt="Flip, LCD and analog clocks and a battery in Plain"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-grid-phosphor.png" width="190" alt="The same widgets in Phosphor"><br><sub>Phosphor</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro2-grid-vhs.png" width="190" alt="Cassette player and pager in VHS"><br><sub>VHS</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro2-list.png" width="190" alt="Cassette player and pager in a List page's strip"><br><sub>In a strip</sub></td>
  </tr>
</table>

<details>
<summary>More themes and the picker</summary>
<br>
<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-grid-beveled.png" width="190" alt="Rewind clocks in Beveled"><br><sub>Beveled</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-grid-memphis.png" width="190" alt="Rewind clocks in Memphis"><br><sub>Memphis</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-grid-y2k-chrome.png" width="190" alt="Rewind clocks in Y2K Chrome"><br><sub>Y2K Chrome</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro2-grid-y2k-chrome.png" width="190" alt="Cassette player and pager in Y2K Chrome"><br><sub>Y2K Chrome</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/widgets/retro2-grid-plain.png" width="190" alt="Cassette player and pager in Plain"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro-widgets-list.png" width="190" alt="Rewind clocks in a List page's strip"><br><sub>Clocks in a strip</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro-widget-picker.png" width="190" alt="The Rewind group first in the widget picker"><br><sub>Picker: clocks</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/retro2-picker.png" width="190" alt="Cassette player and Pager in the widget picker"><br><sub>Picker: tape and pager</sub></td>
  </tr>
</table>
</details>

### 🏠 On another launcher

Using a different launcher? The flip clock, LCD clock, analog clock and battery are in its widget list too, as **Rewind flip clock**, **Rewind LCD clock**, **Rewind analog clock** and **Rewind battery**. When you add one, Rewind asks **Choose a theme**: any built-in theme or one of your own. On Android 12 and up, long-press the widget and choose **Reconfigure** to pick another. Back out of the list and the widget isn't added.

- 🕰️ The clocks are your phone's own clocks drawn on Rewind's panel, so they keep time with no work from Rewind and follow your 12/24-hour setting.
- 🔋 The battery shows the exact percentage and checks again about every 15 minutes without waking your phone, so plugging in or unplugging shows within about 15 minutes.
- 🎨 Edit or delete one of your themes and the widgets using it redraw at once (a deleted theme becomes Plain).
- 🔒 No new permission and no extra app. The cassette player and pager stay inside Rewind (they need notification access).

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/s25/exports-fossify.png" width="190" alt="Rewind's flip clock, analog clock and battery on Fossify Home"><br><sub>On Fossify Home</sub></td>
    <td align="center"><img src="docs/screenshots/widgets/export-chooser.png" width="190" alt="Choose a theme, with a preview of each theme"><br><sub>Choose a theme</sub></td>
  </tr>
</table>

<p align="center"><img src="docs/screenshots/widgets/export-themes.png" width="760" alt="The four exported widgets in Plain, Phosphor, Beveled, VHS and Y2K Chrome"><br><sub>Plain · Phosphor · Beveled · VHS · Y2K Chrome</sub></p>

## 🎨 Themes

Pick a theme in Settings or from the page sheet's **Theme** row. Themes are plain JSON plus fonts (`feature/theme/src/main/assets/packs/`); one that fails validation falls back to Plain with a notice. Settings also has **Plain font** (the system font in any theme) and **Reduce motion**.

| Theme | Look | Page indicator | Icon frame |
|---|---|---|---|
| **Plain** | Dark, system fonts, soft shadows | Dots | Rounded tile |
| **Phosphor** | Green CRT terminal: scanlines, glow, VT323 and IBM Plex Mono, blinking block cursor | LED bars | Dark tile, green outline, scanline-cut glyph |
| **Neon Grid** | Synthwave: Orbitron and Exo 2, violet glow, horizon grid behind the dock | Dots | Dark rounded tile, violet rim, gradient glyph |
| **Beveled** | 90s desktop: teal backdrop, grey 3D panels, navy title bars, Silkscreen | `001/002` counter | Raised grey bevel |
| **Memphis** | 80s shapes: squiggles, triangles, dots and half rings in yellow, pink and cyan; cream panels, Exo 2 | Dots | Round cream tile, dark rim |
| **Mall Rat** | 90s food-court confetti on deep purple; teal glowing panels, Silkscreen | Dots | Teal rounded tile |
| **VHS** | Paused tape: red and cyan tracking bands with a colour fringe, a little noise, VT323 | `001/005` tape counter | Dark square tile, cyan rim |
| **LCD Pocket** | Backlit handheld LCD: olive and lime, a fine pixel grid over everything, Silkscreen | LED bars | Olive square tile, lime rim |
| **Arcade** | Space-shooter starfield: pixel stars in yellow, magenta and cyan on navy, Orbitron | Dots | Round navy "button", yellow rim |
| **Y2K Chrome** | Millennium gloss: bubbles and sparkles in ice blue, lilac and chrome grey on deep blue; silver glowing panels, Exo 2 | Dots | Dark squircle, silver rim |

Memphis, Mall Rat, VHS, LCD Pocket, Arcade and Y2K Chrome draw their backdrops themselves (no images): **Memphis shapes**, **Confetti**, **Tape tracking**, **LCD pixels**, **Starfield** and **Bubbles**, all also in the theme editor. They never move, and their strength is worked out per theme so app names stay readable over any wallpaper.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/themes/plain-list.png" width="150" alt="Plain"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/themes/phosphor-list.png" width="150" alt="Phosphor"><br><sub>Phosphor</sub></td>
    <td align="center"><img src="docs/screenshots/themes/neon-grid-list.png" width="150" alt="Neon Grid"><br><sub>Neon Grid</sub></td>
    <td align="center"><img src="docs/screenshots/themes/beveled-list.png" width="150" alt="Beveled"><br><sub>Beveled</sub></td>
    <td align="center"><img src="docs/screenshots/themes/memphis-list.png" width="150" alt="Memphis"><br><sub>Memphis</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/themes/mall-rat-list.png" width="150" alt="Mall Rat"><br><sub>Mall Rat</sub></td>
    <td align="center"><img src="docs/screenshots/themes/vhs-list.png" width="150" alt="VHS"><br><sub>VHS</sub></td>
    <td align="center"><img src="docs/screenshots/themes/lcd-pocket-list.png" width="150" alt="LCD Pocket"><br><sub>LCD Pocket</sub></td>
    <td align="center"><img src="docs/screenshots/themes/arcade-list.png" width="150" alt="Arcade"><br><sub>Arcade</sub></td>
    <td align="center"><img src="docs/screenshots/themes/y2k-chrome-list.png" width="150" alt="Y2K Chrome"><br><sub>Y2K Chrome</sub></td>
  </tr>
</table>

<details>
<summary>On the S25 over a real wallpaper</summary>
<br>
<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/s25/memphis.png" width="190" alt="Memphis on the S25"><br><sub>Memphis</sub></td>
    <td align="center"><img src="docs/screenshots/s25/mall-rat.png" width="190" alt="Mall Rat on the S25"><br><sub>Mall Rat</sub></td>
    <td align="center"><img src="docs/screenshots/s25/vhs.png" width="190" alt="VHS on the S25"><br><sub>VHS</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/s25/lcd-pocket.png" width="190" alt="LCD Pocket on the S25"><br><sub>LCD Pocket</sub></td>
    <td align="center"><img src="docs/screenshots/s25/arcade.png" width="190" alt="Arcade on the S25"><br><sub>Arcade</sub></td>
    <td align="center"><img src="docs/screenshots/s25/y2k-chrome.png" width="190" alt="Y2K Chrome on the S25"><br><sub>Y2K Chrome</sub></td>
  </tr>
</table>
</details>

<details>
<summary>Grid pages in every theme</summary>
<br>
<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/themes/plain-grid.png" width="150" alt="Plain grid page"><br><sub>Plain</sub></td>
    <td align="center"><img src="docs/screenshots/themes/phosphor-grid.png" width="150" alt="Phosphor grid page"><br><sub>Phosphor</sub></td>
    <td align="center"><img src="docs/screenshots/themes/neon-grid-grid.png" width="150" alt="Neon Grid grid page"><br><sub>Neon Grid</sub></td>
    <td align="center"><img src="docs/screenshots/themes/beveled-grid.png" width="150" alt="Beveled grid page"><br><sub>Beveled</sub></td>
    <td align="center"><img src="docs/screenshots/themes/memphis-grid.png" width="150" alt="Memphis grid page"><br><sub>Memphis</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/themes/mall-rat-grid.png" width="150" alt="Mall Rat grid page"><br><sub>Mall Rat</sub></td>
    <td align="center"><img src="docs/screenshots/themes/vhs-grid.png" width="150" alt="VHS grid page"><br><sub>VHS</sub></td>
    <td align="center"><img src="docs/screenshots/themes/lcd-pocket-grid.png" width="150" alt="LCD Pocket grid page"><br><sub>LCD Pocket</sub></td>
    <td align="center"><img src="docs/screenshots/themes/arcade-grid.png" width="150" alt="Arcade grid page"><br><sub>Arcade</sub></td>
    <td align="center"><img src="docs/screenshots/themes/y2k-chrome-grid.png" width="150" alt="Y2K Chrome grid page"><br><sub>Y2K Chrome</sub></td>
  </tr>
</table>
</details>

### 🖌️ My themes

Tune a look of your own on the phone. In the theme picker, open a card's **⋮** menu (or long-press it) and pick **Duplicate**: a copy (say, "Neon Grid copy") opens in the editor.

- **Edit everything** with a live preview pinned at the top: the 8 colours, icon tile, border and glyph colours, display and body fonts (each written in its own font), icon frame, tile opacity, scanlines, backdrop effect, panels, page change, letter scroller, cursor and page indicator.
- **Readable or not saved.** While text is hard to read, the preview still shows your colours, one line says what to fix, and **Save** stays off.
- **Save uses the theme** at once. Your themes sit under **My themes** with **Edit**, **Duplicate**, **Rename** and **Delete** (with Undo); up to 20.
- Built-in themes never change. Your themes live in your setup, so **backups carry them**; one that a newer Rewind made, or that a later update finds hard to read, is kept and marked on its card instead of being dropped.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/themes/theme-editor-neon.png" width="190" alt="Theme editor on a copy of Neon Grid"><br><sub>Editor</sub></td>
    <td align="center"><img src="docs/screenshots/themes/theme-editor-phosphor.png" width="190" alt="Theme editor on a copy of Phosphor"><br><sub>Editor, Phosphor copy</sub></td>
    <td align="center"><img src="docs/screenshots/themes/theme-picker-mine.png" width="190" alt="Theme picker with My themes"><br><sub>Picker with My themes</sub></td>
  </tr>
</table>

## 🧩 Icons

**Settings → Look & feel → Icons** picks a source:

- **Rewind:** 85 original glyphs, shared by kind of app (phone, browser, AI, terminal, bank…), tinted by the theme inside its frame. An app is matched by Rewind's list of 600+ apps, then the role it plays (default dialer, camera, browser…), then the category it declares. An app with no match shows its one-colour icon drawn like a glyph, or else a two-tone version of its icon in the theme's colours.
- **System:** each app's own icon, with no frame, only a faint tile behind it.
- **Icon pack:** any installed ADW/Nova-style icon pack. Anything the pack lacks falls back to the Rewind rule.
- **Retro 80s:** chunky 16×16 pixel icons in a 16-colour palette on black tiles. **Retro 90s:** 32×32 icons on grey beveled tiles with dithered shading. Both draw the same 85 kinds of apps and put every other app's icon in the era's style, in fixed colours under every theme.

Each choice shows up to five of your own apps drawn the way it would draw them, so you can compare before you pick. All the art is original; the retro icons are written as character grids in `feature/theme/src/main/assets/retro/`.

<p align="center"><img src="docs/screenshots/icons/glyph-sheet.png" width="520" alt="All 85 Rewind glyphs in the Neon Grid colours"></p>
<p align="center"><img src="docs/screenshots/icons/retro-packs.png" width="620" alt="Retro 80s and 90s: the 85 drawings each, then three apps without one"></p>

### 🎭 Change icon

Long-press any app (drawer, favourites, dock or a Grid page) → **Change icon** to give just that app a different icon: its **own icon** (even while a pack is on), one of Rewind's **85 glyphs** (grouped under headings; searching shows matches), or an icon from **any installed pack** (searchable, with the pack's own match first as Suggested). A custom icon shows everywhere the app does and outlasts a change of icon source; **Reset icon** takes it away. If its pack is uninstalled, the app shows its normal icon until the pack returns.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/icons/change-icon.png" width="190" alt="The Change icon picker on Rewind's glyphs"><br><sub>Change icon</sub></td>
    <td align="center"><img src="docs/screenshots/s25/retro80.png" width="190" alt="Retro 80s icons on the S25"><br><sub>Retro 80s on the S25</sub></td>
    <td align="center"><img src="docs/screenshots/s25/retro90.png" width="190" alt="Retro 90s icons on the S25"><br><sub>Retro 90s on the S25</sub></td>
  </tr>
</table>

## 🔴 Notification badges

With notification access on, icons, folders and List rows show how many notifications are waiting. **Settings → Notification badges** sets:

- **What it shows:** a dot, a number, or a dot that grows into a number.
- **Look:** the theme's own style, **Heat up** (blue, purple, then a hot pink pulse at 50+), **My colour and shape**, or a retro style (LED digits, Terminal `[7]`, 8-bit).
- **Type, size and corner:** a corner bubble, a ring, a ribbon or an under-bar; small, medium or large; any corner.

TalkBack reads "Messages, 7 notifications". Counts come from the notifications already on the phone.

<p align="center"><img src="docs/screenshots/m3/badges-neon-grid.png" width="720" alt="Badge settings preview in Neon Grid"></p>

## ⚙️ Settings

Long-press empty space → **Settings**. Each section shows a one-line summary of what it is set to; tap it to open it. A **🔍 search** button finds any setting by name (capitals and accents don't matter), shows its current value, and jumps straight to it with a short flash. While Rewind isn't your home app, a banner at the top sets it in one tap.

- 🏠 **Home screen**, with a live preview of your home page that follows every change:
  - 🔲 **Desktop grid:** quick picks 4×4, 4×5, 5×5, 5×6, 6×6 and 6×7, or columns 3–8 and rows 3–10. Making it smaller never removes an app: what still fits stays put, the rest moves to the first free spot or onto a new page right after.
  - ⚓ **Dock apps:** 3–7; a smaller dock hides the extra apps without forgetting them.
  - 🔍 **Icon size** from Small to XL, **label size** from Small to Large, and **Show grid labels**.
  - 📄 **Pages:** every page in order (List, Grid 1, Grid 2, Modules) with a Home marker and its own **Dock** switch. Hold and drag a page to move it (TalkBack: Move up / Move down); tap it to **Set as home**, **Change to List / Grid** or **Remove** (with Undo); **Add page** puts a List, Grid or Modules page at the end. A locked layout shows the pages with an **Unlock layout** row.
  - ⭐ **Favourites limit** and **Favourites icons** for List pages.
  - ♾️ **Infinite scroll:** swiping past the last page wraps to the first.
  - 🔒 **Layout lock:** stops moving, removing and editing while apps still launch.
- 🗂️ **App drawer:** List, Grid or Modules, drawer columns (3–7), scroller side, and 🕶️ **Hidden apps**: hide apps from the drawer, search and pickers without removing them from pages or folders; they stay launchable from the optional **Hidden apps** row. Hiding is for tidiness, not access control.
- 📁 **Folders** and 🔔 **Notification badges** (with Notification previews) are described above.
- 🎨 **Look & feel:** Theme, Icons and Wallpaper (the system chooser).
- 👆 **Gestures:** swipe up and swipe down open the drawer, focus search, open notifications, or do nothing.
- 🤲 **Comfort**, for hands that need a little more time or room:
  - ⏱️ **Hold time:** Short (0.35 s), Normal (your phone's own, shown with its value) or Long (0.8 s), for every long press in Rewind.
  - 🫳 **Wobble allowance:** Small, Normal or Big: how far a held finger may drift before it counts as a drag. A Big allowance also means scrolls and page swipes need a little more movement to start.
  - 🖐️ **Larger touch areas:** the small buttons in Settings, menus and sheets grow to at least 56 dp. Home pages, the dock and the drawer stay exactly as they are.
  - 🎯 **Try it:** hold the pad and a ring fills over your hold time, then it tells you whether that was a Hold, a Drag, or too short.
  - **Reduce motion** and **Plain font** live here too. App widgets from other apps keep the phone's own timings.
- 💾 **Backup & restore**, **Default home app** and **About**.

Every section except Backup and About ends with **Reset this section to defaults**. It asks first and lists what will change; your pages, apps and modules stay put, and Home screen keeps a bigger grid if going back to 5×6 would move anything.

<table align="center">
  <tr>
    <td align="center"><img src="docs/screenshots/s25/settings-list.png" width="190" alt="The Settings list: each section with its glyph and a summary of its current values"><br><sub>Settings</sub></td>
    <td align="center"><img src="docs/screenshots/s25/settings-home.png" width="190" alt="Home screen settings with the live preview of the home page"><br><sub>Home screen</sub></td>
    <td align="center"><img src="docs/screenshots/s25/settings-search.png" width="190" alt="Searching settings for grid, each hit with its section and value"><br><sub>Search</sub></td>
  </tr>
  <tr>
    <td align="center"><img src="docs/screenshots/s25/settings-comfort.png" width="190" alt="Comfort: wobble allowance and the Try it pad saying Hold"><br><sub>Comfort</sub></td>
    <td align="center"><img src="docs/screenshots/s25/settings-pages.png" width="190" alt="The Pages manager: List (home), Modules and three Grid pages, each with a Dock switch"><br><sub>Pages</sub></td>
    <td></td>
  </tr>
</table>
<p align="center"><sub>On a Galaxy S25.</sub></p>

## 💾 Backup & restore

**Settings → Backup & restore** keeps your whole setup safe: pages, dock, modules, folders, widgets, custom icons, My themes, theme and every setting.

- 📤 **Export backup:** Android's Save screen opens. Save to the phone or any cloud app it offers (Google Drive, OneDrive, Dropbox, MEGA, Proton Drive, pCloud…). Rewind itself never goes online.
- 📥 **Import backup:** Rewind shows what's in the file first: when it was made, how many pages and dock apps, and which apps aren't installed here (those are left out). Nothing changes until you tap **Replace my setup**.
- ↩️ **Undo last import:** your previous setup is kept, so one tap puts it back.
- 🛡️ **Safe by design:** a file that isn't a Rewind backup, a damaged one, or one made by a newer Rewind is refused, and your setup stays as it is.

The file is plain text: anyone who has it can see your layout and which apps you use, so keep it somewhere private.

<p align="center"><img src="docs/screenshots/s25/backup.png" width="220" alt="Backup and restore screen showing a backup summary before replacing"></p>

## 🔒 Privacy

The [privacy charter](PRIVACY.md):

1. No `android.permission.INTERNET`: Rewind cannot reach the network.
2. No trackers: no analytics, crash reporting, ads, Firebase or Play Services code or dependencies.
3. No account: nothing to sign in to, nothing is synced anywhere.
4. No analytics: no telemetry of any kind, not even an opt-in.
5. The launcher never downloads anything. Themes and icon packs come only from files you pick or apps you install.

`tools/privacy-gate.sh` enforces rules 1 and 2 in CI on both APKs, the R8 mapping and the runtime classpaths.

Badges, Modules' auto-sort and every widget are worked out on the phone.

## 🛣️ Roadmap

1. 🧩 **Pixel glyph designer:** draw your own glyphs on a 16, 24 or 32 grid, starting from any of Rewind's, with live previews in every theme.
2. 🧪 **Rewind Labs:** an opt-in corner for experiments, starting with the pixel glyph designer.
3. ⏱️ **Automatic backups** to a folder you choose.

Further out: Showcase pages, sound packs and live wallpapers. What's already done is in the [CHANGELOG](CHANGELOG.md).

## 🛠️ For developers

- **Built with** Kotlin and Jetpack Compose; minSdk 30 (Android 11), targets Android 16 (API 36). Sister project of [Ghostdeck](https://github.com/cybercoretech/ghostdeck).
- **Tests:** `./gradlew :app:testDebugUnitTest` (Robolectric). Every theme and page type has a Roborazzi golden in `app/src/test/screenshots/`, compared with a 1 % threshold; re-record after a look change with `./gradlew :app:recordRoborazziDebug`.
- **Phone checks:** [`docs/device-checks.md`](docs/device-checks.md). Screenshots here are from a Galaxy S25 (`docs/screenshots/s25/`) and the test goldens.
- **Design docs:** the [main design spec](docs/superpowers/specs/2026-12-02-rewind-launcher-design.md), plus one spec per feature in [`docs/superpowers/specs/`](docs/superpowers/specs/).
- [Contributing](CONTRIBUTING.md) · [Security](SECURITY.md) · [Changelog](CHANGELOG.md) · [Website](https://rewind-launcher.pages.dev)

## 📜 License

[GPL-3.0-or-later](LICENSE).
