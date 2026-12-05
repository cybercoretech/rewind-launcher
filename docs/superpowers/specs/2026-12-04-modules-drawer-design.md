# Modules drawer design

Date: 2026-12-04. Status: approved by the owner ("Looks good, I approve").

## Intent

The owner wants a drawer that works as their own directory of quick-access categories: AI, Music, Video,
Development, GitHub and so on. They saw the Modules page in Opus Launcher on their Galaxy S25 and liked the idea:
a category column hung on a thin tree line, neon icon tiles, a ⋮ menu at the top. Rewind gets its own version,
in its own design, as a third drawer style beside List and Grid.

Tapping a row does its job at once. For an app, that means opening it.

## Goals

- **A third drawer style, "Modules",** under Settings, Drawer style. List and Grid stay exactly as they are.
- **A tree:** categories, each optionally holding sub-folders (one extra level only), holding rows.
- **Three row kinds:**
  - **App** (default): opens the app.
  - **Shortcut:** one of an app's own shortcuts (e.g. Claude's "New chat"), read through `LauncherApps`, which
    Android allows because Rewind is the home app.
  - **Link:** an http(s) URL, opened in the default browser.
  - "Advanced" holds per-row extras and stays out of the way.
- **Rows look like the restyled drawer rows:** icon, a space, then the name in a smaller, lighter type. The icon
  sits in a dark tile with a glowing outline in the pack accent. The artwork stays the app's own; true line icons
  for every app come from an icon pack, which Rewind already supports.
- **The ⋮ menu (top right):**
  - **Add module:** add a row, asking which kind.
  - **Add apps:** tick several apps into a category at once.
  - **Add category.**
  - **Edit categories:** rename, reorder, set an icon, add a sub-folder.
  - **Advanced options:** re-run auto-sort, show or hide Other, expand all or collapse all.
- **Hold menus:**
  - **On a category:** Rename, Change icon, Add sub-folder, Add app, Move up / Move down, Delete. Deleting sends
    its apps back to Other; nothing is lost.
  - **On a sub-folder:** the same, minus Add sub-folder.
  - **On a row:** Rename, Change icon, Move to…, Remove.
- **Change icon:** the app's own icon, one of Rewind's glyphs, or an icon from an installed icon pack.
- **First run asks:** the first time the owner picks Modules, Rewind asks:
  - **"Sort my apps for me":** starter categories from Android's own app category tag
    (`ApplicationInfo.category`: Social, Audio, Video, Image, Productivity, Maps, News, Game, Accessibility),
    read on the phone with no network. Untagged apps go to Other.
  - **"Start empty":** every app starts in Other.
- **Other:** a built-in category at the bottom holding every launchable app not placed anywhere, so the drawer
  always reaches every app. It cannot be deleted or renamed; Advanced options can hide it.
- **Behind the list:** a large faint letter of the open category (a nod to Opus, drawn our way).
- **Search** at the top, as in the other styles. It searches app names and row names across the whole tree.
- **Badges:** app rows show their badge from `LocalBadges`, like every other icon. A collapsed category shows the
  total of its apps, capped at 999 like folders.
- **Accessibility:**
  - TalkBack reads "AI, category, 5 apps, collapsed" and toggles on double-tap.
  - Every hold action is also a custom accessibility action, so nothing needs a long press.
  - Touch targets are at least 48 dp. Expand and collapse animate only when motion is allowed.

## Non-goals

- Widgets inside categories.
- More than one level of sub-folders.
- Syncing or sharing Modules layouts between phones.
- Changing List or Grid.
- New visual effects: these are a separate project, after Modules.

## Anti-goals

- An app the owner can no longer find. Every launchable app is reachable, through its category or Other.
- Losing the owner's layout. A bad entry must not wipe the directory; uninstalls remove rows quietly.
- Copying Opus: no Opus artwork, layout copy or wording. The idea is shared, the design is Rewind's.
- Anything that needs network access or new permissions beyond what a home app already has. The privacy gate
  must stay green.

## Constraints

- **Storage:** Modules lives in `RewindConfig` (`config.json`), saved through `ConfigStore` (atomic write,
  validated on load). This was approach A, chosen by the owner.
- **Model module:** `:core:model` stays a JVM module. The tree model and its operations are pure Kotlin with
  unit tests.
- **Schema:** the config schema gains a `modules` section with defaults, so existing files load unchanged.
- **Validation (new rules in `validationError()`):**
  - no sub-folder inside a sub-folder;
  - names are non-blank and at most 40 characters;
  - links are http or https only;
  - ids are unique;
  - Other is not stored as a category.
- **Uninstalls:** an uninstalled app's rows are dropped by the same clean-up that handles pages and the dock.
  Shortcuts whose app is gone are dropped too.
- **Profiles:** work-profile apps are separate rows, as everywhere else in Rewind (`AppKey` carries the user).
- **CI and privacy:** the CI line, lint-as-errors and `tools/privacy-gate.sh` apply as for every PR.

## Approaches considered

- **A. Store Modules in `config.json` (chosen).** One source of truth, the proven safe-save path and the same
  uninstall clean-up. The cost is a bigger file and new validation rules.
- **B. A separate `modules.json`.** It isolates the directory, but two files must agree through uninstalls,
  resets and restores, and the safe-save code is duplicated. It buys nothing over A.
- **C. Reuse grid folders.** Ruled out: grid folders are flat, tied to a cell, and cannot hold sub-folders,
  shortcuts or links.

## Decided by the owner

- A drawer style, not a home page.
- A tree on the left, with icon-then-name rows.
- The ⋮ menu items and the hold menus (rename, add app, change icon and the rest).
- Tapping an app row opens the app.
- The three row kinds (app, shortcut or link, advanced).
- One extra level of sub-folders.
- The first-run choice between auto-sort and starting empty.
- Storage approach A.

## Delivery order

Each step is its own PR, opened only after the previous one merges. PRs are never stacked.

1. Finish the notification badges PR.
2. **Drawer restyle:** the shared row (icon, space, lighter and smaller name) for List, and a see-through drawer
   so the wallpaper shows a little.
3. **Modules, part 1:**
   - tree model, validation and operations;
   - the drawer style and the first-run question;
   - categories, sub-folders and app rows;
   - the ⋮ and hold menus, Other, search, badges and TalkBack.
4. **Modules, part 2:** shortcut and link rows, Change icon from glyphs and icon packs, Advanced options.

## Left to the builder

- **Exact field names and JSON shape** of the `modules` section, as long as they follow the constraints.
- **Animation timings,** within the existing motion policy.
- **Which starter categories appear,** and in what order, from Android's category tags.
- **The letter watermark:** size and opacity, kept legible under all four packs (checked with the contrast test
  pattern used for badges).
- **Default category icons** from Rewind's glyph set, or new glyphs drawn in the same style.

## Owner calls made by Claude (please check)

- An app may sit in more than one category (it is a directory, like having the same link in two lists). Other
  holds only apps placed nowhere.
- A newly installed app lands in Other, even when the owner chose auto-sort; re-running auto-sort from Advanced
  options places new apps without moving ones the owner already placed.
- Opening a category expands its rows beneath it (a real tree), instead of Opus's sideways row.
- Other always exists. It can be hidden but not deleted.
- Deleting a category sends its apps back to Other.
- Name limit of 40 characters.
- Links are http(s) only.
- Search covers the whole tree.
- A collapsed category shows its apps' badge total.
