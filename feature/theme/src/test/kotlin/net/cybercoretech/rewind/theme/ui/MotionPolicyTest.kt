package net.cybercoretech.rewind.theme.ui

import android.content.Context
import android.provider.Settings
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.theme.PageTransition
import net.cybercoretech.rewind.theme.ScrollerStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class MotionPolicyTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    private fun setScale(v: Float) =
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, v)

    private fun resolve(flag: Boolean): Triple<PageTransition, ScrollerStyle, Boolean> {
        lateinit var state: RewindThemeState
        rule.setContent {
            RewindTheme(bundledPack("phosphor"), plainFont = false, reducedMotion = rememberReducedMotion(flag)) {
                state = RewindTheme.current
            }
        }
        rule.waitForIdle()
        return Triple(state.pageTransition(), state.scrollerStyle(), state.cursorBlinks())
    }

    @Test
    fun systemAnimatorOffForcesReducedMotion() {
        setScale(0f)
        assertTrue(systemReducedMotion(ctx))
        assertEquals(Triple(PageTransition.SLIDE, ScrollerStyle.BLOCK, false), resolve(false))
    }

    @Test
    fun configFlagForcesReducedMotion() {
        setScale(1f)
        assertFalse(systemReducedMotion(ctx))
        assertEquals(Triple(PageTransition.SLIDE, ScrollerStyle.BLOCK, false), resolve(true))
    }

    @Test
    fun resumeRereadsSystemAnimatorScale() {
        setScale(1f)
        val owner = object : androidx.lifecycle.LifecycleOwner {
            val registry = androidx.lifecycle.LifecycleRegistry.createUnsafe(this)
            override val lifecycle: androidx.lifecycle.Lifecycle get() = registry
        }
        owner.registry.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        var reduced = false
        rule.setContent {
            androidx.compose.runtime.CompositionLocalProvider(
                androidx.lifecycle.compose.LocalLifecycleOwner provides owner,
            ) { reduced = rememberReducedMotion(false) }
        }
        rule.waitForIdle()
        assertFalse(reduced)
        setScale(0f)
        rule.runOnIdle {
            owner.registry.currentState = androidx.lifecycle.Lifecycle.State.STARTED
            owner.registry.currentState = androidx.lifecycle.Lifecycle.State.RESUMED
        }
        rule.waitForIdle()
        assertTrue(reduced)
    }

    @Test
    fun noReducedMotionKeepsPackMotion() {
        setScale(1f)
        // phosphor: flicker pages, block scroller, blinking cursor
        assertEquals(Triple(PageTransition.FLICKER, ScrollerStyle.BLOCK, true), resolve(false))
    }
}
