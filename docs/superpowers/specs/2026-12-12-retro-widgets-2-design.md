# Rewind widgets, batch 2: Cassette player and Pager

## Intent

Batch 1 (PR #53) gave Rewind four widgets it draws itself. Batch 2 adds the two that show what the phone is doing: a **Cassette player** for whatever is playing, and a **Pager** for the latest messages. They use the same model, placement, picker group, theme colours and rules as batch 1, and they live on Rewind's own pages only (Glance exports stay for later).

The owner approved the six-widget list and the batch order, and chose Pager option A: the home screen shows the app, the sender and the start of the message, as the List rows' previews already do.

## Goals

- **Cassette player:**
  - A tape with two reels in the theme. The reels turn while something plays.
  - The title and artist on the tape's label.
  - Previous, play/pause and next buttons.
  - It shows the app that most recently had media playing (or paused).
- **Pager:**
  - A beeper screen with the newest notification: the app name, the sender (the notification title), and the start of the text.
  - "1/3" plus up and down arrows step through the recent ones, one per app, newest first.
  - A tap on the screen opens that notification.
- **Placement and picker:** both are placed, moved, resized and backed up like batch 1. They appear in the picker's Rewind group after Battery, with live previews.
- **Without notification access:** both show "Allow notification access", and a tap opens the system settings screen, the same one Settings → Badges uses.
- **TalkBack:**
  - Cassette: "Now playing: <title>, <artist>". Each button has its own label (Previous, Play, Pause, Next).
  - Pager: "<app>, <sender>: <text>, 1 of 3". The arrows are labelled "Newer" and "Older".

## Non-goals

- Seeking, a progress bar or album art. The tape is the art.
- Choosing a player or listing players. The widget follows the active session.
- Replying to or dismissing notifications from the Pager.
- Showing notifications the List previews hide: ongoing ones, group summaries, and channels whose badges are off.
- A setting to hide message text. Not requested; option A was chosen.

## Anti-goals

- No new permission and no new manifest entry. Both use the existing `PreviewListenerService` access.
- Nothing listens, animates or queries while the widget is out of sight or Rewind is stopped (the same rule as batch 1).
- No notification text is stored. Previews stay in memory, as today.
- An older Rewind still loads a layout that holds these widgets. Unknown `rewind:` kinds already show **Widget unavailable** in batch-1 builds.

## Constraints

- **Model:** new `RetroWidget` entries `CASSETTE("cassette", …)` and `PAGER("pager", …)`, appended so existing ids keep their meaning.
- **Default sizes:**

  | Widget | Grid | Strip |
  |---|---|---|
  | Cassette | 4×2 cells (8×4 half-cells) | 4 half-cells |
  | Pager | 4×1 cells (8×2 half-cells) | 2 half-cells |

  They shrink to fit, as in batch 1.
- **Colours:** every colour goes through `widgetInk`. Text is drawn in `surfaceText`, or on a screen with checked contrast.
- **Motion:**
  - The reels turn only while playing, visible and started.
  - With reduced motion they stand still. The play button's state still shows playback.
- **Media:**
  - Read with `MediaSessionManager.getActiveSessions(ComponentName(context, PreviewListenerService::class.java))`.
  - Listen with `addOnActiveSessionsChangedListener` plus a `MediaController.Callback` on the chosen session.
  - All registration happens only while active. A `SecurityException` (access off) means "Allow notification access".
- **Pager data:**
  - `NotificationPreviews.previews` (already a `StateFlow`), plus the app labels Rewind already has.
  - `NotificationPreview` gains `postedAt: Long = 0` so the Pager can sort newest first. It is a defaulted field, so the API stays compatible.

## Approaches

1. **(Chosen)** Each widget reads its own source through small composable sources in `:feature:pages`, like `rememberBattery`.
   - Media goes through `MediaSessionManager` directly.
   - Notifications come from `NotificationPreviews.previews`.
   - The app provides labels, "open the notification", and "open access settings" through one CompositionLocal, `LocalRetroHost`, alongside `LocalRetroWidgetTap`.
2. A media session collected once in the app and passed down as state. This would be one source for every cassette on every page. Rejected: it listens even when no cassette is placed, which breaks the "nothing listens out of sight" rule.
3. A separate `NotificationListenerService` for media. Rejected: it needs a second access grant from the user, and the existing one already allows session access.

## Decided

- Pager option A (owner).
- **Hidden apps (owner, option A):** the Pager leaves out messages from apps hidden from the drawer, and from Private Space apps. Hidden apps stay out of sight everywhere on the home screen.
- The Pager steps through **one entry per app**, newest first. These are the same entries the List previews use, so the two never disagree. (My call.)
- Cassette with no session: an empty tape labelled "NO TAPE". Play is disabled. (My call.)
- **Tap targets:**
  - Each Cassette button is at least 48 dp where the tile allows it. In a small tile the buttons shrink but keep their labels.
  - Taps on the tape body outside the buttons open the playing app (the session's `sessionActivity`, if it has one).
  - Each Pager arrow is a 48 dp target. The screen area opens the notification. (My call.)
- **Text fitting:** the Pager text is one line on a 4×1 tile and up to three lines when taller, ending in "…". (My call.)

### Settled after the builder check (my calls)

- **Access on or off:**
  - `LocalRetroHost` carries `notificationAccess: Boolean`, from `isPreviewListenerEnabled` and re-read on resume.
  - Access on with nothing to show means "NO MESSAGES". Access off means the notice.
  - The Cassette also treats a `SecurityException` as off.
- **App labels:**
  - `NotificationPreview` gains `packageName` and `userSerial`, both defaulted.
  - The label is that of the first of the app's launcher entries in name order. An app with no launcher entry shows its package's application label.
- **Picker previews:**
  - The Cassette preview is a still tape labelled "REWIND MIX". Nothing is queried out of sight.
  - The Pager preview reads the in-memory previews, as the List does.
- **Inner controls:**
  - `RetroWidgetView` lets a widget own its taps and TalkBack nodes: the Cassette's buttons and the Pager's arrows are their own buttons, and the body tap goes where the widget says.
  - `openForRetroWidget` handles every kind explicitly, with no fallback branch.
- **Pager arrows:** they sit side by side at the screen's right edge, 48 dp each where the tile allows, and shrink with the tile the way the Cassette buttons do.

## Left to the builder

- Exact drawing of the tape (window, reels, label) and of the pager (LCD screen with `widgetInk(accent)` text on a darker screen, or `surfaceText` on `surface`, whichever passes 4.5:1).
- How the reels' rotation is driven (an infinite transition while playing is fine).
- Test seams for `MediaSessionManager` (a small interface with a fake in tests).

## Testing

- **Model:** the new kinds round-trip, default and shrunk sizes, and older-build validation with them in the layout.
- **Cassette:**
  - Reads title and artist.
  - Buttons send play, pause, previous and next to the controller (through a fake).
  - No session shows NO TAPE.
  - Access off shows the notice and its tap opens settings.
  - No listener or callback is registered while hidden or stopped.
  - Reels are still with reduced motion.
- **Pager:**
  - Newest first, steps both ways, "1/3".
  - A tap opens that notification's key.
  - With no notifications it shows "NO MESSAGES".
  - Access off shows the notice.
  - TalkBack text.
- **Every built-in pack:** each widget's own colours are drawn (as in batch 1's strengthened test). Text reaches 4.5:1 on its background.
- **Goldens and devices:**
  - Goldens: both widgets on a Grid page in five packs, in a strip, and in the picker.
  - S25: a real player (play, pause, skip from the widget; reels turn), the Pager with real notifications, gfxinfo, and the config restored byte for byte.
