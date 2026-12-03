# Agent handoff: Rewind Launcher

**Updated:** 2026-12-02

## State
- Design spec rev 2: `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`. Owner answered all open questions (no weather, no gesture lock, no Nova import, shared library = `rewind-ghost`). Waiting for spec approval.
- `main` pushed to https://github.com/cybercoretech/rewind-launcher (first commit 774842e, 2026-12-02). Further changes go through branch + PR.
- Site name `rewind-launcher.pages.dev` was free on 2026-12-02. Re-check before the first deploy (no Pages project exists yet).

## Next
1. Owner merges the spec rev 2 PR (approval).
2. Write the M0+M1 implementation plan (`docs/superpowers/plans/`).
3. M0: scaffold, vendor Ghostdeck foundations (note the source commit in each copied file), privacy gate, CI.

## Rules for this project
- Separate app from Ghostdeck (`~/Devspace/Android/Ghostdeck`); share code by vendoring in v1.
- No copies of real products, Nova or Niagara: original styles only (spec §3).
- Core APK has no INTERNET permission.
- Branch + PR for every change; never stack PRs; check CI.
