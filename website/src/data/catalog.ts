export const themes = [
  {
    slug: "plain",
    name: "Plain",
    tone: "The clean baseline",
    description: "Dark surfaces, system typography, soft shadows, and no visual noise between you and your apps.",
    image: "/screenshots/m2/plain-list.png",
    accent: "#b8a9ce"
  },
  {
    slug: "phosphor",
    name: "Phosphor",
    tone: "Terminal green",
    description: "A restrained CRT look with scanlines, glow, terminal typography, and LED-style page indicators.",
    image: "/screenshots/m2/phosphor-list.png",
    accent: "#5dff9d"
  },
  {
    slug: "neon-grid",
    name: "Neon Grid",
    tone: "Synthwave",
    description: "Violet glow, gradient glyphs, and a perspective horizon for the full retro-futurist experience.",
    image: "/screenshots/m2/neon-grid-list.png",
    accent: "#ff2bd6"
  },
  {
    slug: "beveled",
    name: "Beveled",
    tone: "90s desktop",
    description: "Teal backdrops, raised grey panels, navy title bars, and a little pixel-era ceremony.",
    image: "/screenshots/m2/beveled-list.png",
    accent: "#d7dce5"
  },
  {
    slug: "memphis",
    name: "Memphis",
    tone: "80s shapes",
    description: "Squiggles, triangles, dots and half rings in yellow, pink and cyan, with cream panels and round tiles.",
    image: "/screenshots/s25/memphis.png",
    accent: "#ffd23f"
  },
  {
    slug: "mall-rat",
    name: "Mall Rat",
    tone: "90s confetti",
    description: "Food-court confetti on deep purple, teal glowing panels and pixel-type headings.",
    image: "/screenshots/s25/mall-rat.png",
    accent: "#3ef0d0"
  },
  {
    slug: "vhs",
    name: "VHS",
    tone: "Paused tape",
    description: "Red and cyan tracking bands with a colour fringe, a little noise, and a tape-counter page indicator.",
    image: "/screenshots/s25/vhs.png",
    accent: "#3ee6ff"
  },
  {
    slug: "lcd-pocket",
    name: "LCD Pocket",
    tone: "Handheld LCD",
    description: "Olive and lime with a fine pixel grid over everything, square tiles and LED page bars.",
    image: "/screenshots/s25/lcd-pocket.png",
    accent: "#b5e04a"
  },
  {
    slug: "arcade",
    name: "Arcade",
    tone: "Starfield",
    description: "Pixel stars and sparkles in yellow, magenta and cyan on deep navy, with round button tiles.",
    image: "/screenshots/s25/arcade.png",
    accent: "#ffe14d"
  },
  {
    slug: "y2k-chrome",
    name: "Y2K Chrome",
    tone: "Millennium gloss",
    description: "Glossy bubbles and sparkles in ice blue, lilac and chrome grey, with dark tiles in a silver rim.",
    image: "/screenshots/s25/y2k-chrome.png",
    accent: "#7fe3ff"
  }
] as const;

export const featurePages = [
  {
    slug: "pages",
    eyebrow: "HOME PAGES",
    title: "The home screen is not one layout.",
    description: "Mix List, Grid, and Modules pages so every swipe has a job.",
    image: "/screenshots/live/s25-neon-grid-home-live.png",
    points: ["List for one-handed favourites", "Grid for flexible placement", "Modules for categories and sub-folders"]
  },
  {
    slug: "app-drawer",
    eyebrow: "APP DRAWER",
    title: "Find an app your way.",
    description: "Choose an A–Z list, icon grid, or your own Modules directory. Search stays close.",
    image: "/screenshots/live/s25-neon-grid-drawer-live.png",
    points: ["Wave scroller for fast A–Z movement", "Grid drawer with configurable columns", "On-device categorization with an Other bucket"]
  },
  {
    slug: "icons",
    eyebrow: "ICON SYSTEM",
    title: "A whole icon system, not one icon theme.",
    description: "Start with 85 original glyphs, then switch to retro packs, system icons, or a one-off override.",
    image: "/screenshots/icons/glyph-sheet.png",
    points: ["Original Rewind glyph archive", "Retro 80s and Retro 90s packs", "Per-app icon changes that persist across sources"]
  },
  {
    slug: "customization",
    eyebrow: "CUSTOMIZATION",
    title: "Make the details yours.",
    description: "Folders, badges, grid sizing, dock controls, labels, outlines, effects, and cover mode.",
    image: "/screenshots/folders/folder-looks.png",
    points: ["Eight folder looks with per-folder options", "Notification dots, counts, and retro styles", "Grid sizes from 3×3 through 8×10"]
  },
  {
    slug: "backup",
    eyebrow: "BACKUP & RESTORE",
    title: "Your setup is portable.",
    description: "Export to the phone or a file provider, inspect before replacing, and undo the last import.",
    image: "/screenshots/s25/backup.png",
    points: ["Plain-text backup with a clear privacy warning", "Import preview before anything changes", "Undo keeps the previous setup available"]
  }
] as const;
