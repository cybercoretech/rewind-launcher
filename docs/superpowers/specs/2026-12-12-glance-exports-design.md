# Rewind widgets on other launchers (Glance exports)

Date: 2026-12-12. Widgets part 2, piece 3. Pieces 1 and 2 (Rewind-drawn clocks, battery, Cassette, Pager) are merged (#53, #55); the widget board page was dropped (#56).

## Why

Rewind is on F-Droid. Some people who install it keep their own launcher; they should still be able to put Rewind's retro widgets on their home screen, in a Rewind theme of their choosing, without switching launchers and without setting anything up inside Rewind (owner, 2026-12-12: "F-Droid users on their own launcher").

Success: on a phone whose home app is not Rewind, the user long-presses their home screen, adds a Rewind clock or battery, picks a theme on one screen, and gets a widget that looks like Rewind's, tells the right time to the minute, and does not drain the battery.

## Goals

- Four exported widgets: **Flip clock**, **LCD clock**, **Analog clock**, **Battery** (owner chose this set, option A). They come from the same `RetroWidget` kinds as Rewind's own.
- Each widget asks for a theme when it is added (owner chose option A): a small Rewind screen lists the built-in packs and the user's **My themes** as swatches; tapping one places the widget in that theme. Each widget keeps its own theme. On Android 12+ the user can change it later (reconfigure).
- Built as a hybrid (owner chose approach 3): the still parts (panel, flip cards, dial face, unlit LCD segments, battery body) are drawn by Rewind as images, made once per theme and size; the live time sits on top as Android's own clock views, which the system ticks itself.
- Tap actions match Rewind's: a clock opens the alarms, the battery opens battery usage.
- Clocks follow the phone's 12/24-hour setting and time zone with no work from Rewind.

## Non-goals

- Cassette player and Pager exports (they need notification access; the Pager would put message text on another launcher). Maybe the Cassette later, if people ask.
- Animation on other launchers: no flip fold, no glow pulse.
- Lock-screen widgets.
- Any change to how the widgets look or behave inside Rewind.

## Anti-goals (a failure even if it works)

- Waking the phone every minute, or any timer-driven redraw of the clocks.
- Showing the same widgets twice in Rewind's own picker (the Rewind group plus the exported copies).
- A widget that goes blank or crashes when its theme is deleted, edited or unreadable.
- Asking for any permission.

## Constraints

- minSdk 30, targetSdk 36. Reconfiguration of a placed widget needs Android 12 (API 31); on 11 the theme is fixed once placed (remove and re-add to change).
- Built with Android's own `AppWidgetProvider` and `RemoteViews`, not Jetpack Glance (owner, 2026-12-12): Glance needs WorkManager, which adds WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and FOREGROUND_SERVICE to Rewind's permission list. Android's own `TextClock` and `AnalogClock` sit on the still image. No new permission and no new dependency.
- App widgets are drawn by the launcher, not by Rewind: only the views `RemoteViews` allows, no custom drawing, no Rewind font files unless the builder confirms a font resource works in a widget on the S25 (else a close system family: monospace for LCD, condensed sans for flip, the pack's nearest).
- Images sent to a widget count against the system's bitmap budget for widgets; draw at the widget's real size, never larger.
- Original art only (project rule): the same Rewind-drawn shapes, no copies of real products.

## Approaches considered

1. **Picture widgets.** Draw the whole widget as an image and redraw every minute. Pixel-identical, but needs a wake-up every minute all day and can drift. Rejected: battery and accuracy.
2. **Fully native.** Only system views and plain shapes. Exact time, no wake-ups, but the look moves furthest from Rewind's. Rejected: loses the point.
3. **Hybrid (chosen).** Still parts as images drawn once per theme and size; the time from system clock views; the battery as a small image redrawn when its level band or charging state changes. Close look, exact time, no per-minute work. Cost: digits use a widget-safe font, not Rewind's exact pixel fonts; the battery may lag a few minutes between system events.

## Behaviour

### The four widgets

| Widget | Still image (drawn by Rewind) | Live part | Tap |
|---|---|---|---|
| Flip clock | Panel and two flip cards with the centre seam, in the pack's colours (`widgetInk` rules as inside Rewind) | Two `TextClock`s (hour, minute) centred on the cards; AM/PM small beside them on 12-hour phones | Alarms |
| LCD clock | Panel and all-segments-off "88:88" ghost digits; glow only on dark packs, as inside Rewind | One `TextClock` in the lit ink over the ghost | Alarms |
| Analog clock | Panel and dial with twelve ticks | `AnalogClock` with hands tinted to the pack (Android 12+ accepts custom dial and hand icons; on 11 the system's plain hands) | Alarms |
| Battery | The whole battery as inside Rewind: ten segments filled to the level, the exact percentage ("76%"), second accent at 15 % or less, bolt while charging | none | Battery usage |

TalkBack: clocks read as the time (the system clock views do this); the battery reads "Battery 76 %, charging" as inside Rewind.

### Adding and theming

- Each widget's provider declares a configuration screen. Adding one opens **Choose a theme**: a grid of swatches (name plus a small preview of that widget in the pack), built-ins first then My themes. Back without choosing cancels the add.
- The chosen pack id is saved per widget id. A My theme is saved by its id; the widget re-reads it when redrawn.
- Editing, renaming or deleting a My theme inside Rewind redraws the placed widgets that use it straight away (Claude's call after the builder check): the theme save and delete paths ask the exported widgets to update.
- If the saved theme no longer exists or can't be read, the widget falls back to **Plain** and keeps working.
- Android 12+: the widget is reconfigurable, so long-press, Reconfigure reopens the chooser.

### Updates

- Clocks: no scheduled updates. The still image is redrawn only when the widget is added, resized, reconfigured, its theme changes, the device's dark/light or density changes, or the app is updated.
- Battery (owner chose option B): it shows the exact percentage and may be about 15 minutes old (inexact: Android can deliver the refresh a little later, more so in Doze). It is redrawn on a non-waking, inexact 15-minute repeat (Android's minimum; it runs when the phone wakes if it fell due while asleep). Plugging in and unplugging show within 15 minutes, not at once: no battery or power broadcast reaches a manifest receiver on API 26+, and a running service would need a permission and a notification (owner, 2026-12-12). Redraw only when what it shows changes (the percentage, the 15 % warning, charging on/off). Not refreshed more often: that would work against the no-drain goal.

### Inside Rewind

- Rewind's own widget picker leaves out providers from Rewind's own package, so the Rewind group stays the only place these kinds appear there.
- A Rewind-as-launcher user who never uses another launcher sees no change.

## Decided

| Decision | By |
|---|---|
| Exports are for F-Droid users on their own launcher | owner |
| Clocks and battery only (option A) | owner |
| Theme picked per widget when added (option A) | owner |
| Hybrid build (approach 3) with plain RemoteViews, no Glance (no new permissions) | owner |
| Hide exported copies from Rewind's own picker | Claude |
| No animation on other launchers; system ticks the time | Claude |
| Fallback to Plain for a missing theme | Claude |
| Battery shows the exact percentage, up to 15 minutes old (option B) | owner |
| Theme edits and deletes redraw placed widgets at once | Claude |

## Left to the builder

- Module and package layout (Claude's suggestion: `app/.../exports/`, one `GlanceAppWidget` per kind or one parameterised class).
- How the still images are drawn: ideally by reusing the existing widget drawing code through Compose's `CanvasDrawScope` into an `ImageBitmap`, without a composition; factor drawing out of the composables where needed without changing what Rewind shows.
- Where per-widget themes are stored (Glance state, or a small store keyed by widget id); cleared when the widget is deleted.
- Widget sizes and resize ranges (start from the `RetroWidget` grid sizes), and picker previews (static preview images, plus generated previews on Android 15 if cheap).
- Which digit font works in a widget on the S25.
- Tests: Robolectric for the per-widget theme store, fallback, the picker filter and the battery's redraw-only-on-change rule; goldens of the still images in a few packs; an S25 check on a non-Rewind launcher (confirm one is installed first and ask the owner before installing one; the check must leave Rewind as home afterwards).
