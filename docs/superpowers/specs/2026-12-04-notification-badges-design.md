# Notification badges: design

Date: 2026-12-04. Status: approved in conversation (owner: "Looks perfect, start on it"), doc awaiting owner review.

## Intent

The owner wants app icons to show how many notifications are waiting, with full control over how the badge looks: three sizes, any of the four corners, and every style idea from mockup `badges-v1` (B1, B2, D1–D3, C1–C3). Badges should feel like part of the theme pack, as everything else in Rewind does.

## Goals

- Badges on every app icon Rewind draws: the dock, the Grid page, folder tiles (the folder's total) and folder sheets. Drawer icons arrive in the drawer change that follows; that change will reuse the same badge.
- On List rows, which have no icons, a badge after the app name.
- Settings, combined freely:
  - **Show badges:** on or off.
  - **What it shows:** dot, number, or *grows with count* (D1: a dot for 1, a number from 2, `99+` above 99).
  - **Look:** *follow the theme pack* (D2), *heat up* (D3), *my colour and shape* (C1: six colours; circle, rounded square, hexagon, diamond) or *retro* (C2: LED digits, `[7]` terminal bracket, 8-bit pixel chip).
  - **Type:** bubble, ring, ribbon or under-bar (C3).
  - **Size:** small, medium, large.
  - **Corner:** top left, top right, bottom left, bottom right. Shown only for bubble and ribbon.
  - A live preview in settings: one dock icon at 1, 7 and 128 waiting.
- Defaults: grows with count, follow the pack, bubble, medium, top right, on.

## Non-goals

- No badge for apps whose badges are off in Android settings: the existing `canShowBadge` filter stays.
- No count for ongoing notifications (music, navigation, downloads) or group summaries: the existing filter stays.
- No badges without notification access. Badges simply don't appear; no new prompt.
- No new theme-pack schema fields. D2 derives its look from data packs already have.
- No new bundled fonts.

## Anti-goals

- Badges must not slow paging: they draw only when the count changes, with no per-frame work. D3's pulse runs only at the hot level, and never under reduced motion.
- A badge must never cover the whole icon or hide the app's identity at the large size.
- No notification content in badges or settings: counts only.

## Constraints

- Notification data stays in memory, as today (`NotificationPreviews`); nothing is persisted or sent.
- Settings persist in `RewindConfig` (`config.json`). New fields have defaults so older files decode unchanged. `RewindJson` has `ignoreUnknownKeys = false`, so the new block is a nested object with every field defaulted.
- `RewindConfig.validationError()` rejects a custom colour that is not `#rrggbb`.
- Screen readers: an icon with a badge reads as "<app>, <n> notifications" ("<app>, new notifications" for a dot).
- Text contrast on every look meets 4.5:1 against the badge fill (checked in tests like the existing `ContrastTest`).

## The count

`badgeCount(app) = Σ max(notification.number, 1)` over the app's eligible notifications (same filter as previews). An app that reports a number (Messages: "3 new messages") gets that number. Other apps count one per notification. The existing `NotificationPreview.count` stays, because the List page's `+N` line uses it. A new `badgeCount` field sits beside it, and `PreviewSource` gains `number`.

## Approaches considered

1. **One shared badge, drawn in the shared icon composable, with settings from a composition local (chosen).** `AppIcon` gains `badgeCount: Int = 0`. The badge style (settings plus the active pack) comes from a `LocalBadgeStyle` provided once at the home root. Every icon gets badges with one change, existing callers compile unchanged, and the settings preview uses the very same composable.
2. **Each surface draws its own badge.** Dock, grid and folders would each draw one. That gives more control per surface but three copies of the size, corner and look logic that would drift apart. Rejected.
3. **Bake the badge into the icon bitmap in `IconLoader`.** Cheap to draw, but every count change would reload icons and invalidate the icon cache, and it fights the pack frames. Rejected.

## Design

### Model (`:core:model`)

`RewindConfig.badges: BadgeSettings = BadgeSettings()`:

| Field | Type | Default |
|---|---|---|
| `enabled` | Boolean | true |
| `content` | `BadgeContent` DOT, NUMBER, GROWS | GROWS |
| `look` | `BadgeLook` PACK, HEAT, CUSTOM, RETRO | PACK |
| `customColor` | `#rrggbb` String | `#ff4fb8` |
| `customShape` | `BadgeShape` CIRCLE, SQUARE, HEXAGON, DIAMOND | CIRCLE |
| `retro` | `RetroLook` LED, BRACKET, PIXEL | LED |
| `type` | `BadgeType` BUBBLE, RING, RIBBON, UNDERBAR | BUBBLE |
| `size` | `BadgeSize` SMALL, MEDIUM, LARGE | MEDIUM |
| `corner` | `Corner` TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT | TOP_RIGHT |

Each enum uses `@SerialName` in kebab case, like the existing enums. Pure helpers, unit-tested in `:core:model`:

- `badgeText(count, content): String?`: null means draw a dot. DOT gives null. NUMBER gives the count, capped at `99+`. GROWS gives null for 1 and the number from 2. A count of 0 never reaches the badge.
- `heatLevel(count): Int`: 1 for 1–9, 2 for 10–49, 3 for 50 and above.

### Pack look (D2)

Derived from the active pack, with no schema change:

| Pack data | Badge |
|---|---|
| `surface.effect == SCANLINES` | Terminal box: dark fill, accent text and 1 dp accent border, mono body font, square corners (Phosphor) |
| `surface.panel == BEVEL` | Bevel chip: panel grey, black text, raised light/dark edges, square (Beveled) |
| `surface.panel == GLOW` or `effect == HORIZON_GRID` | Neon pill: dark fill, light text, accentAlt border with a soft glow (Neon Grid) |
| otherwise | Solid red pill, white text (Plain) |

Rules are checked top to bottom, so a third-party pack gets a sensible look too.

### Drawing (`:feature:theme` or `:feature:pages`)

- `Badge(count: Int, style: BadgeStyle, modifier)` draws one badge. `BadgedIcon` wraps `AppImage` and places the badge by type and corner. Bubble and ribbon follow the corner. Ring surrounds the tile with the count centred under it. Under-bar sits below the tile.
- Sizes are a fraction of the icon size, so the dock and grid scale together. The plan fixes the exact fractions after a check on the phone.
- **LED digits and 8-bit digits are drawn in code:** a 7-segment path, and a 3×5 pixel bitmap font for 0–9 and `+`. That needs no new fonts, stays sharp, and is original. The `[7]` bracket uses the pack's mono font.
- **Heat colours:** level 1 blue `#3b82f6`, level 2 violet `#a855f7`, level 3 hot pink `#ff3d7f` with a 1.6 s glow pulse. There's no pulse under reduced motion or Android's remove-animations setting.
- **The six custom colours** from the mockup: `#ff4fb8`, `#5ee0ff`, `#39ff6a`, `#ffcc00`, `#ff3b30`, `#ffffff`. The text colour is chosen for contrast: black on light fills, white on dark.

### Wiring

- `PreviewListenerService` fills `PreviewSource.number`, and `NotificationPreviews.recompute` computes `badgeCount`.
- `MainActivity` already collects `previews` and passes them into `HomeScreen`. From there:
  - `HomeScreen` provides `LocalBadgeStyle` from `config.badges` and the active pack.
  - `Dock` and `GridPage` look up each app's `badgeCount`; folder tiles get the sum of their apps.
  - `FolderSheet` badges each app.
- `ListPage`'s `FavouriteRow` shows the list form after the name: a dot for DOT, or for GROWS at 1, otherwise a count chip. It uses the same look colours.
- When badges are off, `badgeCount` is passed as 0 everywhere and nothing draws.

### Settings

A **Badges** row in `SettingsScreen` opens a `BadgeSettingsScreen`, laid out like the existing icon chooser: the sections listed under Goals, each a single-choice group, plus the live preview at the top. The custom colour and shape rows show only for *my colour and shape*. The retro choices show only for *retro*. The corner row shows only for bubble and ribbon.

## Testing

- `:core:model`: `badgeText`, `heatLevel`, config round-trip with and without the `badges` block, and validation of a bad colour.
- `:core:apps`: `recompute` computes `badgeCount` from `number`, the filter still applies, and `count` is unchanged.
- `:feature:*` (Robolectric):
  - a badge appears on the dock, the grid and folder tiles (folder = sum);
  - none when off or at 0;
  - the corner moves the badge (bounds check);
  - GROWS shows a dot at 1 and text at 2;
  - `99+`;
  - the screen-reader text;
  - the pack looks per pack;
  - contrast of every look.
- Roborazzi goldens: the settings preview under each pack, and the dock with badges.
- `app`: the settings screen saves each choice to config, and conditional rows show and hide.
- Device: check readability of each size on the S25 Ultra. This goes into `docs/device-checks.md`.

## Left to the builder

- The exact size fractions and offsets, within "never covers the icon".
- Hexagon and diamond geometry.
- The order of the settings sections.
- File placement inside `:feature:theme` (looks) and `:feature:pages` (placement).
