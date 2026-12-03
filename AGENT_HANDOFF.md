# Agent handoff: Rewind Launcher

**Updated:** 2026-12-02

## State
- Design spec rev 3 (approved; rev 3 adds the Scanline app icon and the Rewind icon pack): `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`.
- `main` pushed to https://github.com/cybercoretech/rewind-launcher (first commit 774842e, 2026-12-02). Further changes go through branch + PR.
- Site name `rewind-launcher.pages.dev` was free on 2026-12-02. Re-check before the first deploy (no Pages project exists yet).

## Next
1. Owner reviews the M0+M1 plan (`docs/superpowers/plans/2026-12-02-rewind-m0-m1-foundation.md`) and picks an execution method.
2. M0 on `feat/m0-scaffold` (Tasks 1–6), PR, wait for merge.
3. M1 on `feat/m1-home` (Tasks 7–14).

App icon: "Scanline" (concept C), source `design/icon/rewind-icon-preview.svg`. Spec rev 3 adds the Rewind icon pack (M2).

## Rules for this project
- Separate app from Ghostdeck (`~/Devspace/Android/Ghostdeck`); share code by vendoring in v1.
- No copies of real products, Nova or Niagara: original styles only (spec §3).
- Core APK has no INTERNET permission.
- Branch + PR for every change; never stack PRs; check CI.
