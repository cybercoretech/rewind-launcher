package net.cybercoretech.rewind.pages.list

import android.content.Context
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import net.cybercoretech.rewind.pages.drawerSwipe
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

    private val x = AppKey("com.x", "Main", 0) // a favourite with no entry in apps (hidden)
    private var favs by mutableStateOf(listOf(a, b, c, d))

    private fun show(showIcons: Boolean = false) = rule.setContent {
        ListPage(
            content = ListContent(favs),
            apps = apps,
            visible = apps.values.toList(),
            previews = emptyMap(),
            onLaunch = { k, _ -> launched += k },
            onSwipeAction = { k, dir -> swipes += k to dir },
            onRowOptions = { options += it },
            onMoveFavourite = { from, to -> moves += from to to },
            clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) },
            swipeDirs = setOf(SwipeDir.RIGHT),
            showIcons = showIcons,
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

    @Test fun dragDownOnePointSixRowsMovesByTwo() {
        show()
        dragRows(a, 1.6f)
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

    @Test fun optionsActionIsReachableByTalkBackLongClick() {
        show()
        val action = rule.onNodeWithTag(tag(b)).fetchSemanticsNode().config[SemanticsActions.OnLongClick]
        rule.runOnUiThread { action.action!!() }
        assertEquals(listOf(b), options)
        assertEquals("Options", action.label)
    }

    @Test fun hiddenFavouritesAreSkippedWhenMappingIndices() {
        favs = listOf(a, x, b)
        show()
        dragRows(a, 1.6f)
        assertEquals(listOf(0 to 2), moves)
    }

    @Test fun removingTheDraggedRowMidDragResetsTheShift() {
        show()
        val aTop = rule.onNodeWithTag(tag(a)).fetchSemanticsNode().boundsInRoot.top
        val dy = height(a) * 1.6f
        rule.onNodeWithTag(tag(a)).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            moveBy(Offset(0f, dy))
        }
        favs = listOf(b, c, d)
        rule.waitForIdle()
        val bTop = rule.onNodeWithTag(tag(b)).fetchSemanticsNode().boundsInRoot.top
        assertEquals(aTop, bTop, 0.5f)
    }

    @Test fun longPressDragDoesNotFireDrawerSwipeOrTurnThePage() {
        var up = 0
        var down = 0
        lateinit var pager: PagerState
        rule.setContent {
            pager = rememberPagerState { 2 }
            Box(Modifier.fillMaxSize().drawerSwipe({ up++ }, { down++ })) {
                HorizontalPager(pager, Modifier.fillMaxSize()) { page ->
                    if (page == 0) ListPage(
                        content = ListContent(listOf(a, b, c, d)), apps = apps, visible = apps.values.toList(), previews = emptyMap(),
                        onLaunch = { _, _ -> }, onSwipeAction = { _, _ -> },
                        onMoveFavourite = { f, t -> moves += f to t },
                        clock = { ZonedDateTime.of(2026, 12, 2, 9, 5, 0, 0, ZoneOffset.UTC) },
                    )
                }
            }
        }
        dragRows(a, 2f)
        assertEquals(listOf(0 to 2), moves)
        assertEquals(0, up)
        assertEquals(0, down)
        assertEquals(0, pager.currentPage)
    }

    @Test fun dragWithIconsStillReorders() {
        show(showIcons = true)
        dragRows(a, 1.6f)
        assertEquals(listOf(0 to 2), moves)
        assertTrue(options.isEmpty())
        assertTrue(launched.isEmpty())
    }

    @Test fun longPressWithIconsOpensTheMenu() {
        show(showIcons = true)
        rule.onNodeWithTag(tag(b)).performTouchInput {
            down(center)
            advanceEventTime(viewConfiguration.longPressTimeoutMillis + 200)
            up()
        }
        rule.waitForIdle()
        assertEquals(listOf(b), options)
        assertTrue(moves.isEmpty())
    }
}
