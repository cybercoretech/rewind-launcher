package net.cybercoretech.rewind.model

import net.cybercoretech.rewind.catalog.AppCategory
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModulesOpsTest {
    private fun key(name: String, user: Long = 0) = AppKey("com.$name", "Main", user)
    private fun entry(name: String, category: AppCategory = AppCategory.UNDEFINED, user: Long = 0) =
        AppEntry(key(name, user), name, ProfileKind.PERSONAL, category)

    private fun config(vararg categories: ModuleCategory) = RewindConfig(
        pages = listOf(Page("p1", ListContent(emptyList()))),
        homePageId = "p1",
        modules = ModulesConfig(setUp = true, categories = categories.toList()),
    )

    private fun cat(id: String, name: String = id, vararg keys: AppKey, folders: List<ModuleFolder> = emptyList()) =
        ModuleCategory(id, name, rows = keys.mapIndexed { i, k -> AppModuleRow("$id-r$i", k) }, folders = folders)

    private fun RewindConfig.edit(vararg edits: ModulesEdit) = edits.fold(this) { c, e -> c.applyModules(e) }
    private val RewindConfig.cats get() = modules.categories

    @Test fun addCategoryTrimsAndCaps() {
        val c = config().edit(ModulesEdit.AddCategory("  " + "x".repeat(50)))
        assertEquals("x".repeat(40), c.cats.single().name)
    }

    @Test fun blankCategoryNameIsIgnored() {
        val c = config()
        assertEquals(c, c.edit(ModulesEdit.AddCategory("   ")))
        val withA = config(cat("a"))
        assertEquals(withA, withA.edit(ModulesEdit.AddFolder("a", " ")))
    }

    @Test fun addAppsSkipsDuplicatesInTheSameTarget() {
        val c = config(cat("ai", "AI", key("claude"))).edit(ModulesEdit.AddApps("ai", listOf(key("claude"), key("codex"), key("codex"))))
        assertEquals(listOf(key("claude"), key("codex")), c.cats.single().rows.map { (it as AppModuleRow).key })
    }

    @Test fun addAppsReachesAFolder() {
        val c = config(cat("dev", folders = listOf(ModuleFolder("gh", "GitHub")))).edit(ModulesEdit.AddApps("gh", listOf(key("github"))))
        assertEquals(key("github"), (c.cats.single().folders.single().rows.single() as AppModuleRow).key)
    }

    @Test fun anAppMaySitInTwoCategories() {
        val c = config(cat("ai"), cat("work")).edit(
            ModulesEdit.AddApps("ai", listOf(key("claude"))),
            ModulesEdit.AddApps("work", listOf(key("claude"))),
        )
        assertTrue(c.cats.all { cat -> cat.rows.any { (it as AppModuleRow).key == key("claude") } })
    }

    @Test fun otherHoldsOnlyUnplacedApps() {
        val visible = listOf(entry("claude"), entry("claude", user = 10), entry("maps"))
        val m = config(cat("ai", "AI", key("claude"))).modules
        assertEquals(listOf(key("claude", 10), key("maps")), m.otherApps(visible).map { it.key })
        assertEquals(setOf(key("claude")), m.placedKeys())
    }

    @Test fun deleteCategorySendsItsAppsToOther() {
        val c = config(cat("ai", "AI", key("claude"), folders = listOf(ModuleFolder("f", "F", rows = listOf(AppModuleRow("fr", key("codex"))))))).edit(ModulesEdit.Delete("ai"))
        assertTrue(c.cats.isEmpty())
        assertEquals(listOf(key("claude"), key("codex")), c.modules.otherApps(listOf(entry("claude"), entry("codex"))).map { it.key })
    }

    @Test fun deleteRemovesAFolderOrARow() {
        val base = config(cat("ai", "AI", key("claude"), folders = listOf(ModuleFolder("f", "F"))))
        assertTrue(base.edit(ModulesEdit.Delete("f")).cats.single().folders.isEmpty())
        assertTrue(base.edit(ModulesEdit.Delete("ai-r0")).cats.single().rows.isEmpty())
    }

    @Test fun moveClampsWithinSiblings() {
        val base = config(cat("a"), cat("b"), cat("c"))
        assertEquals(listOf("b", "a", "c"), base.edit(ModulesEdit.Move("a", 1)).cats.map { it.id })
        assertEquals(listOf("c", "a", "b"), base.edit(ModulesEdit.Move("c", -9)).cats.map { it.id })
        assertEquals(listOf("a", "b", "c"), base.edit(ModulesEdit.Move("c", 5)).cats.map { it.id })
        val rows = config(cat("x", "X", key("one"), key("two"))).edit(ModulesEdit.Move("x-r0", 1))
        assertEquals(listOf(key("two"), key("one")), rows.cats.single().rows.map { (it as AppModuleRow).key })
    }

    @Test fun moveRowLeavesTheSourceAndJoinsTheTarget() {
        val c = config(cat("a", "A", key("one")), cat("b")).edit(ModulesEdit.MoveRow("a-r0", "b"))
        assertTrue(c.cats[0].rows.isEmpty())
        assertEquals(key("one"), (c.cats[1].rows.single() as AppModuleRow).key)
    }

    @Test fun moveRowIntoATargetThatHasTheAppDropsTheMovedRow() {
        val c = config(cat("a", "A", key("one")), cat("b", "B", key("one"))).edit(ModulesEdit.MoveRow("a-r0", "b"))
        assertTrue(c.cats[0].rows.isEmpty())
        assertEquals(1, c.cats[1].rows.size)
    }

    @Test fun renameRowToBlankClearsTheCustomName() {
        val named = config(cat("a", "A", key("one"))).edit(ModulesEdit.Rename("a-r0", "Uno"))
        assertEquals("Uno", named.cats.single().rows.single().name)
        assertNull(named.edit(ModulesEdit.Rename("a-r0", "  ")).cats.single().rows.single().name)
        assertEquals("Tools", named.edit(ModulesEdit.Rename("a", " Tools ")).cats.single().name)
        assertEquals("A", named.edit(ModulesEdit.Rename("a", " ")).cats.single().name)
    }

    @Test fun autoSortPlacesTaggedAppsOnly() {
        val apps = listOf(entry("spotify", AppCategory.AUDIO), entry("maps", AppCategory.MAPS), entry("odd"), entry("signal", AppCategory.SOCIAL))
        val m = ModulesConfig().autoSorted(apps)
        assertEquals(listOf("Social", "Music", "Maps"), m.categories.map { it.name })
        assertEquals(listOf("starter-social", "starter-audio", "starter-maps"), m.categories.map { it.id })
        assertEquals(listOf("messages", "music", "maps"), m.categories.map { it.glyph })
        assertEquals(listOf(key("odd")), m.otherApps(apps).map { it.key })
    }

    @Test fun autoSortNeverMovesPlacedApps() {
        val mine = cat("mine", "Mine", key("spotify"))
        val m = ModulesConfig(categories = listOf(mine)).autoSorted(listOf(entry("spotify", AppCategory.AUDIO)))
        assertEquals(listOf(mine), m.categories)
    }

    @Test fun autoSortReusesStarterCategories() {
        val once = ModulesConfig().autoSorted(listOf(entry("spotify", AppCategory.AUDIO)))
        val twice = once.autoSorted(listOf(entry("spotify", AppCategory.AUDIO), entry("tidal", AppCategory.AUDIO)))
        assertEquals(1, twice.categories.size)
        assertEquals(listOf(key("spotify"), key("tidal")), twice.categories.single().rows.map { (it as AppModuleRow).key })
    }

    @Test fun setUpChoices() {
        val fresh = config().copy(modules = ModulesConfig())
        val empty = fresh.edit(ModulesEdit.SetUp(autoSort = false, apps = listOf(entry("spotify", AppCategory.AUDIO))))
        assertTrue(empty.modules.setUp)
        assertTrue(empty.cats.isEmpty())
        val sorted = fresh.edit(ModulesEdit.SetUp(autoSort = true, apps = listOf(entry("spotify", AppCategory.AUDIO))))
        assertEquals("Music", sorted.cats.single().name)
    }

    @Test fun everyEditKeepsTheConfigValid() {
        val long = "n".repeat(60)
        var c = config(cat("ai", "AI", key("claude"), folders = listOf(ModuleFolder("f", "F"))))
        val edits = listOf(
            ModulesEdit.SetUp(true, listOf(entry("spotify", AppCategory.AUDIO))),
            ModulesEdit.AddCategory(long),
            ModulesEdit.AddFolder("ai", long),
            ModulesEdit.Rename("ai", long),
            ModulesEdit.Rename("ai-r0", long),
            ModulesEdit.Rename("nope", long),
            ModulesEdit.Move("ai", 3),
            ModulesEdit.AddApps("f", listOf(key("x"), key("x"))),
            ModulesEdit.AddApps("nope", listOf(key("y"))),
            ModulesEdit.MoveRow("ai-r0", "f"),
            ModulesEdit.MoveRow("nope", "ai"),
            ModulesEdit.Delete("nope"),
            ModulesEdit.Delete("f"),
        )
        for (e in edits) {
            c = c.applyModules(e)
            assertNull("$e", c.validationError())
        }
        assertFalse(c.cats.isEmpty())
    }

    private fun List<ModuleRow>.keys() = map { (it as AppModuleRow).key }
    private fun withFolder(own: List<AppKey>, folder: List<ModuleRow>) = config(
        ModuleCategory("a", "A", rows = own.mapIndexed { i, k -> AppModuleRow("a-r$i", k) }, folders = listOf(ModuleFolder("f", "F", rows = folder))),
    )

    @Test fun placeReordersWithinACategory() {
        val c = config(cat("a", "A", key("one"), key("two"), key("three"))).edit(ModulesEdit.Place("a-r2", "a", "a-r0"))
        assertEquals(listOf(key("three"), key("one"), key("two")), c.cats[0].rows.keys())
    }

    @Test fun placeAtEndWhenBeforeIsNull() {
        val c = config(cat("a", "A", key("one"), key("two"), key("three"))).edit(ModulesEdit.Place("a-r0", "a", null))
        assertEquals(listOf(key("two"), key("three"), key("one")), c.cats[0].rows.keys())
    }

    @Test fun placeKeepsHiddenRowsInPlace() {
        val c = config(cat("a", "A", key("one"), key("hidden"), key("two"))).edit(ModulesEdit.Place("a-r2", "a", "a-r0"))
        assertEquals(listOf(key("two"), key("one"), key("hidden")), c.cats[0].rows.keys())
    }

    @Test fun placeMovesIntoASubFolder() {
        val c = withFolder(listOf(key("one")), listOf(AppModuleRow("f-r0", key("two")))).edit(ModulesEdit.Place("a-r0", "f", "f-r0"))
        assertTrue(c.cats[0].rows.isEmpty())
        assertEquals(listOf(key("one"), key("two")), c.cats[0].folders[0].rows.keys())
    }

    @Test fun placeIntoAContainerHoldingTheSameAppJustLeaves() {
        val c = withFolder(listOf(key("one")), listOf(AppModuleRow("f-r0", key("one")))).edit(ModulesEdit.Place("a-r0", "f", null))
        assertTrue(c.cats[0].rows.isEmpty())
        assertEquals(1, c.cats[0].folders[0].rows.size)
    }

    @Test fun placeBeforeItselfChangesNothing() {
        val start = config(cat("a", "A", key("one"), key("two")))
        assertEquals(start, start.edit(ModulesEdit.Place("a-r1", "a", "a-r1")))
    }

    @Test fun placeWithUnknownIdsChangesNothing() {
        val start = withFolder(listOf(key("one"), key("two")), listOf(AppModuleRow("f-r0", key("three"))))
        for (e in listOf(
            ModulesEdit.Place("nope", "a", null),
            ModulesEdit.Place("a-r0", "nope", null),
            ModulesEdit.Place("a-r0", "a", "f-r0"),
        )) assertEquals("$e", start, start.edit(e))
    }
}
