package net.cybercoretech.rewind.modules

import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModuleFolder
import net.cybercoretech.rewind.model.ModulesConfig
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ModulePageTest {
    private fun key(name: String) = AppKey("com.$name", "Main", 0)
    private fun entry(name: String) = AppEntry(key(name), name.replaceFirstChar { it.uppercase() }, ProfileKind.PERSONAL)
    private fun row(id: String, name: String, label: String? = null) = AppModuleRow(id, key(name), label)

    private val visible = listOf(entry("claude"), entry("chatgpt"), entry("termux"), entry("code"))
    private val modules = ModulesConfig(
        setUp = true,
        categories = listOf(
            ModuleCategory(
                "ai", "AI",
                rows = listOf(row("r1", "claude"), row("r2", "chatgpt", "Chat")),
                folders = listOf(
                    ModuleFolder("f1", "Dev", rows = listOf(row("r3", "termux"), row("r4", "code"))),
                    ModuleFolder("f2", "Gone", rows = listOf(row("r5", "uninstalled"))),
                ),
            ),
            ModuleCategory("music", "Music"),
        ),
    )

    @Test fun ownRowsComeFirstThenEachFolder() {
        val sections = modulePageSections(modules, visible, "ai")
        assertEquals(listOf(null, "f1"), sections.map { it.folderId })
        assertEquals(listOf(null, "Dev"), sections.map { it.title })
        assertEquals(listOf("r1", "r2"), sections[0].apps.map { it.rowId })
        assertEquals(listOf("r3", "r4"), sections[1].apps.map { it.rowId })
        assertEquals("f1", sections[1].apps[0].parentId)
        assertEquals("ai", sections[0].apps[0].parentId)
    }

    @Test fun rowNameOverridesTheAppLabel() {
        val apps = modulePageSections(modules, visible, "ai")[0].apps
        assertEquals(listOf("Claude", "Chat"), apps.map { it.label })
    }

    @Test fun uninstalledAppsAndEmptyFoldersAreLeftOut() {
        val sections = modulePageSections(modules, visible.take(2), "ai")
        assertEquals(listOf<String?>(null), sections.map { it.folderId })
        val music = modulePageSections(modules, visible, "music")
        assertEquals(1, music.size)
        assertEquals(emptyList<PageApp>(), music[0].apps)
    }

    @Test fun unknownCategoryGivesNothing() {
        assertEquals(emptyList<PageSection>(), modulePageSections(modules, visible, "nope"))
    }

    @Test fun selectedOrFirstFallsBack() {
        assertEquals("music", modules.selectedOrFirst("music"))
        assertEquals("ai", modules.selectedOrFirst("deleted"))
        assertEquals("ai", modules.selectedOrFirst(null))
        assertNull(ModulesConfig(setUp = true).selectedOrFirst("ai"))
    }
}
