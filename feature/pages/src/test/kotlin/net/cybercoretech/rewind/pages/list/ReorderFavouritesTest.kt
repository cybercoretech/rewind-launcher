package net.cybercoretech.rewind.pages.list

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeRight
import androidx.test.core.app.ApplicationProvider
import java.time.ZoneOffset
import java.time.ZonedDateTime
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class ReorderFavouritesTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val a = AppKey("com.a", "Main", 0)
    private val b = AppKey("com.b", "Main", 0)
    private val c = AppKey("com.c", "Main", 0)
    private val d = AppKey("com.d", "Main", 0)
    private val apps = listOf(a, b, c, d).associateWith { AppEntry(it, it.packageName.removePrefix("com.").uppercase(), ProfileKind.PERSONAL) }

    private val moves = mutableListOf<Pair<Int, Int>>()
    private val options = mutableListOf<AppKey>()
    private val swipes = mutableListOf<Pair<AppKey, SwipeDir>>()
    private val launched = mutableListOf<AppKey>()

    private fun show() = rule.setContent {
        ListPage(
            content = ListContent(listOf(a, b, c, d)),
            apps = apps,
            visible = apps.values.toList(),
            previews = emptyMap(),
            onLaunch = { k, _ -> launched += k },
            onSwipeAction = { k, dir -> swipes += k to dir },
            onRowOptions = { options += it },
            onMoveFavourite = { from, to -> moves += from to to },
            clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) },
            swipeDirs = setOf(SwipeDir.RIGHT),
        )
    }

    private fun tag(k: AppKey) = "row-${k.packageName}/${k.className}/${k.userSerial}"
    private fun height(k: AppKey) = rule.onNodeWithTag(tag(k)).fetchSemanticsNode().size.height.toFloat()

    private fun dragRows(k: AppKey, rows: Float) {
        val dy = height(k) * rows
        rule.onNodeWithTag(tag(k)).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(0f, dy / 2))
            moveBy(Offset(0f, dy / 2))
            up()
        }
        rule.waitForIdle()
    }

    @Test fun dragDownOneAndAHalfRowsMovesByTwo() {
        show()
        dragRows(a, 1.5f)
        assertEquals(listOf(0 to 2), moves)
        assertTrue(options.isEmpty())
        assertTrue(launched.isEmpty())
    }

    @Test fun dragPastEndClamps() {
        show()
        dragRows(a, 10f)
        dragRows(d, -10f)
        assertEquals(listOf(0 to 3, 3 to 0), moves)
    }

    @Test fun longPressWithoutMoveOpensMenu() {
        show()
        rule.onNodeWithTag(tag(b)).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(b), options)
        assertTrue(moves.isEmpty())
        assertTrue(launched.isEmpty())
    }

    @Test fun swipesStillWork() {
        show()
        rule.onNodeWithTag(tag(a)).performTouchInput { swipeRight() }
        rule.waitForIdle()
        assertEquals(listOf(a to SwipeDir.RIGHT), swipes)
        assertTrue(moves.isEmpty())
        assertTrue(options.isEmpty())
    }

    private fun actionLabels(k: AppKey) =
        rule.onNodeWithTag(tag(k)).fetchSemanticsNode().config[SemanticsActions.CustomActions].map { it.label }

    @Test fun talkBackMoveActions() {
        show()
        assertTrue("Move down" in actionLabels(a))
        assertFalse("Move up" in actionLabels(a))
        assertTrue("Move up" in actionLabels(d))
        assertFalse("Move down" in actionLabels(d))
        val down = rule.onNodeWithTag(tag(b)).fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Move down" }
        rule.runOnUiThread { down.action() }
        assertEquals(listOf(1 to 2), moves)
    }
}
