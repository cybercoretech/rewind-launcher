package net.cybercoretech.rewind.exports

import android.content.ComponentName
import android.os.Process
import androidx.test.core.app.ApplicationProvider
import java.io.File
import kotlinx.serialization.json.JsonPrimitive
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.saveTheme
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.host.pickableProviders
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ExportThemesTest {
    private val context = ApplicationProvider.getApplicationContext<android.content.Context>()
    private val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
    private val catalog = PackCatalog(read)
    private val mine = BuiltInPacks.PLAIN.copy(id = "my-00000001", name = "Mine", palette = BuiltInPacks.PLAIN.palette.copy(accent = "#ff4040"))
    private val cfg = RewindConfig(pages = listOf(Page("g", GridContent(5, 6, emptyList()))), homePageId = "g").saveTheme(mine)

    @Test fun storesAndClearsPerWidget() {
        val s = ExportThemes(context)
        s.set(7, "vhs")
        s.set(8, "arcade")
        s.clear(intArrayOf(7))
        assertNull(s.packId(7))
        assertEquals("arcade", s.packId(8))
    }

    @Test fun unknownOrMissingThemeIsPlain() {
        assertEquals("plain", resolveExportPack(cfg, "my-gone", catalog::load).id)
        assertEquals("plain", resolveExportPack(null, null, catalog::load).id)
        assertEquals("vhs", resolveExportPack(null, "vhs", catalog::load).id)
    }

    @Test fun customThemeResolvesFromConfig() {
        assertEquals("my-00000001", resolveExportPack(cfg, "my-00000001", catalog::load).id)
    }

    @Test fun choicesAreBuiltInsThenMyThemes() {
        val withBroken = cfg.copy(customPacks = cfg.customPacks + JsonPrimitive("not a theme"))
        val ids = exportChoices(withBroken, catalog::all).map { it.id }
        assertEquals("plain", ids.first())
        assertEquals("my-00000001", ids.last())
        assertEquals(catalog.all().size + 1, ids.size)
    }

    @Test fun pickerLeavesOutRewindsOwnProviders() {
        fun entry(pkg: String) = ProviderEntry(ComponentName(pkg, "$pkg.W"), Process.myUserHandle(), "W", pkg, 0, 40, 40)
        val all = listOf(entry(context.packageName), entry("com.clock"))
        val shown = pickableProviders(all, emptySet(), ownPackage = context.packageName).map { it.provider.packageName }
        assertFalse(context.packageName in shown)
        assertTrue("com.clock" in shown)
    }
}
