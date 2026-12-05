package net.cybercoretech.rewind.modules

import java.util.Locale
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModuleFolder
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.OTHER_ID
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ModulesTreeTest {
    private fun key(name: String, user: Long = 0) = AppKey("com.$name", "Main", user)
    private fun entry(name: String, user: Long = 0) = AppEntry(key(name, user), name.replaceFirstChar { it.uppercase() }, ProfileKind.PERSONAL)

    private val visible = listOf("claude", "codex", "gemini", "github", "maps", "spotify").map { entry(it) }

    private val modules = ModulesConfig(
        setUp = true,
        categories = listOf(
            ModuleCategory(
                "ai", "AI",
                rows = listOf(AppModuleRow("r-claude", key("claude")), AppModuleRow("r-codex", key("codex"), name = "Coder")),
                folders = listOf(ModuleFolder("dev", "Dev", rows = listOf(AppModuleRow("r-github", key("github")), AppModuleRow("r-claude2", key("claude"))))),
            ),
            ModuleCategory("music", "Music", glyph = "music", rows = listOf(AppModuleRow("r-spotify", key("spotify")))),
        ),
    )

    private fun lines(expanded: Set<String> = emptySet(), query: String = "", m: ModulesConfig = modules, v: List<AppEntry> = visible) =
        modulesLines(m, v, expanded, query, Locale.ROOT)

    @Test fun collapsedShowsOnlyCategoriesAndOther() {
        assertEquals(listOf("ai", "music", OTHER_ID), lines().map { it.id })
        assertTrue(lines().all { it is CategoryLine && !it.expanded && it.depth == 0 })
        assertTrue((lines().last() as CategoryLine).isOther)
    }

    @Test fun expandedCategoryShowsFoldersThenRows() {
        val l = lines(setOf("ai"))
        assertEquals(listOf("ai", "dev", "r-claude", "r-codex", "music", OTHER_ID), l.map { it.id })
        assertTrue((l[0] as CategoryLine).expanded)
        assertEquals(1, l[1].depth)
        assertEquals(1, l[2].depth)
        assertEquals("Coder", (l[3] as AppLine).label)
        assertEquals("Claude", (l[2] as AppLine).label)
        assertEquals("ai", (l[2] as AppLine).parentId)
    }

    @Test fun expandedFolderShowsItsRowsAtDepthTwo() {
        val l = lines(setOf("ai", "dev"))
        assertEquals(listOf("ai", "dev", "r-github", "r-claude2", "r-claude", "r-codex", "music", OTHER_ID), l.map { it.id })
        assertEquals(2, l[2].depth)
        assertEquals("dev", (l[2] as AppLine).parentId)
    }

    @Test fun aFolderInACollapsedCategoryStaysHidden() {
        assertEquals(listOf("ai", "music", OTHER_ID), lines(setOf("dev")).map { it.id })
    }

    @Test fun otherIsLastAndHoldsUnplacedApps() {
        val l = lines(setOf(OTHER_ID))
        val other = l.dropWhile { it.id != OTHER_ID }
        assertEquals(listOf(key("gemini"), key("maps")), other.drop(1).map { (it as AppLine).key })
        assertEquals("other-com.gemini/Main/0", other[1].id)
        assertEquals(listOf(key("gemini"), key("maps")), (other[0] as CategoryLine).appKeys)
    }

    @Test fun hiddenOtherIsLeftOut() {
        assertEquals(listOf("ai", "music"), lines(m = modules.copy(showOther = false)).map { it.id })
    }

    @Test fun rowsOfAppsNotVisibleAreNotDrawn() {
        val withoutSpotify = visible.filter { it.key != key("spotify") }
        val l = lines(setOf("music", OTHER_ID), v = withoutSpotify)
        assertEquals(listOf("ai", "music", OTHER_ID, "other-com.gemini/Main/0", "other-com.maps/Main/0"), l.map { it.id })
        assertEquals(emptyList<AppKey>(), (l[1] as CategoryLine).appKeys)
    }

    @Test fun categoryAppKeysIncludeFolderAppsOnce() {
        assertEquals(listOf(key("claude"), key("codex"), key("github")), (lines()[0] as CategoryLine).appKeys)
    }

    @Test fun searchFindsAppsInsideCollapsedCategories() {
        val l = lines(query = "spot")
        assertEquals(listOf("r-spotify"), l.map { it.id })
        assertEquals("music", (l.single() as AppLine).parentId)
        assertEquals(0, l.single().depth)
    }

    @Test fun searchMatchesCustomRowNames() {
        val l = lines(query = "coder")
        assertEquals(listOf(key("codex")), l.map { (it as AppLine).key })
        assertEquals("Coder", (l.single() as AppLine).label)
    }

    @Test fun searchReachesOther() {
        assertEquals(listOf("other-com.maps/Main/0"), lines(query = "map").map { it.id })
    }

    @Test fun searchReachesAppsEvenWithOtherHidden() {
        assertEquals(listOf("other-com.maps/Main/0"), lines(query = "map", m = modules.copy(showOther = false)).map { it.id })
    }

    @Test fun searchListsEachAppOnce() {
        val l = lines(query = "cla")
        assertEquals(listOf(key("claude")), l.map { (it as AppLine).key })
    }
}
