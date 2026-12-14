# Rearrange apps on the Modules page — design

Approved by the owner on 2026-12-14.

## Why

On the Modules page each module (AI, Music, Social…) shows its apps in a grid, in the order they were added. The owner wants to put them in their own order, and to move an app between the module's own apps and its sub-folder sections by dragging, without going through menus.

## Goals

- **Hold and drag:** long-press an app on the Modules page and, without letting go, move it. The app lifts, a gap opens where it would land, and releasing drops it there.
- **Hold and release opens the menu as now:** a long press without moving still opens the six actions (Add apps to…, Also add to…, Move to…, Change icon, Rename, Remove).
- **Between sections:** an app can be dropped into another section of the same module: the module's own apps, or any sub-folder shown on the page.
- The new order is saved and backed up like every other Modules change.

## Non-goals

- Dragging to another module's tab. "Move to…" already does that.
- Dropping into a sub-folder with no apps: empty sub-folders aren't shown on the page today. "Move to…" fills them.
- Rearranging modules (tabs) or sub-folders themselves. Move up / Move down already exist.

## Anti-goals

- A drag that needs a long, precise movement before it starts: the owner has arthritis. Movement past the normal touch slop after the hold is enough.
- Losing or duplicating an app on a drop, or breaking the menu.

## Approaches

| Approach | Trade-off | Decision |
|---|---|---|
| **The folder gesture (`holdOrDrag`) plus hit-testing on the grid's layout** | Same feel as dragging in an open home-screen folder; the only new piece is finding the drop spot | **Chosen** |
| The Dock/List reorder helper (`Reorder.kt`) | Works along one axis; the grid wraps and has section headings | Rejected |
| The home screen's page-to-page drag layer | Built for home pages and folders; heavier, more ways to break | Rejected |

## Design (as approved)

- **Gesture:** each app tile on the Modules page uses `holdOrDrag` (`grid/edit/EditGestures.kt`): a hold without moving calls the existing menu; moving past the touch slop starts a drag.
- **Where it lands:** while dragging, the finger's position is matched against the grid's own layout data (`LazyGridState.layoutInfo.visibleItemsInfo`). The drop spot is "before app X in section S", or "at the end of section S" when past the section's last app. The other apps slide to show the gap.
- **The change saved:** a new `ModulesEdit.Place(rowId, containerId, beforeRowId?)`. It moves the row into `containerId` (a category or sub-folder of the same module), just before `beforeRowId`, or at the end when that is null. Saying where by neighbour, not by index, keeps hidden apps (in the module's list but not shown) in their places. Unknown ids change nothing. If the target container already holds the same app, the row just leaves (the same rule as `MoveRow`).
- **Locked Modules page:** no drag. The long press still offers only Unlock, as now.

## Constraints

- Rewind never declares `INTERNET`; no new dependency.
- `app:lintDebug` passes (CI lint gate); existing `ModulesPageTest` keeps passing.
- Device check on the S25 (`RFGL93GWEPV`, Rewind debug is the home app), driven over adb with `input swipe` so the owner doesn't have to drag.

## My calls (the owner can change these)

- **Auto-scroll:** while an app is held near the top or bottom edge of the grid, the grid scrolls, so long modules work.
- **Haptic tick** when the drag starts, like the List page scroller.
- **TalkBack:** each app also gets "Move earlier" and "Move later" accessibility actions (one place within its section), since dragging isn't usable with a screen reader.
- **Releasing over nothing** (off the grid, or on the module tabs) drops nothing: the app goes back to where it was.

## Left to the builder

- Lift look (scale and shadow) within the current theme; the gap animation.
- Auto-scroll speed and edge size.
