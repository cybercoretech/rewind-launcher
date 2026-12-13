export const product = {
  name: "Rewind Launcher",
  headline: "Your home screen. Your era.",
  description:
    "A retro-inspired Android launcher with modern control. Switch the look, shape your pages, organize every app, and make your phone feel like yours.",
  version: "0.1.0",
  releaseTag: "0.1.0",
  minAndroid: "Android 11 / API 30 or newer",
  github: "https://github.com/cybercoretech/rewind-launcher",
  releases: "https://github.com/cybercoretech/rewind-launcher/releases",
  releaseUrl: "https://github.com/cybercoretech/rewind-launcher/releases/tag/0.1.0",
  themes: [
    { name: "Plain", tone: "Quiet baseline", className: "plain" },
    { name: "Phosphor", tone: "Green CRT", className: "phosphor" },
    { name: "Neon Grid", tone: "Synthwave", className: "neon" },
    { name: "Beveled", tone: "90s desktop", className: "beveled" },
    { name: "Memphis", tone: "80s shapes", className: "memphis" },
    { name: "Mall Rat", tone: "90s confetti", className: "mall-rat" },
    { name: "VHS", tone: "Paused tape", className: "vhs" },
    { name: "LCD Pocket", tone: "Handheld LCD", className: "lcd-pocket" },
    { name: "Arcade", tone: "Starfield", className: "arcade" },
    { name: "Y2K Chrome", tone: "Millennium gloss", className: "y2k-chrome" }
  ]
} as const;

export const features = [
  {
    id: "pages",
    eyebrow: "PAGES",
    title: "Build a home screen that fits how you think.",
    body: "Combine List, Grid, and Modules pages instead of choosing one launcher mode forever.",
    icon: "grid",
    image: "/screenshots/live/s25-neon-grid-home-clean.png",
    imageAlt: "Actual Rewind Launcher Neon Grid home screen showing a List page, alphabet rail, and perspective highway.",
    details: "Give each swipe a job. List pages keep favourites close, Grid pages make room for flexible placement, and Modules pages turn categories into a navigable map.",
    points: ["List, Grid, and Modules page types", "Long-press controls stay close to the page", "On-device organization with no account"]
  },
  {
    id: "icons",
    eyebrow: "ICONS",
    title: "Give every app a little personality.",
    body: "Use 85 original glyphs, Retro 80s and 90s packs, installed icon packs, or a one-off custom icon.",
    icon: "themes",
    image: "/screenshots/live/user-ready-08-icons-chooser.png",
    imageAlt: "Live capture of the Rewind Launcher icon chooser.",
    details: "Rewind treats icons like a visual system. Pick a full pack for consistency, use system icons when you need familiarity, or make one app the exception.",
    points: ["85 original Rewind glyphs", "Retro 80s, Retro 90s, Atomic, Camo Dark, and more", "Per-app overrides that persist"]
  },
  {
    id: "control",
    eyebrow: "CONTROL",
    title: "Keep the useful details close.",
    body: "Folders, badges, drawer styles, layout sizing, and local backup keep your setup personal and portable.",
    icon: "backup",
    image: "/screenshots/live/user-ready-05-settings-section-2.png",
    imageAlt: "Live capture of Rewind Launcher settings for backup, motion, fonts, previews, favourites, and grids.",
    details: "Tune the parts other launchers hide. Badge geometry, folder effects, drawer columns, dock apps, and backup behaviour are all deliberate choices.",
    points: ["Badges with counts, shapes, sizes, and corners", "Folders with opacity, effects, and preview modes", "Plain-text local backup with import undo"]
  }
] as const;

export const liveTourCards = [
  {
    id: "themes",
    label: "THEME BUILDER",
    title: "Choose the whole atmosphere.",
    body: "Plain, Phosphor, Neon Grid, and Beveled are visible side by side in the live chooser.",
    image: "/screenshots/live/user-ready-07-theme-chooser.png",
    alt: "Rewind Launcher Theme chooser showing Plain, Phosphor, Neon Grid, and Beveled.",
    accent: "cyan",
    details: "The theme chooser keeps the decision visual: each pack previews its colours, icon language, and overall mood before you commit.",
    gallery: ["/screenshots/live/user-ready-07-theme-chooser.png"]
  },
  {
    id: "icon-packs",
    label: "ICON SYSTEM",
    title: "Switch the language of every app.",
    body: "Move between Rewind, Retro, System, Atomic, Camo Dark, Dominion, and more.",
    image: "/screenshots/live/user-ready-08-icons-chooser.png",
    alt: "Rewind Launcher Icons chooser showing multiple icon packs.",
    accent: "violet",
    details: "The live chooser exposes a broad range of icon directions, from the striped Rewind pack to pixel-era, system, atomic, camouflaged, and Dominion styles.",
    gallery: ["/screenshots/live/user-ready-08-icons-chooser.png"]
  },
  {
    id: "badges",
    label: "BADGES",
    title: "Make notifications feel intentional.",
    body: "Choose how counts appear, then tune the badge shape, size, corner, and visual treatment.",
    image: "/screenshots/live/user-ready-09-badges-top.png",
    alt: "Rewind Launcher Badges settings showing badge previews and display options.",
    accent: "magenta",
    details: "Badges can stay quiet as a dot, communicate a count, or grow with the number. Theme, heat, custom, and retro treatments are followed by bubble, ring, ribbon, and under-bar types.",
    gallery: ["/screenshots/live/user-ready-09-badges-top.png", "/screenshots/live/user-ready-10-badges-bottom.png"]
  },
  {
    id: "folders",
    label: "FOLDERS",
    title: "Design folders down to the last pixel.",
    body: "Shape, colour, opacity, outline, effects, previews, and popup behaviour all stay in your hands.",
    image: "/screenshots/live/user-ready-11-folders-top.png",
    alt: "Rewind Launcher Folders settings showing folder preview, shape, colour, and opacity options.",
    accent: "ochre",
    details: "Folder controls continue well past the preview: choose opacity, outline, glow or scanlines, a 2×2 or 3×3 preview, popup or full screen, and whether the background blurs.",
    gallery: ["/screenshots/live/user-ready-11-folders-top.png", "/screenshots/live/user-ready-12-folders-section-2.png", "/screenshots/live/user-ready-13-folders-section-3.png", "/screenshots/live/user-ready-14-folders-open-as.png"]
  },
  {
    id: "backup",
    label: "BACKUP & RESTORE",
    title: "Keep your setup portable.",
    body: "Export the whole launcher setup, inspect imports before applying them, and undo the last import.",
    image: "/screenshots/live/user-ready-15-backup-restore.png",
    alt: "Rewind Launcher Backup and restore page describing export, import, and undo.",
    accent: "cyan",
    details: "A backup contains pages, dock, Modules, folders, icons, and settings. Rewind never uploads it; you choose the phone or file provider destination.",
    gallery: ["/screenshots/live/user-ready-15-backup-restore.png"]
  },
  {
    id: "rewind-widgets",
    label: "REWIND WIDGETS",
    title: "Clocks, a battery, a tape deck and a pager that wear your theme.",
    body: "A flip clock, an LCD clock, an analog clock, a battery, a cassette player and a pager, drawn by Rewind in the colours of whatever theme you run.",
    image: "/screenshots/s25/retro-widgets-grid.png",
    alt: "Rewind Launcher Grid page on a phone with a flip clock, an analog clock and an LCD clock.",
    accent: "ochre",
    details: "They come first in Add widget, need no extra app, follow your 12/24-hour setting, and only update while their page is in sight. Tap a clock for your alarms or the battery for battery usage. The cassette player controls whatever is playing and the pager shows your latest messages, through the notification access Rewind already uses for badges; hidden and Private Space apps stay out of it. On another launcher, the clocks and battery are there too, in the theme you pick.",
    gallery: ["/screenshots/s25/retro-widgets-grid.png", "/screenshots/s25/retro-widgets-2.png", "/screenshots/s25/retro-widget-picker.png"]
  },
  {
    id: "add-apps",
    label: "ADD APPS",
    title: "Build pages from a focused picker.",
    body: "Filter installed apps, select exactly what belongs on a page, and add them without leaving Rewind.",
    image: "/screenshots/live/user-ready-16-add-app.png",
    alt: "Rewind Launcher Add apps picker with a filter field and selectable installed apps.",
    accent: "violet",
    details: "The Add apps panel turns page building into a simple selection pass with filtering, visible themed icons, checkboxes, and a count-aware Add action.",
    gallery: ["/screenshots/live/user-ready-16-add-app.png"]
  },
  {
    id: "add-folders",
    label: "ADD FOLDERS",
    title: "Name the next space in seconds.",
    body: "Create a folder with a clear title, then shape it later with the folder controls.",
    image: "/screenshots/live/user-ready-17-add-folder.png",
    alt: "Rewind Launcher New folder dialog with a name field and save action.",
    accent: "magenta",
    details: "The New folder dialog keeps creation lightweight: name it, save it, then use the full folder settings when you are ready to tune its look.",
    gallery: ["/screenshots/live/user-ready-17-add-folder.png"]
  }
] as const;
