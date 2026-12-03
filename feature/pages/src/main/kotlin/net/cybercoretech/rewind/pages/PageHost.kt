package net.cybercoretech.rewind.pages

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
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
            Box(Modifier.fillMaxSize()) {
                pageContent(page)
                if (page.id == config.homePageId && state.notice != null) {
                    Notice(state.notice, onDismissNotice, Modifier.align(Alignment.TopCenter))
                }
            }
        }
        Column(Modifier.navigationBarsPadding()) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                PageIndicator(count = config.pages.size, current = pagerState.currentPage)
            }
            if (config.pages.getOrNull(pagerState.currentPage)?.showDock == true) {
                Dock(config.dock, state.apps, icons, onLaunch)
            }
        }
    }
}

@Composable
private fun Notice(text: String, onDismiss: () -> Unit, modifier: Modifier) {
    Row(
        modifier.fillMaxWidth().padding(12.dp).testTag("notice").semantics { liveRegion = LiveRegionMode.Polite }
            .background(Color.Black.copy(alpha = 0.7f), RoundedCornerShape(12.dp)).padding(start = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text, color = Color.White, modifier = Modifier.weight(1f))
        Box(
            Modifier.testTag("notice-dismiss").defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                .clickable(role = Role.Button, onClick = onDismiss).padding(horizontal = 12.dp),
            contentAlignment = Alignment.Center,
        ) { Text(stringResource(R.string.notice_dismiss), color = Color.White) }
    }
}
