package net.cybercoretech.rewind.pages.list

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** Drags that reach the list's edge, and drags that go the wrong way. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReorderEdgeTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val keys = (0 until 30).map { AppKey("com.app%02d".format(it), "Main", 0) }
    private val apps = keys.associateWith { AppEntry(it, "App ${it.packageName.takeLast(2)}", ProfileKind.PERSONAL) }
    private val moves = mutableListOf<Pair<Int, Int>>()
    private val options = mutableListOf<AppKey>()

    /** 30 favourites in a page that is far too short to show them all. */
    private fun show() = rule.setContent {
        Box(Modifier.fillMaxWidth().height(500.dp)) {
            ListPage(
                content = ListContent(keys),
                apps = apps,
                visible = apps.values.toList(),
                previews = emptyMap(),
                onLaunch = { _, _ -> },
                onSwipeAction = { _, _ -> },
                onRowOptions = { options += it },
                onMoveFavourite = { from, to -> moves += from to to },
                clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) },
                swipeDirs = setOf(SwipeDir.RIGHT),
            )
        }
    }

    private fun tag(k: AppKey) = "row-${k.packageName}/${k.className}/${k.userSerial}"

    @Test fun holdingALiftedRowAtTheBottomEdgeScrollsTheList() {
        show()
        val root = rule.onNodeWithTag(tag(keys[0])).fetchSemanticsNode()
        val listBottom = 500f * ctx.resources.displayMetrics.density
        rule.onNodeWithTag(tag(keys[0])).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            // Down to just above the page's bottom edge, then hold there.
            val dy = listBottom - root.positionInRoot.y - root.size.height / 2f - 8f
            moveBy(Offset(0f, dy / 2))
            moveBy(Offset(0f, dy / 2))
        }
        // The list scrolls frame by frame while the finger is held; drive the clock by hand meanwhile.
        rule.mainClock.autoAdvance = false
        rule.mainClock.advanceTimeBy(3_000)
        rule.mainClock.autoAdvance = true
        rule.onNodeWithTag(tag(keys[0])).performTouchInput { up() }
        rule.waitForIdle()

        assertEquals(1, moves.size)
        val (from, to) = moves.single()
        assertEquals(0, from)
        // Without auto-scroll the drop could only reach the rows on screen (about six).
        assertTrue("dropped at $to", to >= 15)
    }

    @Test fun aLongSidewaysDragIsNotALongPressAndOpensNothing() {
        show()
        rule.onNodeWithTag(tag(keys[1])).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(150f, 0f))
            moveBy(Offset(150f, 0f))
            up()
        }
        rule.waitForIdle()
        assertTrue("options opened: $options", options.isEmpty())
        assertTrue(moves.isEmpty())
    }
}
