export const product = {
  name: "Rewind Launcher",
  headline: "Your home screen. Your era.",
  description:
    "A retro-inspired Android launcher with modern control. Switch the look, shape your pages, add widgets drawn in your theme, organize every app, and make your phone feel like yours.",
  version: "0.3.0",
  releaseTag: "0.3.0",
  releaseDate: "16 December 2026",
  minAndroid: "Android 11 / API 30 or newer",
  github: "https://github.com/cybercoretech/rewind-launcher",
  releases: "https://github.com/cybercoretech/rewind-launcher/releases",
  releaseUrl: "https://github.com/cybercoretech/rewind-launcher/releases/tag/0.3.0",
  latestUrl: "https://github.com/cybercoretech/rewind-launcher/releases/latest",
  changelog: "https://github.com/cybercoretech/rewind-launcher/blob/main/CHANGELOG.md",
  privacy: "https://github.com/cybercoretech/rewind-launcher/blob/main/PRIVACY.md",
  fdroidRepo: "https://cybercoretech.github.io/fdroid/repo",
  fdroidFingerprint: "DE3718769E4C4BE6E26344C7031B88FA9671AF25EA957981552EC420E34FF3C3",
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

/** Shown on everything 0.2.0 added. */
export const nextRelease = "NEW IN 0.2.0";

export const features = [
  {
    id: "pages",
    eyebrow: "PAGES",
    title: "Build a home screen that fits how you think.",
    body: "Mix List, Grid and Modules pages, then drag apps and folders between them.",
    icon: "grid",
    image: "/screenshots/themes/neon-grid-list.png",
    imageAlt: "Rewind List page in Neon Grid with a big clock, favourites and a letter scroller.",
    details: "Give each swipe a job. List pages keep a big clock and your favourites close, Grid pages place apps, folders and widgets freely, and the Modules page turns your categories into a map. Hold an app at the screen edge to carry it to the next page; every move offers Undo.",
    points: ["List, Grid and Modules page types", "Drag apps and folders between pages, with Undo", "This page sheet: add apps, folders, widgets and pages"],
    href: "/features/pages/"
  },
  {
    id: "widgets",
    eyebrow: "WIDGETS",
    title: "Widgets that wear your theme.",
    body: "Any Android widget on any page, plus six widgets Rewind draws itself.",
    icon: "gallery",
    image: "/screenshots/s25/retro-widgets-grid.png",
    imageAlt: "Grid page with Rewind's flip clock, analog clock and LCD clock.",
    details: "Flip, LCD and analog clocks, a battery, a cassette player for whatever is playing and a pager for your latest messages, all in the current theme's colours and fonts. The clocks and battery also work on other launchers.",
    points: ["Android widgets on Grid, List and Modules pages", "Six Rewind widgets in your theme", "Clocks and battery on other launchers too"],
    href: "/features/rewind-widgets/",
    next: true
  },
  {
    id: "themes",
    eyebrow: "THEMES",
    title: "Ten eras, and your own.",
    body: "Each theme changes colours, fonts, panels, page dots, backdrop and icon frames together.",
    icon: "themes",
    image: "/screenshots/s25/vhs.png",
    imageAlt: "Rewind VHS theme on a Galaxy S25 with red and cyan tracking bands.",
    details: "Plain, Phosphor, Neon Grid, Beveled, Memphis, Mall Rat, VHS, LCD Pocket, Arcade and Y2K Chrome. Duplicate any of them in My themes and tune every part with a live preview; Rewind won't save a theme whose text is hard to read.",
    points: ["Ten built-in themes", "My themes: up to 20 of your own", "Drawn backdrops that keep names readable"],
    href: "/themes/"
  },
  {
    id: "icons",
    eyebrow: "ICONS",
    title: "Give every app a little personality.",
    body: "85 original glyphs, Retro 80s and 90s pixel packs, your system icons, any installed icon pack, or one custom icon.",
    icon: "features",
    image: "/screenshots/icons/change-icon.png",
    imageAlt: "The Change icon picker showing Rewind's glyphs grouped under headings.",
    details: "Rewind treats icons like a visual system. Its 85 glyphs are matched to 600+ apps and tinted by the theme; the retro packs redraw them as 16×16 and 32×32 pixel art. Change icon gives one app its own icon from any source, and it outlasts a change of pack.",
    points: ["85 original Rewind glyphs", "Retro 80s and Retro 90s pixel packs", "Per-app custom icons that persist"],
    href: "/features/icons/"
  },
  {
    id: "folders",
    eyebrow: "FOLDERS",
    title: "Folders with real style.",
    body: "12 shapes, 8 previews, colours, outlines and effects, set for all folders or one at a time.",
    icon: "folder",
    image: "/screenshots/folders/folder-shapes.png",
    imageAlt: "All twelve folder shapes with a glow, on a Neon Grid page.",
    details: "Pick a shape (or match your icons), a colour from swatches or a full palette, opacity, outline and Glow, Scanlines, Shadow or Bevel. Per-folder options add cover mode, lasting A–Z sorting and a hidden label.",
    points: ["12 shapes and 8 previews", "Per-folder look, cover mode and A–Z", "Popup or full screen, with blur on Android 12+"],
    href: "/features/folders/"
  },
  {
    id: "control",
    eyebrow: "CONTROL",
    title: "Keep the useful details close.",
    body: "A searchable Settings, Comfort for your hands, a Pages manager, badges and local backup.",
    icon: "backup",
    image: "/screenshots/s25/settings-list.png",
    imageAlt: "The Settings list on a Galaxy S25: Home screen, App drawer, Folders, Look & feel, Gestures, Comfort and Notification badges, each with a summary.",
    details: "Settings is a list of sections, each with a one-line summary of what it is set to, and a search that finds any setting. Comfort lets you choose how long a hold takes, how much a held finger may wobble and how big buttons are; the Pages manager reorders your pages and sets each page's dock. Notification badges follow your theme, and a backup of your whole setup never leaves the phone unless you send it.",
    points: ["Search every setting; reset any section", "Comfort: hold time, wobble, larger touch areas", "Pages manager, badges, and a plain-text backup with Undo"],
    href: "/features/layout-advanced/"
  }
] as const;

export const rewindWidgets = [
  { name: "Flip clock", glyph: "12:00", body: "Hour and minute cards that fold over when the time changes (no fold with reduced motion)." },
  { name: "LCD clock", glyph: "88:88", body: "Seven-segment digits with faint unlit segments and a soft glow on dark themes." },
  { name: "Analog clock", glyph: "◷", body: "A round dial with twelve ticks." },
  { name: "Battery", glyph: "▮▮▮▯", body: "Ten segments filled to the level, the second accent at 15 % or less, and a bolt while charging." },
  { name: "Cassette player", glyph: "◉ ◉", body: "Whatever is playing, as a tape: title and artist on the label, turning reels, and previous, play/pause and next." },
  { name: "Pager", glyph: "1/3", body: "The newest message from each app, with Newer and Older. Hidden and Private Space apps never show." }
] as const;
