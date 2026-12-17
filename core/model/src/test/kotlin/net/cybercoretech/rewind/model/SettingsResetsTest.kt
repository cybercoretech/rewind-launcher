package net.cybercoretech.rewind.model

import kotlinx.serialization.json.JsonPrimitive
import net.cybercoretech.rewind.theme.BuiltInPacks
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsResetsTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)
    private val defaults = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")

    private fun base() = RewindConfig(
        pages = listOf(Page("l", ListContent(listOf(key(1)))), Page("g", GridContent(items = listOf(AppItem("a", Cell(0, 0), key(2)))))),
        homePageId = "l",
        dock = listOf(key(3)),
    )

    @Test fun homeResetRestoresItsFieldsOnly() {
        val c = base().copy(
            dockSize = 3, iconScale = IconScale.XL, labelScale = LabelScale.L, showGridLabels = false, favouritesLimit = 4,
            listIcons = false, infiniteScroll = true, layoutLocked = true, drawerColumns = 3, hiddenApps = listOf(key(9)),
        )
        val out = c.resetHomeSection()
        assertEquals(defaults.dockSize, out.dockSize)
        assertEquals(defaults.iconScale, out.iconScale)
        assertEquals(defaults.labelScale, out.labelScale)
        assertEquals(defaults.showGridLabels, out.showGridLabels)
        assertEquals(defaults.favouritesLimit, out.favouritesLimit)
        assertEquals(defaults.listIcons, out.listIcons)
        assertEquals(defaults.infiniteScroll, out.infiniteScroll)
        assertEquals(defaults.layoutLocked, out.layoutLocked)
        assertEquals(3, out.drawerColumns)
        assertEquals(listOf(key(9)), out.hiddenApps)
        assertEquals(c.pages, out.pages)
        assertEquals(c.dock, out.dock)
    }

    @Test fun homeResetKeepsABigGridThatWouldMoveApps() {
        val c = base().copy(
            gridColumns = 8, gridRows = 10,
            pages = listOf(Page("g", GridContent(8, 10, listOf(AppItem("a", Cell(14, 0), key(2)))))), homePageId = "g",
        )
        assertTrue(c.homeResetKeepsGrid())
        val out = c.resetHomeSection()
        assertEquals(8, out.gridColumns)
        assertEquals(10, out.gridRows)
        assertEquals(c.pages, out.pages)
    }

    @Test fun homeResetShrinksAGridWhenNothingMoves() {
        val c = base().copy(
            gridColumns = 6, gridRows = 7,
            pages = listOf(Page("g", GridContent(6, 7, listOf(AppItem("a", Cell(2, 2), key(2)))))), homePageId = "g",
        )
        assertFalse(c.homeResetKeepsGrid())
        val out = c.resetHomeSection()
        assertEquals(defaults.gridColumns, out.gridColumns)
        assertEquals(defaults.gridRows, out.gridRows)
        assertEquals(1, out.pages.size)
        assertEquals(Cell(2, 2), (out.pages.single().content as GridContent).items.single().cell)
    }

    @Test fun homeResetOnTheDefaultGridDoesNotKeepIt() {
        assertFalse(base().homeResetKeepsGrid())
    }

    @Test fun drawerResetKeepsHiddenApps() {
        val c = base().copy(
            drawerStyle = DrawerStyle.GRID, drawerColumns = 3, scrollerSide = Side.LEFT, showHiddenRow = true,
            hiddenApps = listOf(key(9)),
        )
        val out = c.resetDrawerSection()
        assertEquals(defaults.drawerStyle, out.drawerStyle)
        assertEquals(defaults.drawerColumns, out.drawerColumns)
        assertEquals(defaults.scrollerSide, out.scrollerSide)
        assertEquals(defaults.showHiddenRow, out.showHiddenRow)
        assertEquals(listOf(key(9)), out.hiddenApps)
    }

    @Test fun lookResetKeepsCustomPacksAndOverrides() {
        val custom = listOf(JsonPrimitive("pack"))
        val c = base().copy(packId = "vhs", iconChoice = "pack:x", reducedMotion = true, plainFont = true, customPacks = custom)
        val out = c.resetLookSection()
        assertEquals(BuiltInPacks.DEFAULT_ID, out.packId)
        assertEquals(defaults.iconChoice, out.iconChoice)
        assertEquals(custom, out.customPacks)
        assertEquals(c.iconOverrides, out.iconOverrides)
    }

    @Test fun gesturesResetRestoresBothSwipes() {
        val out = base().copy(swipeUp = GestureAction.NOTHING, swipeDown = GestureAction.NOTIFICATIONS).resetGesturesSection()
        assertEquals(defaults.swipeUp, out.swipeUp)
        assertEquals(defaults.swipeDown, out.swipeDown)
    }

    @Test fun foldersAndBadgesResetToTheirDefaults() {
        val c = base().copy(folders = FolderLook().copy(opacity = 40), badges = BadgeSettings().copy(enabled = !BadgeSettings().enabled))
        assertEquals(FolderLook(), c.resetFoldersSection().folders)
        assertEquals(BadgeSettings(), c.resetBadgesSection().badges)
        assertEquals(c.pages, c.resetFoldersSection().resetBadgesSection().pages)
    }

    @Test fun lookResetLeavesMotionAndFont() {
        val out = base().copy(packId = "vhs", reducedMotion = true, plainFont = true).resetLookSection()
        assertTrue(out.reducedMotion)
        assertTrue(out.plainFont)
    }

    @Test fun comfortResetRestoresComfortMotionAndFont() {
        val c = base().copy(
            comfort = ComfortSettings(HoldTime.LONG, Wobble.BIG, largeTouch = true), reducedMotion = true, plainFont = true, packId = "vhs",
        )
        val out = c.resetComfortSection()
        assertEquals(ComfortSettings(), out.comfort)
        assertFalse(out.reducedMotion)
        assertFalse(out.plainFont)
        assertEquals(c.pages, out.pages)
        assertEquals(c.dock, out.dock)
        assertEquals("vhs", out.packId)
    }
}
