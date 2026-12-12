package net.cybercoretech.rewind.pages

import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.Page
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.shownDock
import net.cybercoretech.rewind.theme.PageTransition
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.pageTransition
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.withFrameMillis
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.pages.drag.EdgeFlipTimer
import net.cybercoretech.rewind.pages.drag.HomeDragState
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import net.cybercoretech.rewind.pages.drag.LocalIsDropCopy
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.ceil

/** Index of the home page in [RewindConfig.pages]; 0 if the id is somehow missing. */
fun RewindConfig.homeIndex(): Int = pages.indexOfFirst { it.id == homePageId }.coerceAtLeast(0)

/** Copies of the pages an infinite pager lays out; it starts in the middle one, so either way runs a long while. */
private const val INFINITE_COPIES = 1000

/** Infinite scroll applies only with more than one page. */
private val RewindConfig.wraps: Boolean get() = infiniteScroll && pages.size > 1

/**
 * The pager state for [config], starting on its home page. The caller owns it so it can scroll the pager. With
 * Infinite scroll the pager lays out [INFINITE_COPIES] copies of the pages; [realPage] maps back to a page index.
 */
@Composable
fun rememberPageHostState(config: RewindConfig): PagerState {
    val latest by rememberUpdatedState(config)
    val wraps = config.wraps
    val state = rememberPagerState(initialPage = startPage(config)) {
        if (latest.wraps) latest.pages.size * INFINITE_COPIES else latest.pages.size
    }
    // Turning Infinite scroll on or off keeps the same page on screen.
    LaunchedEffect(wraps) {
        val size = latest.pages.size.coerceAtLeast(1)
        val real = state.currentPage.mod(size)
        val target = if (wraps) size * (INFINITE_COPIES / 2) + real else real
        if (target != state.currentPage) state.scrollToPage(target)
    }
    return state
}

private fun startPage(config: RewindConfig): Int =
    if (config.wraps) config.pages.size * (INFINITE_COPIES / 2) + config.homeIndex() else config.homeIndex()

/** The page index (into [RewindConfig.pages], [size] pages) the pager shows; the same as currentPage without wrapping. */
fun PagerState.realPage(size: Int): Int = if (size <= 0) 0 else currentPage.mod(size)

/** Like [realPage], for the settled page. */
fun PagerState.realSettledPage(size: Int): Int = if (size <= 0) 0 else settledPage.mod(size)

/** Scrolls back to the home page (what pressing Home while on home does); with wrapping, by the shortest way. */
suspend fun PagerState.animateToHome(config: RewindConfig) {
    if (!config.wraps) return animateScrollToPage(config.homeIndex())
    val size = config.pages.size
    val diff = config.homeIndex() - realPage(size)
    val step = listOf(diff, diff - size, diff + size).minBy { kotlin.math.abs(it) }
    animateScrollToPage(currentPage + step)
}

/**
 * The pages in a pager, the page indicator and, when the current page shows it, the dock. Owns no state: the
 * layout comes in as [state], pager position as [pagerState]. [pageContent] draws one page (the list or grid).
 * A notice, if any, sits at the top of the home page and can be dismissed. Vertical swipes the pages do not use
 * themselves report [onSwipeUp] and [onSwipeDown] (see [drawerSwipe]).
 */
@Composable
fun PageHost(
    state: HomeUiState,
    modifier: Modifier = Modifier,
    pagerState: PagerState = rememberPageHostState(state.config),
    icons: IconLoader = IconLoader.None,
    onLaunch: (AppKey, android.graphics.Rect?) -> Unit = { _, _ -> },
    onDismissNotice: () -> Unit = {},
    /** Swipe up on a page: open the drawer. */
    onSwipeUp: () -> Unit = {},
    /** Swipe down on a page: open the drawer with the search field focused. */
    onSwipeDown: () -> Unit = {},
    /** False while an overlay is open (a picker, folder, menu, pinned list ...): the swipes then do nothing. */
    swipeEnabled: Boolean = true,
    /** False while an overlay is open: the pager then ignores sideways drags too. */
    pagingEnabled: Boolean = true,
    /** A drag-reorder or TalkBack move in the dock: its index before and after. */
    onMoveDock: (from: Int, to: Int) -> Unit = { _, _ -> },
    /** A long press (released without a drag) or the TalkBack options action on a dock icon. */
    onDockOptions: (AppKey) -> Unit = {},
    /** A drag ended: what was dragged and what the settled page said a drop there does (null: nothing). */
    onDrop: (DragSource, Hover?) -> Unit = { _, _ -> },
    /** The home screen's one drag, handed to pages through [LocalHomeDrag]. */
    dragState: HomeDragState = remember { HomeDragState() },
    pageContent: @Composable (Page) -> Unit,
) {
    val config = state.config
    val latestOnDrop by rememberUpdatedState(onDrop)
    SideEffect { dragState.onDrop = { s, h -> latestOnDrop(s, h) } }
    val reduced = RewindTheme.current.reducedMotion
    var origin by remember { mutableStateOf(Offset.Zero) }
    var pagerBounds by remember { mutableStateOf(Rect.Zero) }
    // The page the drag started on, taken in the same composition the drag starts in: a wrapping pager sits
    // thousands of pages from 0, and a stale start would keep every page in between composed.
    val startIndex = remember(dragState.active) { pagerState.currentPage }
    val latestStart by rememberUpdatedState(startIndex)
    // A lifted drag waits for its landing page to register; if none does, it ends with no hover.
    LaunchedEffect(dragState.awaitingTarget) {
        if (dragState.awaitingTarget) {
            delay(DROP_WAIT_MS)
            dragState.giveUp()
        }
    }
    val edgePx = with(LocalDensity.current) { DRAG_EDGE.toPx() }
    val scope = rememberCoroutineScope()
    val latestConfig by rememberUpdatedState(config)
    // Tells the drag which page is settled (null while the pager moves), so hovers and drops use the landing page.
    LaunchedEffect(pagerState, dragState) {
        snapshotFlow {
            if (pagerState.isScrollInProgress) null
            else latestConfig.pages.getOrNull(pagerState.realPage(latestConfig.pages.size))?.id
        }.collect { dragState.settle(it) }
    }
    // While dragging: a finger held at the left or right edge flips one page per hold. The frame loop runs only
    // while the finger is in an edge zone, so a resting drag leaves the app idle.
    val inEdge by remember(dragState) {
        derivedStateOf {
            dragState.active && pagerBounds.width > 0f &&
                (dragState.pointer.x - pagerBounds.left).let { it <= edgePx || it >= pagerBounds.width - edgePx }
        }
    }
    LaunchedEffect(inEdge) {
        if (!inEdge) return@LaunchedEffect
        val timer = EdgeFlipTimer(edgePx)
        while (true) {
            withFrameMillis { now ->
                if (pagerState.isScrollInProgress) {
                    timer.reset()
                } else {
                    val wraps = latestConfig.wraps
                    val x = dragState.pointer.x - pagerBounds.left
                    val dir = timer.update(
                        x, pagerBounds.width, now,
                        canBack = wraps || pagerState.currentPage > 0,
                        canForward = wraps || pagerState.currentPage < pagerState.pageCount - 1,
                    )
                    if (dir != 0) {
                        val target = pagerState.currentPage + dir
                        scope.launch {
                            if (reduced) pagerState.scrollToPage(target) else pagerState.animateScrollToPage(target)
                            // Round and round a wrapping pager: step back to the same page one round nearer the start,
                            // already composed, so the pages kept composed never grow past one round.
                            val n = latestConfig.pages.size
                            val away = pagerState.currentPage - latestStart
                            if (latestConfig.wraps && kotlin.math.abs(away) >= n) {
                                pagerState.scrollToPage(pagerState.currentPage - n * kotlin.math.sign(away.toFloat()).toInt())
                            }
                        }
                    }
                }
            }
        }
    }
    Box(modifier.fillMaxSize().onGloballyPositioned { origin = it.positionInRoot() }) {
    CompositionLocalProvider(LocalHomeDrag provides dragState) {
    Column(Modifier.fillMaxSize().drawerSwipe(onSwipeUp, onSwipeDown, swipeEnabled)) {
        // The window is edge to edge: pages stay below the status bar, the indicator and dock above the navigation bar.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars)
                .onGloballyPositioned { pagerBounds = it.boundsInRoot() },
            userScrollEnabled = pagingEnabled && !dragState.active,
            // While dragging, the page the drag started on stays composed however far the pager has flipped,
            // so its gesture keeps receiving the finger. One extra page: currentPage reaches this count a frame
            // late, and for that frame the start page would otherwise be disposed (cancelling the touch).
            beyondViewportPageCount = if (dragState.active) abs(pagerState.currentPage - startIndex) + 1 else 0,
            // A wrapping pager shows each page in many copies: each copy needs its own key.
            key = { i ->
                val id = config.pages.getOrNull(i.mod(config.pages.size.coerceAtLeast(1)))?.id
                if (config.wraps) "${i / config.pages.size}:$id" else id ?: i
            },
        ) { index ->
            val page = config.pages[index.mod(config.pages.size)]
            val isDropCopy by remember(index) { derivedStateOf { index == pagerState.settledPage } }
            val transition = RewindTheme.current.pageTransition()
            Box(
                Modifier.fillMaxSize().then(
                    if (transition == PageTransition.SLIDE) Modifier else Modifier.graphicsLayer {
                        val o = abs(pagerState.getOffsetDistanceInPages(index))
                        alpha = if (transition == PageTransition.FADE) 1f - o else 1f - ceil(o * 4f) / 4f
                    },
                ),
            ) {
                CompositionLocalProvider(LocalIsDropCopy provides isDropCopy) { pageContent(page) }
                if (page.id == config.homePageId && state.notice != null) {
                    Notice(state.notice, onDismissNotice, Modifier.align(Alignment.TopCenter))
                }
            }
        }
        Column(Modifier.navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PageIndicator(count = config.pages.size, current = pagerState.realPage(config.pages.size), style = RewindTheme.current.pack.indicator)
            }
            if (config.pages.getOrNull(pagerState.realPage(config.pages.size))?.showDock == true) {
                Dock(config.shownDock, state.apps, icons, onLaunch, onMove = onMoveDock, onOptions = onDockOptions)
            }
        }
    }
    }
        // The dragged item, under the finger, above every page.
        val ghost = dragState.ghost
        if (dragState.active && ghost != null) {
            val size = DRAG_GHOST * LocalHomeScale.current.icon
            val half = with(LocalDensity.current) { size.toPx() / 2f }
            Box(
                Modifier.offset {
                    val at = dragState.pointer - origin
                    IntOffset((at.x - half).roundToInt(), (at.y - half).roundToInt())
                }.size(size).alpha(0.9f).testTag("home-drag-ghost"),
            ) { ghost(size) }
        }
    }
}

/** How close to the left or right edge a dragged item must be held to flip the page. */
private val DRAG_EDGE = 32.dp

/** How long a lifted drag waits for its landing page to register before it ends with no hover. */
private const val DROP_WAIT_MS = 500L

/** The dragged item's size before the home scale (the grid's own drag ghost is 56 dp too). */
private val DRAG_GHOST = 56.dp

@Composable
private fun Notice(text: String, onDismiss: () -> Unit, modifier: Modifier) {
    val color = RewindTheme.current.tokens.surfaceText
    PackPanel(modifier.fillMaxWidth().padding(12.dp).testTag("notice").semantics { liveRegion = LiveRegionMode.Polite }) {
        Row(
            Modifier.padding(start = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(text, color = color, modifier = Modifier.weight(1f))
            Box(
                Modifier.testTag("notice-dismiss").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                    .clickable(role = Role.Button, onClick = onDismiss).padding(horizontal = 12.dp),
                contentAlignment = Alignment.Center,
            ) { Text(stringResource(R.string.notice_dismiss), color = color) }
        }
    }
}
