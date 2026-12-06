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
import kotlin.math.abs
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
    pageContent: @Composable (Page) -> Unit,
) {
    val config = state.config
    Column(modifier.fillMaxSize().drawerSwipe(onSwipeUp, onSwipeDown, swipeEnabled)) {
        // The window is edge to edge: pages stay below the status bar, the indicator and dock above the navigation bar.
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.weight(1f).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars),
            userScrollEnabled = pagingEnabled,
            // A wrapping pager shows each page in many copies: each copy needs its own key.
            key = { i ->
                val id = config.pages.getOrNull(i.mod(config.pages.size.coerceAtLeast(1)))?.id
                if (config.wraps) "${i / config.pages.size}:$id" else id ?: i
            },
        ) { index ->
            val page = config.pages[index.mod(config.pages.size)]
            val transition = RewindTheme.current.pageTransition()
            Box(
                Modifier.fillMaxSize().then(
                    if (transition == PageTransition.SLIDE) Modifier else Modifier.graphicsLayer {
                        val o = abs(pagerState.getOffsetDistanceInPages(index))
                        alpha = if (transition == PageTransition.FADE) 1f - o else 1f - ceil(o * 4f) / 4f
                    },
                ),
            ) {
                pageContent(page)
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
