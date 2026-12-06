package net.cybercoretech.rewind.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ModulesConfigTest {
    private fun key(i: Int) = AppKey("pkg$i", "pkg$i.Main", 0)

    private fun config(modules: ModulesConfig = ModulesConfig()) = RewindConfig(
        pages = listOf(Page("p1", ListContent(emptyList()))),
        homePageId = "p1",
        modules = modules,
    )

    private fun category(id: String = "c1", name: String = "AI", rows: List<ModuleRow> = emptyList(), folders: List<ModuleFolder> = emptyList()) =
        ModuleCategory(id, name, rows = rows, folders = folders)

    @Test fun oldFilesLoadWithEmptyModules() {
        val old = RewindJson.encodeToString(RewindConfig.serializer(), config())
            .replace(Regex(""","modules":\{[^{}]*\}"""), "")
        assertTrue("modules key removed: $old", "\"modules\":" !in old)
        assertEquals(ModulesConfig(), RewindJson.decodeFromString(RewindConfig.serializer(), old).modules)
    }

    @Test fun modulesRoundTrip() {
        val cfg = config(
            ModulesConfig(
                setUp = true,
                categories = listOf(
                    category(
                        rows = listOf(AppModuleRow("r1", key(1)), AppModuleRow("r2", key(2), name = "Chat")),
                        folders = listOf(ModuleFolder("f1", "Coding", glyph = "notes", rows = listOf(AppModuleRow("r3", key(3))))),
                    ),
                ),
                showOther = false,
            ),
        ).copy(drawerStyle = DrawerStyle.MODULES)
        val json = RewindJson.encodeToString(RewindConfig.serializer(), cfg)
        assertEquals(cfg, RewindJson.decodeFromString(RewindConfig.serializer(), json))
        assertTrue(json, "\"type\":\"app\"" in json)
        assertTrue(json, "\"drawerStyle\":\"modules\"" in json)
    }

    @Test fun validationRejects() {
        assertNotNull(config(ModulesConfig(categories = listOf(category(name = "  ")))).validationError())
        assertNotNull(config(ModulesConfig(categories = listOf(category(folders = listOf(ModuleFolder("f1", "x".repeat(41))))))).validationError())
        assertNotNull(config(ModulesConfig(categories = listOf(category(rows = listOf(AppModuleRow("r1", key(1), name = "y".repeat(41))))))).validationError())
        assertNotNull(config(ModulesConfig(categories = listOf(category(id = "dup", rows = listOf(AppModuleRow("dup", key(1))))))).validationError())
        assertNotNull(config(ModulesConfig(categories = listOf(category(id = OTHER_ID)))).validationError())
    }

    @Test fun validationAccepts() {
        val cfg = config(ModulesConfig(categories = listOf(category(name = "z".repeat(40), rows = listOf(AppModuleRow("r1", key(1), name = null))))))
        assertNull(cfg.validationError())
    }
}
