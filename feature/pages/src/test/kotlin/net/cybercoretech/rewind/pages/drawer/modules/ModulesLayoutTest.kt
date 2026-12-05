package net.cybercoretech.rewind.pages.drawer.modules

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.AppModuleRow
import net.cybercoretech.rewind.model.ModuleCategory
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.testing.Capturer
import net.cybercoretech.rewind.testing.Pixels
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w360dp-h800dp-mdpi")
class ModulesLayoutTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val cap by lazy { Capturer(rule) }
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(name: String) = AppKey("com.$name", "Main", 0)

    /** The x of the rightmost column holding any pixel unlike the row's own background (its top-left pixel). */
    private fun rightmostMark(px: Pixels): Int {
        val bg = px[0, 0]
        for (x in px.width - 1 downTo 0) for (y in 0 until px.height) if (px[x, y] != bg) return x
        return -1
    }

    @Test fun chevronsLineUpWhateverTheNameLength() {
        val visible = listOf(AppEntry(key("a"), "A", ProfileKind.PERSONAL), AppEntry(key("b"), "B", ProfileKind.PERSONAL))
        val modules = ModulesConfig(
            setUp = true,
            showOther = false,
            categories = listOf(
                ModuleCategory("short", "AI", rows = listOf(AppModuleRow("r1", key("a")))),
                ModuleCategory("long", "Productivity tools", rows = (1..12).map { AppModuleRow("p$it", key(if (it % 2 == 0) "a" else "b")) }.distinctBy { it.key }),
            ),
        )
        cap.setContent {
            ModulesBody(
                visible = visible, modules = modules, query = "", icons = IconLoader.None,
                launch = { _, _ -> }, onEdit = {}, onMenu = {},
            )
        }
        val short = rightmostMark(cap.capture(rule.onNodeWithTag("modules-category-short")))
        val long = rightmostMark(cap.capture(rule.onNodeWithTag("modules-category-long")))
        assertEquals("chevron right edges: short $short, long $long", short.toFloat(), long.toFloat(), 1f)
    }
}
