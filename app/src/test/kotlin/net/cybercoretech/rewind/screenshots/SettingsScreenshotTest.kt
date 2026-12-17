package net.cybercoretech.rewind.screenshots

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.settings.SettingsAccess
import net.cybercoretech.rewind.settings.SettingsHost
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.ParameterizedRobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The Settings list (with the home-app banner), a search for "grid", Comfort and Pages, in Neon Grid and Plain:
 * goldens `src/test/screenshots/settings-<screen>-<pack>.png`. (Home screen's section is in PackScreenshotTest.)
 */
@RunWith(ParameterizedRobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class SettingsScreenshotTest(private val packId: String) {
    companion object {
        @JvmStatic
        @ParameterizedRobolectricTestRunner.Parameters(name = "{0}")
        fun packs(): List<String> = listOf("neon-grid", "plain")

        private val OPTIONS by lazy { RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)) }
    }

    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()
    private val config = RewindConfig(pages = listOf(Page("l", ListContent(emptyList()))), homePageId = "l")

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun show(
        initial: net.cybercoretech.rewind.settings.SettingsRoute = net.cybercoretech.rewind.settings.SettingsRoute.Home,
        config: RewindConfig = this.config,
    ) {
        val read = { path: String -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
        val pack = (PackCatalog(read).load(packId) as PackLoad.Ok).pack
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                SettingsHost(
                    config = config, onApply = {}, onClose = {},
                    access = SettingsAccess(isHomeRoleHeld = { false }, installedIconPacks = emptyList<IconPack>(), version = "0.3.0"),
                    initial = initial,
                )
            }
        }
        rule.waitForIdle()
    }

    @Test fun list() {
        show()
        rule.onRoot().captureRoboImage("src/test/screenshots/settings-list-$packId.png", roborazziOptions = OPTIONS)
    }

    @Test fun searchGrid() {
        show()
        rule.onNodeWithTag("settings-search").performClick()
        rule.onNodeWithTag("settings-search-field").performTextInput("grid")
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("src/test/screenshots/settings-search-$packId.png", roborazziOptions = OPTIONS)
    }

    @Test fun comfort() {
        show(net.cybercoretech.rewind.settings.SettingsRoute.Section(net.cybercoretech.rewind.settings.SettingsSection.COMFORT))
        rule.onRoot().captureRoboImage("src/test/screenshots/settings-comfort-$packId.png", roborazziOptions = OPTIONS)
    }

    @Test fun pages() {
        val pages = RewindConfig(
            pages = listOf(
                Page("l", ListContent(emptyList())),
                Page("g1", net.cybercoretech.rewind.model.GridContent(items = emptyList())),
                Page("m", net.cybercoretech.rewind.model.ModulesContent),
                Page("g2", net.cybercoretech.rewind.model.GridContent(items = emptyList()), showDock = false),
            ),
            homePageId = "g1",
        )
        show(net.cybercoretech.rewind.settings.SettingsRoute.Pages, pages)
        rule.onRoot().captureRoboImage("src/test/screenshots/settings-pages-$packId.png", roborazziOptions = OPTIONS)
    }
}
