# 📼 Rewind Launcher

> A home screen that feels like your favourite old machine, with the control of a modern power launcher.

**Status:** 🗂️ Modules drawer (part 1), notification badges and the restyled see-through drawer, on top of M2 (four theme packs, framed icons, icon packs, dock and page editing) and M1 (List and Grid pages, drawer with search, onboarding and settings).

## ✨ What it will do

- 📃 **Mixed screens:** every home page picks its layout: a minimal one-handed **List** page, a free-placement **Grid** page, a **Widget board** or a **Showcase** page.
- 🕹️ **Theme packs from the 80s and 90s:** Phosphor (CRT terminal), Neon Grid (synthwave), Beveled (90s desktop), Memphis, Y2K Chrome, VHS, Arcade, LCD Pocket, Mall Rat. Each pack changes colours, fonts, icons, sounds, motion, widgets and wallpaper together.
- 📻 **Built-in widget pack:** flip and LCD clocks, a cassette player, a pager, battery cells, a virtual pet and more. They also work in other launchers.
- 🧰 **Power layer:** icon packs, gestures, folders, hidden apps, backup and restore.
- 🌆 **Extras:** live wallpapers, screensavers, chiptune sound packs, pixel fonts and a theme maker site.
- 🔒 **Private:** no INTERNET permission, no ads, no trackers, no account.

All themes are original styles inspired by an era. None copies a real product.

## 🎨 Themes

Pick a pack in Settings or from the page sheet's Theme row. A pack changes colours, fonts, panels, page indicator, backdrop and icon frame together. Packs are plain JSON plus fonts (`feature/theme/src/main/assets/packs/`); a pack that fails validation falls back to Plain with a notice.

| Pack | Look | Indicator | Icon frame |
|---|---|---|---|
| **Plain** | The M1 look: dark, system fonts, soft shadows | Dots | Rounded tile |
| **Phosphor** | Green CRT terminal: scanlines, glow, VT323 and IBM Plex Mono, blinking block cursor | LED bars | Dark tile with a green outline and scanline-cut glyph |
| **Neon Grid** | Synthwave: Orbitron and Exo 2, violet glow, horizon grid behind the dock | Dots | Dark rounded tile with a violet rim and a gradient glyph |
| **Beveled** | 90s desktop: teal backdrop, grey 3D panels, navy title bars, Silkscreen | `001/002` counter | Raised grey bevel |

| Plain | Phosphor | Neon Grid | Beveled |
|---|---|---|---|
| ![Plain list page](docs/screenshots/m2/plain-list.png) | ![Phosphor list page](docs/screenshots/m2/phosphor-list.png) | ![Neon Grid list page](docs/screenshots/m2/neon-grid-list.png) | ![Beveled list page](docs/screenshots/m2/beveled-list.png) |
| ![Plain drawer](docs/screenshots/m2/plain-drawer.png) | ![Phosphor drawer](docs/screenshots/m2/phosphor-drawer.png) | ![Neon Grid drawer](docs/screenshots/m2/neon-grid-drawer.png) | ![Beveled drawer](docs/screenshots/m2/beveled-drawer.png) |

Grid pages for each pack are in `docs/screenshots/m2/` (API 36 emulator).

Settings also has **Plain font** (system font in any pack) and **Reduce motion** (no cursor blink or other motion). The goldens for every pack and page type are in `app/src/test/screenshots/` and are checked by `PackScreenshotTest`.

## 🗄️ Drawer

Swipe up on any page (or down, to start typing a search). The drawer is the pack's panel colour at 85 %, so the wallpaper shows through a little; a pack whose colours would make names hard to read over a bright or dark wallpaper is drawn more solid instead. The home page hides while the drawer is open.

Settings, Drawer style picks one of three:

- **List:** every app A to Z, each row its icon then its name, with the wave scroller on the side you choose.
- **Grid:** five columns of icons.
- **Modules:** your own directory of categories (see below).

| Plain | Phosphor | Neon Grid | Beveled |
|---|---|---|---|
| ![Plain list drawer](docs/screenshots/m3/plain-drawer.png) | ![Phosphor list drawer](docs/screenshots/m3/phosphor-drawer.png) | ![Neon Grid list drawer](docs/screenshots/m3/neon-grid-drawer.png) | ![Beveled list drawer](docs/screenshots/m3/beveled-drawer.png) |

## 📁 Grid pages and folders

Hold an empty spot on a Grid page for **This page**:

- ➕ **Add app:** tick as many apps as you like, then press **Add (n)**. They fill the free spots in the order you ticked them; if the page runs out of room, the ones that fit go in and Rewind says how many didn't.
- 📁 **Add folder:** name it (it starts as "Folder", up to 40 characters), tick at least 2 apps and press **Done**. Dragging one app onto another still makes a folder too.

Hold a folder for **Rename** or **Remove folder**. In an open folder, hold an app and drag it to rearrange; hold and let go for **Move left**, **Move right** or **Remove from folder**. TalkBack offers the same moves as actions.

### 🎨 Folder looks

**Settings → Folders** dresses every folder, with a live preview on top:

- 🔷 **Shape:** Rounded, Circle, Squircle or Square.
- 🌈 **Colour and opacity:** match the theme or pick a custom colour; Light 12%, Clear, Medium 30%, Strong 60% or Solid.
- ✏️ **Outline:** none, thin or thick.
- ✨ **Effect:** Glow, Scanlines, Shadow or Bevel.
- 🔍 **Preview:** 2×2 grid, 3×3 grid, Stack or First app.
- 📂 **Open as:** a popup or full screen, with **Blur behind open folder** on Android 12+.

![Eight folder looks in the Neon Grid theme](docs/screenshots/folders/folder-looks.png)

**Per-folder options:** long-press a folder → **Folder options** to set one folder apart:

- 🔷 **Its own shape and colour**, or the same as all folders.
- 🎴 **Cover mode:** a tap opens the first app, a swipe up opens the folder (the drawer swipe works everywhere else).
- 🔤 **Sort A–Z:** stays sorted as apps are added; dragging an app inside turns it off and keeps your order.
- 🏷️ **Hide label.**

![Per-folder options: plain, own look, cover, A–Z and a hidden label](docs/screenshots/folders/folder-options.png)

## 📐 Layout

**Settings → Layout** sizes things the way you like, Nova-style:

- 🔲 **Desktop grid:** quick picks 4×4, 4×5, 5×5, 5×6, 6×6 and 6×7, or set columns (3–8) and rows (3–10) yourself. Every Grid page uses it, and so do new ones.
- 🧮 **Drawer columns:** 3–7 for the Grid drawer style.
- ⚓ **Dock apps:** 3–7. A smaller dock hides the extra apps without forgetting them; raise it and they come back.

Making the grid smaller never removes an app: items that still fit stay put, the rest move to the first free spot, and if a page is full they go onto a new page right after it.

## 🗂️ Modules drawer

A drawer that works as your own directory of quick-access categories: AI, Music, Video, Development, GitHub and anything else.

- 🌳 **A tree:** categories, each with optional sub-folders (one level), holding apps. Tap a category to open it under its name; tap an app to open the app. An app can sit in more than one category.
- 🧭 **First run asks:** **Sort my apps for me** builds starter categories from each app's own Android category tag, worked out on the phone with no network; **Start empty** lets you build your own.
- 📥 **Other** at the bottom always holds every app you haven't placed, so nothing is ever lost. Deleting a category sends its apps back there.
- ⋮ **Menu:** Add apps (tick several at once), Add category, Edit categories.
- ✋ **Hold menus:** a category offers Rename, Add sub-folder, Add apps, Move up, Move down and Delete; an app row offers Rename, Move to… and Remove. TalkBack offers the same items as actions, so nothing needs a long press.
- 🔎 **Search** covers the whole tree, including renamed rows. Closed categories show their apps' badge total.
- 🔤 A big faint letter of the category you opened last sits behind the list, kept faint enough that names stay readable in every pack.

| Plain | Phosphor | Neon Grid | Beveled |
|---|---|---|---|
| ![Plain Modules drawer](docs/screenshots/m3/plain-modules.png) | ![Phosphor Modules drawer](docs/screenshots/m3/phosphor-modules.png) | ![Neon Grid Modules drawer](docs/screenshots/m3/neon-grid-modules.png) | ![Beveled Modules drawer](docs/screenshots/m3/beveled-modules.png) |

Coming in part 2: app shortcuts (such as an app's "New chat") and web links as rows, Change icon from Rewind's glyphs or an icon pack, and Advanced options (re-run auto-sort, hide Other, open or close all).

## 🔴 Notification badges

With notification access on, icons, folders and List rows show how many notifications are waiting. Settings, Badges sets:

- **What it shows:** a dot, a number, or a dot that grows into a number.
- **Look:** the theme pack's own style, **Heat up** (blue, purple, then a hot pink pulse at 50+), **My colour and shape**, or a retro style (LED digits, Terminal `[7]`, 8-bit).
- **Type, size and corner:** a corner bubble, a ring, a ribbon or an under-bar; small, medium or large; any corner.

TalkBack reads "Messages, 7 notifications". Badges never need the internet: counts come from the notifications already on the phone.

![Badge settings preview in Neon Grid](docs/screenshots/m3/badges-neon-grid.png)

## 🧩 Icons

Settings, Icons picks one of these sources:

- **Rewind:** 20 original glyphs (phone, camera, browser, ...) tinted by the pack inside the pack's frame. An app is matched by its exact component, then its package, then the role it plays (the default dialer, camera, browser ...). Apps with no glyph show their own icon inside the frame.
- **System:** each app's own icon, with no pack frame, only a faint tile behind it.
- **Icon pack:** any installed ADW/Nova-style icon pack. Anything the pack lacks falls back to the Rewind rule.

Each choice shows up to five of your own apps (dock first, then the home page) drawn the way it would draw them, so you can compare before you pick. Nothing changes on the home screen until you tap a row.

### 🕹️ Retro 80s and 90s

Two built-in styles in Settings → Icons, in their own fixed colours under every theme:

- **Retro 80s:** chunky 16×16 pixel icons in a 16-colour palette on black tiles.
- **Retro 90s:** 32×32 icons on grey beveled tiles with outlines and dithered shading.

Both draw the same 20 kinds of apps as Rewind's glyphs; every other app's own icon is put in the era's style (80s pixels in the palette, 90s dithered on the tile). They're also sources in Change icon. All the art is original, written as character grids in `feature/theme/src/main/assets/retro/`.

![Retro 80s and 90s: the 20 drawings each, then three apps without one](docs/screenshots/icons/retro-packs.png)

### 🎭 Change icon

Long-press any app (drawer, favourites, dock or a Grid page) → **Change icon** to give just that app a different icon:

- **Own icon:** the app's real icon, even while a pack is on.
- **Rewind:** one of the 20 glyphs.
- **Any installed pack:** search its icons by name; the pack's own match for the app comes first as Suggested.

A custom icon shows everywhere the app does and outlasts a change of icon source. **Reset icon**, in the same menu, takes it away. If its pack is uninstalled, the app shows its normal icon until the pack returns.

![The Change icon picker on Rewind's glyphs](docs/screenshots/icons/change-icon.png)

Re-record the goldens after a look change with `./gradlew :app:recordRoborazziDebug`; `./gradlew :app:testDebugUnitTest` compares them with a 1 % threshold.

## 📸 Screenshots (M1, API 36 emulator)

| List page | Wave scroller | Grid page |
|---|---|---|
| ![List page](docs/screenshots/m1/list.png) | ![Scroller drag](docs/screenshots/m1/scroller-drag.png) | ![Grid page](docs/screenshots/m1/grid.png) |

| Drawer | Search | Page edit sheet | Onboarding |
|---|---|---|---|
| ![Drawer](docs/screenshots/m1/drawer.png) | ![Search](docs/screenshots/m1/search.png) | ![Edit sheet](docs/screenshots/m1/edit-sheet.png) | ![Onboarding](docs/screenshots/m1/onboarding.png) |

The M1 shots above show the original drawer; the current look is in the Drawer section.

Phone checks for the owner: [`docs/device-checks.md`](docs/device-checks.md).

## 📚 Docs

- Design spec: [`docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`](docs/superpowers/specs/2026-12-02-rewind-launcher-design.md)
- Modules design: [`docs/superpowers/specs/2026-12-04-modules-drawer-design.md`](docs/superpowers/specs/2026-12-04-modules-drawer-design.md)
- Badges design: [`docs/superpowers/specs/2026-12-04-notification-badges-design.md`](docs/superpowers/specs/2026-12-04-notification-badges-design.md)
- Site (coming): https://rewind-launcher.pages.dev

## 🧱 Built with

Kotlin · Jetpack Compose · AGSL shaders · Jetpack Glance · minSdk 30. Sister project of [Ghostdeck](https://github.com/cybercoretech/ghostdeck).

## 📜 License

GPL-3.0-or-later.
