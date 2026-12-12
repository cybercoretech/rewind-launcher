package net.cybercoretech.rewind.screenshots

import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.text.TextStyle
import androidx.test.core.app.ApplicationProvider
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import net.cybercoretech.rewind.settings.ColourChooserSheet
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

/** The colour chooser's two tabs in the Neon Grid pack. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h891dp-xxhdpi")
class ColourChooserScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ApplicationProvider.getApplicationContext<android.content.Context>().contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun show() {
        val pack = when (val load = PackCatalog { File("../feature/theme/src/main/assets/$it").readText() }.load("neon-grid")) {
            is PackLoad.Ok -> load.pack
            else -> error("neon-grid did not load: $load")
        }
        rule.setContent {
            RewindTheme(pack, plainFont = false, reducedMotion = true) {
                ProvideTextStyle(LocalTextStyle.current.merge(TextStyle(fontFamily = RewindTheme.current.body))) {
                    ColourChooserSheet(initial = "#9b5cff", preview = {}, onUse = {}, onClose = {})
                }
            }
        }
    }

    private fun capture(file: String) {
        repeat(4) { Thread.sleep(50); rule.waitForIdle() }
        rule.onRoot().captureRoboImage("src/test/screenshots/$file", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }

    @Test fun chooserPalette() { show(); capture("colour-chooser-palette.png") }

    @Test fun chooserSquare() {
        show()
        rule.onNodeWithTag("cc-tab-square").performClick()
        capture("colour-chooser-square.png")
    }
}
