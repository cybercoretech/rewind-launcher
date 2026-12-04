package net.cybercoretech.rewind.home

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import java.io.File
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** HomeScreen applies the pack in [HomeUiState.pack]: indicator style and the Phosphor cursor follow it. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class ThemedHomeScreenTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOn() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)
    }

    private fun pack(id: String): ThemePack {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        return (PackCatalog(read).load(id) as PackLoad.Ok).pack
    }

    private fun show(pack: ThemePack, themePacks: () -> List<ThemePack> = { listOf(net.cybercoretech.rewind.theme.BuiltInPacks.PLAIN) }) {
        val phone = AppKey("com.phone", "Main", 0)
        val config = RewindConfig(
            pages = listOf(Page("l", ListContent(listOf(phone))), Page("g", GridContent(columns = 4, rows = 5, items = emptyList()))),
            homePageId = "l",
        )
        val entry = AppEntry(phone, "Phone", ProfileKind.PERSONAL)
        val ui = HomeUiState(config, mapOf(phone to entry), listOf(entry), notice = null, pack = pack)
        rule.setContent {
            HomeScreen(
                ui = ui, previews = emptyMap(), icons = IconLoader.None,
                actions = HomeActions(
                    apply = {}, launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {},
                    openWallpaperChooser = { true },
                    themePacks = themePacks,
                ),
            )
        }
    }

    @Test fun beveledShowsTheCounterIndicator() {
        show(pack("beveled"))
        rule.onNodeWithText("001/002").assertExists()
    }

    @Test fun phosphorShowsLedBarsAndACursor() {
        show(pack("phosphor"))
        rule.onAllNodesWithTag("page-dot-1").assertCountEquals(1)
        rule.onAllNodesWithTag("header-cursor").assertCountEquals(1)
    }

    @Test fun plainKeepsDotsAndNoCursor() {
        show(net.cybercoretech.rewind.theme.BuiltInPacks.PLAIN)
        rule.onAllNodesWithTag("page-dot-1").assertCountEquals(1)
        rule.onAllNodesWithTag("header-cursor").assertCountEquals(0)
    }

    @Test fun thePickerListIsReadOnceAtStartSoTheFirstOpenShowsEveryPack() {
        var reads = 0
        show(net.cybercoretech.rewind.theme.BuiltInPacks.PLAIN, themePacks = { reads++; listOf(pack("phosphor"), pack("beveled")) })
        rule.waitForIdle()
        assertEquals("read before the picker is ever opened", 1, reads)
    }
}
