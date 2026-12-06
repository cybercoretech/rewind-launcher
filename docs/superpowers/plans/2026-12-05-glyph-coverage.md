# Glyph Coverage Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Every app drawn in Rewind's style (and the retro styles) gets a themed glyph: 65 new original glyphs (85 total), a several-hundred-app list, all-role and category matching, and a monochrome/duotone fallback for the rest.

**Architecture:** `core/model` gains glyph groups and a fuller pure matcher (list → default role → any role → category). `core/apps` reports all role apps and app categories. `ThemedIcons` uses both and replaces "own icon in the frame" with fallback A. Art lands in five batches; each batch adds its names to the groups, its vectors, both retro drawings and its ASSETS.md rows, gated by the existing asset tests. The appfilter grows last, then docs.

**Tech Stack:** Kotlin 2.2.21, Jetpack Compose, Robolectric (sdk 35), Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-05-glyph-coverage-design.md`

## Global Constraints

- All art is original: no logos, wordmarks, brand colours, or drawing that imitates a specific app's icon.
- Vectors: 24×24 viewport, flat white fill (`#FFFFFFFF`), 2 units clear of every edge, readable at 24 dp (`GlyphAssetsTest` rules). Retro: 80s 16×16, 90s 32×32, using the era's palette digits like the existing 20 (`RetroArtTest` rules).
- Each glyph name is a valid resource suffix: `rw_glyph_<name>`, lower_snake.
- `RoleApps.resolve()`, `matchGlyph(...)`, and both `ThemedIcons` constructors keep their signatures. New behaviour comes through new members and parameters with defaults.
- No INTERNET permission. Nothing in the repo says which apps the owner has installed.
- The fallback monochrome layer is used only when `Build.VERSION.SDK_INT >= 33`.
- Existing test changes the spec approves: `IconOverrideTest` count 20 → 85, `GlyphAssetsTest` names list → `REWIND_GLYPHS`, the `IconChooserTest` expected set, and Roborazzi goldens that show glyph lists or unmatched-app icons (re-record).
- Commit footer: `👻 Code & Design by Darkstardevx 🤖 Generated with Claude Code`, blank line, `Co-Authored-By: Claude Opus 5.5 <noreply@anthropic.com>`.
- CI line: `./gradlew assembleDebug testDebugUnitTest :core:model:test :core:data:test lint assembleRelease`, then `tools/privacy-gate.sh apk` on the debug and release APKs.

## Review Focus

1. An app the appfilter names AND that also plays a role keeps the appfilter glyph (list wins, as today). Task 1 `listBeatsRoles`.
2. An app that plays two roles (for example dialer and SMS) gets the first in `ROLE_INTENTS` order, every time. Task 1 `anyRoleUsesRoleOrder`.
3. An adaptive icon whose monochrome layer is empty or transparent must not render as a blank tile; it falls to the duotone. Task 2 `blankMonochromeFallsToDuotone`.
4. A role or category lookup that throws (package gone mid-render) falls through to fallback A, never crashes. Task 2 `failingLookupsStillDraw`.
5. Searching the Change icon picker shows matching glyphs flat, without group headings. Task 3 `searchHidesGroupHeadings`.

---

### Task 1: Groups and the fuller matcher

**Files:**
- Modify: `core/model/src/main/kotlin/net/cybercoretech/rewind/model/IconOverride.kt` (REWIND_GLYPHS from groups), `core/model/src/main/kotlin/net/cybercoretech/rewind/icons/GlyphMatch.kt`, `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/icons/RoleApps.kt`, `core/apps/src/main/kotlin/net/cybercoretech/rewind/apps/AndroidAppCatalog.kt` (only to expose the category reader)
- Test: `core/model/src/test/.../icons/GlyphMatchTest.kt` (create if absent), `core/model/src/test/.../model/IconOverrideTest.kt`, `core/apps/src/test/.../icons/RoleAppsTest.kt`

**Interfaces:**
- Produces:
  - `data class GlyphGroup(val id: String, val glyphs: List<String>)`.
  - `val REWIND_GLYPH_GROUPS: List<GlyphGroup>`, with ids in this order: `people, office, ai, safety, dev, automation, media, money, tools, creative, life`. The existing 20 go: people = phone, messages, contacts, mail · office = calculator, calendar, notes, files · media = music, recorder · money = wallet · tools = browser, clock, settings, store, devices · creative = camera, gallery · life = health, maps. ai, safety, dev and automation start empty.
  - `val REWIND_GLYPHS: List<String> = REWIND_GLYPH_GROUPS.flatMap { it.glyphs }`.
  - `fun categoryGlyph(category: AppCategory?): String?`: GAME → "games", AUDIO → "music", VIDEO → "video", IMAGE → "gallery", SOCIAL → "social", NEWS → "news", MAPS → "maps", else null. It returns the name only when that name is in `REWIND_GLYPHS`, so it stays correct while the art batches land.
  - `fun matchGlyph(pkg, cls, filter, roles, anyRole: Map<String, Set<String>>, category: AppCategory?): String?`, a new overload. Order: `matchDrawable` → default role (`roles`) → the first glyph in `anyRole` iteration order whose set holds `pkg` → `categoryGlyph(category)`.
  - `RoleApps.resolveAll(): Map<String, Set<String>>`: a default method returning `resolve().mapValues { setOf(it.value) }`. `AndroidRoleApps` overrides it with every non-`android` package from `queryIntentActivities`, in `ROLE_INTENTS` order (a LinkedHashMap).
  - `class AndroidAppCategories(context: Context) { fun of(key: AppKey): AppCategory? }`, in `core/apps`. It wraps `appCategoryOf(pm.getApplicationInfo(pkg, 0).category)` and returns null on any exception.

- [ ] **Step 1: Failing tests**

```kotlin
// GlyphMatchTest
@Test fun listBeatsRoles()            // filter maps com.x→rw_glyph_notes, roles gallery→com.x, anyRole gallery={com.x} → "notes"
@Test fun defaultRoleBeatsAnyRole()   // roles phone→com.d; anyRole messages={com.d} → "phone"
@Test fun anyRoleCoversNonDefaults()  // roles gallery→com.a; anyRole gallery={com.a, com.b}; pkg com.b → "gallery"
@Test fun anyRoleUsesRoleOrder()      // anyRole = linkedMapOf("phone" to {com.v}, "messages" to {com.v}) → "phone"
@Test fun categoryIsLast()            // nothing else matches, category MAPS → "maps"; GAME → null until "games" is in REWIND_GLYPHS (assert categoryGlyph(GAME) == if ("games" in REWIND_GLYPHS) "games" else null)
@Test fun oldOverloadUnchanged()      // matchGlyph(pkg, cls, filter, roles) == previous results for list and role cases
// IconOverrideTest: replace assertEquals(20, …) with
@Test fun glyphsComeFromGroupsWithoutRepeats() // REWIND_GLYPHS == groups.flatMap; no duplicates; every name matches Regex("[a-z][a-z_]*")
// RoleAppsTest (Robolectric, shadow PackageManager with two gallery apps, one default)
@Test fun resolveAllListsEveryRoleApp() // resolveAll()["gallery"] == setOf(default, other); resolve()["gallery"] == default
```

- [ ] **Step 2: Run** `./gradlew :core:model:test :core:apps:testDebugUnitTest`. Expected: compile FAIL (no overload, `GlyphGroup` or `resolveAll`).
- [ ] **Step 3: Implement** the Interfaces above. Switch `GlyphAssetsTest.names` to `REWIND_GLYPHS` (approved test change).
- [ ] **Step 4: Run** `./gradlew :core:model:test :core:apps:testDebugUnitTest :feature:theme:testDebugUnitTest`. Expected: PASS.
- [ ] **Step 5: Commit** `feat: glyph groups and matching by any role and app category`

### Task 2: Use the matcher and fallback A in ThemedIcons

**Files:**
- Modify: `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/icons/ThemedIcons.kt`, `feature/theme/src/main/kotlin/net/cybercoretech/rewind/theme/ui/icons/IconFrame.kt`, `app/src/main/kotlin/net/cybercoretech/rewind/ThemedIconLoader.kt`
- Test: `feature/theme/src/test/.../icons/ThemedIconsTest.kt`, `IconFrameTest.kt`

**Interfaces:**
- Consumes: Task 1's `matchGlyph` overload, `RoleApps.resolveAll` and `AndroidAppCategories.of`.
- Produces:
  - `ThemedIcons` primary constructor gains, at the end and with defaults: `anyRole: () -> Map<String, Set<String>> = { emptyMap() }` and `category: (AppKey) -> AppCategory? = { null }`. The secondary constructor forwards them, also with defaults. `Selection` holds `anyRole` lazily, like `roles`.
  - `renderRewind` and `renderRetro` call the new overload. The category comes from `runCatching { category(key) }.getOrNull()`, and anyRole from `runCatching` too.
  - `fun duotone(src: Bitmap, dark: Int, light: Int): Bitmap` in IconFrame.kt. Per pixel: luminance `0.299r + 0.587g + 0.114b`, colour = lerp(dark, light, lum/255), alpha kept.
  - When `renderRewind` finds no glyph, it uses `fallbackA(sel, systemIcon, size)`:
    - If SDK ≥ 33 and `systemIcon` is an `AdaptiveIconDrawable` whose `monochrome` is non-null and draws at least one pixel with alpha > 0, draw it through `drawGlyph` inside `renderFramed(..., GLYPH_INNER)`. Scale the layer so its 72/108 safe zone fills the glyph rect.
    - Otherwise draw `duotone(drawn(systemIcon, s), sel.glyphColors.first(), sel.glyphColors.last())` inside `renderFramed(..., GLYPH_INNER)`.
  - `renderOverride`'s `ICON_OWN` under a framed choice stays the app's own icon. That is an explicit owner choice.
  - `themedIconsFor` passes `anyRole = roleApps::resolveAll` and `category = AndroidAppCategories(app)::of`.

- [ ] **Step 1: Failing tests**

```kotlin
// IconFrameTest
@Test fun duotoneUsesOnlyTheTwoTones()      // 4×4 bitmap of pure red/green/blue/white; every output pixel lies on the dark→light line (±2 per channel); alpha preserved for a 50%-alpha pixel
// ThemedIconsTest (reuse the icons(...) helper)
@Test fun unmatchedAppIsNoLongerItsOwnColours()   // system icon solid #FF0000 ColorDrawable, no glyph: rendered pixels contain no pure-red pixel; at least one pixel equals a pack glyph tone (±2)
@Test fun monochromeLayerDrawsAsAGlyph()          // AdaptiveIconDrawable(bg red, fg red, mono white square): output == drawGlyph-style tint (no red pixels; tone pixels present)
@Test fun blankMonochromeFallsToDuotone()         // mono = transparent ColorDrawable: output not blank (some opaque tone pixels inside the inner rect)
@Test fun anyRoleAppGetsTheRoleGlyph()            // roles gallery→com.a, anyRole gallery={com.a,com.b}: icon(com.b) pixels == icon(com.a) pixels
@Test fun categoryAppGetsTheCategoryGlyph()       // category = { MAPS }: icon equals the maps glyph rendering
@Test fun failingLookupsStillDraw()               // anyRole = { error("x") }, category = { error("x") }: icon() non-null, no exception
@Test fun externalPackMissForAppUsesFallbackA()   // External pack without the app: output has no pure-red pixel
```

- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*IconFrameTest' --tests '*ThemedIconsTest'`. Expected: compile FAIL, then the new tests FAIL.
- [ ] **Step 3: Implement** the Interfaces above.
- [ ] **Step 4: Run** `./gradlew :feature:theme:testDebugUnitTest :app:testDebugUnitTest`. Expected: PASS, except Roborazzi goldens showing unmatched apps. Re-record only those with `./gradlew :app:recordRoborazziDebug`, look at each changed image, and ledger which ones changed (approved test change).
- [ ] **Step 5: Commit** `feat: unmatched apps drawn in the pack's style (monochrome layer or duotone)`

### Task 3: Grouped Change icon picker

**Files:**
- Modify: `app/src/main/kotlin/net/cybercoretech/rewind/settings/ChangeIconSheet.kt`, `app/src/main/res/values/launcher_strings.xml`
- Test: `app/src/test/kotlin/.../settings/ChangeIconSheetTest.kt` (create if absent)

**Interfaces:**
- Consumes: `REWIND_GLYPH_GROUPS`.
- Produces:
  - For Rewind glyph sources with an empty search, the grid shows each non-empty group in order: a full-span heading tagged `ci-group-<id>`, then its cells (`ci-icon-<name>`, unchanged).
  - With a search query, or for icon-pack sources, the grid stays the flat list it is today.
  - Strings `glyph_group_people` "People", `glyph_group_office` "Office", `glyph_group_ai` "AI and search", `glyph_group_safety` "Safety", `glyph_group_dev` "Dev and network", `glyph_group_automation` "Automation", `glyph_group_media` "Watch and listen", `glyph_group_money` "Money and errands", `glyph_group_tools` "Phone tools", `glyph_group_creative` "Creative", `glyph_group_life` "Life".

- [ ] **Step 1: Failing tests**

```kotlin
@Test fun glyphsShowUnderGroupHeadings()  // Rewind source: ci-group-people exists; ci-group-ai absent while ai group is empty; ci-icon-phone exists
@Test fun searchHidesGroupHeadings()      // type "ca" in ci-search: no node with tag prefix ci-group-; ci-icon-camera and ci-icon-calendar exist
@Test fun packSourceHasNoHeadings()       // External source: no ci-group- nodes
```

- [ ] **Step 2: Run** `./gradlew :app:testDebugUnitTest --tests '*ChangeIconSheetTest'`. Expected: FAIL.
- [ ] **Step 3: Implement.** Use `item(span = { GridItemSpan(maxLineSpan) })` headings, styled like `ci-suggested`.
- [ ] **Step 4: Run** `./gradlew :app:testDebugUnitTest`. Expected: PASS (re-record a picker golden if one changes, and ledger it).
- [ ] **Step 5: Commit** `feat: Change icon groups Rewind's glyphs`

### Tasks 4–8: Glyph art batches

Every batch works the same way. For each name:
- add it to its spec group in `REWIND_GLYPH_GROUPS`;
- add `feature/theme/src/main/res/drawable/rw_glyph_<name>.xml`;
- add `feature/theme/src/main/assets/retro/80s/<name>.txt` and `.../90s/<name>.txt`;
- add a row to the `ASSETS.md` glyph table, and change "20 vector drawables" to the new total.

Group for each name, as in the spec:
- ai: ai, search, translate, scan
- office: document, spreadsheet, slides, pdf, editor, tasks
- safety: cloud, vpn, security, passwords, authenticator
- dev: terminal, code, server, network, wifi, speed, battery, device_info
- automation: automation, notifications
- media: video, tv, movies, video_call, radio, headphones, sound
- people: forum, social, private_chat, news, voicemail
- money: shopping, food, delivery, bank, money, card, charts, coffee, utility, carrier, id, heart
- tools: keyboard, launcher, theme, games, help, find, transfer, downloads, private_browser
- creative: drawing, adjust
- life: weather, books, travel, car, learning

Batches:
- **Task 4:** ai, search, translate, scan, document, spreadsheet, slides, pdf, editor, tasks, cloud, vpn, security
- **Task 5:** passwords, authenticator, terminal, code, server, network, wifi, speed, battery, device_info, automation, notifications, keyboard
- **Task 6:** video, tv, movies, video_call, radio, headphones, sound, forum, social, private_chat, news, voicemail, games
- **Task 7:** shopping, food, delivery, bank, money, card, charts, coffee, utility, carrier, id, heart, launcher
- **Task 8:** theme, help, find, transfer, downloads, private_browser, drawing, adjust, weather, books, travel, car, learning

Steps for each batch:
- [ ] **Step 1: Red.** Add the batch's names to the groups only.
- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*GlyphAssetsTest' --tests '*RetroArtTest'`. Expected: FAIL, naming the batch's missing drawables and drawings.
- [ ] **Step 3: Draw.** Add the vectors, both retro drawings and the ASSETS.md rows.
  - Each drawing shows what the app does, built from a few bold primitives.
  - No two glyphs may be confusable at 24 dp; for example `passwords` (a key) must differ from `authenticator` (a shield with a clock).
- [ ] **Step 4: Run** the same tests. Expected: PASS.
- [ ] **Step 5: Look.** Render a contact sheet of the batch: each vector in Plain, Phosphor, Neon Grid and Beveled, plus the 80s and 90s drawings, all from the test helpers.
  - Save it to the workspace and look at it. Redraw any glyph that is unreadable, off-centre, or looks like a brand's logo.
  - Ledger `Task <N>: looked at sheet <path>` with any redraws.
- [ ] **Step 6: Run** `./gradlew :core:model:test :feature:theme:testDebugUnitTest :app:testDebugUnitTest`. Expected: PASS after re-recording `RetroPacksScreenshotTest` goldens (ledger the re-record).
- [ ] **Step 7: Commit** `feat: glyphs batch <N-3> (<first>…<last>)`

After Task 6, `categoryGlyph` returns `games`, `video`, `social` and `news`. Task 1's `categoryIsLast` already covers both states.

### Task 9: The app list

**Files:**
- Modify: `feature/theme/src/main/res/xml/rewind_appfilter.xml`
- Test: `feature/theme/src/test/.../icons/AppFilterCoverageTest.kt` (create)

**Interfaces:**
- Consumes: all 85 glyphs.
- Produces:
  - At least 400 distinct packages, grouped by glyph with an XML comment per glyph. Keep the existing 10 entries.
  - Use the real launcher class where it is known. Otherwise write `ComponentInfo{<pkg>/<pkg>.MainActivity}`, which matches through the package fallback.
  - The file never says which apps any person has installed.

- [ ] **Step 1: Failing tests** (Robolectric: parse `R.xml.rewind_appfilter` with `AppFilterParser`)

```kotlin
@Test fun everyEntryIsAKnownGlyph()       // every drawable == "rw_glyph_" + a name in REWIND_GLYPHS
@Test fun noPackageMapsToTwoGlyphs()      // group values by package: each package → exactly one glyph
@Test fun coversAtLeast400Packages()      // distinct packages >= 400
@Test fun wellKnownAppsMatch()            // matchGlyph via the parsed filter with empty roles: com.google.android.apps.photosgo→gallery, com.android.chrome→browser, com.openai.chatgpt→ai, com.anthropic.claude→ai, com.termux→terminal, com.x8bit.bitwarden→passwords, com.spotify.music→music, com.reddit.frontpage→forum, org.thoughtcrime.securesms→private_chat, com.google.android.youtube→video, com.dropbox.android→cloud, com.paypal.android.p2pmobile→money, app.buymeacoffee→coffee, com.samsung.sree→heart, com.churan.shizako→terminal, gov.or.oregonone→id
```

- [ ] **Step 2: Run** `./gradlew :feature:theme:testDebugUnitTest --tests '*AppFilterCoverageTest'`. Expected: FAIL (count, and missing apps).
- [ ] **Step 3: Write the entries.**
- [ ] **Step 4: Run** the same tests. Expected: PASS.
- [ ] **Step 5: Coverage check outside the repo.** Compare the S25 launchable list (`$S/s25-launchables.txt`) against the parsed filter, plus role and category, in a scratch script.
  - Expected: every package matches a glyph, except Rewind-installed test builds.
  - Ledger the count. Never commit the list.
- [ ] **Step 6: Commit** `feat: Rewind's app list covers 400+ apps`

### Task 10: Docs, CI, phone check, PR

- [ ] **Step 1: README.**
  - In "What it does", change the icons bullet to: 85 original glyphs; every app themed (glyph by kind, else its one-colour icon or a two-tone version in the pack's colours).
  - In "On the way", insert as item 1 the line "🧩 **Pixel glyph designer:** draw your own glyphs on a 16, 24 or 32 grid, starting from any of Rewind's, with live previews in every pack (first in Rewind Labs)." It goes after a line noting that glyph coverage is done in this PR. Remove nothing else.
  - Add a glyph sheet image `docs/screenshots/icons/glyph-sheet.png`: the 85 glyphs in Neon Grid at 520 px wide, rendered from the Task 4–8 sheet helper.
- [ ] **Step 2: Device checks.** Add `## Glyph coverage` to `docs/device-checks.md`:
  - every home and drawer app is themed in each pack;
  - all gallery and browser apps share their glyph;
  - an app with no list entry shows a one-colour or two-tone icon;
  - the retro packs show art for new glyphs;
  - Change icon shows group headings.
- [ ] **Step 3: CI.** Run the CI line and both privacy gates. Expected: BUILD SUCCESSFUL, gates exit 0.
- [ ] **Step 4: S25 (`RFGL93GWEPV`).**
  - Back up the config over adb, then install the debug build.
  - Screenshot home pages 1–2 and the drawer in Neon Grid and Retro 90s. Confirm no app shows its untreated icon (the dock's Gallery included).
  - Restore the config and `cmp` it against the backup. The icon style must be put back to what it was.
- [ ] **Step 5: Commit** `docs: glyph coverage`, push `feat/glyph-coverage`, open the PR (no merge).
