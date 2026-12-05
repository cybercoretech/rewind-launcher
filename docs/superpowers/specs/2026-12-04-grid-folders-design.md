# Grid folders and multi-add — design (short)

**Owner's ask (2026-12-04):** on Grid pages, (1) an **Add folder** entry in the "This page" menu (hold an empty spot), (2) **Rename** for folders, (3) **rearrange apps inside an open folder**, and (4) **Add app** picks as many apps as you like, then one **Add** button adds them all (today one tap adds one app and closes).

**Why:** organising the desktop is slow today: folders only come from dragging app onto app, are all called "Folder", keep drop order, and filling a page means reopening the picker for every app.

## Approaches (for Add folder)

- **A. Name it, then pick its apps — chosen by the owner.** No change to how folders are saved: a folder still needs 2+ apps.
- B. Allow empty folders — rejected: changes the rule every saved folder is checked against and needs an "empty folder" look.

Rearranging follows the desktop's own gesture (hold and drag; hold and let go opens the menu) rather than a separate edit mode — one way of handling things everywhere on the page.

## Behaviour

1. **Add app (multi):** the existing picker gains a tick on every row. Tapping a row ticks or unticks it; search keeps ticks. A bottom button **Add (n)** is disabled at 0. Apps go into free cells in reading order, in the order they were ticked. If the page fills before all fit, the ones that fit are added and the existing "page full" notice says how many didn't. *(My call: tick order, partial add.)*
2. **Add folder:** "This page" on a Grid page gains **Add folder** under Add app. If the page has no free 2×2 spot, it shows the page-full notice and stops. Otherwise: a name box (prefilled "Folder", 40 characters max, Save disabled when blank) → the same multi picker with **Done (n)**, enabled from 2 apps → the folder lands in the first free spot. Back or cancel at any step adds nothing. *(My call: prefilled name, 40-character cap matching Modules.)*
3. **Rename:** holding a folder gives **Rename** above Remove folder: the same name box, prefilled with the current name; the name is trimmed.
4. **Rearrange in an open folder:** hold an app and drag it; the others make room, and letting go saves the new order. Hold and let go without moving opens the app's menu: **Move left**, **Move right** (each hidden at its end), **Remove from folder**. TalkBack gets the same three as actions. With Reduce motion on, the others jump instead of sliding.

## Constraints

- Every change goes through a config op in `core/model` (`GridOps.kt`) that can't produce a config Rewind refuses to load; a folder keeps 2+ apps; no new permission; no INTERNET.
- Grid pages only (List pages have no folders or Add app picker).

## Left to the builder

Sharing the Modules name box and tick list versus small grid copies; the drag-reorder hit testing; test and tag names.
