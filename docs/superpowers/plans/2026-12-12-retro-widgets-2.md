# Rewind widgets batch 2 (Cassette player, Pager) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** a Cassette player and a Pager drawn by Rewind, reading media sessions and notification previews through the existing notification access.

**Architecture:**
- **Model:** two new `RetroWidget` kinds.
- **Pager data:** `NotificationPreview` gains `packageName`, `userSerial` and `postedAt`.
- **Host:** the app supplies `LocalRetroHost`, which carries:
  - whether notification access is on;
  - app labels;
  - which apps may be shown (not hidden, not Private Space);
  - opening a notification;
  - opening the access settings.
- **Cassette:** reads media through a `MediaAccess` seam (Android: `MediaSessionManager` with the `PreviewListenerService` component). It watches only while active.
- **Taps:** `RetroWidgetView` lets these two own their taps and TalkBack nodes.

**Tech Stack:** Kotlin, Compose, Robolectric, Roborazzi.

**Spec:** docs/superpowers/specs/2026-12-12-retro-widgets-2-design.md

## Global Constraints
- No new permission, manifest entry, dependency or module.
- Kinds: `CASSETTE("cassette", 8, 4, 4)` and `PAGER("pager", 8, 2, 2)`, appended after BATTERY.
- Nothing watches, animates or queries while not visible or not STARTED. Picker previews never query media.
- Pager: one entry per app, newest first. Leave out apps hidden from the drawer and Private Space apps. Text in `surfaceText` or ≥ 4.5:1.
- Commits end with "Project contributor" plus a Co-Authored-By line.

## Review Focus
1. Access off, then granted while Rewind runs: on the next resume both widgets leave the notice without a restart.
2. The playing app closes its session while the Cassette shows it: no crash, and it falls back to the next session or NO TAPE.
3. A hidden or Private Space app's message never reaches the Pager, its TalkBack text or its preview.
4. Buttons in a small strip tile (2 half-cells): still tappable, and the Cassette body tap does not swallow them.
5. A session with null metadata or null playback state: shown as an untitled tape, not a crash.

---

### Task 1: Model and Pager data
**Files:**
- `RetroWidgets.kt`: add the two kinds.
- `NotificationPreviews.kt`: add the fields with defaults (`""`, `0`, `0`) and fill them in `recompute`.
- `feature/pages/.../retro/PagerEntries.kt`:
  - `data class PagerEntry(sbnKey, app, sender, text, postedAt)`
  - `fun pagerEntries(previews: Map<String, NotificationPreview>, host: RetroHost): List<PagerEntry>`
- `feature/pages/.../retro/RetroHost.kt`:
  - `data class RetroHost(notificationAccess: Boolean, label: (String, Long) -> String, shown: (String, Long) -> Boolean, openNotification: (String) -> Unit, openAccessSettings: () -> Unit)`
  - `LocalRetroHost`, defaulting to access off.

**Tests:**
- `newKindsRoundTripAndShrink`
- `previewsCarryAppAndTime`
- `pagerNewestFirstOnePerApp`
- `pagerLeavesOutHiddenAndPrivate`
- `pagerUsesHostLabel`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: model and data for the cassette player and pager`.

### Task 2: Cassette and Pager views
**Files:**
- `MediaAccess.kt`:
  - `sealed interface CassetteReading`, with `NoAccess`, `NoTape` and `Tape(title, artist, playing)`.
  - `interface MediaAccess { fun watch(onChange: (CassetteReading) -> Unit): () -> Unit; play; pause; previous; next; openPlayer }`.
  - `AndroidMediaAccess(context)`, and `LocalRetroMedia`.
- `CassetteWidget.kt`, `PagerWidget.kt`.
- `RetroWidgetView.kt`: the two kinds own their taps and TalkBack nodes. `interactive = false` disables their controls.
- Strings.

**Tests:**
- `cassetteShowsTitleAndArtist`
- `cassetteButtonsDriveTheSession`
- `cassetteWithoutSessionIsNoTape`
- `cassetteWithoutAccessOffersSettings`
- `cassetteWatchesOnlyWhileActive` (hidden and stopped)
- `reelsStillWithReducedMotion`
- `pagerShowsNewestAndSteps`
- `pagerTapOpensThatNotification`
- `pagerEmptyAndNoAccess`
- `pagerTalkBackText`
- `newWidgetsDrawTheirColoursInEveryPack` (extends the batch 1 test)
- `pickerPreviewNeverWatchesMedia`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: draw the cassette player and pager`.

### Task 3: App wiring
**Files:**
- `HomeScreen.kt`: provides `LocalRetroHost`:
  - access through `rememberOnResume(isPreviewListenerEnabled)`;
  - labels and shown-ness from `ui.apps` and `ui.hidden`, with Private Space by profile;
  - `NotificationPreviews.open`;
  - `access.openListenerSettings`.
- `RetroWidgetTaps.kt`: an exhaustive `when` over all kinds.
- `WidgetPickerSheet.kt`: labels and preview sizes for both.

**Tests (HomeWidgetsTest additions):**
- `pickerListsCassetteAndPager`
- `pagerOnHomeLeavesOutHiddenApp`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: add the cassette player and pager from the picker`.

### Task 4: Goldens, docs, device
- [ ] Goldens: both widgets on a Grid page in five packs (fake media playing, fake previews), in a strip, and in the picker.
- [ ] Docs: README, CHANGELOG, device checks, website card update.
- [ ] S25:
  - Back up the config.
  - Real player: play, pause and skip from the widget; the reels turn.
  - The Pager with real notifications.
  - gfxinfo.
  - Restore the config byte for byte.
- [ ] Commit `docs: rewind widgets batch 2`.
