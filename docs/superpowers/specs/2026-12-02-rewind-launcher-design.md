# Rewind Launcher: Design Spec

> **Name:** **Rewind Launcher** **(owner, 2026-12-02)**. Name check on 2026-12-02: no Android launcher called Rewind was found on the web or F-Droid. Rewind.ai is an unrelated AI app in a different category. `rewind-launcher.pages.dev` had no DNS record (free) at the time of the check.
> **Date:** 2026-12-02 · **Revision:** 3 (rev 2: owner answered the open questions: no weather add-on, no gesture screen lock, no Nova backup import, shared library named `rewind-ghost` · rev 3: app icon "Scanline" chosen, custom Rewind icon pack added, §6.5) · **Status:** approved by the owner (rev 2 merged as PR #1); rev 3 adds owner requests; M0 done, M1 complete (PR #4), M2 implemented on feat/m2-themes (PR pending)
> **Owner:** darkstardevx · **Org:** cybercoretech · **Repo:** https://github.com/cybercoretech/rewind-launcher (public, created by the owner 2026-12-02) · **Site:** `rewind-launcher.pages.dev` (Cloudflare Pages)
> **First device:** Samsung Galaxy S25 (One UI)

The owner said "separate app, go with your recommendations". Every decision below is **Claude's call** unless it's marked **(owner)**. Anything can be overridden.

---

## 1. Intent

A home screen with the calm, one-handed feel of a minimal list launcher, the depth of a power launcher, and the personality of 80s and 90s machines. Switching a theme pack should feel like switching computers: colours, type, icons, sounds, motion, widgets and wallpaper all change together.

**The one-line pitch:** *A launcher that feels like your favourite old machine, with the control of a modern power launcher.*

**Who it's for:** people who install launchers on purpose and love retro aesthetics. The first user is the owner, on a Galaxy S25.

**Relationship to Ghostdeck (owner):** a **separate app**. Ghostdeck is the privacy-first power tool (decks, command bar, AI layers). Rewind is the personality launcher. They share foundations, not product goals (§4.2).

---

## 2. Pillars

| Pillar | What it is |
|---|---|
| **Mixed screens** **(owner)** | Every home page chooses its own layout: a Niagara-style list page, a Nova-style grid page, a widget board or a showcase page. Mix them freely |
| **Theme packs** **(owner)** | Whole-machine themes focused on the 80s and 90s: palette, fonts, icon frames, sounds, haptics, motion, widget skins, wallpapers |
| **Built-in widget pack** **(owner)** | Retro widgets (clocks, cassette player, pager, battery and more) that work on Rewind's pages and are also exported as standard Android widgets |
| **Power layer** | Nova-style depth: icon packs, gestures, folders, hidden apps, swipe actions, backup and restore |
| **Extras** | Live wallpapers, screensavers, sound packs, fonts, Easter eggs, theme maker site (§9) |

---

## 3. Goals, non-goals, anti-goals

### Goals (v1.0)
- Daily-driver quality on the owner's S25: fast, stable, smooth at 120 Hz.
- Mixed page layouts with an owner-chosen home page.
- Nine theme packs, the widget pack, wallpapers and sounds for each pack.
- Works with existing third-party icon packs.

### Non-goals (v1.0)
- Context-aware layout switching, command bar and AI (that's Ghostdeck's territory).
- Online theme store, accounts, sync.
- Tablet and foldable layouts (later).
- **Not planned (owner, rev 2):** a weather widget or weather add-on, a gesture to lock the screen, importing Nova backup files.

### Anti-goals (shipping any of these counts as failure)
- **Copying real products.** No recreations of Windows, Mac OS, Nintendo, Game Boy, Tamagotchi or other real products: no names, logos, artwork, sounds or exact layouts. Every pack is an original style inspired by an era.
- **Copying Nova or Niagara.** We borrow ideas (list home, wave scroller, grid, gestures). No code, assets, names or screenshots from either.
- Ads, trackers, analytics or an account. The core app has **no INTERNET permission**, enforced in CI (§4.3).
- Retro effects that cost battery or smoothness when the screen is idle. Shaders pause when nothing moves.
- Effects that hurt readability. Every pack must pass contrast checks (§6.4) and respect reduced-motion.

---

## 4. Platform and stack

- **Language/UI:** Kotlin, Jetpack Compose. Retro rendering through Compose drawing plus **AGSL runtime shaders** (API 33+), with a plain fallback on API 30–32.
- **SDK:** `compileSdk 36`, `targetSdk 36`, **`minSdk 30`** (same as Ghostdeck and CyberVault). JVM 17, Coroutines/Flow.
- **Storage:** a single JSON config file (Ghostdeck's M1 choice) plus a pack directory. No Room in v1.
- **Widgets exported to other launchers:** Jetpack Glance.
- **No Google Play Services**, no Firebase, no proprietary dependencies (F-Droid requirement).
- **Build:** Gradle KTS with a version catalog, mirroring Ghostdeck.
- **License:** GPL-3.0-or-later (same as Ghostdeck).
- **Identity:** applicationId `net.cybercoretech.rewind`, repo `cybercoretech/rewind-launcher` **(owner)**, site `rewind-launcher.pages.dev` **(owner)**.

### 4.1 Module layout
```
:app              Activities, launcher role, onboarding, DI wiring
:core:model       Pure-Kotlin data: Page, PageLayout, Item, Folder, Gesture, ThemePack, Widget
:core:data        JSON config, pack loader, backup/export
:core:apps        App list, LauncherApps/UserManager, Private Space and work profile, icon packs
:feature:pages    Page host + the four page types (§5)
:feature:theme    Theme engine, pack schema, shaders, sounds, haptics
:feature:widgets  Built-in widgets (Compose) + Glance exports + AppWidget host
:feature:extras   Live wallpapers (WallpaperService), screensavers (DreamService)
```
Logic in `:core:*` has no Android UI imports, so it can be unit-tested on the JVM.

### 4.2 Sharing code with Ghostdeck
- **v1: vendor, don't block.** Copy the relevant Ghostdeck code (app loading, Private Space handling, AppWidget host, theme engine basics, `tools/privacy-gate.sh`) into Rewind, each file noting its Ghostdeck source commit. Both projects are GPL-3.0 under the same owner. This keeps Rewind from waiting on Ghostdeck's M2.
- **Later: extract.** Once both apps are stable, move the shared parts into a common library, **`rewind-ghost`** **(owner, rev 2)**, used by both. Name check on 2026-12-02: no repo of that name in cybercoretech or the local workspace; only small unrelated personal repos on GitHub.
- *This differs from the first plan (extract shared modules first). Reason: extracting now would mean refactoring Ghostdeck mid-M2.*

### 4.3 Privacy rails
- Same charter as Ghostdeck: no INTERNET permission in the core APK, verified by `tools/privacy-gate.sh` in CI, plus the tracker-signature scan.
- Downloadable packs are installed from files the user picks (Storage Access Framework) or from add-on APKs. The launcher never downloads anything itself.

---

## 5. Pages: mixed layouts (owner)

The home screen is a row of pages you swipe between. **Each page picks its own layout.** The owner chooses which page is home; pages can be added, removed and reordered.

| Page type | What it is |
|---|---|
| **List** (Niagara-style) | Vertical favourites list; alphabet scroller on the screen edge whose letters ripple outward from your thumb; inline notification previews under each app; a clock and date header; built for one hand |
| **Grid** (Nova-style) | Free icon and widget placement on a configurable grid (columns, rows, half-cell fine positioning as in Ghostdeck §6.1), folders, labels on or off, icon size and padding |
| **Widget board** | Widgets only, on a looser grid; good for a clock + cassette + weather page |
| **Showcase** | A big clock or live wallpaper with two or three items at most; "screensaver mode" while awake |

### 5.1 Shared across pages
- **Dock:** shown or hidden per page; contents shared or per page.
- **App drawer:** opened by swipe up from any page. Its style is a setting: alphabetical list (with the wave scroller) or grid.
- **Search:** swipe down (or a setting) opens app search with typo tolerance. Results are local only.
- **Page indicator:** themed (pixel dots, LED row, tape counter).
- **Edit mode:** long-press empty space → change page type, add widgets, wallpaper, theme.

### 5.2 Defaults on first run
- Page 1: **List** (home). Page 2: **Grid**, with the dock pre-filled from the most used apps.
- No importing of other launchers' backup files (owner, rev 2). Rewind's own backup/restore (§8) covers moving between phones.

### 5.3 List page details
- Favourites: drag to reorder, up to ~12 by default.
- Wave scroller: haptic tick per letter, letter preview bubble styled by the theme.
- Notifications: needs Notification Listener access, requested in onboarding with a plain explanation. Tap the preview to open, swipe it to dismiss.
- Swipe an app right or left for a custom action (as in Ghostdeck §6.2).

---

## 6. Theme packs (owner)

### 6.1 What a pack controls
| Area | Examples |
|---|---|
| Palette | Background, surface, text, accent, glow |
| Type | One display and one body font (OFL-licensed, bundled) |
| Icons | Icon frame/mask, optional bundled icon pack, label style |
| Surfaces | Bevels, scanlines, glass, chrome, pixel borders (shader or 9-patch) |
| Motion | Page transition, open/close animation, scroller ripple style |
| Sound | Tap, open, page turn, unlock, notification (optional, off by default) |
| Haptics | Pattern per action |
| Widgets | Skin for every built-in widget |
| Wallpaper | Static set + an optional live wallpaper |
| Boot splash | Optional short start animation, skippable |

### 6.2 Pack format
- A directory or zip: `pack.json` (schema-versioned) + `fonts/`, `sounds/`, `wallpapers/`, `icons/`, `shaders/`.
- Sources: built in, a zip picked through the file picker, or an add-on APK exposing the pack via a content provider.
- Validation on load: schema version, file sizes, contrast checks (§6.4). A pack that fails shows a clear error and is never half-applied.

### 6.3 The nine launch packs (original styles, see the anti-goals)
| Pack | Feel | Milestone |
|---|---|---|
| **Phosphor** | Green or amber CRT terminal; scanlines, glow, blinking cursor | M2 |
| **Neon Grid** | Synthwave sunset, perspective grid, chrome text | M2 |
| **Beveled** | Generic 90s desktop: grey bevels, title bars, pixel cursor | M2 |
| **Memphis** | Bold 80s shapes and squiggles, primary colours | M5 |
| **Y2K Chrome** | Glossy bubbles, translucent plastic, silver | M5 |
| **VHS** | Tracking lines, on-screen-display text, timestamp | M5 |
| **Arcade** | Pixel art, marquee lights, coin sounds | M5 |
| **LCD Pocket** | Monochrome handheld LCD with pixel ghosting | M5 |
| **Mall Rat** | 90s teal-and-purple confetti patterns | M5 |

### 6.4 Accessibility rules for every pack
- Body text ≥ 4.5:1 contrast, icons and large text ≥ 3:1, checked by a unit test against each `pack.json`.
- Reduced motion (system setting or the in-app toggle) turns off flicker, scanline roll and VHS jitter.
- Sounds off by default; haptics follow the system setting.
- The font can be swapped for a plain readable font without leaving the pack.

### 6.5 App icon and the Rewind icon pack (owner, rev 3)

**App icon: "Scanline" (owner chose concept C, 2026-12-02).** Two solid rewind chevrons with a cyan → violet → magenta diagonal gradient (`#22e6ff` → `#9b6bff` → `#ff2bd6`), cut by thin horizontal scanlines, with a soft neon glow, on near-black `#040308`. Source: `design/icon/rewind-icon-preview.svg`.
- Shipped as an Android adaptive icon (108 dp canvas; the chevrons stay inside the 66 dp safe zone) with a background layer, a foreground layer and a **monochrome layer** for Android 13+ themed icons.
- Also used for the Play/F-Droid listing (512 px) and the site favicon.

**Rewind icon pack (owner).** Original icons drawn in the app icon's style: bold flat glyphs, neon gradient, optional scanline cut, dark tile.
- Covers the most common apps first: phone, messages, contacts, camera, gallery, browser, settings, clock, calendar, mail, maps, music, files, Play Store, plus Samsung's own apps on the S25. The list grows by release.
- Each theme pack restyles it (palette, frame, scanlines on or off), so one icon set works in every pack.
- Apps without a custom icon get the active theme's icon frame (§8).
- Stored in the standard `appfilter.xml` format, so it can later be published as **a separate icon pack app for other launchers** (Claude's call: inside Rewind first, standalone pack in M6).

---

## 7. Built-in widget pack (owner)

Every widget is a Compose component on Rewind's pages **and** a Glance widget other launchers can use. Each one is skinned by the active pack.

| Widget | Notes | Milestone |
|---|---|---|
| Flip clock | Animated flaps | M3 |
| LCD / VFD clock | Segment digits, glow | M3 |
| Analog wall clock | | M3 |
| Cassette player | Controls the current media (MediaSession via Notification Listener); reels spin while playing | M3 |
| Pager | Latest notification on a beeper-style screen | M3 |
| Battery | AA cells or pixel battery | M3 |
| Calendar printout | Dot-matrix look; READ_CALENDAR asked on demand | M5 |
| System monitor | RAM/storage LED bars (CPU % isn't readable by apps on modern Android, so no CPU bar) | M5 |
| Sticky notes / to-do | Stored locally | M5 |
| Virtual pet | Original creature; reacts to unlocks and the time of day. No step data in v1 | M5 |

**Performance guardrails:** widgets on hidden pages don't animate; shaders render only while visible; Glance widgets update on events, not timers, wherever possible.

---

## 8. Power layer

- **Icon packs:** read the standard `appfilter.xml` format used by existing packs; per-app icon override; the theme's icon frame for apps a pack doesn't cover.
- **Gestures:** swipe up/down, double-tap, pinch, two-finger swipes, each mapped to an action (drawer, search, notifications, a specific app, change page, change theme). **No lock-screen gesture** (owner, rev 2): it would need Device Admin, which breaks biometric unlock. Never use AccessibilityService.
- **Folders:** grid and list styles, themed.
- **Hidden apps** and **Private Space / work profile** support (from Ghostdeck).
- **Backup/restore:** export the whole setup (pages, packs in use, settings) to one file; scheduled export through SAF.

---

## 9. Extras (Claude's suggestions, approved by the owner's "go with your recommendations")

| Extra | Notes | Milestone |
|---|---|---|
| **Wallpaper pack** | 30–50 original wallpapers at the S25 resolution (1080×2340), grouped by pack | M4 |
| **Live wallpapers** | Synth sunset grid, starfield, CRT static, lava lamp, falling-glyph rain; AGSL, pause when hidden | M4 |
| **Sound packs** | Original chiptune UI sounds; ringtones and notification tones exportable to the system | M4 |
| **Fonts** | OFL pixel and terminal fonts, switchable per pack | M2 |
| **Screensavers** | DreamService: starfield, bouncing logo, drifting lines; original designs | M5 |
| **Boot splash** | A POST-screen or logo animation on launcher start; skippable, off after first week by default | M5 |
| **Easter eggs** | A gesture "cheat code" unlocks a hidden pack | M5 |
| **Icon frame generator** | Frames any icon in the pack style | M2 |
| **Theme maker site** | Web page on `rewind-launcher.pages.dev` to design a pack and export the zip | M6 |

Asset rule: every wallpaper, sound and icon is original work or under a licence that allows redistribution, recorded in `ASSETS.md` with its source and licence.

---

## 10. Samsung Galaxy S25 notes (verify on the device)

- **Recents and gesture animations:** a third-party default launcher doesn't get the system's launcher-integrated recents animation. One UI has had quirks with gesture navigation on third-party launchers. Test early (M1) and accept the system default where it can't be fixed.
- **Notification access** for the list page and the cassette and pager widgets.
- **Secure Folder** (Samsung) and **Private Space** (Android 15+): check how both appear to `LauncherApps`.
- **Good Lock / Home Up** installed alongside: make sure nothing conflicts.
- **Battery:** One UI's background limits must not kill the launcher; check that Rewind is exempt as the default home.
- **120 Hz:** shaders and the wave scroller must hold the frame rate; measure with a Macrobenchmark on the device.

---

## 11. Milestones

| # | Milestone | Done when |
|---|---|---|
| **M0** | Scaffold, vendored Ghostdeck foundations, privacy gate, CI, the Scanline app icon, README/handoff | Builds in CI; can be set as default home |
| **M1** | Page host + **List** and **Grid** pages, dock, drawer, search, onboarding | Usable daily on the S25 |
| **M2** | Theme engine + **Phosphor, Neon Grid, Beveled**, fonts, icon packs, icon frames, **Rewind icon pack v1** | Switching packs changes the whole look. Also: reorder favourites, dock editing, page reordering (deferred from M1, R20) |
| **M3** | Widget pack part 1 (clocks, cassette, pager, battery), widget board page, Glance exports | Widgets work on Rewind and other launchers |
| **M4** | Wallpapers, live wallpapers, sound packs, showcase page | Each M2 pack is complete with sound and wallpaper |
| **M5** | Remaining six packs, widget pack part 2, screensavers, virtual pet, Easter eggs, boot splash | Full retro catalogue |
| **M6** | Theme maker site, docs, Cloudflare Pages site, F-Droid release (cybercoretech/fdroid), standalone Rewind icon pack app | Public 1.0 |

One implementation plan per milestone group, written after this spec is approved.

---

## 12. Testing

- **JVM unit tests:** page model, pack schema and validation, contrast checks, icon pack parsing, gesture mapping.
- **Robolectric:** page host and edit mode (animations disabled, a lesson from Ghostdeck).
- **Emulator:** headless (`-no-window -gpu swiftshader_indirect`; the emulator window closes itself on this Wayland host), API 30 and API 36.
- **Device:** the owner's S25 for §10 and frame-rate checks.
- **Screenshot tests:** each pack × each page type, so a pack change can't silently break a layout.

---

## 13. Documentation

Per the owner's standing rule: rich README with custom emojis, `AGENT_HANDOFF.md`, a `~/Wiki` page, a blackbox-notes vault note, detailed commit messages, and the site at `rewind-launcher.pages.dev`.

---

## 14. Open questions for the owner

All rev 1 questions answered by the owner on 2026-12-02 (see §15). None open.

---

## 15. Decision log

| Date | Decision | By |
|---|---|---|
| 2026-12-02 | Separate app from Ghostdeck, sharing foundations | owner |
| 2026-12-02 | Name **Rewind Launcher**; repo `cybercoretech/rewind-launcher`; site `rewind-launcher.pages.dev` | owner |
| 2026-12-02 | Per-page layouts: List, Grid, Widget board, Showcase | owner (types) / Claude (widget board, showcase) |
| 2026-12-02 | 80s/90s theme packs; first three Phosphor, Neon Grid, Beveled | owner (focus) / Claude (packs) |
| 2026-12-02 | Built-in widget pack, also exported via Glance | owner (pack) / Claude (Glance) |
| 2026-12-02 | Vendor Ghostdeck code in v1, extract a shared library later | Claude |
| 2026-12-02 | No weather widget or add-on | owner |
| 2026-12-02 | No gesture screen lock | owner |
| 2026-12-02 | No Nova backup import | owner |
| 2026-12-02 | Shared library name **`rewind-ghost`** | owner |
| 2026-12-02 | App icon: "Scanline" (concept C), dark and neon | owner |
| 2026-12-02 | Custom Rewind icon pack, in M2; standalone pack app in M6 | owner (pack) / Claude (timing, standalone) |
