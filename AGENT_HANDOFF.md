# Agent handoff: Rewind Launcher

**Updated:** 2026-12-03

## State
- Design spec rev 3 (approved; rev 3 adds the Scanline app icon and the Rewind icon pack): `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`.
- `main` pushed to https://github.com/cybercoretech/rewind-launcher (first commit 774842e, 2026-12-02). Further changes go through branch + PR.
- Site name `rewind-launcher.pages.dev` was free on 2026-12-02. Re-check before the first deploy (no Pages project exists yet).

- M0 tasks 1-6 done on `feat/m0-scaffold` (scaffold, privacy gate, model, data, adapters, alphabet index and search); whole-branch review + fix wave done. M0 merged (PR #3).

- M1 complete on `feat/m1-home` (Tasks 7-14): list page with wave scroller, notification previews, grid page with folders and editing, drawer with search, page edit sheet, settings, onboarding. Final whole-branch review fix wave applied (insets, opaque drawer, no paging under overlays, favourite long-press menu, swipe-to-dismiss preview, Undo snackbars, scroller fits short screens, Back handling). M1 PR pending (controller pushes). Emulator smoke on Rewind_Smoke_API_36 (API 36 only); S25 checks in `docs/device-checks.md`.

## Next
1. M1 PR: wait for the owner's merge.
2. M2 plan: themes and the Rewind icon pack.
3. Deferred to M2 (ruling R20): reordering favourites, dock editing and page reordering. The ops exist; the UI is a drag-list design question better done with M2 theming.

App icon: "Scanline" (concept C), source `design/icon/rewind-icon-preview.svg`. Spec rev 3 adds the Rewind icon pack (M2).

## Rules for this project
- Separate app from Ghostdeck (`~/Devspace/Android/Ghostdeck`); share code by vendoring in v1.
- No copies of real products, Nova or Niagara: original styles only (spec §3).
- Core APK has no INTERNET permission.
- Branch + PR for every change; never stack PRs; check CI.
