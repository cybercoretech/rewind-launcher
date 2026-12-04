package net.cybercoretech.rewind.pages

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.core.app.ApplicationProvider
import java.util.concurrent.ConcurrentLinkedQueue
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class DockSlotStateTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    @Before fun animationsOff() {
        val ctx: Context = ApplicationProvider.getApplicationContext()
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private fun key(p: String) = AppKey(p, "$p.Main", 0L)

    /**
     * A slot's state belongs to its app: when the dock order changes, each icon keeps the bitmap it already has.
     * Keyed by position instead, every moved slot would show the previous app's icon until it reloaded.
     */
    @Test
    fun reorderingTheDockKeepsEachIconsLoadedState() {
        val loads = ConcurrentLinkedQueue<String>()
        val loader = IconLoader { k, _ -> loads.add(k.packageName); null }
        val keys = mutableStateOf(listOf(key("a"), key("b"), key("c")))
        rule.setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = false) {
                Dock(keys = keys.value, apps = emptyMap(), icons = loader, onLaunch = { _, _ -> })
            }
        }
        rule.waitUntil(5_000) { loads.size == 3 }

        keys.value = listOf(key("b"), key("c"), key("a"))
        rule.waitForIdle()
        Thread.sleep(200)
        rule.waitForIdle()

        assertEquals(listOf("a", "b", "c"), loads.sorted())
    }
}
