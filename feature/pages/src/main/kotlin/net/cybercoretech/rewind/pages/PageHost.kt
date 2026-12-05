package net.cybercoretech.rewind.pages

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

/** The pager state for [config], starting on its home page. The caller owns it so it can scroll the pager. */
@Composable
fun rememberPageHostState(config: RewindConfig): PagerState =
    rememberPagerState(initialPage = config.homeIndex()) { config.pages.size }

/** Scrolls back to the home page (what pressing Home while on home does). */
suspend fun PagerState.animateToHome(config: RewindConfig) = animateScrollToPage(config.homeIndex())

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
            key = { config.pages.getOrNull(it)?.id ?: it },
        ) { index ->
            val page = config.pages[index]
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
                PageIndicator(count = config.pages.size, current = pagerState.currentPage, style = RewindTheme.current.pack.indicator)
            }
            if (config.pages.getOrNull(pagerState.currentPage)?.showDock == true) {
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
