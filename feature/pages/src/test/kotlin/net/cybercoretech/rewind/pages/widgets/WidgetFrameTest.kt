package net.cybercoretech.rewind.pages.widgets

import android.view.MotionEvent
import android.view.View
import android.widget.FrameLayout
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.model.WIDGET_UNBOUND
import net.cybercoretech.rewind.model.WidgetRef
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class WidgetFrameTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()

    private val ref = WidgetRef(7, "com.w/.Clock", 0)
    private val fake = FakeWidgetViews()
    private var setUp = 0
    private var removed = 0

    private fun show(r: WidgetRef = ref, visible: Boolean = true, views: WidgetViews? = fake) {
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides views) {
                WidgetFrame(r, visible, onSetUp = { setUp++ }, onRemove = { removed++ }, modifier = Modifier.size(200.dp, 100.dp).testTag("frame"))
            }
        }
        rule.waitForIdle()
    }

    @Test fun boundWidgetShowsView() {
        show()
        assertNotNull(fake.views[7])
        assertTrue(fake.views[7]!!.isAttachedToWindow)
    }

    @Test fun unboundShowsSetUpAndTaps() {
        show(ref.copy(appWidgetId = WIDGET_UNBOUND))
        rule.onNodeWithTag("widget-setup").performClick()
        assertEquals(1, setUp)
        assertTrue(fake.views.isEmpty())
    }

    @Test fun missingProviderShowsUnavailableAndRemove() {
        fake.present = { false }
        show()
        rule.onNodeWithTag("widget-unavailable").assertExists()
        rule.onNodeWithTag("widget-remove").performClick()
        assertEquals(1, removed)
    }

    @Test fun noHostShowsUnavailable() {
        show(views = null)
        rule.onNodeWithTag("widget-unavailable").assertExists()
    }

    /** Review Focus 1: a provider that throws must not take the launcher down. */
    @Test fun throwingViewShowsUnavailable() {
        fake.throwOnCreate = true
        show()
        rule.onNodeWithTag("widget-unavailable").assertExists()
    }

    /** Review Focus 5: pages out of sight give their widgets no updates. */
    @Test fun offscreenWidgetIsInvisible() {
        var visible by mutableStateOf(true)
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                WidgetFrame(ref, visible, {}, {}, Modifier.size(200.dp, 100.dp))
            }
        }
        rule.waitForIdle()
        assertEquals(View.VISIBLE, fake.views[7]!!.containerVisibility())
        visible = false
        rule.waitForIdle()
        assertEquals(View.INVISIBLE, fake.views[7]!!.containerVisibility())
    }

    @Test fun sizeSentOnceForSameSize() {
        var w by mutableStateOf(200)
        var other by mutableStateOf(0)
        rule.setContent {
            CompositionLocalProvider(LocalWidgetViews provides fake) {
                @Suppress("UNUSED_EXPRESSION") other
                WidgetFrame(ref, true, {}, {}, Modifier.size(w.dp, 100.dp))
            }
        }
        rule.waitForIdle()
        other = 1
        rule.waitForIdle()
        assertEquals(listOf(7 to DpSize(200.dp, 100.dp)), fake.sizes)
        w = 300
        rule.waitForIdle()
        assertEquals(DpSize(300.dp, 100.dp), fake.sizes.last().second)
        assertEquals(2, fake.sizes.size)
    }

    @Test fun horizontalSwipeIsLeftToThePager() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val frame = WidgetTouchFrame(ctx)
        var cancelled = false
        val child = object : View(ctx) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_CANCEL) cancelled = true
                return true
            }
        }
        frame.addView(child, FrameLayout.LayoutParams(200, 100))
        frame.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY))
        frame.layout(0, 0, 200, 100)
        fun ev(action: Int, x: Float, y: Float) = MotionEvent.obtain(0, 0, action, x, y, 0)
        assertTrue(frame.dispatchTouchEvent(ev(MotionEvent.ACTION_DOWN, 50f, 50f)))
        frame.dispatchTouchEvent(ev(MotionEvent.ACTION_MOVE, 120f, 52f))
        assertTrue("the widget is told to let go", cancelled)
        assertFalse("later moves are left unhandled for the pager", frame.dispatchTouchEvent(ev(MotionEvent.ACTION_MOVE, 160f, 52f)))
    }

    @Test fun verticalMoveStaysWithTheWidget() {
        val ctx = ApplicationProvider.getApplicationContext<android.content.Context>()
        val frame = WidgetTouchFrame(ctx)
        var cancelled = false
        val child = object : View(ctx) {
            override fun onTouchEvent(event: MotionEvent): Boolean {
                if (event.actionMasked == MotionEvent.ACTION_CANCEL) cancelled = true
                return true
            }
        }
        frame.addView(child, FrameLayout.LayoutParams(200, 100))
        frame.measure(View.MeasureSpec.makeMeasureSpec(200, View.MeasureSpec.EXACTLY), View.MeasureSpec.makeMeasureSpec(100, View.MeasureSpec.EXACTLY))
        frame.layout(0, 0, 200, 100)
        fun ev(action: Int, x: Float, y: Float) = MotionEvent.obtain(0, 0, action, x, y, 0)
        frame.dispatchTouchEvent(ev(MotionEvent.ACTION_DOWN, 50f, 20f))
        assertTrue(frame.dispatchTouchEvent(ev(MotionEvent.ACTION_MOVE, 52f, 90f)))
        assertFalse(cancelled)
    }

    /** The widget view sits inside a [WidgetTouchFrame]; visibility is set on that frame. */
    private fun View.containerVisibility(): Int = (parent as View).visibility
}
