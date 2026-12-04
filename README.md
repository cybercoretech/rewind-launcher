# 📼 Rewind Launcher

> A home screen that feels like your favourite old machine, with the control of a modern power launcher.

**Status:** 🎨 M2 implemented: four theme packs, framed icons, icon packs, dock and page editing, on top of the M1 List and Grid pages, drawer with search, onboarding and settings.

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

## 🧩 Icons

Settings, Icons picks one of three sources:

- **Rewind:** 20 original glyphs (phone, camera, browser, ...) tinted by the pack inside the pack's frame. An app is matched by its exact component, then its package, then the role it plays (the default dialer, camera, browser ...). Apps with no glyph show their own icon inside the frame.
- **System:** each app's own icon, with no pack frame, only a faint tile behind it.
- **Icon pack:** any installed ADW/Nova-style icon pack. Anything the pack lacks falls back to the Rewind rule.

Re-record the goldens after a look change with `./gradlew :app:recordRoborazziDebug`; `./gradlew :app:testDebugUnitTest` compares them with a 1 % threshold.

## 📸 Screenshots (M1, API 36 emulator)

| List page | Wave scroller | Grid page |
|---|---|---|
| ![List page](docs/screenshots/m1/list.png) | ![Scroller drag](docs/screenshots/m1/scroller-drag.png) | ![Grid page](docs/screenshots/m1/grid.png) |

| Drawer | Search | Page edit sheet | Onboarding |
|---|---|---|---|
| ![Drawer](docs/screenshots/m1/drawer.png) | ![Search](docs/screenshots/m1/search.png) | ![Edit sheet](docs/screenshots/m1/edit-sheet.png) | ![Onboarding](docs/screenshots/m1/onboarding.png) |

Phone checks for the owner: [`docs/device-checks.md`](docs/device-checks.md).

## 📚 Docs

- Design spec: [`docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`](docs/superpowers/specs/2026-12-02-rewind-launcher-design.md)
- Site (coming): https://rewind-launcher.pages.dev

## 🧱 Built with

Kotlin · Jetpack Compose · AGSL shaders · Jetpack Glance · minSdk 30. Sister project of [Ghostdeck](https://github.com/cybercoretech/ghostdeck).

## 📜 License

GPL-3.0-or-later.
