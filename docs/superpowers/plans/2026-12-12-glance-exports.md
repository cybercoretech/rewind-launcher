# Glance Exports Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Rewind's Flip, LCD and Analog clocks and Battery as home-screen widgets on other launchers, each in a theme picked when it is added.

**Architecture:** The still parts are drawn by the existing widget drawing code into an `ImageBitmap` through Compose's `CanvasDrawScope` (no composition), once per theme and size. Glance widgets show that image with Android's own `TextClock` / `AnalogClock` on top through `AndroidRemoteViews`; the battery is image plus a Glance `Text` with the percentage, refreshed by power broadcasts and a 15-minute WorkManager job. A per-widget theme store, a configuration screen, a picker filter and a theme-change hook complete it.

**Tech Stack:** Kotlin, Android `AppWidgetProvider` + `RemoteViews` (no Glance: owner's choice 2026-12-12, because Glance's WorkManager adds WAKE_LOCK, ACCESS_NETWORK_STATE, RECEIVE_BOOT_COMPLETED and FOREGROUND_SERVICE), Robolectric, Roborazzi. The battery's 15-minute refresh is an inexact, non-waking `AlarmManager` repeat (no permission).

> **Change after approval (2026-12-12):** wherever the tasks below say Glance, `GlanceAppWidget`, `GlanceAppWidgetReceiver`, `AndroidRemoteViews`, `runGlanceAppWidgetUnitTest`, WorkManager or `BatteryRefreshWorker`, read: an `AppWidgetProvider` per kind building `RemoteViews` (still image in an `ImageView`, `TextClock`/`AnalogClock`/`TextView` on top), tests that apply the `RemoteViews` to a view in Robolectric, and an inexact repeating alarm. `refreshExports(context)` is a plain (non-suspend) function.

**Spec:** `docs/superpowers/specs/2026-12-12-glance-exports-design.md`

## Global Constraints

- minSdk 30, targetSdk 36. Reconfigure is Android 12+ (`widgetFeatures="reconfigurable"`); custom analog dial/hands only on API 31+, system hands on 30.
- Exported kinds: `FLIP_CLOCK`, `LCD_CLOCK`, `ANALOG_CLOCK`, `BATTERY` only. No Cassette, no Pager.
- No permission added. No per-minute timer, alarm or update of any kind for the clocks.
- Battery: shows the exact percentage, may be up to 15 minutes old; plug/unplug updates at once; redraw only when the percentage, the ≤15 % warning or charging changes.
- Missing or unreadable theme → Plain, never blank or crash.
- Editing, renaming or deleting a My theme redraws placed widgets using it at once.
- Rewind's own picker never lists providers from Rewind's own package.
- Rewind's in-app widgets look exactly as before (their goldens must still pass unchanged).
- Images never larger than the widget's size in pixels.
- Commits: conventional prefix, footer `Project contributor`, then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`. Never `installDebug`; phone work only on S25 `RFGL93GWEPV`.

## Review Focus

1. A placed widget is deleted: its saved theme is removed (no store growing forever) — test in Task 2.
2. A backup restored or a My theme deleted while Rewind was not running: the widget's theme id is unknown → Plain — test in Task 2.
3. A widget resized very small or very large: the image is drawn at the new size, capped, never stretched — test in Task 1 (`stillIsDrawnAtRequestedSizeAndCapped`).
4. Phone switches 12/24-hour: the clocks follow without Rewind running (both `format12Hour` and `format24Hour` set on every `TextClock`) — test in Task 3.
5. The battery receiver fires repeatedly with nothing changed: no redraw — test in Task 4.

---

### Task 1: Tokens and still images

**Files:**
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/RewindTheme.kt` (public token accessor)
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/widgets/retro/{FlipClock,LcdClock,AnalogClock,BatteryWidget}.kt` (move `DrawScope` drawing into functions the still code can call; composables keep calling them)
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/widgets/retro/RetroStills.kt`
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/widgets/retro/RetroStillsTest.kt`, `feature/theme/src/test/.../WidgetTokensTest.kt`

**Interfaces:**
- Produces: `fun ThemePack.widgetTokens(): RewindTokens` (Plain's tokens when `validationError() != null`), `data class StillSpec(val kind: RetroWidget, val tokens: RewindTokens, val panel: PanelStyle, val widthPx: Int, val heightPx: Int, val battery: BatteryState? = null)`, `fun drawStill(spec: StillSpec): ImageBitmap`, `const val MAX_STILL_PX = 1200` (longest side), `BatteryState` made public if it is not.
- Still content: panel (FLAT rounded surface; GLOW + 1 px accent border at 0.6 alpha; BEVEL light/dark edges, as `PackPanel`), then FLIP: two cards in `background` with the seam in `surface`, no digits; LCD: all four digits as unlit ghosts (`GHOST_ALPHA`) and the colon; ANALOG: rim, twelve ticks, cap, no hands; BATTERY: body, nub, lit segments, bolt (no percentage text).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun invalidPackGivesPlainTokens() // a pack with validationError() != null → widgetTokens() == BuiltInPacks.PLAIN.widgetTokens()
@Test fun stillIsDrawnAtRequestedSizeAndCapped() {
    assertEquals(320 to 160, drawStill(spec(FLIP_CLOCK, 320, 160)).let { it.width to it.height })
    val big = drawStill(spec(FLIP_CLOCK, 4000, 2000)); assertTrue(maxOf(big.width, big.height) <= MAX_STILL_PX)
    assertEquals(2.0, big.width.toDouble() / big.height, 0.02) // aspect kept
}
@Test fun flipStillHasCardsButNoDigits() // ≥30 px near tokens.background; 0 px near tokens.text inside the cards (Plain, Phosphor)
@Test fun lcdStillShowsOnlyGhostSegments() // no px near full-strength widgetInk(accent); ≥30 px near accent at GHOST_ALPHA over surface
@Test fun analogStillHasTicksButNoHands() // the ring at 0.3–0.45 r from centre has 0 ink px (hands would cross it); ticks at 0.70–0.86 r have ink
@Test fun batteryStillLightsSegmentsForLevel() // level 76 → litSegments(76)=8 segment centres in batteryFill colour, 9th and 10th not
```

- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest :feature:pages:testDebugUnitTest --tests '*RetroStillsTest*' --tests '*WidgetTokensTest*'` — Expected: compile FAIL (`drawStill`, `widgetTokens` unresolved).
- [ ] **Step 3: Implement** `widgetTokens()` (wraps the private `tokensOf`), the drawing extraction and `drawStill` with `CanvasDrawScope().draw(density, LayoutDirection.Ltr, Canvas(bitmap), size) { … }`; scale down to `MAX_STILL_PX` keeping aspect.
- [ ] **Step 4: Run** the Step 2 command, then `./gradlew :app:testDebugUnitTest --tests '*RetroWidgetScreenshotTest*' --tests '*RetroWidget2ScreenshotTest*'` (verify mode) and `:feature:pages:testDebugUnitTest --tests '*retro.*'` — Expected: all PASS, in-app goldens unchanged.
- [ ] **Step 5: Commit** `feat: draw still images of the retro widgets`

### Task 2: Per-widget themes, resolution and the picker filter

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/exports/ExportThemes.kt`
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/widgets/host/WidgetProviders.kt` (skip own package)
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/exports/ExportThemesTest.kt`, extend the existing WidgetProviders test (or create `WidgetProvidersOwnPackageTest.kt`)

**Interfaces:**
- Produces: `class ExportThemes(context: Context)` backed by SharedPreferences `"export-themes"` with `fun packId(widgetId: Int): String?`, `fun set(widgetId: Int, packId: String)`, `fun clear(widgetIds: IntArray)`; `fun resolveExportPack(config: RewindConfig?, packId: String?, catalog: (String) -> PackLoad): ThemePack` (built-in via catalog, else `config.usableCustomPack(id)`, else `BuiltInPacks.PLAIN`); `fun exportChoices(config: RewindConfig?, catalog: () -> List<ThemePack>): List<ThemePack>` (built-ins first, then usable My themes in saved order).

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun storesAndClearsPerWidget() { s.set(7,"vhs"); s.set(8,"arcade"); s.clear(intArrayOf(7)); assertNull(s.packId(7)); assertEquals("arcade", s.packId(8)) }
@Test fun unknownOrMissingThemeIsPlain() { assertEquals("plain", resolveExportPack(cfg, "custom-gone", catalog).id); assertEquals("plain", resolveExportPack(null, null, catalog).id) }
@Test fun customThemeResolvesFromConfig() // cfg with a usable My theme "custom-1" → resolveExportPack(cfg,"custom-1",…).id == "custom-1"
@Test fun choicesAreBuiltInsThenMyThemes() // first == "plain", last == the usable custom id; an unreadable custom entry is left out
@Test fun pickerLeavesOutRewindsOwnProviders() // a provider from context.packageName is not in the picker's entries; another app's is
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*ExportThemesTest*' --tests '*WidgetProviders*'` — Expected: FAIL (unresolved / own provider listed).
- [ ] **Step 3: Implement** as in Interfaces; the filter is `info.provider.packageName != context.packageName` before mapping.
- [ ] **Step 4: Run** the Step 2 command — Expected: PASS.
- [ ] **Step 5: Commit** `feat: per-widget themes for exported widgets`

### Task 3: The four Glance widgets and the theme chooser

**Files:**
- Modify: `app/build.gradle.kts` (Glance deps, after the owner's OK)
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/exports/{RetroExportWidget.kt,ExportReceivers.kt,ExportThemeActivity.kt}`
- Create: `app/src/main/res/xml/export_{flip,lcd,analog,battery}_info.xml`, `app/src/main/res/layout/export_text_clock.xml`, `export_analog_clock.xml`, string resources (labels "Rewind flip clock", "Rewind LCD clock", "Rewind analog clock", "Rewind battery"; chooser title "Choose a theme")
- Modify: `app/src/main/AndroidManifest.xml` (4 receivers, the configure activity)
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/exports/{RetroExportWidgetTest.kt,ExportThemeActivityTest.kt,ExportManifestTest.kt}`

**Interfaces:**
- Consumes: Task 1 `drawStill`, `StillSpec`, `widgetTokens`; Task 2 `ExportThemes`, `resolveExportPack`, `exportChoices`.
- Produces: `class RetroExportWidget(val kind: RetroWidget) : GlanceAppWidget` with `sizeMode = SizeMode.Exact`; receivers `FlipClockExportReceiver`, `LcdClockExportReceiver`, `AnalogClockExportReceiver`, `BatteryExportReceiver` (each `GlanceAppWidgetReceiver`, `onDeleted` calls `ExportThemes.clear`); `suspend fun refreshExports(context: Context)` (updateAll on all four); `fun exportedKinds(): List<RetroWidget>` = the four kinds.
- Content: `Box` with the still as background image; clocks add `AndroidRemoteViews` of the clock layout, `TextClock` with both `format12Hour` ("h:mm" LCD; hour/minute pairs "h"/"mm" and "HH"/"mm" for flip) and `format24Hour` set, text colour from tokens (`widgetInk(accent)` LCD, `text` flip), font family per spec (monospace LCD, condensed sans flip unless a font resource is confirmed on the S25); analog sets dial/hand icons on API 31+. Battery: still image + Glance `Text("${level}%")` in `surfaceText`, content description "Battery 76 %, charging"/"Battery 76 %". Tap: clocks `AlarmClock.ACTION_SHOW_ALARMS`, battery `Intent.ACTION_POWER_USAGE_SUMMARY`.
- Provider infos: `android:configure` = `ExportThemeActivity`, `widgetFeatures="reconfigurable"`, `resizeMode="horizontal|vertical"`, `updatePeriodMillis="0"`, target cells from `RetroWidget.gridW/2`, `gridH/2`, static `previewImage` drawables (Plain), `widgetCategory="home_screen"`.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun manifestDeclaresFourConfigurableExports() // queryBroadcastReceivers(APPWIDGET_UPDATE) for own package → 4, each meta-data info has configure == ExportThemeActivity
@Test fun chooserListsThemesAndSavesThePick() // launch with EXTRA_APPWIDGET_ID 42; click "VHS" → ExportThemes.packId(42)=="vhs", result RESULT_OK with id 42
@Test fun backFromChooserCancelsTheAdd() // pressBack → RESULT_CANCELED with id 42, nothing stored
@Test fun clockSetsBothHourFormats() // the RemoteViews built for LCD and flip carry format12Hour and format24Hour on every TextClock
@Test fun batteryShowsLevelAndReadsIt() // runGlanceAppWidgetUnitTest: state 76 charging → hasText("76%"), contentDescription "Battery 76 %, charging"
@Test fun deletedWidgetForgetsItsTheme() // onDeleted(intArrayOf(42)) → packId(42) == null
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*exports.*'` — Expected: FAIL (classes missing).
- [ ] **Step 3: Implement** per Interfaces.
- [ ] **Step 4: Run** the Step 2 command and `./gradlew :app:lintDebug` — Expected: PASS, lint clean.
- [ ] **Step 5: Commit** `feat: Rewind clocks and battery as widgets on other launchers`

### Task 4: Keeping them current

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/exports/{BatteryExports.kt,ExportRefresh.kt}`
- Modify: `app/src/main/AndroidManifest.xml` (power receiver), `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeViewModel.kt` (theme hook at the `store.save` path, line ~133)
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/exports/BatteryExportsTest.kt`, `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeViewModelExportsTest.kt`

**Interfaces:**
- Produces: `data class BatteryShown(val level: Int, val low: Boolean, val charging: Boolean)` (`low` = level ≤ 15); `fun shouldRedraw(before: BatteryShown?, now: BatteryShown): Boolean` (true when any field differs or `before` is null); `class PowerChangeReceiver : BroadcastReceiver` for `ACTION_POWER_CONNECTED`, `ACTION_POWER_DISCONNECTED`, `ACTION_BATTERY_LOW`, `ACTION_BATTERY_OKAY` (the builder confirms each is still delivered to a manifest receiver on API 30+; drop any that is not and note it); `BatteryRefreshWorker` periodic 15 min, unique name `"rewind-battery-export"`, enqueued in the battery receiver's `onEnabled`, cancelled in `onDisabled`; `fun interface ExportRefresher { fun themesChanged() }` given to `HomeViewModel` (default calls `refreshExports` on `Dispatchers.Default`).
- Theme hook: after a save, if `before.customPacks != after.customPacks`, call `themesChanged()` once.

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun sameBatteryStateDoesNotRedraw() { val s = BatteryShown(76,false,false); assertFalse(shouldRedraw(s, s)) }
@Test fun percentWarningOrChargingRedraws() // 76→75, 16→15 (low), charging false→true each → true; null before → true
@Test fun powerConnectedUpdatesBatteryWidgets() // PowerChangeReceiver.onReceive(ACTION_POWER_CONNECTED) → the updater fake was asked once
@Test fun editingAMyThemeRefreshesExports() // vm save that changes customPacks → refresher.themesChanged() called once
@Test fun otherSavesDoNotRefreshExports() // vm save that only moves an app → not called
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*BatteryExportsTest*' --tests '*HomeViewModelExportsTest*'` — Expected: FAIL.
- [ ] **Step 3: Implement** per Interfaces; the battery widget remembers the last `BatteryShown` in Glance state and skips `update` when `shouldRedraw` is false.
- [ ] **Step 4: Run** the Step 2 command, then the full `./gradlew :app:testDebugUnitTest :feature:pages:testDebugUnitTest :feature:theme:testDebugUnitTest :app:lintDebug :feature:pages:lintDebug` — Expected: all PASS.
- [ ] **Step 5: Commit** `feat: keep exported widgets current without timers`

### Task 5: Goldens, docs, device

- [ ] Goldens (`app/src/test/.../screenshots/ExportStillsScreenshotTest.kt`, record only this test): the four stills in Plain, Phosphor, Beveled, VHS, Y2K Chrome, and the chooser screen.
- [ ] Docs: README (Rewind widgets section: "On another launcher"), CHANGELOG, `docs/device-checks.md`, website card line.
- [ ] S25 (needs the phone on adb): back up Rewind's config; confirm a non-Rewind launcher is installed (ask the owner before installing one); switch home to it; add each widget, pick a theme, check the time against the status bar over a minute change, 12/24 switch, battery on plug/unplug, Reconfigure, delete; `dumpsys alarm` shows no Rewind alarm repeating each minute; switch home back to Rewind; restore the config byte for byte.
- [ ] Commit `docs: rewind widgets on other launchers`
