# Retro widgets batch 1 (Flip, LCD, Analog clocks; Battery) Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Four Rewind-drawn widgets that are placed, moved, resized and backed up like Android widgets.

**Architecture:**
- **Model:** a built-in widget is a `WidgetRef` with a `rewind:<kind>` provider and a unique negative id.
- **Model paths:** the model's Android-id paths skip built-ins; a pure placement op shrinks the default size to fit the page.
- **Drawing:** `WidgetFrame` routes built-ins to Compose widgets in `:feature:pages`. They read the time and battery only while visible and started, and every colour goes through `widgetInk`.
- **App:** the picker shows a Rewind group first; taps reach the app through a CompositionLocal.

**Tech Stack:** Kotlin, Compose (Canvas), Robolectric NATIVE pixel tests, Roborazzi.

**Spec:** docs/superpowers/specs/2026-12-12-retro-widgets-1-design.md

## Global Constraints
- **No additions:** no new permission, dependency or module. Config schema unchanged.
- **Ids:** provider `rewind:flip-clock` | `rewind:lcd-clock` | `rewind:analog-clock` | `rewind:battery`; ids are unique and ≤ -2; userSerial 0.
- **Default sizes** (cells → half-cells on the grid; strip height in half-cells):

  | Widget | Grid size (cells) | Strip height (half-cells) |
  |---|---|---|
  | Flip | 4×2 | 4 |
  | LCD | 4×1 | 2 |
  | Analog | 2×2 | 4 |
  | Battery | 2×1 | 2 |

- **Shrinking:** sizes shrink to fit the page. The strip minimum is 2 half-cells.
- **Out of sight:** no ticker, receiver or animation while not visible or not STARTED.
- **Contrast:** text 4.5:1 and graphics 3:1 against `surface` in every built-in pack. Ghost segments are exempt.
- **Commits:** end with "Project contributor" plus a Co-Authored-By line.

## Review Focus
1. Older-build safety: two or more built-ins pass validation as older builds run it, so `ConfigStore` keeps the layout.
2. Restore (`forgetWidgetIds`) never turns a built-in into "Tap to set up again". Orphan cleanup never sees a negative id.
3. A 3-column grid page or a 3-row config: clocks shrink instead of "No room". A full page still says "No room".
4. Off screen or with Rewind stopped: no battery receiver is registered and no clock ticker runs.
5. Themes whose accent fails on `surface` (Y2K Chrome, Memphis, Beveled): widgets fall back to `surfaceText` and stay visible.

---

### Task 1: Model
**Files:**
- Create: `core/model/.../model/RetroWidgets.kt`
- Modify: `WidgetOps.kt` (`allWidgetIds`, `forgetWidgetIds`)
- Test: `core/model/src/test/.../model/RetroWidgetsTest.kt`

**Produces:**
- `enum class RetroWidget(val id: String, val gridW: Int, val gridH: Int, val stripH: Int)`. Sizes are in half-cells.
- `val WidgetRef.isBuiltin: Boolean` and `val WidgetRef.builtin: RetroWidget?`
- `fun RewindConfig.newBuiltinRef(kind: RetroWidget): WidgetRef`
- `fun RewindConfig.addBuiltinWidget(pageId: String, kind: RetroWidget): RewindConfig?`, which returns null when nothing fits.

**Tests:**
- `refRoundTripsAndNamesItsKind`
- `unknownRewindKindIsBuiltinButHasNoKind`
- `newRefsGetUniqueNegativeIds`
- `allWidgetIdsSkipsBuiltins`
- `forgetWidgetIdsKeepsBuiltins`
- `twoBuiltinsPassValidation`
- `olderBuildValidationAcceptsBuiltins`: a copy of the pre-change unique-bound-id rule, applied to the JSON.
- `placesDefaultSizeOnGrid`
- `shrinksToAThreeColumnGrid`
- `stripShrinksToRoomAndRefusesUnderTwo`
- `fullGridGivesNull`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: model for rewind's own widgets`.

### Task 2: Ink, sources and the four widgets
**Files** (all in `feature/pages/.../pages/widgets/retro/`):
- `WidgetInk.kt`: `fun RewindTokens.widgetInk(token: Color): Color`
- `RetroSources.kt`: `LocalRetroClock: ProvidableCompositionLocal<java.time.Clock>`, `rememberMinuteTime(active): State<LocalTime>`, `rememberBattery(active): State<BatteryState?>`, `data class BatteryState(level: Int, charging: Boolean)`, and an `active` that combines visible with lifecycle STARTED
- `FlipClock.kt`, `LcdClock.kt`, `AnalogClock.kt`, `BatteryWidget.kt`
- `RetroWidgetView.kt`: `@Composable fun RetroWidgetView(kind: RetroWidget, visible: Boolean, modifier: Modifier)`, plus `LocalRetroWidgetTap: (RetroWidget) -> Unit`
- `WidgetFrame.kt`: routes built-ins
- Strings: `widget_battery_cd` "Battery %1$d %%", `widget_battery_charging_cd` "Battery %1$d %%, charging", and the names `retro_flip_clock` "Flip clock", `retro_lcd_clock` "LCD clock", `retro_analog_clock` "Analog clock", `retro_battery` "Battery"
- Tests: `RetroWidgetsDrawTest.kt`, `WidgetInkTest.kt`

**Tests:**
- `inkKeepsATokenThatReaches3To1` / `inkFallsBackToSurfaceText` against every bundled pack
- Each widget:
  - draws something
  - reads its value for TalkBack (fixed clock 22:42 → "10:42 PM" or "22:42" by the 24-hour setting)
  - has every non-surface pixel at ≥ 3:1 on `surface` in every pack. The LCD widget is checked with its ghost segments switched off.
- `batteryFillFollowsLevel` (10 segments, rounding up), with the low and charging colours
- `flipClockChangesInPlaceWithReducedMotion`
- `noReceiverWhileHidden`: Robolectric registered receivers are counted while hidden and while visible.
- `clockTicksAtTheMinute` (fake clock plus mainClock)
- `unknownKindShowsUnavailable`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: draw flip, lcd and analog clocks and the battery`.

### Task 3: Picker, placement and taps (app)
**Files:**
- `WidgetPickerSheet.kt`: Rewind group first, with live previews
- `HomeScreen.kt`:
  - `pickBuiltin` uses `addBuiltinWidget`, or says "No room"
  - provides `LocalRetroWidgetTap` with the intents from the spec, wrapped in `runCatching`
  - layout lock respected
- Tests: `HomeWidgetsTest` additions

**Tests:**
- `rewindGroupComesFirstEvenWithNoOtherWidgets`
- `pickingARewindWidgetPlacesItWithoutBinding` (no `addWidget` call)
- `rewindWidgetOnFullPageSaysNoRoom`
- `tappingAClockOpensAlarms` / `tappingBatteryOpensUsage` (Robolectric `nextStartedActivity`)
- `lockedLayoutAddsNothing`

**Steps:**
- [ ] RED, then GREEN.
- [ ] Commit `feat: add rewind widgets from the picker`.

### Task 4: Goldens, docs and device
- [ ] Goldens: the four widgets on a Grid page and in a strip, for Plain, Phosphor, Beveled, Memphis and Y2K Chrome. Copy them to `docs/screenshots/widgets/`.
- [ ] Docs: README Widgets section and roadmap, CHANGELOG, device-checks, website (product features and catalog if relevant).
- [ ] S25: config backup, add the four widgets by script, screenshot, gfxinfo with and without the widgets, then restore byte for byte.
- [ ] Commit `docs: rewind widgets batch 1`.
