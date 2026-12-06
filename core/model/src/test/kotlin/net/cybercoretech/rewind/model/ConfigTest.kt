package net.cybercoretech.rewind.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ConfigTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)

    private fun list(id: String = "p1") = Page(id, ListContent(listOf(key(0))))

    private fun grid(id: String = "p2", vararg items: GridItem, columns: Int = 5, rows: Int = 6) =
        Page(id, GridContent(columns, rows, items.toList()))

    private fun config(
        pages: List<Page> = listOf(list()),
        home: String = "p1",
        limit: Int = 12,
        schema: Int = 1,
    ) = RewindConfig(schema = schema, pages = pages, homePageId = home, favouritesLimit = limit)

    @Test fun roundTripsThroughJson() {
        val cfg = RewindConfig(
            pages = listOf(
                list(),
                grid(
                    "p2",
                    AppItem("a", Cell(0, 0), key(1)),
                    FolderItem("f", Cell(2, 0), "Folder", listOf(key(2), key(3))),
                ),
            ),
            homePageId = "p1",
            dock = listOf(key(4)),
            drawerStyle = DrawerStyle.GRID,
            scrollerSide = Side.LEFT,
            showGridLabels = false,
            onboarded = true,
        )
        val text = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertEquals(cfg, RewindJson.decodeFromString(RewindConfig.serializer(), text))
        assertEquals(true, text.contains("\"type\":\"grid\"") || text.contains("\"type\": \"grid\""))
        assertEquals(true, text.contains("\"drawerStyle\":\"grid\""))
        assertEquals(true, text.contains("\"scrollerSide\":\"left\""))
        assertEquals(Side.LEFT, RewindJson.decodeFromString(RewindConfig.serializer(), text).scrollerSide)
        assertEquals(false, RewindJson.decodeFromString(RewindConfig.serializer(), text).showGridLabels)
        assertEquals(true, text.contains("\"onboarded\":true"))
        assertEquals(true, RewindJson.decodeFromString(RewindConfig.serializer(), text).onboarded)
    }

    @Test fun oldJsonWithoutNewFieldsGetsDefaults() {
        val old = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1","dock":[],"drawerStyle":"grid","favouritesLimit":7}"""
        val cfg = RewindJson.decodeFromString(RewindConfig.serializer(), old)
        assertEquals(Side.RIGHT, cfg.scrollerSide)
        assertEquals(true, cfg.showGridLabels)
        assertEquals(false, cfg.onboarded)
        assertEquals(DrawerStyle.GRID, cfg.drawerStyle)
        assertEquals(7, cfg.favouritesLimit)
    }

    @Test fun aFileWithoutBadgesDecodesWithTheDefaults() {
        val old = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1"}"""
        assertEquals(BadgeSettings(), RewindJson.decodeFromString(RewindConfig.serializer(), old).badges)
    }

    @Test fun badgesRoundTrip() {
        val badges = BadgeSettings(
            enabled = false, content = BadgeContent.NUMBER, look = BadgeLook.RETRO, customColor = "#39ff6a",
            customShape = BadgeShape.HEXAGON, retro = RetroLook.PIXEL, type = BadgeType.UNDERBAR,
            size = BadgeSize.LARGE, corner = Corner.BOTTOM_LEFT,
        )
        val cfg = config().copy(badges = badges)
        val text = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertEquals(cfg, RewindJson.decodeFromString(RewindConfig.serializer(), text))
        assertTrue(text, text.contains("\"corner\":\"bottom-left\""))
        assertTrue(text, text.contains("\"type\":\"under-bar\""))
        assertTrue(text, text.contains("\"look\":\"retro\""))
    }

    @Test fun aBadCustomColourIsRejected() {
        val cfg = config().copy(badges = BadgeSettings(customColor = "red"))
        assertEquals("badges.customColor 'red' is not #rrggbb", cfg.validationError())
    }

    @Test fun validConfigHasNoError() {
        assertNull(config().validationError())
        assertNull(config(pages = listOf(list(), grid("p2", AppItem("a", Cell(8, 10), key(1))))).validationError())
    }

    @Test fun validationRejects() {
        val folderOne = FolderItem("f", Cell(0, 0), "F", listOf(key(1)))
        val cases = mapOf(
            "no pages" to config(pages = emptyList()),
            "home missing" to config(home = "x"),
            "duplicate page ids" to config(pages = listOf(list("p1"), list("p1"))),
            "outside right" to config(pages = listOf(list(), grid("p2", AppItem("a", Cell(9, 0), key(1))))),
            "outside bottom" to config(pages = listOf(list(), grid("p2", AppItem("a", Cell(0, 11), key(1))))),
            "negative" to config(pages = listOf(list(), grid("p2", AppItem("a", Cell(-1, 0), key(1))))),
            "overlap" to config(
                pages = listOf(list(), grid("p2", AppItem("a", Cell(0, 0), key(1)), AppItem("b", Cell(1, 1), key(2)))),
            ),
            "small folder" to config(pages = listOf(list(), grid("p2", folderOne))),
            "limit zero" to config(limit = 0),
            "limit 31" to config(limit = 31),
            "schema 2" to config(schema = 2),
        )
        for ((name, cfg) in cases) assertNotNull(name, cfg.validationError())
    }

    @Test fun rejectsHugeCellWithoutOverflow() {
        val huge = config(
            pages = listOf(list(), grid("p2", AppItem("a", Cell(Int.MAX_VALUE, 0, 2, 2), key(1)))),
        )
        assertNotNull(huge.validationError())
    }

    @Test fun rejectsBadGridSize() {
        for (columns in listOf(0, 13)) {
            val cfg = config(pages = listOf(list(), grid("p2", columns = columns)))
            assertNotNull("columns $columns", cfg.validationError())
        }
        for (rows in listOf(0, 13)) {
            val cfg = config(pages = listOf(list(), grid("p2", rows = rows)))
            assertNotNull("rows $rows", cfg.validationError())
        }
    }

    @Test fun touchingItemsDoNotOverlap() {
        val cfg = config(
            pages = listOf(list(), grid("p2", AppItem("a", Cell(0, 0), key(1)), AppItem("b", Cell(2, 0), key(2)))),
        )
        assertNull(cfg.validationError())
    }

    @Test fun defaultConfigIsValid() {
        val cfg = defaultConfig(List(20) { key(it) })
        assertEquals(2, cfg.pages.size)
        assertEquals(cfg.pages[0].id, cfg.homePageId)
        assertEquals(12, (cfg.pages[0].content as ListContent).favourites.size)
        assertEquals(5, cfg.dock.size)
        assertNull(cfg.validationError())
    }

    @Test fun defaultConfigWithFewDefaultsUsesWhatItHas() {
        val cfg = defaultConfig(List(3) { key(it) })
        assertEquals(3, (cfg.pages[0].content as ListContent).favourites.size)
        assertEquals(3, cfg.dock.size)
        assertNull(cfg.validationError())
    }

    @Test fun m1FileDecodesWithM2Defaults() {
        val m1 = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1"}"""
        val cfg = RewindJson.decodeFromString(RewindConfig.serializer(), m1)
        assertEquals("neon-grid", cfg.packId)
        assertEquals("rewind", cfg.iconChoice)
        assertEquals(false, cfg.reducedMotion)
        assertEquals(false, cfg.plainFont)
    }

    @Test fun badIconChoiceIsInvalid() {
        for (bad in listOf("pack:", "bogus")) {
            val err = config().copy(iconChoice = bad).validationError()
            assertNotNull(bad, err)
            assertTrue(err!!, err.contains("iconChoice"))
        }
        assertNull(config().copy(iconChoice = "pack:com.example.icons").validationError())
        assertEquals(IconChoice.External("a.b"), IconChoice.parse("pack:a.b"))
        assertEquals("system", IconChoice.System.encode())
    }

    @Test fun oldConfigWithoutSizesLoadsWithDefaults() {
        val json = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1"}"""
        val cfg = RewindJson.decodeFromString(RewindConfig.serializer(), json)
        assertEquals(listOf(5, 6, 5, 5), listOf(cfg.gridColumns, cfg.gridRows, cfg.drawerColumns, cfg.dockSize))
        assertNull(cfg.validationError())
    }

    @Test fun sizesOutsideTheirRangesAreRejected() {
        val ok = config()
        assertNotNull(ok.copy(gridColumns = 9).validationError())
        assertNotNull(ok.copy(gridRows = 2).validationError())
        assertNotNull(ok.copy(drawerColumns = 8).validationError())
        assertNotNull(ok.copy(dockSize = 2).validationError())
        assertNotNull(ok.copy(dock = (0 until 8).map(::key)).validationError())
        assertNull(ok.copy(gridColumns = 8, gridRows = 10, drawerColumns = 7, dockSize = 7, dock = (0 until 7).map(::key)).validationError())
    }

    @Test fun modulesPageRoundTrips() {
        val c = RewindConfig(pages = listOf(list(), Page("m", ModulesContent)), homePageId = "p1", modulesPageAdded = true, modulesPageSelected = "ai")
        val json = RewindJson.encodeToString(RewindConfig.serializer(), c)
        assertTrue(json, json.contains("\"type\":\"modules\""))
        assertEquals(c, RewindJson.decodeFromString(RewindConfig.serializer(), json))
    }

    @Test fun selectedModuleIsLeftOutWhileUnset() {
        val json = RewindJson.encodeToString(RewindConfig.serializer(), RewindConfig(pages = listOf(list()), homePageId = "p1"))
        assertTrue(json, !json.contains("modulesPageSelected"))
    }

    @Test fun twoModulesPagesAreRejected() {
        val c = RewindConfig(pages = listOf(list(), Page("m1", ModulesContent), Page("m2", ModulesContent)), homePageId = "p1")
        val error = c.validationError()
        assertNotNull(error)
        assertTrue(error!!, error.contains("Modules page"))
    }

    @Test fun oldFileLoadsWithListIconsOn() {
        val old = """{"schema":1,"pages":[{"id":"p1","content":{"type":"list","favourites":[]}}],"homePageId":"p1","dock":[]}"""
        assertEquals(true, RewindJson.decodeFromString(RewindConfig.serializer(), old).listIcons)
    }

    @Test fun listIconsRoundTrips() {
        val cfg = defaultConfig(emptyList()).copy(listIcons = false)
        val text = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertEquals(false, RewindJson.decodeFromString(RewindConfig.serializer(), text).listIcons)
    }

    @Test fun badTileNamesAreRejected() {
        fun grid(vararg items: GridItem) = RewindConfig(pages = listOf(Page("g", GridContent(items = items.toList()))), homePageId = "g")
        val k1 = AppKey("a", "A", 0); val k2 = AppKey("b", "B", 0)
        assertEquals("page 'g' item 'a' has a blank name", grid(AppItem("a", Cell(0, 0), k1, label = " ")).validationError())
        assertEquals("page 'g' folder 'f' has a blank app name", grid(FolderItem("f", Cell(0, 0), "F", listOf(k1, k2), labels = listOf(FolderLabel(k1, "")))).validationError())
        assertEquals("page 'g' folder 'f' names an app it doesn't hold", grid(FolderItem("f", Cell(0, 0), "F", listOf(k1, k2), labels = listOf(FolderLabel(AppKey("c", "C", 0), "C")))).validationError())
        assertEquals("page 'g' folder 'f' names an app twice", grid(FolderItem("f", Cell(0, 0), "F", listOf(k1, k2), labels = listOf(FolderLabel(k1, "X"), FolderLabel(k1, "Y")))).validationError())
        assertNull(grid(AppItem("a", Cell(0, 0), k1, label = "Mail"), FolderItem("f", Cell(2, 0), "F", listOf(k1, k2), labels = listOf(FolderLabel(k2, "B")))).validationError())
    }

    // ---- Advanced options ----

    private val bare = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")

    @Test fun advancedDefaultsAreToday() {
        assertEquals(false, bare.layoutLocked)
        assertEquals(IconScale.M, bare.iconScale)
        assertEquals(LabelScale.M, bare.labelScale)
        assertEquals(false, bare.infiniteScroll)
        assertEquals(emptyList<AppKey>(), bare.hiddenApps)
        assertEquals(false, bare.showHiddenRow)
        assertEquals(GestureAction.DRAWER, bare.swipeUp)
        assertEquals(GestureAction.SEARCH, bare.swipeDown)
    }

    @Test fun defaultAdvancedFieldsAreNotWritten() {
        val json = RewindJson.encodeToString(RewindConfig.serializer(), bare)
        for (k in listOf("layoutLocked", "iconScale", "labelScale", "infiniteScroll", "hiddenApps", "showHiddenRow", "swipeUp", "swipeDown"))
            assertFalse("$k written: $json", json.contains("\"$k\""))
    }

    @Test fun advancedFieldsRoundTrip() {
        val c = bare.copy(
            layoutLocked = true, iconScale = IconScale.XL, labelScale = LabelScale.S, infiniteScroll = true,
            hiddenApps = listOf(AppKey("p", "A", 0)), showHiddenRow = true,
            swipeUp = GestureAction.SEARCH, swipeDown = GestureAction.NOTIFICATIONS,
        )
        assertEquals(c, RewindJson.decodeFromString(RewindConfig.serializer(), RewindJson.encodeToString(RewindConfig.serializer(), c)))
    }

    @Test fun drawerReachableOnlyWhenASwipeOpensIt() {
        assertFalse(bare.copy(swipeUp = GestureAction.NOTHING, swipeDown = GestureAction.NOTHING).drawerReachable)
        assertTrue(bare.copy(swipeUp = GestureAction.SEARCH, swipeDown = GestureAction.DRAWER).drawerReachable)
        assertTrue(bare.drawerReachable)
    }

    @Test fun setHiddenDropsRepeats() {
        val a = AppKey("p", "A", 0); val b = AppKey("q", "B", 0)
        assertEquals(listOf(a, b), bare.setHidden(listOf(a, b, a)).hiddenApps)
    }
}
