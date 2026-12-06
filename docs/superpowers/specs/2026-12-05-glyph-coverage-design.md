# Glyph coverage design

## Why

In Rewind's own icon style, only apps that match one of 20 glyphs are drawn in the theme. Every other app keeps its own colourful icon inside the frame, so a home screen looks half-themed. On the owner's Galaxy S25, 207 apps showed this: Google Photos Go sat in the dock as a full-colour icon next to themed ones. The owner wants every app themed in all four theme packs and in both retro packs, with **all art original**: no app logos.

## Goals

- Every app drawn in Rewind's style looks like it belongs to the pack. No app is left with its untreated colourful icon.
- Glyphs are by **kind** (what an app does), shared by every app of that kind. Claude, ChatGPT, Gemini and Grok all get `ai`; all browsers get `browser`. The label tells them apart.
- Coverage: every one of the 207 launchable apps on the owner's S25 matches a glyph by package, plus several hundred popular apps from the Play Store and F-Droid.
- Every glyph exists in three forms: the theme vector (coloured by each of Plain, Phosphor, Neon Grid and Beveled), Retro 80s (16×16) and Retro 90s (32×32).

## Non-goals and anti-goals

- No logos, wordmarks or brand colours, and no drawing that imitates a specific app's icon. The README's promise stays true.
- No network lookups: the INTERNET permission stays absent and the privacy gate stays green.
- The System and external-icon-pack choices don't change. The only exception is that apps an icon pack doesn't cover use the new fallback (below) instead of their raw icon.

## Approaches considered

1. **Shared glyphs by kind (chosen).** Original, consistent, and scales to thousands of apps through a package list.
2. Shared glyph plus a letter badge. Rejected by the owner: the extra marks add clutter.
3. Per-app logo glyphs. Rejected: this copies other companies' designs and breaks the originality promise.

For apps with no glyph, the owner chose **A**: the app's one-colour icon in the pack's glyph style, else its own icon recoloured into the pack's two tones. Rejected alternative **B**, recolouring every app's own icon, is blurrier where a clean one-colour icon exists.

## How an app gets its icon (Rewind style, in order)

1. **Custom icon** (long-press → Change icon). Unchanged.
2. **Rewind's app list** (`rewind_appfilter.xml`): exact component, then package. It grows from 10 entries to several hundred.
3. **Role match, all apps:** every app that handles a role intent gets that role's glyph, not just the default. For example, all three gallery apps on the S25 get `gallery`. The list (step 2) still wins over any role, as today; among roles, the default app's role comes first, then `ROLE_INTENTS` order.
4. **Android category:** GAME → `games`, AUDIO → `music`, VIDEO → `video`, IMAGE → `gallery`, SOCIAL → `social`, NEWS → `news`, MAPS → `maps`. PRODUCTIVITY, ACCESSIBILITY and UNDEFINED give nothing.
5. **Fallback A:**
   - On Android 13+, if the app's adaptive icon has a monochrome layer, crop it to the 72/108 safe zone and draw it exactly as a glyph is drawn (the pack's glyph colours, plus scanlines where the pack has them), inside the frame.
   - Otherwise, draw a **duotone** of the app's own icon: map its luminance between the pack's two glyph colours, keeping alpha, inside the frame at the glyph's inset.

The retro packs follow steps 1 to 4 with the era's art. Their existing fallback (the app's icon treated in the era's style) stays as step 5. External icon packs use fallback A for apps they don't cover.

## The glyph set: 20 existing + 65 new = 85

Existing: browser, calculator, calendar, camera, clock, contacts, devices, files, gallery, health, mail, maps, messages, music, notes, phone, recorder, settings, store, wallet.

New, grouped:
- **AI and search:** `ai`, `search`, `translate`, `scan`
- **Office:** `document`, `spreadsheet`, `slides`, `pdf`, `editor`, `tasks`
- **Safety:** `cloud`, `vpn`, `security`, `passwords`, `authenticator`
- **Dev and network:** `terminal`, `code`, `server`, `network`, `wifi`, `speed`, `battery`, `device_info`
- **Automation:** `automation`, `notifications`
- **Watch and listen:** `video`, `tv`, `movies`, `video_call`, `radio`, `headphones`, `sound`
- **People:** `forum`, `social`, `private_chat`, `news`, `voicemail`
- **Money and errands:** `shopping`, `food`, `delivery`, `bank`, `money`, `card`, `charts`, `coffee`, `utility`, `carrier`, `id`, `heart` (charity)
- **Phone tools:** `keyboard`, `launcher`, `theme` (icon packs, wallpapers), `games`, `help`, `find`, `transfer`, `downloads`, `private_browser`
- **Creative:** `drawing`, `adjust` (photo or sound editing)
- **Life:** `weather`, `books`, `travel`, `car`, `learning`

Each new vector follows the existing glyph rules: 24×24 viewport, flat white fill, 2 units clear of every edge, original drawing, readable at 24 dp. Each retro drawing uses the era's palette digits like the existing 20.

`REWIND_GLYPHS` lists all 85. The Change icon picker shows them grouped as above, so it stays scannable.

## Fit decisions from the owner

- An ADB/root helper (`com.churan.shizako`) gets `terminal`.
- Charity apps (Samsung Global Goals) get the new `heart`.
- State benefit and health-plan apps (Oregon ONE, Propel) get `id`.
- Rewind itself gets `launcher`.

## Privacy

`rewind_appfilter.xml` is a generic list of public apps. It never says which apps the owner has installed. Specs, commits and the PR don't say which apps are on the owner's phone either.

## Constraints

- Kotlin 2.2.21, minSdk 30. The monochrome layer exists only on API 33+, so check `Build.VERSION.SDK_INT` first.
- `RoleApps.resolve()`, `matchGlyph(...)` and the `ThemedIcons` constructor keep their signatures. New behaviour comes through new members with defaults.
- Existing tests that list glyphs (the IconChooserTest expected set) and Roborazzi goldens that show the Change icon picker or unmatched-app icons will change. The owner approves those changes as part of this design.
- CI line plus both privacy gates as usual.

## Left to the builder

- How to organise the appfilter (sorted by glyph, with comments).
- Exact duotone math, as long as the result is two-tone and follows the pack's colours.
- The drawing of each glyph, within the rules above.
- Splitting the art into reviewable batches.
