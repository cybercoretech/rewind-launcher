package net.cybercoretech.rewind.screenshots

import android.graphics.drawable.ColorDrawable
import androidx.activity.ComponentActivity
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziOptions.CompareOptions
import com.github.takahirom.roborazzi.captureRoboImage
import java.io.File
import net.cybercoretech.rewind.model.REWIND_GLYPHS
import net.cybercoretech.rewind.theme.ui.icons.RetroEra
import net.cybercoretech.rewind.theme.ui.icons.RetroIcons
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Both retro packs' 20 drawings, then three apps without a drawing in each era's treatment: the README's picture. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w411dp-h150dp-xxhdpi")
class RetroPacksScreenshotTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val icons = RetroIcons { path -> File("../feature/theme/src/main/assets/$path").takeIf { it.isFile }?.readText() }
    private val others = listOf(0xFF1DB954, 0xFFE4405F, 0xFF4285F4).map { ColorDrawable(it.toInt()) }

    @Test fun retroPacks() {
        val px = 96
        rule.setContent {
            Column(Modifier.fillMaxSize().background(Color(0xFF14102A)).padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                for (era in RetroEra.entries) {
                    val bitmaps = REWIND_GLYPHS.map { icons.art(era, it, px)!! } + others.map { icons.treated(era, it, px) }
                    bitmaps.chunked(12).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            row.forEach { Image(it.asImageBitmap(), null, Modifier.size(28.dp)) }
                        }
                    }
                }
            }
        }
        rule.waitForIdle()
        rule.onRoot().captureRoboImage("src/test/screenshots/retro-packs.png", roborazziOptions = RoborazziOptions(compareOptions = CompareOptions(changeThreshold = 0.01F)))
    }
}
