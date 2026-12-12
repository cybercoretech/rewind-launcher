# My themes: a theme editor on the phone — design

> **Date:** 2026-12-12 · **Status:** draft for owner review · Queue item 3 (themes), part 1. New built-in themes are part 2, a separate PR.

## Intent

The owner wants to tune their own look on the phone: start from a theme they like, change its colours, fonts and effects with a live preview, and keep the result as their own. Several tuned looks can be kept and switched between in the theme picker. It is for the owner's own setup, not for sharing themes with others.

## How themes work today

- A theme is a `ThemePack` (`core/model/.../theme/ThemePack.kt`), stored as a small `pack.json` in `feature/theme/src/main/assets/packs/<id>/`. Built-ins: Plain (in code), Phosphor, Neon Grid, Beveled.
- Fields: 8 palette colours; display and body fonts (6 bundled: System, VT323, IBM Plex Mono, Orbitron, Exo 2, Silkscreen); icons (frame shape, tile colour and opacity, optional border, 2–3 glyph colour stops, scanlines); surface (effect: none, scanlines, horizon grid; panel: flat, glow, bevel); motion (page: slide, fade, flicker; scroller: wave, block; cursor on/off); page indicator (dots, LED, counter).
- `RewindConfig.packId` names the theme in use. `HomeViewModel` loads it through `PackCatalog.load(id)` off the main thread; a pack that fails `validationError()` falls back to Plain with a notice.
- `validationError()` enforces readability: text, muted text and accent must reach contrast over the wallpaper scrim, panel text must reach 4.5:1 on panels (also at 75%), and with bevel panels the text must read on the title bar.

## Goals

1. **Duplicate** any theme (built-in or one of the owner's) into an editable copy, named "<name> copy", and open it in the editor.
2. **Edit** every field listed above, with a live preview that updates as values change.
3. **Rename**, **Delete** (with Undo), and **Use** the owner's themes. They appear in the theme picker under "My themes", after the built-ins.
4. **Save uses the theme**: saving restyles the home screen with it at once, whether or not it was in use before (Claude's call: editing a look means wanting to see it; the picker switches back in one tap).
5. The owner's themes travel in the backup file and survive app updates.

## Non-goals

- Exporting or importing theme files, sharing, a theme-maker website.
- New fonts, effects, frames or other parts: the editor remixes the bundled ones.
- Editing built-in themes in place.
- New built-in themes (part 2).

## Anti-goals (a failure even if it technically works)

- A saved theme that makes the home screen unreadable.
- Losing the owner's themes: on an app update, a restore, or because one theme is invalid.
- An invalid stored theme making the whole config unreadable (the config would be reset; see the widgets C1 incident).
- Old configs and backups changing when nothing was edited.

## Constraints

- No new permissions, dependencies or internet. Kotlin, Compose, kotlinx.serialization as used today.
- New config fields use `@EncodeDefault(NEVER)` defaults, so existing configs stay byte-identical.
- Every control at least 48 dp, labelled for TalkBack; the reduced-motion setting is respected in the preview.
- Copy follows the app's plain style.

## Approaches considered

- **A. Tweaks on top of the current theme:** a few overrides (accents, fonts, frame, effect) stored against the built-in in use. Smallest, but one tuned look at a time, and it's unclear whether tweaks follow a theme switch.
- **B. Own themes made from copies** (**chosen by the owner**): duplicate, edit every field, keep several, listed in the picker. Built-ins never change underneath the owner.
- **C. B plus theme file export/import:** only useful for sharing; the owner's goal is their own setup. Left out.

## Design

### Model (`core/model`)

- `RewindConfig.customPacks: List<JsonElement> = emptyList()` (`@EncodeDefault(NEVER)`): each entry is kept as raw JSON and decoded **one at a time**, so one entry the app can't decode (a newer build's field, font, effect or schema) never fails the config or a backup restore (Claude's call, from the anti-goals).
- Decoded entries are `@Serializable data class CustomPack(val pack: ThemePack, val basedOn: String)`: `basedOn` is the id of the theme it was copied from, used when the theme in use is deleted. A helper gives each entry as `Usable(CustomPack)`, `NeedsFixing(CustomPack, reason)` (decodes but fails `validationError()`, e.g. after an update tightens the rules) or `Unreadable(raw)`.
- Ids: `my-` + 8 lowercase hex characters, unique among built-ins and custom packs; this passes the existing id rule `[a-z0-9-]{1,32}`.
- Limit: 20 custom themes (Claude's call). At the limit, Duplicate is disabled with "You have 20 themes. Delete one to make another."
- Ops on `RewindConfig`:
  - `duplicateTheme(source: ThemePack, newId: String): RewindConfig?`: null at the limit;
  - `saveTheme(pack: ThemePack): RewindConfig`: replaces by id; only valid packs (the editor never offers Save otherwise);
  - `renameTheme(id, name)`;
  - `deleteTheme(id): RewindConfig`: if it was in use, `packId` becomes `basedOn` when that still exists, else Plain.
- **A bad entry is never deleted and never fails the config** (Claude's call, from the anti-goals). Config validation ignores `customPacks` content. Entries that need fixing or can't be read stay in the file, byte for byte, until the owner deletes them; ops that change other entries leave them untouched.
- In the picker, a needs-fixing theme shows "Needs a fix to be readable" with **Edit** (the editor opens with the problem line shown) and **Delete**; an unreadable one shows "Made by a newer Rewind" with **Delete** only. Neither can be used. No launch notice: the card says it (Claude's call).
- A `packId` pointing at a theme that is missing, needs fixing or is unreadable falls back the way a broken pack does today (Plain with the existing notice). Duplicate ids (or a built-in id) in the list: the first usable one wins, the others show as needs fixing ("Same id as another theme").

### Loading

- `HomeViewModel` resolves `packId` against `config.customPacks` first, then `PackCatalog`. A custom pack is already parsed, so it needs no disk read. A change to the in-use custom pack's content reloads it even though `packId` is unchanged.
- The theme picker lists Plain and the built-ins, then "My themes" in the order made.

### Theme picker (`app/.../settings/ThemePicker.kt`)

- Built-in cards: tap = Use (as today), plus a **Duplicate** action.
- My-theme cards: tap = Use; actions **Edit**, **Duplicate**, **Rename**, **Delete**. Delete shows "Theme deleted" with **Undo**.
- Actions sit on the card as an overflow button (⋮), with long-press as a shortcut, and are exposed as TalkBack custom actions (Claude's call).
- Duplicate opens the editor on the new copy right away.

### Editor (new full-screen screen in `app/.../settings/`)

```
┌ Edit theme ─────────────────── [Save] ┐
│ ┌ live preview ─────────────────────┐ │
│ │ clock · 4 icons · a folder · dock │ │
│ │ a panel with text · indicator     │ │
│ └───────────────────────────────────┘ │
│ Name      [Night Neon            ]    │
│ Colours ▸ Background ■  Panels ■ …    │
│ Fonts   ▸ Display: Orbitron · Body …  │
│ Icons   ▸ Frame · Tile · Border …     │
│ Surface ▸ Effect · Panels             │
│ Motion  ▸ Pages · Scroller · Cursor   │
│ Indicator ▸ Dots / LED / Counter      │
│ ⚠ Text is hard to read on this background │
└───────────────────────────────────────┘
```

- **Preview:** the top area stays visible while the sections scroll. It draws real pieces under the draft theme: the header clock, a few app icons, a folder, the dock, a panel with text, the page indicator, over the real wallpaper with the scrim the draft would get.
- **The preview shows the draft even while it fails the readability check** (Claude's call: that's when the owner most needs to see the problem). Today `RewindTheme` swaps an invalid pack for Plain and `scrimAlpha()` throws; the editor needs a preview path that draws an invalid draft with the strongest scrim instead, never throwing. The home screen itself keeps today's rule.
- **Colours**, with plain names: Background, Panels, Panel text, Text, Muted text, Accent, Second accent, Glow, plus Icon tile, Icon border (on/off) and Glyph colours (2 or 3 stops). Each opens the colour chooser from the folder work (palette, colour square with hue bar, hex field).
- **Fonts:** display and body, each a list of the 6 bundled fonts, every row written in its own font.
- **Icons:** frame (squircle, square, circle, bevel), tile opacity slider, scanlines on/off.
- **Surface:** effect and panel style. **Motion:** page transition, scroller, cursor. **Indicator:** dots, LED, counter.
- **Readability:** the draft is checked with `validationError()` as it changes. While it fails, Save is disabled and one plain line says which pair to fix, e.g. "Text is hard to read on this background" or "Panel text is hard to read on panels" (Claude's call: block, rather than warn and allow).
- **Leaving:** Back or close with unsaved changes asks "Discard changes?" (Discard / Keep editing). A new copy that was never saved is not kept.

### Backup

- The backup file already holds the config, so `customPacks` comes along, raw entries included. The backup summary adds "N themes of yours". Because entries are decoded one at a time, an entry a backup's reader can't decode doesn't make the backup count as "made by a newer version"; it restores and shows on its card as above.

## Testing

- **Model:** duplicate, save, rename, delete with fallback; the limit; ids unique and valid; old configs byte-identical; a needs-fixing and an undecodable entry (unknown field, unknown font, schema 2) load, survive a save byte for byte, and restore from a backup without it counting as newer.
- **View model:** a custom `packId` loads with no disk read; saving the in-use theme restyles; deleting the in-use theme falls back.
- **UI:** picker actions (Duplicate, Edit, Rename, Delete with Undo, TalkBack actions); needs-fixing and unreadable cards; the editor changes the preview, keeps drawing a failing draft, blocks Save on bad contrast with the right line, confirms discard; Save switches the home screen to the theme.
- **Goldens:** the editor in two themes, the picker with My themes.
- **S25 by adb script:** duplicate, edit, save in use, delete with undo, backup and restore (config backed up and restored).

## Left to the builder

- Exact preview composition and sizes; reuse existing composables where they fit.
- Section layout (collapsible or plain headings).
- How the colour chooser is shared between the folder screens and the editor.
- Wording of the minor messages, in the app's plain style.
