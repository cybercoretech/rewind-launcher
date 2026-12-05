package net.cybercoretech.rewind.home

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.test.core.app.ApplicationProvider
import java.io.File
import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.BadgeSettings
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35], qualifiers = "w360dp-h800dp")
class HomeBadgesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val messages = AppKey("com.messages", "Main", 0)
    private val entry = AppEntry(messages, "Messages", ProfileKind.PERSONAL)
    private val waiting = mapOf(NotificationPreviews.key("com.messages", 0) to NotificationPreview("k", "Ana", "Hi", count = 2, badgeCount = 7))

    private fun pack(id: String): ThemePack {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        return (PackCatalog(read).load(id) as PackLoad.Ok).pack
    }

    private fun ui(badges: BadgeSettings = BadgeSettings(), pack: ThemePack = BuiltInPacks.PLAIN): HomeUiState {
        val config = RewindConfig(
            pages = listOf(Page("l", ListContent(emptyList())), Page("g", GridContent(columns = 4, rows = 5, items = emptyList()))),
            homePageId = "l",
            dock = listOf(messages),
            onboarded = true,
            badges = badges,
        )
        return HomeUiState(config, mapOf(messages to entry), listOf(entry), notice = null, pack = pack)
    }

    private var state by mutableStateOf(ui())

    private fun show(initial: HomeUiState, previews: Map<String, NotificationPreview> = waiting) {
        state = initial
        rule.setContent {
            HomeScreen(
                ui = state, previews = previews, icons = IconLoader.None,
                actions = HomeActions(
                    apply = {}, launch = { _, _ -> }, appInfo = {}, dismissNotice = {}, openPreview = {},
                    openWallpaperChooser = { true },
                ),
            )
        }
    }

    @Test fun previewsBecomeDockBadges() {
        show(ui())
        rule.onNodeWithTag("badge", useUnmergedTree = true).assertExists()
        rule.onNodeWithText("7", useUnmergedTree = true).assertExists()
    }

    @Test fun turningBadgesOffHidesThem() {
        show(ui(BadgeSettings(enabled = false)))
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test fun switchingPackRestylesTheBadge() {
        show(ui())
        rule.onNodeWithTag("badge-red-pill", useUnmergedTree = true).assertExists()
        state = ui(pack = pack("phosphor"))
        rule.waitForIdle()
        rule.onAllNodesWithTag("badge-red-pill", useUnmergedTree = true).assertCountEquals(0)
        rule.onNodeWithTag("badge-terminal", useUnmergedTree = true).assertExists()
    }

    @Test fun noAccessMeansNoBadges() {
        show(ui(), previews = emptyMap())
        rule.onAllNodesWithTag("badge", useUnmergedTree = true).assertCountEquals(0)
    }
}
