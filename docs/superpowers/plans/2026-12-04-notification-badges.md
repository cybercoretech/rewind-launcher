# Notification Badges Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Draw notification badges on every app icon and List row, styled by new badge settings and the active pack.

**Architecture:**
- The settings live in `RewindConfig.badges`, with pure helpers in `:core:model`.
- The notification listener adds a per-app `badgeCount`.
- `:feature:theme` turns settings plus the active pack into a `BadgeStyle` and draws a `Badge`.
- A `LocalBadges` composition local, provided once in `HomeScreen`, gives `AppIcon` its style and counts. So the dock, grid, folders and (later) the drawer get badges without signature changes.

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose (BOM 2025.10.00), kotlinx.serialization, Robolectric 4.16.1 + Roborazzi, JUnit 4.

**Spec:** `docs/superpowers/specs/2026-12-04-notification-badges-design.md`

## Global Constraints

- **Defaults:** `enabled = true`, `content = GROWS`, `look = PACK`, `customColor = "#ff4fb8"`, `customShape = CIRCLE`, `retro = LED`, `type = BUBBLE`, `size = MEDIUM`, `corner = TOP_RIGHT`.
- **Serial names** are kebab case, like the existing enums (`"grows"`, `"top-right"`, `"under-bar"` …). `RewindJson` keeps `ignoreUnknownKeys = false`, so every new field has a default.
- **Count:** `badgeCount = Σ max(notification.number, 1)` over eligible notifications (the existing filter: `canShowBadge && !isOngoing && !isGroupSummary`). Cap it at 999. `NotificationPreview.count` keeps its meaning.
- **Text:** `99+` above 99. GROWS gives a dot at 1 and a number from 2.
- **Heat:** level 1 for 1–9 `#3b82f6`, level 2 for 10–49 `#a855f7`, level 3 for 50 and up `#ff3d7f`, with a 1.6 s glow pulse. No pulse when `RewindTheme` motion is reduced.
- **Custom colours:** `#ff4fb8`, `#5ee0ff`, `#39ff6a`, `#ffcc00`, `#ff3b30`, `#ffffff`.
- **Contrast:** every badge's text against its fill must be ≥ 4.5:1.
- **Screen readers:** a badged icon reads "<label>, <n> notifications", or "<label>, new notifications" for a dot.
- **No new fonts, no pack schema change, nothing persisted about notifications.**
- **Each commit ends with:** `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, a blank line, then `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- **CI line must pass before the PR:** `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`. Lint warnings are errors.

## Review Focus

1. A badge count on an app that has just been uninstalled, or has no notifications left, must show no badge, not a stale one (Task 4 test `noBadgeWhenTheAppHasNoCount`).
2. A work-profile twin of an app must not show the personal app's count (Task 4 test `aWorkTwinDoesNotShowThePersonalCount`).
3. An app posting `number = Int.MAX_VALUE` must not overflow the sum; the count caps at 999 (Task 2 test `aHugeNumberIsCappedAt999`).
4. Switching theme pack while badges show must restyle them at once (Task 6 test `switchingPackRestylesTheBadge`).
5. A large badge in a bottom corner of a labelled grid tile must not cover the label (Task 4 test `aBottomCornerBadgeStaysOnTheTile`).

## File map

| File | Responsibility |
|---|---|
| `core/model/.../model/BadgeSettings.kt` (new) | The settings data class, enums, `badgeText`, `heatLevel`, `isHexColor` |
| `core/model/.../model/Config.kt` | `badges` field and colour validation |
| `core/apps/.../notifications/NotificationPreviews.kt`, `PreviewListenerService.kt` | `number`, `badgeCount` |
| `feature/theme/.../theme/ui/badges/BadgeStyle.kt` (new) | `BadgeStyle`, `resolveBadgeStyle(settings, pack, reducedMotion)`, colours per look |
| `feature/theme/.../theme/ui/badges/Badge.kt` (new) | `Badge` composable: fill, shape, text, dot |
| `feature/theme/.../theme/ui/badges/Digits.kt` (new) | 7-segment and 3×5 pixel digit drawing |
| `feature/theme/.../theme/ui/badges/LocalBadges.kt` (new) | `BadgeEnv`, `LocalBadges` |
| `feature/pages/.../pages/BadgedImage.kt` (new) | Placing the badge by type and corner around `AppImage` |
| `feature/pages/.../pages/AppIcon.kt`, `grid/GridPage.kt`, `list/ListPage.kt` | Use it; folder total; List-row chip |
| `app/.../home/HomeScreen.kt` | Provide `LocalBadges`; open badge settings |
| `app/.../settings/BadgeSettingsScreen.kt` (new), `SettingsScreen.kt`, `res/values/launcher_strings.xml` | Settings UI |
| `docs/device-checks.md` | Device rows for badges |

(`...` = `src/main/kotlin/net/cybercoretech/rewind`; tests mirror it under `src/test/kotlin`.)

---

### Task 1: Badge settings model

**Files:**
- Create: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/BadgeSettings.kt`
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/Config.kt` (add `val badges: BadgeSettings = BadgeSettings()` as the last `RewindConfig` field; one check in `validationError`)
- Test: `core/model/src/test/kotlin/net/cybercoretech/rewind/model/BadgeSettingsTest.kt`, `ConfigTest.kt`

**Interfaces:**
- Produces:
  - `@Serializable data class BadgeSettings(enabled, content: BadgeContent, look: BadgeLook, customColor: String, customShape: BadgeShape, retro: RetroLook, type: BadgeType, size: BadgeSize, corner: Corner)`, with the defaults from Global Constraints.
  - Enums:
    - `BadgeContent { DOT, NUMBER, GROWS }`
    - `BadgeLook { PACK, HEAT, CUSTOM, RETRO }`
    - `BadgeShape { CIRCLE, SQUARE, HEXAGON, DIAMOND }`
    - `RetroLook { LED, BRACKET, PIXEL }`
    - `BadgeType { BUBBLE, RING, RIBBON, UNDERBAR }`
    - `BadgeSize { SMALL, MEDIUM, LARGE }`
    - `Corner { TOP_LEFT, TOP_RIGHT, BOTTOM_LEFT, BOTTOM_RIGHT }`
  - Functions:
    - `fun badgeText(count: Int, content: BadgeContent): String?`
    - `fun heatLevel(count: Int): Int`
    - `fun isHexColor(s: String): Boolean`
    - `val BADGE_COLORS: List<String>` (the six custom colours)

- [ ] **Step 1: Write the failing tests**

```kotlin
@Test fun dotNeverHasText() { assertNull(badgeText(1, BadgeContent.DOT)); assertNull(badgeText(42, BadgeContent.DOT)) }
@Test fun numberShowsTheCountAndCapsAt99Plus() {
    assertEquals("1", badgeText(1, BadgeContent.NUMBER)); assertEquals("99", badgeText(99, BadgeContent.NUMBER))
    assertEquals("99+", badgeText(100, BadgeContent.NUMBER))
}
@Test fun growsIsADotAtOneAndANumberFromTwo() {
    assertNull(badgeText(1, BadgeContent.GROWS)); assertEquals("2", badgeText(2, BadgeContent.GROWS)); assertEquals("99+", badgeText(128, BadgeContent.GROWS))
}
@Test fun heatLevels() { assertEquals(1, heatLevel(9)); assertEquals(2, heatLevel(10)); assertEquals(2, heatLevel(49)); assertEquals(3, heatLevel(50)) }
@Test fun hexColours() { assertTrue(isHexColor("#ff4fb8")); assertFalse(isHexColor("ff4fb8")); assertFalse(isHexColor("#ff4fb")); assertFalse(isHexColor("#gg0000")) }
// ConfigTest
@Test fun aFileWithoutBadgesDecodesWithTheDefaults()   // existing fixture JSON with no "badges" key → config.badges == BadgeSettings()
@Test fun badgesRoundTrip()                            // non-default BadgeSettings survives encode→decode; JSON contains "corner":"bottom-left" and "type":"under-bar"
@Test fun aBadCustomColourIsRejected()                 // validationError() == "badges.customColor 'red' is not #rrggbb"
```

- [ ] **Step 2: Run it and see it fail**

Run: `./gradlew :core:model:test --tests '*BadgeSettingsTest' --tests '*ConfigTest'`

Expected: compile failure, with `badgeText` / `BadgeSettings` unresolved.

- [ ] **Step 3: Implement** `BadgeSettings.kt` and the `Config.kt` changes. Serial names:
  - `dot`, `number`, `grows`;
  - `pack`, `heat`, `custom`, `retro`;
  - `circle`, `square`, `hexagon`, `diamond`;
  - `led`, `bracket`, `pixel`;
  - `bubble`, `ring`, `ribbon`, `under-bar`;
  - `small`, `medium`, `large`;
  - `top-left`, `top-right`, `bottom-left`, `bottom-right`.

  The validation message is exactly `badges.customColor '<value>' is not #rrggbb`, checked after the `iconChoice` check.

- [ ] **Step 4: Run it and see it pass.** Same command, expected PASS, and the existing ConfigTest is still green.

- [ ] **Step 5: Commit** `feat: badge settings in the layout file`

---

### Task 2: Badge count from the notification listener

**Files:**
- Modify:
  - `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/notifications/NotificationPreviews.kt`: add `val number: Int = 0` to `PreviewSource`, and `val badgeCount: Int` to `NotificationPreview`.
  - `PreviewListenerService.kt`: `number = n.number`.
- Test: `core/apps/src/test/.../notifications/NotificationPreviewsTest.kt`, `PreviewListenerServiceTest.kt`

**Interfaces:**
- Produces: `NotificationPreview(sbnKey, title, text, count, badgeCount: Int)`, with `badgeCount` in 1..999 for every entry.

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun badgeCountUsesTheAppsOwnNumber()       // one source number=3 → badgeCount 3, count 1
@Test fun badgeCountCountsOnePerNotificationWithoutANumber() // two sources number=0 → badgeCount 2, count 2
@Test fun badgeCountAddsNumbersAcrossNotifications() // number 3 + number 2 → 5
@Test fun aHugeNumberIsCappedAt999()             // number Int.MAX_VALUE plus a second source → 999, no overflow
@Test fun filteredNotificationsAddNothing()      // ongoing number=5 + summary number=5 + canShowBadge=false number=5 → no entry
// PreviewListenerServiceTest
@Test fun theNotificationNumberReachesTheSource() // posted Notification with number = 4 → source.number == 4
```

- [ ] **Step 2: Run** `./gradlew :core:apps:testDebugUnitTest --tests '*NotificationPreviewsTest' --tests '*PreviewListenerServiceTest'`. Expected: compile failure.
- [ ] **Step 3: Implement.** Sum in `Long`, then `coerceAtMost(999).toInt()`.
- [ ] **Step 4: Run.** Expected: PASS. Fix up existing call sites of the `NotificationPreview(...)` constructor in tests by adding `badgeCount`.
- [ ] **Step 5: Commit** `feat: count notifications for badges`

---

### Task 3: Badge style and drawing

**Files:**
- Create in `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/badges/`: `BadgeStyle.kt`, `Badge.kt`, `Digits.kt`, `LocalBadges.kt`
- Test: `feature/theme/src/test/kotlin/net/cybercoretech/rewind/theme/ui/badges/BadgeStyleTest.kt`, `BadgeTest.kt`

**Interfaces:**
- Consumes: Task 1 types; `ThemePack` (`surface.effect`, `surface.panel`, `palette`), `RewindTheme.current`.
- Produces:
  - `enum class BadgeSkin { RED_PILL, TERMINAL, NEON, BEVEL, HEAT, CUSTOM, LED, BRACKET, PIXEL }`
  - `data class BadgeStyle(val settings: BadgeSettings, val skin: BadgeSkin, val fill: Color, val text: Color, val border: Color?, val glow: Color?, val pulse: Boolean)`
  - `fun resolveBadgeStyle(settings: BadgeSettings, pack: ThemePack, count: Int, reducedMotion: Boolean): BadgeStyle` (count matters for HEAT)
  - `fun badgeHeight(iconSize: Dp, size: BadgeSize): Dp`: SMALL 0.24, MEDIUM 0.32, LARGE 0.42 × iconSize.
  - `@Composable fun Badge(count: Int, style: BadgeStyle, height: Dp, modifier: Modifier = Modifier)`: a dot when `badgeText` is null. Dot diameter = 0.62 × height.
  - `data class BadgeEnv(val settings: BadgeSettings, val countOf: (AppKey) -> Int)` and `val LocalBadges = staticCompositionLocalOf { BadgeEnv(BadgeSettings(enabled = false)) { 0 } }`
  - `fun badgeDescription(label: String, count: Int, content: BadgeContent): String` (English copy from Global Constraints; Task 7 moves it to resources if lint asks)

- [ ] **Step 1: Failing tests**

```kotlin
// BadgeStyleTest (plain JUnit + the four built-in packs loaded via the existing PackCatalog test helper)
@Test fun packLookFollowsEachPack() // PLAIN→RED_PILL, phosphor→TERMINAL, neon-grid→NEON, beveled→BEVEL
@Test fun aThirdPartyPackWithNoCluesGetsTheRedPill() // PLAIN copy with id "x" → RED_PILL
@Test fun heatColourFollowsTheCount() // 5→#3b82f6, 20→#a855f7, 60→#ff3d7f and pulse=true; reducedMotion=true → pulse=false
@Test fun customUsesTheChosenColour() // customColor #39ff6a → fill #39ff6a
@Test fun everyLookMeetsContrast() // for each BadgeSkin × each custom colour × each pack: contrast(text, fill) >= 4.5
// BadgeTest (Robolectric, sdk 35)
@Test fun aDotHasNoText()            // count 1, GROWS → no text node; count 7 → text "7"
@Test fun bigCountsShow99Plus()      // count 128 NUMBER → "99+"
@Test fun ledAndPixelDigitsDrawWithoutAFont() // RETRO LED count 7 → node tagged "badge-led" exists, no Text node
```

- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*badges*'`. Expected: compile failure.
- [ ] **Step 3: Implement.** Pack rules, checked in order:
  1. `effect == SCANLINES` → TERMINAL (fill `#031a07`-like dark from `palette.background`, text and border `palette.accent`, mono `RewindTheme.current.body`).
  2. `panel == BEVEL` → BEVEL (fill `palette.surface`, black text, light/dark 2 dp edges).
  3. `panel == GLOW || effect == HORIZON_GRID` → NEON (dark fill, `palette.text`, border and glow `palette.accentAlt`).
  4. Otherwise RED_PILL (`#e5484d`, white).

  Text colour for HEAT and CUSTOM: white unless white fails 4.5:1, then black.

  Shapes:
  - CIRCLE: pill;
  - SQUARE: 22 % corner radius;
  - HEXAGON: 6-point path;
  - DIAMOND: 45° rotated square with upright text;
  - TERMINAL, BEVEL and PIXEL: square corners.

  `Digits.kt` draws 0–9 and `+`: LED as 7-segment strokes (the inactive segments are not drawn), PIXEL from a 3×5 bitmap table. Glyph height = 0.62 × badge height. BRACKET text is `[n]` in the body font. The pulse uses `rememberInfiniteTransition`, only when `style.pulse`.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: badge looks and drawing`

---

### Task 4: Badges on app icons and folders

**Files:**
- Create: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/BadgedImage.kt`
- Modify: `feature/pages/.../pages/AppIcon.kt` (`AppIcon` gains `badgeCount: Int? = null`; null means `LocalBadges.current.countOf(key)`), `grid/GridPage.kt` (folder tile: badge with the sum of its apps)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/BadgedIconTest.kt`

**Interfaces:**
- Consumes: Task 3 `Badge`, `resolveBadgeStyle`, `badgeHeight`, `LocalBadges`, `badgeDescription`.
- Produces: `@Composable fun BadgedImage(key: AppKey, size: Dp, icons: IconLoader, count: Int)`. `AppIcon` uses it in place of `AppImage`, and adds `badgeDescription` to its semantics when count > 0.

- [ ] **Step 1: Failing tests** (Robolectric, sdk 35, `RewindTheme(BuiltInPacks.PLAIN…)`, `LocalBadges` provided by the test)

```kotlin
@Test fun aDockIconShowsItsCount()            // countOf(messages)=7 → node "badge" with text "7" inside the tile's bounds ± overhang
@Test fun noBadgeWhenTheAppHasNoCount()        // countOf → 0 → no "badge" node
@Test fun noBadgeWhenBadgesAreOff()            // enabled=false, count 7 → none
@Test fun aWorkTwinDoesNotShowThePersonalCount() // same package, userSerial 10 vs 0; count only for serial 0 → only the serial-0 tile has a badge
@Test fun theCornerMovesTheBadge()             // for each Corner: badge centre lies in that quadrant of the tile
@Test fun aBottomCornerBadgeStaysOnTheTile()   // LARGE, BOTTOM_LEFT, labelled grid tile: badge bottom <= image bottom + overhang, above the label's top
@Test fun ringAndUnderBarIgnoreTheCorner()     // RING with corner TOP_LEFT vs BOTTOM_RIGHT → identical badge bounds
@Test fun aFolderShowsItsAppsTotal()           // folder of a(3)+b(4) → folder tile badge "7"
@Test fun screenReadersHearTheCount()          // contentDescription == "Messages, 7 notifications"; GROWS count 1 → "Messages, new notifications"
```

- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*BadgedIconTest'`. Expected: compile failure.
- [ ] **Step 3: Implement.** Placement:
  - BUBBLE and RIBBON go in `settings.corner`, offset outward by 0.3 × badge height.
  - RING draws a 2 dp border around the tile (badge colour), with the count chip centred on the bottom edge.
  - UNDERBAR is a 4 dp bar, 70 % of the tile width, 4 dp under the image.

  The label's `Column` adds the bottom overhang as top padding to the label only when a bottom badge is present, so the label never moves otherwise.
- [ ] **Step 4: Run.** Expected: PASS, and the existing pages tests and goldens are unchanged (`./gradlew :feature:pages:testDebugUnitTest`).
- [ ] **Step 5: Commit** `feat: badges on app icons and folders`

---

### Task 5: Badge on List rows

**Files:**
- Modify: `feature/pages/src/main/kotlin/net/cybercoretech/rewind/pages/list/ListPage.kt` (`FavouriteRow`: after the name, a dot or count chip from `LocalBadges`)
- Test: `feature/pages/src/test/kotlin/net/cybercoretech/rewind/pages/list/ListBadgeTest.kt`

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun aRowShowsACountChip()       // count 7, GROWS → node "row-badge" text "7" right of the name
@Test fun growsAtOneShowsADot()       // count 1 → "row-badge" with no text
@Test fun dotContentAlwaysShowsADot() // count 7, DOT → no text
@Test fun noChipWithoutACount()       // count 0 → no "row-badge"
```

- [ ] **Step 2: Run** `./gradlew :feature:pages:testDebugUnitTest --tests '*ListBadgeTest'`. Expected: FAIL (no node).
- [ ] **Step 3: Implement.** Reuse `Badge` at height 0.6 × the row's text size, vertically centred on the name's first line. The existing `+N` preview line stays.
- [ ] **Step 4: Run.** Expected: PASS, and `ReorderEdgeTest` / `ThemedPagesTest` stay green.
- [ ] **Step 5: Commit** `feat: badges on List rows`

---

### Task 6: Provide badges from the home screen

**Files:**
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/home/HomeScreen.kt` (`HomeContent`: `CompositionLocalProvider(LocalBadges provides BadgeEnv(config.badges) { key -> previews[NotificationPreviews.key(key.packageName, key.userSerial)]?.badgeCount ?: 0 })` around the content)
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/home/HomeBadgesTest.kt`

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun previewsBecomeDockBadges()       // previews map with Messages badgeCount 7 → dock tile has badge "7"
@Test fun turningBadgesOffHidesThem()     // config.badges.enabled=false → no badge
@Test fun switchingPackRestylesTheBadge() // packId plain→phosphor while badged → badge skin node tag changes "badge-red-pill" → "badge-terminal"
@Test fun noAccessMeansNoBadges()          // empty previews → no badge nodes anywhere
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*HomeBadgesTest'`. Expected: FAIL.
- [ ] **Step 3: Implement** the provider (skin tag `badge-<skin-kebab>` comes from Task 3's `Badge`).
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Commit** `feat: show notification badges on the home screen`

---

### Task 7: Badge settings screen

**Files:**
- Create: `app/src/main/kotlin/net/cybercoretech/rewind/settings/BadgeSettingsScreen.kt`
- Modify:
  - `SettingsScreen.kt`: a `ValueRow(R.string.settings_badges, "settings-badges", <summary>, onOpenBadges)` after Icons, plus a new param `onOpenBadges: () -> Unit = {}`.
  - `HomeScreen.kt`: `badgesOpen` state, same pattern as `iconsOpen`.
  - `app/src/main/res/values/launcher_strings.xml`.
- Test: `app/src/test/kotlin/net/cybercoretech/rewind/settings/BadgeSettingsScreenTest.kt`

**Interfaces:**
- Produces: `@Composable fun BadgeSettingsScreen(settings: BadgeSettings, onApply: ((BadgeSettings) -> BadgeSettings) -> Unit, onClose: () -> Unit, icons: IconLoader, modifier: Modifier = Modifier)`.

**Layout:**
- Title row with Close.
- Live preview: three `BadgedImage`s of the Rewind app at counts 1, 7, 128.
- Then the groups:
  - Show badges (switch);
  - What it shows (3);
  - Look (4), with conditional Custom rows (6 swatches as radio buttons with colour names for screen readers, plus 4 shapes) and conditional Retro rows (3);
  - Type (4);
  - Size (3);
  - Corner (4, only for BUBBLE and RIBBON).
- Row tags: `badges-<group>-<value-kebab>`, for example `badges-look-retro` or `badges-corner-bottom-left`.
- The summary on the Settings row is "Off", or the What-it-shows label plus the Look label, e.g. "Grows with count · Theme pack".

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun everyChoiceIsSaved()            // click each row tag → onApply result has that value (parameterised over all groups)
@Test fun customRowsShowOnlyForCustom()   // look=PACK → no "badges-color-*"; look=CUSTOM → 6 colour rows + 4 shape rows
@Test fun retroRowsShowOnlyForRetro()
@Test fun cornerRowsShowOnlyForBubbleAndRibbon() // RING → no "badges-corner-*"
@Test fun turningBadgesOffHidesTheOptions() // enabled=false → only the switch and preview remain
@Test fun theSettingsRowOpensBadges()     // SettingsScreen: click "settings-badges" → onOpenBadges called; summary text "Grows with count · Theme pack"
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*BadgeSettingsScreenTest' --tests '*SettingsScreenTest'`. Expected: FAIL.
- [ ] **Step 3: Implement.**
  - Strings use plain wording: "Badges", "Show badges", "What it shows", "Dot", "Number", "Grows with count", "Look", "Theme pack", "Heat up", "My colour and shape", "Retro", "Type", "Bubble", "Ring", "Ribbon", "Under-bar", "Size", "Small", "Medium", "Large", "Corner", "Top left", "Top right", "Bottom left", "Bottom right", "LED digits", "Terminal [7]", "8-bit". Colour names: "Pink", "Cyan", "Green", "Yellow", "Red", "White". Shapes: "Circle", "Square", "Hexagon", "Diamond".
  - Move `badgeDescription` to string resources (`badge_count_description` plural, `badge_new_description`) if lint flags hardcoded text.
- [ ] **Step 4: Run.** Expected: PASS.
- [ ] **Step 5: Roborazzi golden** `badgeSettingsPreview` under each of the 4 packs: record with `./gradlew :app:recordRoborazziDebug --tests '*BadgeSettingsScreenTest*'`, view each PNG, then verify.
- [ ] **Step 6: Commit** `feat: badge settings screen`

---

### Task 8: Device checks, full verification, PR

**Files:**
- Modify: `docs/device-checks.md` (a new "Badges" block, `[S25] [Ultra]` per row):
  - each size readable on the dock and grid;
  - each corner clear of the grid labels;
  - the D3 pulse is smooth and stops with reduced motion;
  - Messages shows its own number;
  - screen-reader text.

- [ ] **Step 1:** Run the full CI line from Global Constraints. Expected: BUILD SUCCESSFUL, goldens verified.
- [ ] **Step 2:** `tools/privacy-gate.sh apk` on both APKs. Expected: exit 0.
- [ ] **Step 3:** Install the debug build on the S25 Ultra and post a test notification with `adb shell cmd notification post -t Test tag "hello"`. Screenshot the dock and grid under each pack and view them. Run scripted page swipes with `gfxinfo` (owner preference: script gestures over adb). Expected: janky ≤ the 1.3 % baseline from PR #8.
- [ ] **Step 4:** Commit the docs. Push the branch, then open the PR with screenshots and the footer. Watch CI.
