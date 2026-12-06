# Rename and Change icon on Grid pages Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Per-tile Rename for grid apps (on the grid and in folders), Change icon for apps in folders, and a chosen icon for folders that replaces their previews.

**Architecture:** New optional fields on `AppItem`, `FolderItem` and `FolderOptions` with `GridOps` to set them; `GridEditEvent`s from the grid and folder menus; `IconLoader.folderIcon` draws a chosen glyph or pack icon; `FolderIconSheet` reuses the Change icon sheet's sections.

**Tech Stack:** Kotlin 2.2.21, Compose, kotlinx.serialization, Robolectric sdk 35, Roborazzi 1.81.0.

**Spec:** `docs/superpowers/specs/2026-12-06-grid-rename-icons-design.md`

## Global Constraints

- minSdk 30; offline; no new permissions; privacy gates clean.
- New fields default to unset and use `@EncodeDefault(NEVER)`: untouched configs encode byte-for-byte as before.
- A name is per tile; names are trimmed and blank means none.
- Minimal touch; existing signatures keep working.
- Repo never names the owner's installed apps.

## Review Focus

1. A renamed app dragged onto another app makes a folder that keeps its name, and Remove from folder brings it back out with its name.
2. Uninstalling an app that has a name inside a folder drops that name (and validation stays happy).
3. A folder with a chosen icon in cover mode shows the icon, and tapping still opens the first app.
4. A folder icon from an icon pack that is later uninstalled falls back to the previews (no blank tile).
5. An old config, and one with none of the new fields set, round-trips unchanged.

---

### Task 1: Model and GridOps

**Files:** `core/model/.../model/Pages.kt`, `FolderOptions.kt`, `Config.kt` (validation), the GridOps file, `catalog/Reconcile.kt`; tests `PagesTest`/`GridOpsTest`, `ConfigTest`, `ReconcileTest`.

**Produces:** `AppItem.label: String?`; `data class FolderLabel(val key: AppKey, val label: String)`; `FolderItem.labels: List<FolderLabel>`; `data class FolderIcon(val source: String, val name: String)`; `FolderOptions.icon: FolderIcon?`; `RewindConfig.renameApp(pageId, itemId, label: String?)`, `renameInFolder(pageId, folderId, key, label: String?)`, `setFolderIcon(pageId, folderId, icon: FolderIcon?)`.

- [ ] Failing tests: `untouchedGridEncodesAsBefore`, `appLabelRoundTrips`, `blankRenameClearsTheName`, `renameInFolderSetsOnlyThatApp`, `makeFolderKeepsTheDraggedAppsNames`, `removeFromFolderKeepsTheName`, `uninstallDropsTheFolderLabel` (reconcile), `packageRenameCarriesLabels`, `folderIconRoundTripsAndResets`, `blankStoredLabelIsRejected`.
- [ ] Run `./gradlew :core:model:test` — compile failure. Implement. Run — PASS. Commit `feat: names and folder icons in the grid model`.

### Task 2: Folder icon drawing

**Files:** `feature/pages/.../IconLoader.kt`, `app/.../ThemedIconLoader.kt`, `feature/theme/.../ThemedIcons.kt`, `feature/pages/.../grid/FolderSheet.kt` (`FolderTile`); tests in theme, app and pages.

**Produces:** `IconLoader.folderIcon(icon: FolderIcon, sizePx: Int): ImageBitmap?` (default null); `ThemedIcons.chosen(source, name, sizePx): ImageBitmap?` — a bare glyph (or the era's bare drawing under Retro) or the pack drawable; null when missing. `FolderTile` draws it (tag `folder-icon`) in place of the previews when `options.icon` is set and it loads, else the previews.

- [ ] Failing tests: `chosenGlyphIsBareInThePacksColours`, `chosenGlyphUsesTheEraDrawingUnderRetro`, `chosenPackIconIsDrawnAsIs`, `missingPackIconGivesNull`; `folderWithIconShowsItInsteadOfPreviews`, `folderIconMissingFallsBackToPreviews`, `coverFolderWithIconShowsTheIconAndTapOpensFirstApp`.
- [ ] Run the three modules' targeted tests — fail; implement; PASS. Commit `feat: draw a folder's chosen icon`.

### Task 3: Menus, dialogs and wiring

**Files:** `GridEditEvent.kt`, `GridPage.kt`, `FolderSheet.kt`, `grid_strings.xml`; `app/.../home/HomeScreen.kt`; new `app/.../settings/FolderIconSheet.kt`; `ChangeIconSheet.kt` (share parts); tests `GridPage*Test`, `FolderSheet*Test`, `FolderIconSheetTest`, `HomeScreenTest`.

**Produces:** events `RenameApp(itemId, label: String?)`, `RenameInFolder(folderId, key, label: String?)`, `ChangeFolderIcon(folderId)`, `ResetFolderIcon(folderId)`; tags `menu-rename-app`, `menu-reset-name`, `menu-folder-change-icon`, `menu-folder-reset-icon`; tiles show the tile name; strings `grid_rename_app_title` "Rename app", `grid_menu_reset_name` "Reset name".

- [ ] Failing tests:
  - Grid app menu: `appMenuOffersRename`, `renameShowsTheNewNameOnTheTile`, `resetNameOnlyWhenRenamed`.
  - In-folder menu: `folderAppMenuOffersRenameAndChangeIcon`, `folderAppRenameShowsInTheSheet`.
  - Folder menu: `folderMenuOffersChangeIcon`, `resetIconOnlyWhenSet`.
  - Picker and wiring: `folderIconSheetPicksAGlyph`, `folderIconSheetHasNoOwnIcon`, `homeChangeFolderIconSavesIt`, `talkBackReadsTheTileName`.
- [ ] Targeted runs fail; implement; PASS; then `./gradlew :core:model:test :feature:pages:testDebugUnitTest :feature:theme:testDebugUnitTest :app:testDebugUnitTest`. Pre-existing failures other than goldens that change for a stated reason: STOP. Commit `feat: Rename and Change icon on Grid pages`.

### Task 4: Goldens, docs, CI, phone check, PR

- [ ] Goldens: a grid with a renamed app and a glyph-icon folder in all four packs, plus one icon-pack folder. Look at each.
- [ ] README: mark it done in On the way and renumber; add a short paragraph under Folders/Grid. CHANGELOG Unreleased. device-checks section.
- [ ] CI line and both gates.
- [ ] S25: back up the config, install, rename an app and set a folder icon via adb, restart, check, restore the config and confirm it's identical.
- [ ] Commit `docs: Rename and Change icon on Grid pages`, push, open the PR (no merge).
