# Agent handoff: Rewind Launcher

**Updated:** 2026-12-02

## State
- Design spec rev 1 written: `docs/superpowers/specs/2026-12-02-rewind-launcher-design.md`. **Waiting for the owner's review.** Open questions are in §14.
- Local git repo, remote `origin` = https://github.com/cybercoretech/rewind-launcher (public, empty). Nothing committed or pushed yet.
- Site name `rewind-launcher.pages.dev` was free on 2026-12-02. Re-check before the first deploy (no Pages project exists yet).

## Next
1. Owner reviews the spec and answers §14.
2. Write the M0+M1 implementation plan (`docs/superpowers/plans/`).
3. M0: scaffold, vendor Ghostdeck foundations (note the source commit in each copied file), privacy gate, CI.

## Rules for this project
- Separate app from Ghostdeck (`~/Devspace/Android/Ghostdeck`); share code by vendoring in v1.
- No copies of real products, Nova or Niagara: original styles only (spec §3).
- Core APK has no INTERNET permission.
- Branch + PR for every change; never stack PRs; check CI.
