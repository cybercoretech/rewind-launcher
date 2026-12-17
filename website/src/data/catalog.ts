export type Shot = { src: string; caption: string; alt?: string; wide?: boolean };

const s = (src: string, caption: string, alt?: string, wide = false): Shot => ({ src, caption, alt: alt ?? caption, wide });

type ThemeEntry = {
  slug: string;
  name: string;
  tone: string;
  description: string;
  image: string;
  accent: string;
  look: string;
  indicator: string;
  iconFrame: string;
  fonts: string;
  backdrop: string;
  inRelease: boolean;
  extra: Shot[];
};

const themeList: ThemeEntry[] = [
  {
    slug: "plain", name: "Plain", tone: "The clean baseline", accent: "#b8a9ce",
    description: "Dark surfaces, system typography, soft shadows, and no visual noise between you and your apps.",
    image: "/screenshots/themes/plain-list.png",
    look: "Dark, system fonts, soft shadows", indicator: "Dots", iconFrame: "Rounded tile", fonts: "System", backdrop: "None", inRelease: true,
    extra: [s("/screenshots/widgets/retro-widgets-grid-plain.png", "Rewind clocks and battery"), s("/screenshots/widgets/retro2-grid-plain.png", "Cassette player and pager")]
  },
  {
    slug: "phosphor", name: "Phosphor", tone: "Terminal green", accent: "#5dff9d",
    description: "A green CRT terminal with scanlines, glow, terminal typography, a blinking block cursor and LED page bars.",
    image: "/screenshots/themes/phosphor-list.png",
    look: "Green CRT terminal: scanlines, glow, blinking block cursor", indicator: "LED bars", iconFrame: "Dark tile, green outline, scanline-cut glyph", fonts: "VT323 and IBM Plex Mono", backdrop: "Scanlines", inRelease: true,
    extra: [s("/screenshots/widgets/retro-widgets-grid-phosphor.png", "Rewind clocks and battery"), s("/screenshots/widgets/retro2-grid-phosphor.png", "Cassette player and pager")]
  },
  {
    slug: "neon-grid", name: "Neon Grid", tone: "Synthwave", accent: "#ff2bd6",
    description: "Violet glow, gradient glyphs, and a perspective horizon grid behind the dock.",
    image: "/screenshots/themes/neon-grid-list.png",
    look: "Synthwave: violet glow, horizon grid behind the dock", indicator: "Dots", iconFrame: "Dark rounded tile, violet rim, gradient glyph", fonts: "Orbitron and Exo 2", backdrop: "Horizon grid", inRelease: true,
    extra: [s("/screenshots/live/s25-neon-grid-home-clean.png", "On a Galaxy S25"), s("/screenshots/icons/list-retro90-neon-grid.png", "With Retro 90s icons")]
  },
  {
    slug: "beveled", name: "Beveled", tone: "90s desktop", accent: "#d7dce5",
    description: "Teal backdrops, raised grey panels, navy title bars, and a little pixel-era ceremony.",
    image: "/screenshots/themes/beveled-list.png",
    look: "90s desktop: teal backdrop, grey 3D panels, navy title bars", indicator: "001/002 counter", iconFrame: "Raised grey bevel", fonts: "Silkscreen", backdrop: "Teal desktop", inRelease: true,
    extra: [s("/screenshots/widgets/retro-widgets-grid-beveled.png", "Rewind clocks and battery"), s("/screenshots/widgets/retro2-grid-beveled.png", "Cassette player and pager")]
  },
  {
    slug: "memphis", name: "Memphis", tone: "80s shapes", accent: "#ffd23f",
    description: "Squiggles, triangles, dots and half rings in yellow, pink and cyan, with cream panels and round tiles.",
    image: "/screenshots/themes/memphis-list.png",
    look: "80s shapes on near-black, cream panels", indicator: "Dots", iconFrame: "Round cream tile, dark rim", fonts: "Exo 2", backdrop: "Memphis shapes", inRelease: false,
    extra: [s("/screenshots/s25/memphis.png", "On a Galaxy S25"), s("/screenshots/widgets/retro-widgets-grid-memphis.png", "Rewind clocks and battery")]
  },
  {
    slug: "mall-rat", name: "Mall Rat", tone: "90s confetti", accent: "#3ef0d0",
    description: "Food-court confetti on deep purple, teal glowing panels and pixel-type headings.",
    image: "/screenshots/themes/mall-rat-list.png",
    look: "90s food-court confetti on deep purple; teal glowing panels", indicator: "Dots", iconFrame: "Teal rounded tile", fonts: "Silkscreen", backdrop: "Confetti", inRelease: false,
    extra: [s("/screenshots/s25/mall-rat.png", "On a Galaxy S25")]
  },
  {
    slug: "vhs", name: "VHS", tone: "Paused tape", accent: "#3ee6ff",
    description: "Red and cyan tracking bands with a colour fringe, a little noise, and a tape-counter page indicator.",
    image: "/screenshots/themes/vhs-list.png",
    look: "Paused tape: tracking bands, colour fringe, a little noise", indicator: "001/005 tape counter", iconFrame: "Dark square tile, cyan rim", fonts: "VT323", backdrop: "Tape tracking", inRelease: false,
    extra: [s("/screenshots/s25/vhs.png", "On a Galaxy S25"), s("/screenshots/widgets/retro2-grid-vhs.png", "Cassette player and pager")]
  },
  {
    slug: "lcd-pocket", name: "LCD Pocket", tone: "Handheld LCD", accent: "#b5e04a",
    description: "Olive and lime with a fine pixel grid over everything, square tiles and LED page bars.",
    image: "/screenshots/themes/lcd-pocket-list.png",
    look: "Backlit handheld LCD: olive and lime, fine pixel grid", indicator: "LED bars", iconFrame: "Olive square tile, lime rim", fonts: "Silkscreen", backdrop: "LCD pixels", inRelease: false,
    extra: [s("/screenshots/s25/lcd-pocket.png", "On a Galaxy S25")]
  },
  {
    slug: "arcade", name: "Arcade", tone: "Starfield", accent: "#ffe14d",
    description: "Pixel stars and sparkles in yellow, magenta and cyan on deep navy, with round button tiles.",
    image: "/screenshots/themes/arcade-list.png",
    look: "Space-shooter starfield on navy", indicator: "Dots", iconFrame: "Round navy button, yellow rim", fonts: "Orbitron", backdrop: "Starfield", inRelease: false,
    extra: [s("/screenshots/s25/arcade.png", "On a Galaxy S25")]
  },
  {
    slug: "y2k-chrome", name: "Y2K Chrome", tone: "Millennium gloss", accent: "#7fe3ff",
    description: "Glossy bubbles and sparkles in ice blue, lilac and chrome grey, with dark tiles in a silver rim.",
    image: "/screenshots/themes/y2k-chrome-list.png",
    look: "Millennium gloss: bubbles and sparkles on deep blue; silver glowing panels", indicator: "Dots", iconFrame: "Dark squircle, silver rim", fonts: "Exo 2", backdrop: "Bubbles", inRelease: false,
    extra: [s("/screenshots/s25/y2k-chrome.png", "On a Galaxy S25"), s("/screenshots/widgets/retro-widgets-grid-y2k-chrome.png", "Rewind clocks and battery"), s("/screenshots/widgets/retro2-grid-y2k-chrome.png", "Cassette player and pager")]
  }
];

/** Every screen we have for one theme: the test goldens plus phone and widget shots. */
export function themeScreens(t: ThemeEntry): Shot[] {
  const p = t.slug;
  return [
    s(`/screenshots/themes/${p}-list.png`, "List page", `${t.name} List page`),
    s(`/screenshots/themes/${p}-grid.png`, "Grid page", `${t.name} Grid page`),
    s(`/screenshots/packs/${p}-drawer.png`, "A–Z drawer", `${t.name} A–Z drawer`),
    s(`/screenshots/packs/${p}-modules-drawer.png`, "Modules drawer", `${t.name} Modules drawer`),
    s(`/screenshots/packs/${p}-modules.png`, "Modules page", `${t.name} Modules page`),
    s(`/screenshots/packs/${p}-sheet.png`, "This page sheet", `${t.name} This page sheet`),
    s(`/screenshots/packs/${p}-settings.png`, "Settings", `${t.name} Home screen settings with the live preview`),
    ...t.extra
  ];
}

export const themes = themeList;

export type FeaturePage = {
  slug: string;
  eyebrow: string;
  title: string;
  description: string;
  image: string;
  points: string[];
  gallery: Shot[];
  next?: boolean;
};

export const featurePages: FeaturePage[] = [
  {
    slug: "pages", eyebrow: "HOME PAGES", title: "The home screen is not one layout.",
    description: "Mix List, Grid, and Modules pages so every swipe has a job. Hold an empty spot for This page.",
    image: "/screenshots/themes/neon-grid-list.png",
    points: ["List: a big clock, your favourites and a letter scroller", "Grid: free placement on a grid you size", "Modules: your categories down the side", "This page: Add app (tick many), Add folder, Add widget, pages, theme and more", "Rename or Change icon for any tile; TalkBack offers the same moves", "Settings → Pages: drag pages into order, choose home, add or remove pages, and switch the dock per page"],
    gallery: [s("/screenshots/themes/neon-grid-list.png", "List page"), s("/screenshots/themes/neon-grid-grid.png", "Grid page"), s("/screenshots/modules/page-neon-grid.png", "Modules page"), s("/screenshots/settings/neon-grid-sheet.png", "This page sheet"), s("/screenshots/s25/my-themes.png", "List page on a Galaxy S25"), s("/screenshots/s25/settings-pages.png", "Pages manager on a Galaxy S25")]
  },
  {
    slug: "moving-between-pages", eyebrow: "MOVING BETWEEN PAGES", title: "Carry apps anywhere, with Undo.", next: true,
    description: "Drag an app out of a folder, hold it at the edge for the next page, or drop it into your favourites.",
    image: "/screenshots/drag/05-flipped-page.png",
    points: ["Drag past a folder's edge to take an app out", "Hold at the left or right edge and the next page slides in", "A line marks the spot in your favourites", "Every move shows Moved with Undo", "Nothing moves while the layout is locked"],
    gallery: [s("/screenshots/drag/02-drag-out.png", "Out of a folder"), s("/screenshots/drag/03-over-empty-cell.png", "Over an empty cell"), s("/screenshots/drag/04-dropped-1.png", "Dropped"), s("/screenshots/drag/05-flipped-page.png", "Hold at the edge"), s("/screenshots/drag/06-dropped-2.png", "On the next page"), s("/screenshots/drag/07-list-marker.png", "Into the favourites"), s("/screenshots/drag/08-dropped-3.png", "Moved, with Undo")]
  },
  {
    slug: "folders", eyebrow: "FOLDERS", title: "Folders with real style.",
    description: "Shape, colour, opacity, outline, effect, preview and how a folder opens, for all folders or one at a time.",
    image: "/screenshots/folders/folder-looks.png",
    points: ["12 shapes, or Match icons", "Swatches, a 32-colour palette or a colour square with hex", "Glow, Scanlines, Shadow or Bevel", "8 previews: grids, Stack, First app, Fan, Line, Ring, Cascade", "Per folder: own look, cover mode, lasting A–Z, hidden label"],
    gallery: [s("/screenshots/folders/folder-looks.png", "Eight folder looks", undefined, true), s("/screenshots/folders/folder-shapes.png", "12 shapes", undefined, true), s("/screenshots/folders/folder-previews.png", "8 previews", undefined, true), s("/screenshots/folders/folder-options.png", "Per-folder options", undefined, true), s("/screenshots/folders/colour-chooser-palette.png", "Palette"), s("/screenshots/folders/colour-chooser-square.png", "Colour square"), s("/screenshots/folders/folder-pack-icon-neon-grid.png", "A folder with its own icon")]
  },
  {
    slug: "app-drawer", eyebrow: "APP DRAWER", title: "Find an app your way.",
    description: "Choose an A–Z list with a wave scroller, an icon grid, or your own Modules directory.",
    image: "/screenshots/m3/neon-grid-drawer.png",
    points: ["Wave scroller on the side you choose", "Grid drawer with 3–7 columns", "Panel at 85 %, more solid when names would be hard to read", "Swipe down on a page to start typing a search"],
    gallery: [s("/screenshots/m3/plain-drawer.png", "Plain"), s("/screenshots/m3/phosphor-drawer.png", "Phosphor"), s("/screenshots/m3/neon-grid-drawer.png", "Neon Grid"), s("/screenshots/m3/beveled-drawer.png", "Beveled"), s("/screenshots/live/s25-neon-grid-drawer-live.png", "On a Galaxy S25")]
  },
  {
    slug: "modules", eyebrow: "MODULES", title: "Your apps, as a directory.",
    description: "Categories with sub-folders, shared between the drawer and the Modules page.",
    image: "/screenshots/m3/neon-grid-modules.png",
    points: ["Sort my apps for me, worked out on the phone", "Other always holds every unplaced app", "Rename, Add sub-folder, Add apps, Move, Delete", "Search covers the whole tree"],
    gallery: [s("/screenshots/modules/first-run-neon-grid.png", "First run"), s("/screenshots/m3/plain-modules.png", "Plain"), s("/screenshots/m3/phosphor-modules.png", "Phosphor"), s("/screenshots/m3/neon-grid-modules.png", "Neon Grid"), s("/screenshots/m3/beveled-modules.png", "Beveled"), s("/screenshots/modules/page-neon-grid.png", "Modules page")]
  },
  {
    slug: "widgets", eyebrow: "ANDROID WIDGETS", title: "Any widget, on any page.", next: true,
    description: "Long-press empty space, Add widget, pick from a list grouped by app with each size in cells.",
    image: "/screenshots/widgets/widgets-grid.png",
    points: ["Grid pages: smallest size in the first free spot, then Resize", "List and Modules pages: a full-width strip with Move up/down", "Backups carry widgets; restored ones say Tap to set up again", "Widgets update only while the home screen is in view"],
    gallery: [s("/screenshots/widgets/widgets-grid.png", "On a Grid page"), s("/screenshots/widgets/widgets-list.png", "In a List page's strip"), s("/screenshots/widgets/widget-picker.png", "The picker"), s("/screenshots/s25/widgets-strip.png", "A strip on a Galaxy S25"), s("/screenshots/s25/list-scroller-under-strip.png", "Letter scroller below the strip")]
  },
  {
    slug: "rewind-widgets", eyebrow: "REWIND WIDGETS", title: "Clocks, a battery, a tape deck and a pager.", next: true,
    description: "Six widgets Rewind draws itself, in the current theme's colours, fonts and panel style.",
    image: "/screenshots/s25/retro-widgets-grid.png",
    points: ["Flip, LCD and analog clocks follow your 12/24-hour setting", "Battery with ten segments and a charging bolt", "Cassette player: title, artist, turning reels, controls", "Pager: newest message per app, with Newer and Older", "No extra app; tape and pager use badge notification access"],
    gallery: [s("/screenshots/s25/retro-widgets-grid.png", "Clocks on a Galaxy S25"), s("/screenshots/s25/retro-widgets-2.png", "Cassette and pager on a Galaxy S25"), s("/screenshots/s25/retro-widgets-strip.png", "Battery in a strip"), s("/screenshots/widgets/retro-widgets-grid-plain.png", "Plain"), s("/screenshots/widgets/retro-widgets-grid-phosphor.png", "Phosphor"), s("/screenshots/widgets/retro-widgets-grid-beveled.png", "Beveled"), s("/screenshots/widgets/retro-widgets-grid-memphis.png", "Memphis"), s("/screenshots/widgets/retro-widgets-grid-y2k-chrome.png", "Y2K Chrome"), s("/screenshots/widgets/retro2-grid-vhs.png", "Tape and pager in VHS"), s("/screenshots/widgets/retro2-list.png", "In a strip"), s("/screenshots/widgets/retro-widget-picker.png", "Picker: clocks"), s("/screenshots/widgets/retro2-picker.png", "Picker: tape and pager")]
  },
  {
    slug: "other-launchers", eyebrow: "ON ANOTHER LAUNCHER", title: "Take the clocks with you.", next: true,
    description: "The flip, LCD and analog clocks and the battery also work on other launchers, in any theme you pick.",
    image: "/screenshots/s25/exports-fossify.png",
    points: ["Choose a theme when you add one; Reconfigure on Android 12+", "The clocks are your phone's own clocks on Rewind's panel", "Battery checks about every 15 minutes without waking the phone", "Edit a theme and the widgets using it redraw", "No new permission"],
    gallery: [s("/screenshots/s25/exports-fossify.png", "On Fossify Home"), s("/screenshots/widgets/export-chooser.png", "Choose a theme"), s("/screenshots/widgets/export-themes.png", "Plain, Phosphor, Beveled, VHS, Y2K Chrome", undefined, true)]
  },
  {
    slug: "my-themes", eyebrow: "MY THEMES", title: "Make a theme of your own.", next: true,
    description: "Duplicate any theme and edit every part of it with a live preview.",
    image: "/screenshots/themes/theme-editor-neon.png",
    points: ["8 colours, fonts, icon frame, tiles, backdrop, panels, motion", "Save stays off while text is hard to read", "Edit, Duplicate, Rename and Delete with Undo; up to 20", "Backups carry your themes"],
    gallery: [s("/screenshots/themes/theme-editor-neon.png", "Editor"), s("/screenshots/themes/theme-editor-phosphor.png", "Editor, Phosphor copy"), s("/screenshots/themes/theme-picker-mine.png", "Picker with My themes")]
  },
  {
    slug: "icons", eyebrow: "ICON SYSTEM", title: "A whole icon system, not one icon theme.",
    description: "85 original glyphs, Retro 80s and 90s pixel packs, system icons, any installed icon pack, or a one-off override.",
    image: "/screenshots/icons/glyph-sheet.png",
    points: ["Glyphs matched to 600+ apps, then by role and category", "Retro 80s: 16×16, 16 colours; Retro 90s: 32×32 with dithering", "Each source previews five of your own apps", "Change icon for one app, from any source; Reset icon"],
    gallery: [s("/screenshots/icons/glyph-sheet.png", "All 85 glyphs", undefined, true), s("/screenshots/icons/retro-packs.png", "Retro 80s and 90s", undefined, true), s("/screenshots/icons/change-icon.png", "Change icon"), s("/screenshots/icons/list-retro90-neon-grid.png", "Retro 90s on a List page"), s("/screenshots/s25/retro80.png", "Retro 80s on a Galaxy S25"), s("/screenshots/s25/retro90.png", "Retro 90s on a Galaxy S25")]
  },
  {
    slug: "badges", eyebrow: "NOTIFICATION BADGES", title: "Make notifications feel intentional.",
    description: "Dots or counts in the theme's style, Heat up, your own colour and shape, or retro LED digits.",
    image: "/screenshots/m3/badges-neon-grid.png",
    points: ["Dot, number, or a dot that grows into a number", "Theme style, Heat up, My colour and shape, or retro", "Bubble, ring, ribbon or under-bar, any corner", "TalkBack reads the count"],
    gallery: [s("/screenshots/m3/badges-plain.png", "Plain", undefined, true), s("/screenshots/m3/badges-phosphor.png", "Phosphor", undefined, true), s("/screenshots/m3/badges-neon-grid.png", "Neon Grid", undefined, true), s("/screenshots/m3/badges-beveled.png", "Beveled", undefined, true)]
  },
  {
    slug: "layout-advanced", eyebrow: "SETTINGS", title: "Every setting, one search away.",
    description: "Sections with live summaries, a search across every setting, Comfort for hands that need more time or room, and a Pages manager.",
    image: "/screenshots/s25/settings-list.png",
    points: ["Home screen, App drawer, Folders, Look & feel, Gestures, Comfort and Badges, each summarising its current values", "Search finds any setting and jumps straight to it", "Desktop grid 3–8 × 3–10 with a live preview; shrinking never removes an app", "Comfort: hold time, wobble allowance, larger touch areas and a Try it pad", "Pages: reorder, set home, add, remove with Undo, and a dock switch per page", "Reset any section, after it shows what will change"],
    gallery: [
      s("/screenshots/s25/settings-list.png", "Settings", "The Settings list on a Galaxy S25"),
      s("/screenshots/s25/settings-home.png", "Home screen", "Home screen settings with the live preview"),
      s("/screenshots/s25/settings-search.png", "Search", "Searching settings for grid"),
      s("/screenshots/s25/settings-comfort.png", "Comfort", "Comfort settings with the Try it pad"),
      s("/screenshots/s25/settings-pages.png", "Pages", "The Pages manager"),
    ]
  },
  {
    slug: "backup", eyebrow: "BACKUP & RESTORE", title: "Your setup is portable.",
    description: "Export to the phone or a file provider, inspect before replacing, and undo the last import.",
    image: "/screenshots/s25/backup.png",
    points: ["Pages, dock, modules, folders, widgets, icons, My themes and settings", "Import preview before anything changes", "Undo keeps the previous setup available", "Damaged or newer backups are refused safely"],
    gallery: [s("/screenshots/s25/backup.png", "Backup & restore on a Galaxy S25")]
  }
];

export type GalleryGroup = { id: string; label: string; shots: Shot[] };

/** The screen gallery on the home page: every screen, grouped. */
export const gallery: GalleryGroup[] = [
  { id: "pages", label: "Pages", shots: featurePages[0].gallery },
  { id: "moving", label: "Moving apps", shots: featurePages[1].gallery },
  { id: "folders", label: "Folders", shots: featurePages[2].gallery },
  { id: "drawer", label: "Drawer", shots: featurePages[3].gallery },
  { id: "modules", label: "Modules", shots: featurePages[4].gallery },
  { id: "widgets", label: "Widgets", shots: [...featurePages[5].gallery, ...featurePages[6].gallery] },
  { id: "launchers", label: "Other launchers", shots: featurePages[7].gallery },
  { id: "themes", label: "Themes", shots: themeList.map((t) => s(t.image, t.name, `${t.name} List page`)) },
  { id: "my-themes", label: "My themes", shots: featurePages[8].gallery },
  { id: "icons", label: "Icons", shots: featurePages[9].gallery },
  { id: "badges", label: "Badges", shots: featurePages[10].gallery },
  { id: "settings", label: "Settings & backup", shots: [...featurePages[11].gallery, ...featurePages[12].gallery] }
];
