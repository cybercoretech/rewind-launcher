package net.cybercoretech.rewind.pages.list

import androidx.compose.ui.semantics.testTag
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import android.graphics.Rect
import net.cybercoretech.rewind.search.Section
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.horizontalDrag
import androidx.compose.foundation.gestures.awaitHorizontalTouchSlopOrCancellation
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.ui.layout.boundsInRoot
import net.cybercoretech.rewind.model.DragSource
import net.cybercoretech.rewind.model.DropTarget
import net.cybercoretech.rewind.pages.drag.DropRefusal
import net.cybercoretech.rewind.pages.drag.Hover
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import net.cybercoretech.rewind.pages.drag.slotAt
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.ui.layout.onSizeChanged
import net.cybercoretech.rewind.pages.reorder.ReorderState
import net.cybercoretech.rewind.pages.reorder.ReorderAutoScroll
import net.cybercoretech.rewind.pages.reorder.rememberReorderState
import net.cybercoretech.rewind.pages.reorder.reorderable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.homeShadow
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import net.cybercoretech.rewind.pages.R
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.ZonedDateTime
import java.util.Locale
import net.cybercoretech.rewind.apps.notifications.NotificationPreview
import net.cybercoretech.rewind.apps.notifications.NotificationPreviews
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.StripWidget
import net.cybercoretech.rewind.model.stripRoom
import net.cybercoretech.rewind.pages.widgets.WidgetEvent
import net.cybercoretech.rewind.pages.widgets.WidgetStrip
import net.cybercoretech.rewind.pages.widgets.WidgetStripMenus
import net.cybercoretech.rewind.pages.widgets.rememberWidgetStripBounds
import net.cybercoretech.rewind.pages.widgets.rememberWidgetStripState
import net.cybercoretech.rewind.search.AlphabetIndex
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.scrollerStyle
import net.cybercoretech.rewind.theme.ui.badges.Badge
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeState
import net.cybercoretech.rewind.theme.ui.badges.resolveBadgeStyle

enum class SwipeDir { LEFT, RIGHT }

private val SwipeThreshold = 80.dp
/** A favourite's badge, sized to sit beside its 30 sp name. */
private val ROW_BADGE_HEIGHT = 20.dp
private val ROW_ICON = 36.dp
private val ROW_ICON_BADGE_HEIGHT = 16.dp

internal fun AppKey.rowTag(): String = "row-$packageName/$className/$userSerial"
internal fun AppKey.previewTag(): String = "preview-$packageName/$className/$userSerial"

/**
 * The list page: time and date, the favourites as large text rows and, on the right edge, the wave scroller.
 * Favourites missing from [apps] (hidden or unavailable profiles) are skipped. [visible] feeds the scroller's
 * letters and popups. A tap on a row launches it; a horizontal swipe past a threshold reports [onSwipeAction].
 */
@Composable
fun ListPage(
    content: ListContent,
    apps: Map<AppKey, AppEntry>,
    visible: List<AppEntry>,
    previews: Map<String, NotificationPreview>,
    onLaunch: (AppKey, Rect?) -> Unit,
    onSwipeAction: (AppKey, SwipeDir) -> Unit,
    modifier: Modifier = Modifier,
    onOpenPreview: (String) -> Unit = {},
    /** A horizontal swipe on a preview line: dismiss that notification (its key). */
    onDismissPreview: (String) -> Unit = {},
    /** A long press released without a drag (or the TalkBack options action) on a favourite row. */
    onRowOptions: (AppKey) -> Unit = {},
    clock: () -> ZonedDateTime = { ZonedDateTime.now() },
    leftHanded: Boolean = false,
    swipeDirs: Set<SwipeDir> = setOf(SwipeDir.RIGHT),
    is24Hour: Boolean? = null,
    /** A long press on the header or on empty space below the rows; never on a row or the scroller. */
    onLongPressEmpty: () -> Unit = {},
    /** True while the pinned full section list is open; the caller then pauses the drawer swipes. */
    onOverlayChange: (Boolean) -> Unit = {},
    /** True while this page is the current one; the header's cursor blink restarts each time it turns true. */
    active: Boolean = true,
    /** A drag-reorder or TalkBack move of a favourite: its index in [ListContent.favourites] before and after. */
    onMoveFavourite: (from: Int, to: Int) -> Unit = { _, _ -> },
    /** Where the favourites' icons come from; only used when [showIcons]. */
    icons: IconLoader = IconLoader.None,
    /** Each favourite shows its bare icon (no frame or tile) before its name. */
    showIcons: Boolean = false,
    /** This page's id as a drop target inside the home screen's drag ([LocalHomeDrag]). */
    pageId: String = "",
    /** This page's widget strip, under the header. */
    widgets: List<StripWidget> = emptyList(),
    /** The configured grid rows: a strip widget's height is in half-cells of the page height / (rows * 2). */
    gridRows: Int = 6,
    /** Advanced options → Layout lock: the strip's menus offer only [onUnlock]. */
    locked: Boolean = false,
    onUnlock: () -> Unit = {},
    onWidgetEvent: (WidgetEvent) -> Unit = {},
    /** Why [AppKey] can't join these favourites (full, already there), or null when it can. */
    refusal: (AppKey) -> DropRefusal? = { null },
    /** The app a drag carries, or null when it carries a folder (which can't join a list). */
    draggedKey: (DragSource) -> AppKey? = { null },
) {
    val favourites = remember(content, apps) { content.favourites.mapNotNull { apps[it] } }
    val rowIcons = remember(icons, showIcons) { if (showIcons) icons.bare() else null }
    val sections = remember(visible) { AlphabetIndex.build(visible, Locale.getDefault()) }
    val letters = remember(sections) { sections.map { it.letter } }
    val reorderState = rememberReorderState()
    val listState = rememberLazyListState()
    val listBounds = remember { floatArrayOf(0f, 0f) }
    ReorderAutoScroll(reorderState, listState) { listBounds[0]..listBounds[1] }
    // Rows for apps that are hidden are skipped, so an index in [favourites] is mapped back to the stored list.
    val currentOnMoveFavourite by rememberUpdatedState(onMoveFavourite)
    val moveRow: (Int, Int) -> Unit = { from, to ->
        val stored = content.favourites
        val storedFrom = stored.indexOf(favourites.getOrNull(from)?.key)
        val storedTo = stored.indexOf(favourites.getOrNull(to)?.key)
        if (storedFrom >= 0 && storedTo >= 0) currentOnMoveFavourite(storedFrom, storedTo)
    }

    var activeIndex by remember { mutableStateOf<Int?>(null) }
    var thumbY by remember { mutableFloatStateOf(0f) }
    var rootTop by remember { mutableFloatStateOf(0f) }
    val rowBounds = remember { HashMap<AppKey, Rect>() }
    // A big section the finger lifted off: shown as a full tappable list until dismissed.
    var pinned by remember { mutableStateOf<Section?>(null) }
    BackHandler(enabled = pinned != null) { pinned = null }
    val currentOnOverlayChange by rememberUpdatedState(onOverlayChange)
    val stripState = rememberWidgetStripState()
    val pinnedOpen = pinned != null || stripState.open
    DisposableEffect(pinnedOpen) {
        currentOnOverlayChange(pinnedOpen)
        onDispose { currentOnOverlayChange(false) }
    }

    // Inside the home drag: which visible slot the finger is over, mapped to a position in the stored favourites.
    val homeDrag = LocalHomeDrag.current
    var listTop by remember { mutableFloatStateOf(0f) }
    // The strip's bottom edge in the window: the scroller starts below it (the strip itself starts below the clock).
    var stripBottom by remember { mutableFloatStateOf(0f) }
    fun visibleSlot(rootY: Float): Int {
        val rows = listState.layoutInfo.visibleItemsInfo.filter { it.key != DROP_MARKER_KEY }
        if (rows.isEmpty()) return favourites.size
        val first = favourites.indexOfFirst { it.key.rowTag() == rows.first().key }.coerceAtLeast(0)
        return first + slotAt(rootY, rows.map { (listTop + it.offset)..(listTop + it.offset + it.size) })
    }
    fun storedSlot(visible: Int): Int =
        favourites.getOrNull(visible)?.let { content.favourites.indexOf(it.key) } ?: content.favourites.size
    fun hoverFor(root: Offset, source: DragSource): Hover {
        val key = draggedKey(source) ?: return Hover.Refuse(DropRefusal.NOT_HERE)
        refusal(key)?.let { return Hover.Refuse(it) }
        return Hover.Accept(DropTarget.ListFavourite(pageId, storedSlot(visibleSlot(root.y))))
    }
    val hoverNow by rememberUpdatedState(::hoverFor)
    if (homeDrag != null) {
        val dropCopy = net.cybercoretech.rewind.pages.drag.LocalIsDropCopy.current
        DisposableEffect(homeDrag, active, dropCopy, pageId) {
            val registers = active && dropCopy
            val target = net.cybercoretech.rewind.pages.drag.PageDropTarget { root, source -> hoverNow(root, source) }
            if (registers) homeDrag.register(pageId, target)
            onDispose { if (registers) homeDrag.unregister(pageId, target) }
        }
    }
    // The marker shows where an accepted drop lands; the rows below it make room.
    // From the hover's stored slot, not from the layout: reading layoutInfo here would recompose on every layout.
    val markerAt = ((homeDrag?.hover as? Hover.Accept)?.target as? DropTarget.ListFavourite)
        ?.takeIf { homeDrag.hoverPageId == pageId }
        ?.let { t -> favourites.indexOfFirst { content.favourites.indexOf(it.key) >= t.index }.let { if (it < 0) favourites.size else it } }
    val animateRows = homeDrag?.active == true && !RewindTheme.current.reducedMotion

    val currentOnLongPressEmpty by rememberUpdatedState(onLongPressEmpty)
    val stripBounds = rememberWidgetStripBounds()
    BoxWithConstraints(
        modifier.fillMaxSize().onGloballyPositioned { rootTop = it.positionInWindow().y; stripBounds.root = it }
            // Rows and the scroller consume their presses first, so only empty space reaches this; the widget strip
            // has its own menu, so a hold there is skipped.
            .pointerInput(Unit) { detectTapGestures(onLongPress = { if (!stripBounds.contains(it)) currentOnLongPressEmpty() }) },
    ) {
        val stripHalfCell = maxHeight / (gridRows * 2)
        Column(Modifier.fillMaxSize()) {
            ListHeader(clock, is24Hour = is24Hour, active = active)
            WidgetStrip(pageId, widgets, stripHalfCell, visible = active, state = stripState, onEvent = onWidgetEvent, maxHeight = stripHalfCell * stripRoom(gridRows),
                modifier = Modifier.onGloballyPositioned { stripBounds.strip = it; stripBottom = it.positionInWindow().y + it.size.height })
            LazyColumn(
                Modifier.weight(1f).fillMaxWidth().onGloballyPositioned {
                    listBounds[0] = it.positionInWindow().y
                    listBounds[1] = listBounds[0] + it.size.height
                    listTop = it.boundsInRoot().top
                },
                state = listState,
            ) {
                favourites.forEachIndexed { index, app ->
                    if (markerAt == index) item(key = DROP_MARKER_KEY) { DropMarker() }
                    item(key = app.key.rowTag()) {
                        Box(if (animateRows) Modifier.animateItem() else Modifier) {
                            FavouriteRow(app, previews[NotificationPreviews.key(app.key.packageName, app.key.userSerial)], swipeDirs, leftHanded, onLaunch, onSwipeAction, onOpenPreview, onDismissPreview, onRowOptions, index, favourites.size, reorderState, moveRow, rowIcons)
                        }
                    }
                }
                if (markerAt != null && markerAt >= favourites.size) item(key = DROP_MARKER_KEY) { DropMarker() }
            }
        }
        pinned?.let { section ->
            Box(
                Modifier.fillMaxSize().consumeNestedScrollLeftovers().testTag("full-scrim")
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { pinned = null }
                    .swallowHorizontalDrags(),
            )
            SectionList(
                section = section,
                onLaunch = { key, bounds ->
                    pinned = null
                    onLaunch(key, bounds)
                },
                modifier = Modifier
                    .consumeNestedScrollLeftovers()
                    .align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(start = ScrollerWidth + 16.dp, end = ScrollerWidth + 16.dp, top = 24.dp, bottom = 24.dp)
                    .fillMaxWidth(0.7f)
                    .heightIn(max = 420.dp),
            )
        }
        if (letters.isNotEmpty()) {
            WaveScroller(
                letters = letters,
                onTouch = { index, window ->
                    if (index != null) pinned = null
                    activeIndex = index
                    if (index != null) thumbY = window.y
                },
                onLift = { window ->
                    val hit = rowBounds.entries.firstOrNull { it.value.contains(window.x.toInt(), window.y.toInt()) }
                    val section = activeIndex?.let { sections.getOrNull(it) }
                    if (hit != null) onLaunch(hit.key, hit.value)
                    else if (section != null && section.apps.size > POPUP_MAX_APPS) pinned = section
                },
                // Centred in the space under the widget strip, so the letters never cover (or take touches from) a widget.
                modifier = Modifier.align(if (leftHanded) Alignment.CenterStart else Alignment.CenterEnd)
                    .padding(top = if (widgets.isEmpty()) 0.dp else with(LocalDensity.current) { (stripBottom - rootTop).coerceAtLeast(0f).toDp() }),
                leftHanded = leftHanded,
                style = RewindTheme.current.scrollerStyle(),
            )
            val section = activeIndex?.let { sections.getOrNull(it) }
            if (section != null) {
                LetterPopup(
                    section = section,
                    onRowBounds = { key, rect -> rowBounds[key] = rect },
                    onRowGone = { rowBounds.remove(it) },
                    modifier = Modifier
                        .align(if (leftHanded) Alignment.TopStart else Alignment.TopEnd)
                        .padding(start = ScrollerWidth + 32.dp, end = ScrollerWidth + 32.dp)
                        .centeredOn(thumbY - rootTop),
                )
            }
        }
        WidgetStripMenus(pageId, widgets, gridRows, locked, stripState, onWidgetEvent, onUnlock)
    }
}

private const val DROP_MARKER_KEY = "drop-marker"

/** Where a dragged app would land in the favourites: a gap the height of a short row with an accent line. */
@Composable
private fun DropMarker() {
    val accent = RewindTheme.current.tokens.accent
    Box(Modifier.fillMaxWidth().height(24.dp).testTag("list-drop-marker"), contentAlignment = Alignment.Center) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(2.dp).background(accent))
    }
}

/** Places the content vertically centred on [centerY] (px in the parent), kept inside the parent. */
private fun Modifier.centeredOn(centerY: Float): Modifier = layout { measurable, constraints ->
    val p = measurable.measure(constraints.copy(minWidth = 0, minHeight = 0))
    val maxY = (constraints.maxHeight - p.height).coerceAtLeast(0)
    layout(p.width, p.height) { p.place(0, (centerY - p.height / 2f).toInt().coerceIn(0, maxY)) }
}

@Composable
private fun FavouriteRow(
    app: AppEntry,
    preview: NotificationPreview?,
    swipeDirs: Set<SwipeDir>,
    leftHanded: Boolean,
    onLaunch: (AppKey, Rect?) -> Unit,
    onSwipeAction: (AppKey, SwipeDir) -> Unit,
    onOpenPreview: (String) -> Unit,
    onDismissPreview: (String) -> Unit,
    onRowOptions: (AppKey) -> Unit,
    index: Int,
    count: Int,
    reorderState: ReorderState,
    onMove: (from: Int, to: Int) -> Unit,
    icons: IconLoader?,
) {
    val tokens = RewindTheme.current.tokens
    val optionsLabel = stringResource(R.string.list_row_options)
    val moveUpLabel = stringResource(R.string.move_up)
    val moveDownLabel = stringResource(R.string.move_down)
    var extentPx by remember { mutableFloatStateOf(0f) }
    val thresholdPx = with(LocalDensity.current) { SwipeThreshold.toPx() }
    var drag by remember { mutableFloatStateOf(0f) }
    var previewDrag by remember { mutableFloatStateOf(0f) }
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val badges = LocalBadges.current
    val badgeCount = if (badges.settings.enabled) badges.countOf(app.key) else 0
    Column(
        Modifier.fillMaxWidth()
            .testTag(app.key.rowTag())
            .onGloballyPositioned { coords[0] = it }
            .graphicsLayer { translationX = drag / 3f }
            .pointerInput(app.key, thresholdPx, swipeDirs) {
                // Claim a horizontal drag only towards a direction that has an action; otherwise leave the events
                // unconsumed so the parent pager can use them.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    var total = 0f
                    val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, over ->
                        val dir = if (over < 0f) SwipeDir.LEFT else SwipeDir.RIGHT
                        if (dir in swipeDirs) {
                            change.consume()
                        }
                    }
                    if (first == null) return@awaitEachGesture
                    total = first.position.x - down.position.x
                    drag = total
                    try {
                        val done = horizontalDrag(first.id) { change ->
                            change.consume()
                            total += change.positionChangeIgnoreConsumed().x
                            drag = total
                        }
                        if (done) {
                            if (total <= -thresholdPx) onSwipeAction(app.key, SwipeDir.LEFT)
                            else if (total >= thresholdPx) onSwipeAction(app.key, SwipeDir.RIGHT)
                        }
                    } finally {
                        drag = 0f
                    }
                }
            }
            .onSizeChanged { extentPx = it.height.toFloat() }
            .semantics {
                // The click handler's own long click below is a no-op that only serves the pointer path (the options
                // open on release); this outer action wins for TalkBack's long click and opens them at once.
                onLongClick(label = optionsLabel) { onRowOptions(app.key); true }
                if (badgeCount > 0) stateDescription = badgeState(badgeCount, badges.settings.content)
                customActions = buildList {
                    add(CustomAccessibilityAction(optionsLabel) { onRowOptions(app.key); true })
                    if (index > 0) add(CustomAccessibilityAction(moveUpLabel) { onMove(index, index - 1); true })
                    if (index < count - 1) add(CustomAccessibilityAction(moveDownLabel) { onMove(index, index + 1); true })
                }
            }
            // The long press belongs to the reorder gesture below (the options open on release), so the click
            // handler claims it with a no-op: otherwise releasing would count as a tap and launch the app.
            .combinedClickable(role = Role.Button, onLongClick = {}) {
                val b = coords[0]?.takeIf { it.isAttached }?.let {
                    val pos = it.positionInWindow()
                    Rect(pos.x.toInt(), pos.y.toInt(), (pos.x + it.size.width).toInt(), (pos.y + it.size.height).toInt())
                }
                onLaunch(app.key, b)
            }
            .reorderable(
                index, count, Orientation.Vertical, extentPx, reorderState,
                onMove = onMove,
                onLongPressNoMove = { onRowOptions(app.key) },
            )
            // The scroller's side gets the wider gap.
            .padding(
                start = if (leftHanded) ScrollerWidth + 16.dp else 24.dp,
                end = if (leftHanded) 24.dp else ScrollerWidth + 16.dp,
                top = 8.dp, bottom = 8.dp,
            ),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (icons != null) {
                // The row reads as its name alone; the icon is decoration and never its own touch target.
                Box(Modifier.size(ROW_ICON)) {
                    Box(Modifier.matchParentSize().clearAndSetSemantics { testTag = "row-icon" }) { AppImage(app.key, ROW_ICON, icons) }
                    if (badgeCount > 0) {
                        val theme = RewindTheme.current
                        val style = resolveBadgeStyle(badges.settings, theme.pack, badgeCount, theme.reducedMotion)
                        Box(Modifier.align(Alignment.TopEnd).offset(x = 6.dp, y = (-6).dp).testTag("row-badge")) { Badge(badgeCount, style, ROW_ICON_BADGE_HEIGHT) }
                    }
                }
            }
            Text(
                app.label, color = tokens.text, fontFamily = RewindTheme.current.body, fontSize = 30.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, style = homeShadow(), modifier = Modifier.weight(1f, fill = false),
            )
            if (badgeCount > 0 && icons == null) {
                val theme = RewindTheme.current
                val style = resolveBadgeStyle(badges.settings, theme.pack, badgeCount, theme.reducedMotion)
                Box(Modifier.testTag("row-badge")) { Badge(badgeCount, style, ROW_BADGE_HEIGHT) }
            }
        }
        if (preview != null) {
            Row(
                Modifier.fillMaxWidth().padding(top = 2.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    previewLine(preview),
                    color = tokens.textMuted, fontFamily = RewindTheme.current.body, fontSize = 14.sp, style = homeShadow(),
                    maxLines = 1, overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false).testTag(app.key.previewTag())
                        .graphicsLayer { translationX = previewDrag / 2f }
                        .clickable(role = Role.Button) { onOpenPreview(preview.sbnKey) }
                        // Innermost, so a horizontal drag on the preview (either way) is its own: swipe to dismiss.
                        .pointerInput(preview.sbnKey, thresholdPx) {
                            awaitEachGesture {
                                val down = awaitFirstDown(requireUnconsumed = false)
                                var total = 0f
                                val first = awaitHorizontalTouchSlopOrCancellation(down.id) { change, _ -> change.consume() }
                                    ?: return@awaitEachGesture
                                total = first.position.x - down.position.x
                                previewDrag = total
                                try {
                                    val done = horizontalDrag(first.id) { change ->
                                        change.consume()
                                        total += change.positionChangeIgnoreConsumed().x
                                        previewDrag = total
                                    }
                                    if (done && kotlin.math.abs(total) >= thresholdPx) onDismissPreview(preview.sbnKey)
                                } finally {
                                    previewDrag = 0f
                                }
                            }
                        },
                )
                if (preview.count > 1) {
                    Text("+${preview.count - 1}", color = tokens.textMuted, fontFamily = RewindTheme.current.body, fontSize = 12.sp, style = homeShadow())
                }
            }
        }
    }
}

private fun previewLine(p: NotificationPreview): String =
    listOf(p.title, p.text).filter { it.isNotBlank() }.joinToString(": ")
