package net.cybercoretech.rewind.model

import net.cybercoretech.rewind.theme.BuiltInPacks

/*
 * Settings → each section's "Reset this section to defaults". Every reset sets only its own section's settings back to
 * their defaults: pages, apps, dock contents, favourites, folders' contents, modules, widgets, icon overrides, the
 * hidden apps list and custom themes are never touched.
 */

/** The defaults every reset reads from: a fresh config, so a changed default is picked up without editing here. */
private fun RewindConfig.fresh() = RewindConfig(pages = pages, homePageId = homePageId)

/**
 * True when going back to the default grid would move anything (add a page, move or shrink an item or widget), so
 * Home screen's reset leaves the grid as it is. False when the grid already is the default.
 */
fun RewindConfig.homeResetKeepsGrid(): Boolean {
    val d = fresh()
    if (gridColumns == d.gridColumns && gridRows == d.gridRows) return false
    val shrunk = withGridSize(d.gridColumns, d.gridRows)
    if (shrunk.pages.size != pages.size) return true
    return shrunk.pages.zip(pages).any { (after, before) -> after.withoutGridSize() != before.withoutGridSize() }
}

/** A page with its grid size left out, so only what is on it is compared. */
private fun Page.withoutGridSize(): Page = (content as? GridContent)?.let { copy(content = it.copy(columns = 0, rows = 0)) } ?: this

/** Home screen: grid (only when nothing would move), dock size, icon and label size, labels, favourites, scroll, lock. */
fun RewindConfig.resetHomeSection(): RewindConfig {
    val d = fresh()
    val sized = if (homeResetKeepsGrid()) this else withGridSize(d.gridColumns, d.gridRows)
    return sized.copy(
        dockSize = d.dockSize,
        iconScale = d.iconScale,
        labelScale = d.labelScale,
        showGridLabels = d.showGridLabels,
        favouritesLimit = d.favouritesLimit,
        listIcons = d.listIcons,
        infiniteScroll = d.infiniteScroll,
        layoutLocked = d.layoutLocked,
    )
}

/** App drawer: style, columns, scroller side and the hidden row; the hidden apps list stays. */
fun RewindConfig.resetDrawerSection(): RewindConfig = fresh().let { d ->
    copy(drawerStyle = d.drawerStyle, drawerColumns = d.drawerColumns, scrollerSide = d.scrollerSide, showHiddenRow = d.showHiddenRow)
}

/** Look & feel: theme and icons; custom themes and icon overrides stay. */
fun RewindConfig.resetLookSection(): RewindConfig = fresh().let { d -> copy(packId = BuiltInPacks.DEFAULT_ID, iconChoice = d.iconChoice) }

/** Comfort: hold time, wobble, larger touch areas, reduce motion and plain font. */
fun RewindConfig.resetComfortSection(): RewindConfig = fresh().let { d ->
    copy(comfort = ComfortSettings(), reducedMotion = d.reducedMotion, plainFont = d.plainFont)
}

/** Gestures: swipe up and swipe down. */
fun RewindConfig.resetGesturesSection(): RewindConfig = fresh().let { d -> copy(swipeUp = d.swipeUp, swipeDown = d.swipeDown) }

/** Folders: the folder look. */
fun RewindConfig.resetFoldersSection(): RewindConfig = copy(folders = FolderLook())

/** Notification badges: the badge settings. */
fun RewindConfig.resetBadgesSection(): RewindConfig = copy(badges = BadgeSettings())
