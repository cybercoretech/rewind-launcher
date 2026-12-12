package net.cybercoretech.rewind.pages.drag

import android.content.Context
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.PagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.catalog.ProfileKind
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Cell
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.HomeUiState
import net.cybercoretech.rewind.pages.PageHost
import net.cybercoretech.rewind.pages.rememberPageHostState
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ui.RewindTheme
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
class HomeDragTest {
    @get:Rule val rule = createComposeRule()
    private val ctx: Context = ApplicationProvider.getApplicationContext()

    @Before fun animationsOff() {
        Settings.Global.putFloat(ctx.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
    }

    private val phone = AppKey("com.phone", "Main", 0)
    private lateinit var pager: PagerState
    private val drag = HomeDragState()
    private val drops = mutableListOf<Pair<DragSource, Hover?>>()
    private val disposed = mutableListOf<String>()
    private var entered = 0

    private fun show(pages: Int, home: Int = 0, wraps: Boolean = false, reduced: Boolean = false) {
        val ids = (0 until pages).map { "p$it" }
        val state = HomeUiState(
            config = RewindConfig(pages = ids.map { Page(it, ListContent(emptyList())) }, homePageId = ids[home], infiniteScroll = wraps),
            apps = mapOf(phone to AppEntry(phone, "Phone", ProfileKind.PERSONAL)),
            visible = emptyList(),
            notice = null,
        )
        rule.setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = false, reducedMotion = reduced) {
                pager = rememberPageHostState(state.config)
                PageHost(state, pagerState = pager, dragState = drag, onDrop = { s, h -> drops += s to h }) { page ->
                    DisposableEffect(page.id) {
                        entered++
                        drag.register(page.id) { _, _ -> Hover.Accept(DropTarget.GridCell(page.id, Cell(0, 0))) }
                        onDispose { drag.unregister(page.id); disposed += page.id }
                    }
                    Box(Modifier.size(10.dp())) { Text(page.id) }
                }
            }
        }
        rule.waitForIdle()
    }

    private fun Int.dp() = androidx.compose.ui.unit.Dp(this.toFloat())
    private val width get() = rule.onRoot().fetchSemanticsNode().size.width.toFloat()
    private val src = DragSource.Grid("p0", "item")

    private fun startAt(x: Float, y: Float = 300f) = act { drag.start(src, Offset(x, y)) { Text("ghost") } }

    /** Runs [block] on the UI thread and announces its state writes, which a paused test clock would otherwise hold back. */
    private fun act(block: () -> Unit) = rule.runOnIdle { block(); Snapshot.sendApplyNotifications() }

    private fun moveTo(x: Float, y: Float = 300f) = act { drag.move(Offset(x, y)) }

    /** Advance the clock one frame at a time, as a device would, so per-frame work sees each frame. */
    private fun frames(ms: Long) = repeat((ms / 16).toInt()) { rule.mainClock.advanceTimeBy(16) }

    private fun holdAtRightEdge(ms: Long) {
        moveTo(width - 8f)
        frames(ms)
    }

    /** Hold at the right edge long enough for one flip, then move back to the middle while it animates. */
    private fun flipOnce() {
        holdAtRightEdge(800) // 600 ms hold plus a few frames for the effect to start
        moveTo(width / 2f)
        frames(1000)
    }

    /** A wrapping pager starts far from page 0: the drag must keep only the pages it needs, not thousands. */
    @Test fun dragOnWrappingPagerComposesOnlyNearbyPages() {
        show(3, home = 1, wraps = true)
        val before = entered
        startAt(100f)
        frames(100)
        assertTrue("pages composed at drag start: ${entered - before}", entered - before <= 4)
    }

    /** Holding at the edge on a wrapping pager goes round without the pager drifting ever further from the start. */
    @Test fun wrappingFlipsStayWithinOneRound() {
        show(3, wraps = true)
        val start = pager.currentPage
        rule.mainClock.autoAdvance = false
        startAt(width / 2f)
        repeat(5) { flipOnce() }
        rule.mainClock.autoAdvance = true
        rule.waitForIdle()
        assertEquals("p2", listOf("p0", "p1", "p2")[pager.currentPage.mod(3)])
        assertTrue("pager drifted ${pager.currentPage - start} pages", kotlin.math.abs(pager.currentPage - start) < 3)
    }

    /** A copy leaving must not remove the target another copy of the same page registered. */
    @Test fun unregisterRemovesOnlyItsOwnTarget() {
        val state = HomeDragState()
        val a = PageDropTarget { _, _ -> Hover.Refuse(DropRefusal.NOT_HERE) }
        val b = PageDropTarget { _, _ -> Hover.Accept(DropTarget.GridCell("p", Cell(1, 1))) }
        state.register("p", a)
        state.register("p", b)
        state.unregister("p", a)
        state.settle("p")
        state.start(src, Offset(1f, 1f)) {}
        assertEquals(Hover.Accept(DropTarget.GridCell("p", Cell(1, 1))), state.hover)
    }

    /** A lift before the landing page has registered waits for it instead of dropping nothing. */
    @Test fun endWaitsForTheLandingPageToRegister() {
        val state = HomeDragState()
        val got = mutableListOf<Hover?>()
        state.onDrop = { _, h -> got += h }
        state.start(src, Offset(1f, 1f)) {}
        state.end()
        state.settle("p")
        assertEquals(emptyList<Hover?>(), got)
        state.register("p") { _, _ -> Hover.Accept(DropTarget.GridCell("p", Cell(2, 2))) }
        assertEquals(listOf<Hover?>(Hover.Accept(DropTarget.GridCell("p", Cell(2, 2)))), got)
    }

    @Test fun startShowsGhostAndEndReportsHover() {
        show(3)
        startAt(100f)
        rule.onNodeWithTag("home-drag-ghost").assertExists()
        moveTo(120f, 320f)
        act { drag.end() }
        rule.waitForIdle()
        assertEquals(listOf(src to Hover.Accept(DropTarget.GridCell("p0", Cell(0, 0)))), drops)
        rule.onNodeWithTag("home-drag-ghost").assertDoesNotExist()
        assertFalse(drag.active)
    }

    @Test fun holdAtRightEdgeFlipsOnePage() {
        show(3)
        rule.mainClock.autoAdvance = false
        startAt(100f)
        flipOnce()
        assertEquals(1, pager.currentPage)
        flipOnce()
        assertEquals(2, pager.currentPage)
    }

    @Test fun noFlipPastEndsWithoutWrap() {
        show(3, home = 2)
        rule.mainClock.autoAdvance = false
        startAt(100f)
        holdAtRightEdge(2000)
        frames(1000)
        assertEquals(2, pager.currentPage)
    }

    @Test fun dropDuringFlipUsesTheLandingPage() {
        show(3)
        rule.mainClock.autoAdvance = false
        startAt(100f)
        moveTo(width - 8f)
        // Step until the flip has started, then let go while it is still moving.
        var steps = 0
        while (!pager.isScrollInProgress && steps++ < 100) frames(16)
        assertTrue("a flip started", pager.isScrollInProgress)
        act { drag.end() }
        assertTrue("nothing reported mid-flip", drops.isEmpty())
        frames(1500)
        assertEquals(1, drops.size)
        assertEquals("p1", (drops.single().second as Hover.Accept).target.pageId)
    }

    @Test fun sourcePageStaysComposedAcrossThreeFlips() {
        show(4)
        rule.mainClock.autoAdvance = false
        startAt(100f)
        repeat(3) { flipOnce() }
        assertEquals(3, pager.currentPage)
        assertFalse("p0 was disposed: $disposed", "p0" in disposed)
    }

    @Test fun cancelReportsNothing() {
        show(2)
        startAt(100f)
        act { drag.cancel() }
        rule.waitForIdle()
        assertTrue(drops.isEmpty())
        assertFalse(drag.active)
        rule.onNodeWithTag("home-drag-ghost").assertDoesNotExist()
    }

    @Test fun reducedMotionJumps() {
        show(3, reduced = true)
        rule.mainClock.autoAdvance = false
        startAt(100f)
        holdAtRightEdge(800) // the flip fires ~650-700 ms in; an animated one would still be moving at 800
        assertEquals(1, pager.currentPage)
        assertFalse(pager.isScrollInProgress)
    }
}
