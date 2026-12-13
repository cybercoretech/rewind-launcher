# Retro widgets, batch 1: three clocks and Battery

Date: 2026-12-12. This is widgets part 2, piece 1 of 3. The owner picked Rewind's own retro widgets first; the widget board page and the Glance exports come later.

The widget list comes from the approved product spec (§7). The owner approved two calls on 2026-12-12:
- **Order:** batch 1 is the three clocks and Battery; batch 2 is Cassette and Pager.
- **Model:** option 1, a Rewind widget is an ordinary widget entry with a `rewind:` provider name.

## Intent

The owner wants widgets on Rewind's pages that are drawn by Rewind itself in the active theme's colours, fonts and glow. They should feel like part of the retro machine, not a third-party box. This batch adds four:
- **Flip clock:** hours and minutes on split flaps that flip when the time changes.
- **LCD clock:** seven-segment digits with a glow, like a VFD or LCD alarm clock.
- **Analog clock:** a wall clock with hour and minute hands.
- **Battery:** a pixel battery whose segments fill with the charge level, plus the percentage and a charging bolt.

## Goals

- **Where they go:** pick any of the four from **Add widget**, under a **Rewind** group shown first in the picker. They can go on Grid pages and in the List and Modules strip, exactly where Android widgets can.
- **Move, resize and remove** work as they do for Android widgets, with the same menus and gestures. Grid ↔ List conversion and backups keep them.
- **Theme:** every widget is drawn from the current theme's tokens: surface, surface text, accent, second accent, glow, display font, panel style and reduced motion. Changing the theme restyles them at once.
- **Time follows the phone:** 12 or 24 hours as the phone is set, and the local time zone, including when either changes.
- **Taps:**
  - A clock opens the phone's clock app (alarms). If none answers, nothing happens.
  - Battery opens the phone's battery usage screen. If that is missing, it opens battery settings.
- **TalkBack:** each widget reads its value, such as "10:42 PM" or "Battery 76 %, charging".

## Non-goals (this batch)

- Cassette and Pager (batch 2), the widget board page, Glance exports, and widget stacks.
- Seconds on any clock, alarms, world clocks, per-widget settings, and an "AA cells" battery look. The battery has one look in this batch.
- Dragging a widget to another page. As in part 1, you add it again there.

## Anti-goals

- A new permission, a new dependency, or a new Gradle module.
- **Work while out of sight:** a widget on a page you can't see, or while Rewind is in the background, must not tick, animate or listen for the battery.
- **Breaking older builds:** an older Rewind opening a config or backup with these widgets must still load the whole layout.
- **Unreadable widgets:** text or segments that fall below 4.5:1 for text or 3:1 for graphics against the widget's own background, in any built-in theme.

## Constraints

- Kotlin and Compose, in the existing modules. Model in `:core:model`, drawing in `:feature:pages` (`pages/widgets/retro/`), and the picker and intents in `:app`.
- The config schema stays at its version, and existing configs load and save byte for byte.
- Robolectric NATIVE pixel tests and Roborazzi goldens, as for the themes.

## Approaches

1. **(Chosen by the owner) A `rewind:` provider name on the existing `WidgetRef`.**
   - A Rewind widget is `WidgetRef(appWidgetId = <unique id ≤ -2>, provider = "rewind:<kind>", userSerial = 0)`.
   - All of part 1's placement, strip, resize, move, conversion and backup code carries over.
   - An older build sees an unknown provider whose host id it doesn't have, and shows **Widget unavailable** with **Remove**.
   - Cost: the Android-widget paths (ids, cleanup, binding, restore, validation) must skip these refs.
2. **A separate item type.** This duplicates every operation, and an older build would fail to decode the unknown type and lose the whole layout. Rejected.
3. **Real Android widgets inside Rewind (Glance).** RemoteViews limits mean no smooth flips, no theme fonts or effects, minute-only updates, and a bind dialog to add Rewind's own widget. Rejected for Rewind's pages; Glance comes later as the export path.

## Design

### Model (`:core:model`)

- **New values:**
  - **Ids:** every Rewind widget gets its own id at or below -2. A new one takes one less than the lowest built-in id in the config, or -2 if there is none. Android never hands out negative ids, so they can't clash with real widgets.
  - `fun WidgetRef.isBuiltin(): Boolean` is true when `provider` starts with `rewind:`. This holds whatever the kind.
  - `enum class RetroWidget(val id: String)`: FLIP_CLOCK `flip-clock`, LCD_CLOCK `lcd-clock`, ANALOG_CLOCK `analog-clock`, BATTERY `battery`.
  - `val WidgetRef.builtin: RetroWidget?`: the kind when `provider` is `rewind:<id>` for a known id, otherwise null.
  - `fun RewindConfig.newBuiltinRef(kind: RetroWidget): WidgetRef`.
- **Android-widget paths skip built-ins:**
  - `allWidgetIds()` leaves them out, so orphan cleanup never sees a negative id.
  - `forgetWidgetIds()` (restore) keeps them as they are, so they never show "Tap to set up again".
  - Validation still checks that ids are unique; unique negative ids pass it.
  - `rebindWidget` is never called for them.
- **An unknown `rewind:` kind** (from a newer build) is kept in the file untouched and drawn as **Widget unavailable** with **Remove**.
- **Default sizes** (cells on the grid; the strip height is in half-cells):

  | Widget | Grid size | Strip height |
  |---|---|---|
  | Flip clock | 4 × 2 | 4 |
  | LCD clock | 4 × 1 | 2 |
  | Analog clock | 2 × 2 | 4 |
  | Battery | 2 × 1 | 2 |

  - **Fitting the page (my call, after the builder check):** the default size shrinks to fit, since each widget scales its content.
    - On the grid: width up to the page's columns, height up to its rows.
    - In the strip: height up to the free strip room.
  - Placement then uses the existing first-free-spot and strip-append ops. "No room for that widget on this page" is shown only when even the shrunk size can't be placed.
  - This is a new placement path for built-ins, alongside `placeWidget`, which expects an Android `ProviderEntry`.

### Drawing (`:feature:pages`, `pages/widgets/retro/`)

- **Routing:** `WidgetFrame` sends a built-in ref to `RetroWidgetView(kind, visible, modifier)` and an unknown `rewind:` ref to the unavailable notice. Android widgets are unchanged.
- **Panel:** every widget sits in the theme's panel look, the same panel the picker uses (flat, glow or bevel from the pack). Text uses `surfaceText` on `surface`.
- **Colour fallback (my call, after the builder check):**
  - Packs only promise `surfaceText` on `surface`, and some theme colours vanish on their own panel: Y2K Chrome's accent is 1.03:1 on `surface`, Memphis's 1.31:1, Beveled's 1.69:1.
  - So every widget colour goes through one rule, `widgetInk(token)`: use the token if it reaches 3:1 on `surface`, otherwise use `surfaceText`.
  - Theme packs are not changed. Unlit LCD "ghost" segments are decorative and exempt from the 3:1 rule; they only hint at the digit shapes.
- **Fitting the size:** each widget scales its content to fit the size it's given. Content is centred, keeps its aspect ratio, and never overflows.
- **Flip clock:**
  - Two flap cards (HH and MM) in the display font.
  - The cards are filled with `background` and the digits drawn in `text`. Packs already check `text` on `background`, and the cards stand out from the `surface` panel. The split line is drawn in the panel's `surface`. (My call: `surface`-on-`surface` cards had no visible edge in 7 of 9 themes.)
  - When a value changes, the top half folds down over 300 ms. With reduced motion it changes in place.
  - 12-hour time shows a small AM/PM.
- **LCD clock:**
  - Seven-segment digits drawn on a Canvas. Lit segments are in `accent` with a soft glow in `glow`; unlit ones are faint "ghost" segments at 12 % so the digits read as an LCD.
  - The colon is two blocks. AM/PM shows as small text.
- **Analog clock:**
  - Dial in `surface`, rim in `accent`, and 12 hour ticks (the 12, 3, 6 and 9 longer).
  - Hour and minute hands in `surfaceText`, and a centre cap in `accentAlt`. No numerals.
- **Battery:**
  - A pixel battery body with 10 segments, filled to the level rounded up (1 % lights one).
  - Fill colours: `accent`; `accentAlt` at 15 % or below; `glow` while charging, with a bolt.
  - The percentage is shown beside or under the battery in the display font, whichever fits.
- **Time source:**
  - One ticker per visible clock widget. It wakes at the next minute boundary and is cancelled when the widget is not visible.
  - It also listens for `TIME_SET`, `TIMEZONE_CHANGED` and the 12/24-hour setting, but only while visible.
  - A clock that comes back into view reads the current time at once.
- **Battery source:**
  - Reads the sticky `ACTION_BATTERY_CHANGED` while visible: once on show, then on change. The receiver is registered only while visible.
  - It needs no permission.
- **Visibility:** the existing `visible` flag (page in sight and Rewind started) gates every ticker, receiver and animation.

### Picker and taps (`:app`)

- **Picker:** `WidgetPickerSheet` gets a **Rewind** group first, listing the four by name with their cell size and a live preview drawn by the widget itself at preview size.
  - Picking one places it straight away, with no bind flow.
  - The Rewind group always shows, even when the phone has no other widgets. The "No widgets" text then never appears.
- **Taps:**
  - Clocks: `AlarmClock.ACTION_SHOW_ALARMS`.
  - Battery: `Intent.ACTION_POWER_USAGE_SUMMARY`, falling back to `Settings.ACTION_BATTERY_SAVER_SETTINGS`.
  - Each is started with `runCatching`, so a missing activity does nothing.
- **Long-press** stays the caller's (grid edit, strip menu), as part 1 does for every widget.

### Older builds

An older Rewind reading `{"appWidgetId": -3, "provider": "rewind:flip-clock", "userSerial": 0}` already decodes it, since the shape is unchanged.
- Its frame finds no provider for that host id and shows **Widget unavailable** with **Remove**.
- Its validation sees a non-blank provider and an id that isn't -1, so it counts as a bound id. The ids are unique, so the "id used twice" check passes. This matters: an older build that fails validation rejects the whole layout on load (`ConfigStore.load`).
- Its orphan cleanup only deletes host ids that aren't in the config, so it never touches these.
- Restoring a newer backup on an older build turns them into "Tap to set up again". Binding then fails on the unknown provider and gives the id back. That's an acceptable edge on a downgrade.

## Testing

- **Model:**
  - Built-in refs round-trip.
  - `allWidgetIds` and `forgetWidgetIds` skip them.
  - Two built-ins get different ids and pass validation, including validation written the way older builds do it (bound ids must be unique).
  - An unknown `rewind:` kind is kept as it is.
  - Default sizes are placed on a grid and in the strip, and shrunk on a 3-column page and a 3-row config.
- **Drawing:**
  - `widgetInk` keeps a token that reaches 3:1 on `surface` and falls back to `surfaceText` otherwise, tested against every built-in pack.
  - Pixel tests per widget in every built-in theme: the drawn value is present, and text and graphics contrast hold against the widget's own background (ghost segments excluded).
  - The flip clock changes in place with reduced motion.
  - The battery fill matches the level, including the low and charging colours.
  - Off screen there is no ticker and no receiver (checked through a fake clock and battery source).
- **App:**
  - The picker shows the Rewind group first and places a widget with no bind call.
  - Taps send the expected intents.
  - Goldens of the four widgets on a Grid page and in a strip for each built-in theme, copied to `docs/screenshots/widgets/`.
- **Device:** S25 check over adb with a config backup and restore. Screenshots of the widgets on a page; paging gfxinfo with four widgets on screen against the same page without them.

## Left to the builder

- Exact proportions inside each widget, the glow radius, and the flap fold easing.
- The order of widgets inside the Rewind group: Flip, LCD, Analog, Battery.
