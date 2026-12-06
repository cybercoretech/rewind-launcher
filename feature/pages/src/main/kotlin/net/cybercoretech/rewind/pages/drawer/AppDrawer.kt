package net.cybercoretech.rewind.pages.drawer

import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.ui.semantics.contentDescription
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.pages.drawer.modules.ModulesBody
import net.cybercoretech.rewind.pages.drawer.modules.ModulesOverlays
import net.cybercoretech.rewind.pages.drawer.modules.modulesActions
import net.cybercoretech.rewind.pages.drawer.modules.rememberModulesOverlayState
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalFocusManager
import kotlinx.coroutines.launch
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.drawerSurface
import net.cybercoretech.rewind.theme.ui.scrollerStyle
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.DrawerStyle
import net.cybercoretech.rewind.model.Side
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.AppRow
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.list.WaveScroller
import net.cybercoretech.rewind.pages.list.ScrollerWidth
import net.cybercoretech.rewind.search.AlphabetIndex
import net.cybercoretech.rewind.search.AppSearch


internal fun AppKey.drawerRowTag(): String = "drawer-row-$packageName/$className/$userSerial"

/** One line of the list drawer: a section letter or an app. */
private sealed interface DrawerLine {
    data class Header(val letter: Char) : DrawerLine
    data class Row(val app: AppEntry) : DrawerLine
}

/**
 * The app drawer: a search field on top and every app of [visible] (already sorted by label) below, as an
 * alphabetical list with section letters and the wave scroller ([style] LIST) or a [gridColumns]-column grid ([style] GRID).
 *
 * Typing filters with [AppSearch.rank]; the search action launches the first result. A launch also calls
 * [onClose], as does Back. [onLongPress] reports a long-pressed app (the caller shows its menu). [focusSearch]
 * puts the cursor in the search field and shows the keyboard when the drawer opens. The query starts empty
 * each time the drawer enters the composition. [scrollerSide] puts the scroller on the left or right edge.
 */
@Composable
fun AppDrawer(
    visible: List<AppEntry>,
    style: DrawerStyle,
    onLaunch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppKey) -> Unit,
    modifier: Modifier = Modifier,
    onClose: () -> Unit = {},
    icons: IconLoader = IconLoader.None,
    scrollerSide: Side = Side.RIGHT,
    focusSearch: Boolean = false,
    modules: ModulesConfig = ModulesConfig(),
    onModulesEdit: (ModulesEdit) -> Unit = {},
    gridColumns: Int = 5,
    hiddenRow: (() -> Unit)? = null,
) {
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val currentOnClose by rememberUpdatedState(onClose)
    // Closing or launching must not leave the keyboard or the focus behind.
    val dismissInput = {
        keyboard?.hide()
        focusManager.clearFocus(force = true)
    }
    DisposableEffect(Unit) { onDispose { keyboard?.hide() } }
    BackHandler {
        dismissInput()
        currentOnClose()
    }
    val locale = Locale.getDefault()
    var query by remember { mutableStateOf("") }
    val results = remember(query, visible) { AppSearch.rank(query, visible, locale) }
    val searching = query.isNotBlank()
    val currentOnLaunch by rememberUpdatedState(onLaunch)
    val launch: (AppKey, Rect?) -> Unit = { key, bounds ->
        dismissInput()
        currentOnLaunch(key, bounds)
        currentOnClose()
    }
    val focus = remember { FocusRequester() }
    LaunchedEffect(focusSearch) {
        if (focusSearch) {
            focus.requestFocus()
            keyboard?.show()
        }
    }
    val leftHanded = scrollerSide == Side.LEFT

    Column(
        // The pack surface at 85 %: the wallpaper shows a little (more opaque only if a pack's colours need it).
        modifier.fillMaxSize().testTag("app-drawer").background(RewindTheme.current.tokens.drawerSurface())
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        val modulesStyle = style == DrawerStyle.MODULES
        val overlays = rememberModulesOverlayState()
        Row(verticalAlignment = Alignment.CenterVertically) {
            SearchField(
                query = query,
                onQueryChange = { query = it },
                onSearch = { results.firstOrNull()?.let { launch(it.key, null) } },
                modifier = Modifier.weight(1f).padding(start = 16.dp, end = if (modulesStyle && modules.setUp) 0.dp else 16.dp, top = 12.dp, bottom = 12.dp),
                focusRequester = focus,
            )
            if (modulesStyle && modules.setUp) ModulesOptionsButton(onClick = { dismissInput(); overlays.showOptions() })
        }
        Box(Modifier.weight(1f).fillMaxWidth()) {
            val shown = if (searching) results else visible
            when {
                modulesStyle -> {
                    ModulesBody(
                        visible = visible, modules = modules, query = query, icons = icons, launch = launch,
                        onEdit = onModulesEdit, onMenu = overlays::show,
                        actions = modulesActions(overlays, modules, onModulesEdit),
                    )
                    ModulesOverlays(overlays, visible, modules, icons, onModulesEdit)
                    if (hiddenRow != null) HiddenRow(hiddenRow, Modifier.align(Alignment.BottomCenter))
                }
                searching && results.isEmpty() -> Text(
                    stringResource(R.string.drawer_no_results),
                    color = RewindTheme.current.tokens.surfaceText.copy(alpha = 0.75f), fontSize = 18.sp,
                    modifier = Modifier.align(Alignment.TopCenter).padding(top = 32.dp).testTag("drawer-empty"),
                )
                style == DrawerStyle.GRID -> DrawerGrid(shown, icons, launch, onLongPress, gridColumns, hiddenRow)
                else -> DrawerList(
                    shown,
                    alphabetical = !searching,
                    leftHanded = leftHanded,
                    icons = icons,
                    launch = launch,
                    onLongPress = onLongPress,
                    locale = locale,
                    hiddenRow = hiddenRow,
                )
            }
        }
    }
}

@Composable
private fun DrawerGrid(
    apps: List<AppEntry>,
    icons: IconLoader,
    launch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppKey) -> Unit,
    columns: Int,
    hiddenRow: (() -> Unit)?,
) {
    LazyVerticalGrid(GridCells.Fixed(columns), Modifier.fillMaxSize().testTag("drawer-grid")) {
        items(apps, key = { it.key.drawerRowTag() }) { app ->
            AppIcon(
                key = app.key, label = app.label, iconSize = 48.dp * net.cybercoretech.rewind.pages.LocalHomeScale.current.icon, showLabel = true, available = true, icons = icons,
                labelColor = RewindTheme.current.tokens.surfaceText,
                onPanel = true,
                onTap = { launch(app.key, it) },
                onLongPress = { onLongPress(app.key) },
                modifier = Modifier.fillMaxWidth().height(88.dp).padding(horizontal = 2.dp),
            )
        }
        if (hiddenRow != null) {
            item(span = { GridItemSpan(maxLineSpan) }) { HiddenRow(hiddenRow) }
        }
    }
}

@Composable
private fun DrawerList(
    apps: List<AppEntry>,
    alphabetical: Boolean,
    leftHanded: Boolean,
    icons: IconLoader,
    launch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppKey) -> Unit,
    locale: Locale,
    hiddenRow: (() -> Unit)?,
) {
    val sections = remember(apps, alphabetical) { if (alphabetical) AlphabetIndex.build(apps, locale) else emptyList() }
    val lines = remember(apps, sections, alphabetical) {
        if (alphabetical) sections.flatMap { s -> listOf<DrawerLine>(DrawerLine.Header(s.letter)) + s.apps.map { DrawerLine.Row(it) } }
        else apps.map { DrawerLine.Row(it) }
    }
    val headerIndex = remember(lines) { lines.withIndex().filter { it.value is DrawerLine.Header }.map { it.index } }
    val state: LazyListState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val edge = ScrollerWidth + 8.dp
    val theme = RewindTheme.current
    val surfaceText = theme.tokens.surfaceText
    val display = theme.display
    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().testTag("drawer-list"), state) {
            items(lines, key = { line -> when (line) { is DrawerLine.Header -> "h-${line.letter}"; is DrawerLine.Row -> line.app.key.drawerRowTag() } }) { line ->
                when (line) {
                    is DrawerLine.Header -> Text(
                        line.letter.toString(),
                        color = surfaceText.copy(alpha = 0.75f), fontFamily = display, fontSize = 14.sp,
                        modifier = Modifier.fillMaxWidth().testTag("drawer-header-${line.letter}")
                            .padding(start = if (leftHanded) edge else 24.dp, end = if (leftHanded) 24.dp else edge, top = 12.dp)
                            .semantics { heading() },
                    )
                    is DrawerLine.Row -> DrawerRow(line.app, leftHanded, edge, icons, launch, onLongPress)
                }
            }
            if (hiddenRow != null) item { HiddenRow(hiddenRow) }
        }
        if (sections.isNotEmpty()) {
            WaveScroller(
                letters = sections.map { it.letter },
                // Every touch jumps, so the same letter works again after scrolling away from it.
                onTouch = { index, _ -> index?.let { headerIndex.getOrNull(it) }?.let { line -> scope.launch { state.scrollToItem(line) } } },
                onLift = {},
                modifier = Modifier.align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd),
                leftHanded = leftHanded,
                style = theme.scrollerStyle(),
                textColor = surfaceText,
            )
        }
    }

}

@Composable
private fun HiddenRow(onClick: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .testTag("drawer-hidden-row")
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(stringResource(R.string.drawer_hidden_row), color = RewindTheme.current.tokens.surfaceText, fontSize = 16.sp)
    }
}

@Composable
private fun DrawerRow(
    app: AppEntry,
    leftHanded: Boolean,
    edge: androidx.compose.ui.unit.Dp,
    icons: IconLoader,
    launch: (AppKey, Rect?) -> Unit,
    onLongPress: (AppKey) -> Unit,
) {
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    AppRow(
        app.key, app.label, icons,
        modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(app.key.drawerRowTag())
            .onGloballyPositioned { coords[0] = it }
            .semantics { role = Role.Button }
            .combinedClickable(onLongClick = { onLongPress(app.key) }) {
                val b = coords[0]?.takeIf { it.isAttached }?.boundsInWindow()
                launch(app.key, b?.let { Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) })
            }
            .padding(start = if (leftHanded) edge else 24.dp, end = if (leftHanded) 24.dp else edge, top = 6.dp, bottom = 6.dp),
    )
}

/** The ⋮ button beside the search field in the Modules style: opens Add apps, Add category and Edit categories. */
@Composable
private fun ModulesOptionsButton(onClick: () -> Unit) {
    val label = stringResource(R.string.modules_options)
    Box(
        Modifier.padding(end = 4.dp).size(48.dp).testTag("modules-options")
            .semantics { role = Role.Button; contentDescription = label }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text("⋮", color = RewindTheme.current.tokens.surfaceText, fontSize = 26.sp)
    }
}
