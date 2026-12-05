# Drawer restyle: short design

Date: 2026-12-04. Approved by the owner ("Fixed 85% for now, go ahead").

## Intent

The owner asked for:
- smaller, less bold drawer names;
- each app's icon on the left before its name;
- a drawer that lets the wallpaper show through a little.

The row also becomes the shared row for the coming Modules drawer
(`2026-12-04-modules-drawer-design.md`), so the two drawers match.

## Design

- **Row (`AppRow`, in `:feature:pages`):** the app's badged icon tile at 40 dp, a 16 dp gap, then the name in the
  pack's body font at 18 sp (was 24 sp), regular weight, on one line with an ellipsis. Rows are at least 48 dp tall.
  A badge count is announced as the row's state, like List rows.
- **See-through:** the drawer background, List and Grid both, is the pack surface at a fixed 85 %
  (`DRAWER_SURFACE_ALPHA`). If a pack's colours would drop the names under 4.5:1 over a pure white or pure black
  wallpaper, the drawer goes more opaque (`drawerSurfaceAlpha`). All four built-in packs pass at exactly 85 %.
- **Home hidden behind the open drawer:** at 85 % the home page's clock and labels showed through on the phone.
  Once the drawer is fully open the pages are hidden (and silent to TalkBack), staying composed so their state
  survives; they show again as the drawer starts to close, so the slide looks the same. Approved by the owner.
- **Unchanged:** search, letter headers, the wave scroller, the long-press menu, and the Grid layout.

## Approaches

- **Restyle the row in place and extract it as `AppRow` (chosen).** It gives one list look to maintain, and Modules
  reuses it.
- **A separate "compact list" style beside the old one.** Rejected: two list drawers to maintain, and the owner wants
  this to be the look.
- **An opacity slider (70–100 %).** Deferred by the owner: fixed for now.

## Process note

This is a small change, so it was built straight from this design with TDD, without a separate written plan.
