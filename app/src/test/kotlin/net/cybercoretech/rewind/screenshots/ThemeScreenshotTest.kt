package net.cybercoretech.rewind.screenshots

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.text.TextStyle
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import net.cybercoretech.rewind.settings.ThemeEditor
import net.cybercoretech.rewind.settings.ThemePicker
import net.cybercoretech.rewind.theme.CustomEntry
import net.cybercoretech.rewind.theme.CustomPack
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.PackLoad
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The theme editor on copies of Neon Grid and Phosphor, and the picker with My themes (one usable, one that needs a
 * fix, one made by a newer Rewind). Goldens: `src/test/screenshots/theme-editor-neon.png`, `theme-editor-phosphor.png`,
 * `theme-picker-mine.png`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ThemeScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun pack(id: String): ThemePack = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load(id)) {
        is PackLoad.Ok -> load.pack
        else -> error("$id did not load: $load")
    }

    private fun inTheme(pack: ThemePack, content: @androidx.compose.runtime.Composable () -> Unit) = rule.setContent {
        RewindTheme(pack, plainFont = false, reducedMotion = true) {
            ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) { content() }
        }
    }

    private fun capture(file: String) {
        repeat(4) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/$file", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }

    private fun editor(id: String, file: String) {
        val source = pack(id)
        val copy = source.copy(id = "my-0000000a", name = "${source.name} copy")
        inTheme(source) { ThemeEditor(copy, isNew = true, plainFont = false, reducedMotion = true, onSave = {}, onClose = {}) }
        capture(file)
    }

    @Test fun editorNeon() = editor("neon-grid", "theme-editor-neon.png")

    @Test fun editorPhosphor() = editor("phosphor", "theme-editor-phosphor.png")

    @Test fun pickerWithMyThemes() {
        val neon = pack("neon-grid")
        val packs = listOf("plain", "phosphor", "neon-grid", "beveled").map(::pack)
        val mine = neon.copy(id = "my-0000000a", name = "Night Neon", palette = neon.palette.copy(accent = "#ffb000"))
        val dark = neon.copy(id = "my-0000000b", name = "Too Dark", palette = neon.palette.copy(text = neon.palette.background))
        val future = JsonObject(mapOf("pack" to JsonObject(mapOf("id" to JsonPrimitive("my-0000000c"), "name" to JsonPrimitive("Future")))))
        val custom = listOf(
            CustomEntry.Usable(0, CustomPack(mine, "neon-grid")),
            CustomEntry.NeedsFixing(1, CustomPack(dark, "neon-grid"), "text fails contrast"),
            CustomEntry.Unreadable(2, future),
        )
        inTheme(neon) { ThemePicker(packs = packs, selectedId = "my-0000000a", onPick = {}, onClose = {}, custom = custom) }
        capture("theme-picker-mine.png")
    }
}
