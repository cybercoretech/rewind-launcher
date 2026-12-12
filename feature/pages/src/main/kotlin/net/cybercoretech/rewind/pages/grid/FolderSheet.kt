// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/PageGrid.kt
// (folder handling) with the rest of the folder UI written fresh: Ghostdeck's folder sheet is tied to its
// Spectral tokens and edit mode, so only the idea (tile previews up to four icons, sheet lists the apps) is kept.
package net.cybercoretech.rewind.pages.grid

import net.cybercoretech.rewind.model.FolderLook
import kotlinx.coroutines.withContext
import kotlinx.coroutines.Dispatchers
import androidx.compose.runtime.produceState
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.foundation.Image
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import net.cybercoretech.rewind.model.FolderOpen
import net.cybercoretech.rewind.model.FolderPreview
import net.cybercoretech.rewind.model.FolderShape
import net.cybercoretech.rewind.model.FolderOptions
import net.cybercoretech.rewind.model.withOptions
import androidx.compose.foundation.border
import net.cybercoretech.rewind.theme.ui.folders.LocalFolderLook
import net.cybercoretech.rewind.theme.ui.folders.folderBackground
import net.cybercoretech.rewind.theme.ui.folders.resolveFolderStyle
import net.cybercoretech.rewind.theme.ui.folders.toShape
import android.graphics.Rect
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import net.cybercoretech.rewind.pages.grid.edit.holdOrDrag
import androidx.compose.ui.zIndex
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.geometry.Offset
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.testTag
import net.cybercoretech.rewind.pages.drag.LocalHomeDrag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import net.cybercoretech.rewind.pages.BadgeFrame
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.homeLabelStyle
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.folders.previewArea
import net.cybercoretech.rewind.theme.ui.folders.rememberMatchedFolderShape

/** A folder on the grid: a 2x2 preview of up to four of its [visible] apps and, optionally, its title. */
@Composable
internal fun FolderTile(
    folder: FolderItem,
    visible: List<AppEntry>,
    iconSize: Dp,
    showLabel: Boolean,
    icons: IconLoader,
    onTap: () -> Unit,
    modifier: Modifier = Modifier,
    /** Cover mode: the tap opens this app (the first on show) instead of the folder. */
    onLaunchFirst: (AppKey) -> Unit = {},
) {
    val description = stringResource(R.string.grid_folder_description, folder.title, pluralStringResource(R.plurals.grid_apps, visible.size, visible.size))
    val options = folder.options
    // A cover folder with nothing on show acts as a plain folder.
    val first = visible.firstOrNull()?.takeIf { options.cover }
    val coverLabel = first?.let { stringResource(R.string.grid_cover_open, it.label) }
    val badges = LocalBadges.current
    // The folder's badge is the total of its apps', capped like one app's.
    val count = if (badges.settings.enabled) visible.sumOf { badges.countOf(it.key).toLong() }.coerceAtMost(999L).toInt() else 0
    Box(
        modifier.testTag("folder-${folder.id}")
            .semantics {
                role = Role.Button
                contentDescription = description
                if (count > 0) stateDescription = badgeState(count, badges.settings.content)
            }
            .then(if (first != null) Modifier.coverSwipeUp(onTap) else Modifier)
            .clickable(onClickLabel = coverLabel) { if (first != null) onLaunchFirst(first.key) else onTap() },
        contentAlignment = Alignment.Center,
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
            BadgeFrame(count, iconSize) {
                FolderFace(visible, iconSize, icons, options)
            }
            if (showLabel && !options.hideLabel) {
                Text(
                    folder.title,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp, vertical = 2.dp),
                    style = homeLabelStyle(color = RewindTheme.current.tokens.text, density = LocalDensity.current.density)
                        .let { it.copy(fontSize = it.fontSize * net.cybercoretech.rewind.pages.LocalHomeScale.current.label) },
                    fontFamily = RewindTheme.current.body,
                    maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** The folder icon itself: its background in the folder look, and the look's preview of [visible]. */
@Composable
internal fun FolderFace(visible: List<AppEntry>, iconSize: Dp, icons: IconLoader, options: FolderOptions = FolderOptions()) {
    val look = LocalFolderLook.current.withOptions(options)
    val tokens = RewindTheme.current.tokens
    val style = resolveFolderStyle(look, tokens.text, tokens.accent, tokens.glow)
    val matched = rememberMatchedFolderShape()
    val cover = visible.firstOrNull()?.takeIf { options.cover }
    val chosen = options.icon
    if (chosen != null) {
        // A chosen icon replaces the previews (and a cover's first app): Loading until it's drawn, then the icon, or the
        // usual face when it's missing (a removed icon pack).
        val px = with(LocalDensity.current) { (iconSize * CHOSEN_ICON).roundToPx() }
        val generation by icons.generation.collectAsState()
        val loaded by produceState<ChosenIcon>(ChosenIcon.Loading, chosen, px, generation) {
            value = withContext(Dispatchers.Default) { icons.folderIcon(chosen, px) }?.let { ChosenIcon.Drawn(it) } ?: ChosenIcon.Missing
        }
        when (val l = loaded) {
            ChosenIcon.Loading -> { Box(Modifier.size(iconSize).folderBackground(style, iconSize, matched)); return }
            is ChosenIcon.Drawn -> {
                Box(Modifier.size(iconSize).folderBackground(style, iconSize, matched), contentAlignment = Alignment.Center) {
                    Image(l.bitmap, contentDescription = null, modifier = Modifier.size(iconSize * CHOSEN_ICON).testTag("folder-icon"))
                    if (cover != null) CoverMark(Modifier.align(Alignment.BottomStart), iconSize, look, style.outlineColor)
                }
                return
            }
            ChosenIcon.Missing -> Unit
        }
    }
    if (cover != null) {
        // Cover mode: the first app at full size, with a small folder mark at the bottom left (the badge keeps the top right).
        Box(Modifier.size(iconSize)) {
            AppImage(cover.key, iconSize, icons)
            CoverMark(Modifier.align(Alignment.BottomStart), iconSize, look, style.outlineColor)
        }
        return
    }
    // Narrow shapes only hold a smaller centred square (a circle: side d / sqrt 2): the preview is laid out in it.
    val area = iconSize * look.shape.previewArea(matched)
    Box(Modifier.size(iconSize).folderBackground(style, iconSize, matched).testTag("folder-face"), contentAlignment = Alignment.Center) {
        Box(Modifier.size(area), contentAlignment = Alignment.Center) { FolderPreviewIcons(look.preview, visible, area, icons) }
    }
}

/**
 * Cover mode's swipe up: an upward drag past the touch slop calls [onOpen] and consumes the rest of the gesture,
 * so the drawer swipe (which only reads unconsumed movement) does not fire. A sideways drag is left to the pager.
 */
private fun Modifier.coverSwipeUp(onOpen: () -> Unit): Modifier = composed {
    val open by rememberUpdatedState(onOpen)
    pointerInput(Unit) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var total = Offset.Zero
            while (true) {
                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed || change.isConsumed) break
                total += change.positionChange()
                if (abs(total.x) > viewConfiguration.touchSlop && abs(total.x) >= abs(total.y)) break
                if (-total.y > viewConfiguration.touchSlop && -total.y > abs(total.x)) {
                    change.consume()
                    open()
                    // Swallow the rest of this gesture.
                    while (true) {
                        val rest = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                        rest.consume()
                        if (!rest.pressed) break
                    }
                    break
                }
            }
        }
    }
}

/** A chosen folder icon's state while it loads off the main thread. */
private sealed interface ChosenIcon {
    data object Loading : ChosenIcon
    data object Missing : ChosenIcon
    data class Drawn(val bitmap: ImageBitmap) : ChosenIcon
}

/** A chosen icon fills this much of the folder face. */
private const val CHOSEN_ICON = 0.62f

/** Cover mode's small folder mark at the bottom left (the badge keeps the top right). */
@Composable
private fun CoverMark(modifier: Modifier, iconSize: Dp, look: FolderLook, outline: androidx.compose.ui.graphics.Color) {
    val mark = iconSize * 0.34f
    Box(
        modifier.size(mark).testTag("folder-cover-mark")
            .background(RewindTheme.current.tokens.surface.copy(alpha = 0.92f), look.shape.toShape(mark, rememberMatchedFolderShape()))
            .border(1.dp, outline.copy(alpha = 0.9f), look.shape.toShape(mark, rememberMatchedFolderShape())),
        contentAlignment = Alignment.Center,
    ) { MarkDots(mark * 0.5f, outline) }
}

/** Four dots in a square: the folder mark's glyph. */
@Composable
private fun MarkDots(size: Dp, color: androidx.compose.ui.graphics.Color) {
    Column(Modifier.size(size), verticalArrangement = Arrangement.SpaceEvenly) {
        repeat(2) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                repeat(2) { Box(Modifier.size(size * 0.3f).background(color, RoundedCornerShape(50))) }
            }
        }
    }
}

@Composable
private fun FolderPreviewIcons(preview: FolderPreview, visible: List<AppEntry>, area: Dp, icons: IconLoader) {
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (preview) {
            FolderPreview.GRID_2 -> PreviewGrid(visible.take(4), 2, area * 0.42f, icons)
            FolderPreview.GRID_3 -> PreviewGrid(visible.take(9), 3, area * 0.28f, icons)
            FolderPreview.STACK -> {
                val shown = visible.take(3)
                val step = area * 0.12f
                // Drawn last-first, so the first app sits on top; the stack is centred on the folder.
                for (i in shown.indices.reversed()) {
                    val shift = step * (i - (shown.size - 1) / 2f)
                    Box(Modifier.offset(x = shift, y = shift).testTag("folder-preview-icon")) { AppImage(shown[i].key, area * 0.55f, icons) }
                }
            }
            FolderPreview.FIRST -> visible.firstOrNull()?.let {
                Box(Modifier.testTag("folder-preview-icon")) { AppImage(it.key, area * 0.7f, icons) }
            }
            FolderPreview.FAN -> PreviewFan(visible.take(5), area, icons)
            FolderPreview.LINE -> {
                val shown = visible.take(4)
                Row(horizontalArrangement = Arrangement.spacedBy(area * 0.03f), verticalAlignment = Alignment.CenterVertically) {
                    shown.forEach { Box(Modifier.testTag("folder-preview-icon")) { AppImage(it.key, area / 5.2f, icons) } }
                }
            }
            FolderPreview.RING -> {
                val shown = visible.take(6)
                val mini = area * 0.26f
                val radius = area * 0.3f
                shown.forEachIndexed { i, app ->
                    // One app sits in the middle; more go evenly round, the first at the top.
                    val a = if (shown.size == 1) 0.0 else -PI / 2 + 2 * PI * i / shown.size
                    val r = if (shown.size == 1) 0f else 1f
                    Box(Modifier.offset(x = radius * (r * cos(a)).toFloat(), y = radius * (r * sin(a)).toFloat()).testTag("folder-preview-icon")) {
                        AppImage(app.key, mini, icons)
                    }
                }
            }
            FolderPreview.CASCADE -> PreviewCascade(visible.take(3), area, icons)
        }
    }
}

/** Up to five icons spread in an arc like a hand of cards; the first app sits in the middle, on top. */
@Composable
private fun PreviewFan(apps: List<AppEntry>, area: Dp, icons: IconLoader) {
    if (apps.isEmpty()) return
    val mini = area * 0.36f
    val reach = area * 0.3f
    val n = apps.size
    // Slots left to right; app 0 takes the slot nearest the middle, later apps the next nearest, so any count is even.
    val order = (0 until n).sortedBy { abs(it - (n - 1) / 2f) }
    val slotOf = IntArray(n) { i -> order[i] }
    val spread = if (n == 1) 0f else FAN_DEGREES
    val drop = reach * (1 - cos(spread / 2 * PI / 180)).toFloat()
    for (i in (0 until n).reversed()) {
        val t = if (n == 1) 0f else slotOf[i] / (n - 1f) - 0.5f
        val deg = t * spread
        val rad = deg * PI / 180
        Box(
            Modifier
                .offset(x = reach * sin(rad).toFloat(), y = reach * (1 - cos(rad)).toFloat() - drop / 2)
                .graphicsLayer { rotationZ = deg }
                .testTag("folder-preview-icon"),
        ) { AppImage(apps[i].key, mini, icons) }
    }
}

/** Up to three icons on small windows stepping down-right, like overlapping windows; the first is on top. */
@Composable
private fun PreviewCascade(apps: List<AppEntry>, area: Dp, icons: IconLoader) {
    val card = area * 0.5f
    val step = area * 0.14f
    val bar = RewindTheme.current.tokens.accent
    val surface = RewindTheme.current.tokens.surface
    for (i in apps.indices.reversed()) {
        val shift = step * (i - (apps.size - 1) / 2f)
        Column(
            Modifier.offset(x = shift, y = shift).size(card)
                .background(surface.copy(alpha = 0.9f), RoundedCornerShape(card * 0.08f))
                .border(1.dp, bar.copy(alpha = 0.8f), RoundedCornerShape(card * 0.08f))
                .testTag("folder-preview-icon"),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(Modifier.fillMaxWidth().height(card * 0.14f).background(bar.copy(alpha = 0.8f), RoundedCornerShape(topStart = card * 0.08f, topEnd = card * 0.08f)))
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) { AppImage(apps[i].key, card * 0.66f, icons) }
        }
    }
}

/** The angle the Fan preview spreads across, edge icon to edge icon. */
private const val FAN_DEGREES = 60f

@Composable
private fun PreviewGrid(apps: List<AppEntry>, perRow: Int, mini: Dp, icons: IconLoader) {
    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally) {
        apps.chunked(perRow).forEach { row ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                row.forEach { Box(Modifier.testTag("folder-preview-icon")) { AppImage(it.key, mini, icons) } }
            }
        }
    }
}

/** A folder as the current [LocalFolderLook] draws it, for the Folders settings screen: 64 dp, labelled "Folder", not tappable. */
@Composable
fun FolderLookPreview(apps: List<AppEntry>, icons: IconLoader, modifier: Modifier = Modifier) {
    Column(modifier.testTag("folder-look-preview"), horizontalAlignment = Alignment.CenterHorizontally) {
        FolderFace(apps, 64.dp, icons)
        Text(
            stringResource(R.string.grid_folder_default_name),
            Modifier.padding(top = 4.dp),
            style = homeLabelStyle(color = RewindTheme.current.tokens.surfaceText, density = LocalDensity.current.density),
            fontFamily = RewindTheme.current.body,
        )
    }
}

/** One folder as its options draw it, for the Folder options sheet: 64 dp, its own label unless hidden, not tappable. */
@Composable
fun FolderOptionsPreview(folder: net.cybercoretech.rewind.model.FolderItem, apps: List<AppEntry>, icons: IconLoader, modifier: Modifier = Modifier) {
    val byKey = apps.associateBy { it.key }
    val visible = folder.apps.mapNotNull { byKey[it] }.inFolderOrder(folder.options.sortAz)
    Column(modifier.testTag("folder-options-preview"), horizontalAlignment = Alignment.CenterHorizontally) {
        FolderFace(visible, 64.dp, icons, folder.options)
        if (!folder.options.hideLabel) {
            Text(
                folder.title,
                Modifier.padding(top = 4.dp),
                style = homeLabelStyle(color = RewindTheme.current.tokens.surfaceText, density = LocalDensity.current.density),
                fontFamily = RewindTheme.current.body,
            )
        }
    }
}

/** Sets the window's background blur radius; tests provide a recorder, the app leaves it null for the activity window. */
/** Set on the page grid while it is blurred behind an open folder (tests read it; it changes nothing on screen). */
internal val GridBlurred = androidx.compose.ui.semantics.SemanticsPropertyKey<Boolean>("GridBlurred")
internal var androidx.compose.ui.semantics.SemanticsPropertyReceiver.gridBlurred by GridBlurred

internal val LocalWindowBlur = staticCompositionLocalOf<((Int) -> Unit)?> { null }

/** True when the folder look asks for blur and this Android can draw it (12+). */
@Composable
internal fun folderBlurOn(): Boolean = LocalFolderLook.current.blur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

@RequiresApi(Build.VERSION_CODES.S)
private fun windowBlur(context: Context): (Int) -> Unit {
    var c: Context? = context
    while (c is ContextWrapper && c !is Activity) c = c.baseContext
    val window = (c as? Activity)?.window
    return { radius -> window?.setBackgroundBlurRadius(radius) }
}

private const val WINDOW_BLUR_RADIUS = 48

/** How far past the folder panel a dragged app must go to leave the folder. */
private val DRAG_OUT_EXIT = 24.dp

/** A dragged app within this distance of a side edge leaves the folder at once (and starts the page flip). */
private val DRAG_OUT_EDGE = 32.dp

/**
 * The open folder: its [title] and its [apps] (the caller passes only the visible ones) over a scrim. A tap on an
 * app launches it with its bounds; Back or a tap on the scrim calls [onDismiss].
 */
@Composable
internal fun FolderSheet(
    title: String,
    apps: List<AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, Rect?) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    /** A long press on an app (it does not also launch it); the page offers moves and "Remove from folder". */
    onAppLongPress: (AppKey) -> Unit = {},
    /** Put the first app where the second one is (a move left, right, or a drag). */
    onMove: (AppKey, AppKey) -> Unit = { _, _ -> },
    /** TalkBack's "Remove from folder". */
    onRemove: (AppKey) -> Unit = {},
    /**
     * The dragged app left the panel (or reached a side edge) at the given window position: start the home screen's
     * drag with it. Returns false when there is none (outside the home screen, or the layout is locked).
     */
    onDragOut: (AppKey, Offset) -> Boolean = { _, _ -> false },
    /** The other pages an app can be moved to with TalkBack: (page id, 1-based page number). */
    otherPages: List<Pair<String, Int>> = emptyList(),
    onMoveToPage: (AppKey, String) -> Unit = { _, _ -> },
) {
    val moveToPageLabel = stringResource(R.string.grid_move_to_page)
    val homeDrag = LocalHomeDrag.current
    // Once an app is dragged out, the sheet hides but stays composed: its tile's gesture keeps feeding the drag.
    var handedOff by remember { mutableStateOf(false) }
    var panelBounds by remember { mutableStateOf(androidx.compose.ui.geometry.Rect.Zero) }
    val tileCoords = remember { HashMap<AppKey, LayoutCoordinates>() }
    val density = LocalDensity.current
    val exitPx = with(density) { DRAG_OUT_EXIT.toPx() }
    val edgePx = with(density) { DRAG_OUT_EDGE.toPx() }
    val moveLeft = stringResource(R.string.grid_menu_move_left)
    val moveRight = stringResource(R.string.grid_menu_move_right)
    val removeLabel = stringResource(R.string.grid_menu_remove_from_folder)
    val reduced = RewindTheme.current.reducedMotion
    val gridState = rememberLazyGridState()
    // The order on screen: the same as [apps] except while an app is being dragged, when the others make room.
    val order = remember(apps) { mutableStateListOf<AppEntry>().apply { addAll(apps) } }
    var dragKey by remember { mutableStateOf<AppKey?>(null) }
    var dragStart by remember { mutableStateOf(Offset.Zero) }
    var dragShift by remember { mutableStateOf(Offset.Zero) }
    BackHandler(enabled = !handedOff, onBack = onDismiss)
    val closeLabel = stringResource(R.string.grid_close_folder)
    val tokens = RewindTheme.current.tokens
    val fullScreen = LocalFolderLook.current.open == FolderOpen.FULL_SCREEN
    if (folderBlurOn() && !handedOff && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val setBlur = LocalWindowBlur.current ?: remember(context) { windowBlur(context) }
        DisposableEffect(setBlur) {
            setBlur(WINDOW_BLUR_RADIUS)
            onDispose { setBlur(0) }
        }
    }
    Box(
        modifier.fillMaxSize().consumeNestedScrollLeftovers()
            .then(if (handedOff) Modifier.alpha(0f).clearAndSetSemantics { testTag = "folder-handed-off" } else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.fillMaxSize().testTag("folder-scrim").background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(enabled = !handedOff, interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        val panel = if (fullScreen) Modifier.testTag("folder-sheet").fillMaxSize().statusBarsPadding().navigationBarsPadding()
        else Modifier.testTag("folder-sheet").padding(24.dp).fillMaxWidth()
        PackPanel(panel.onGloballyPositioned { panelBounds = it.boundsInRoot() }, title = title) {
            Column(Modifier.padding(16.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                PanelTitle(title, size = 16.sp)
                LazyVerticalGrid(
                    columns = if (fullScreen) GridCells.Fixed(4) else GridCells.Adaptive(88.dp),
                    state = gridState,
                    modifier = Modifier.padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    itemsIndexed(order, key = { _, it -> it.key.toString() }) { i, app ->
                        val dragged = dragKey == app.key
                        val actions = buildList {
                            if (i > 0) add(CustomAccessibilityAction(moveLeft) { onMove(app.key, order[i - 1].key); true })
                            if (i < order.lastIndex) add(CustomAccessibilityAction(moveRight) { onMove(app.key, order[i + 1].key); true })
                            add(CustomAccessibilityAction(removeLabel) { onRemove(app.key); true })
                            otherPages.forEach { (id, n) ->
                                add(CustomAccessibilityAction(moveToPageLabel.format(n)) { onMoveToPage(app.key, id); true })
                            }
                        }
                        AppIcon(
                            key = app.key, label = app.label, iconSize = 48.dp * net.cybercoretech.rewind.pages.LocalHomeScale.current.icon, showLabel = true, available = true,
                            icons = icons, onTap = { onLaunch(app.key, it) },
                            labelColor = tokens.surfaceText,
                            onPanel = true,
                            modifier = Modifier
                                .then(if (dragged || reduced) Modifier else Modifier.animateItem())
                                .zIndex(if (dragged) 1f else 0f)
                                // Outside the layer that shifts the dragged tile, so the finger is read in the slot's coordinates.
                                .onGloballyPositioned { tileCoords[app.key] = it }
                                .holdOrDrag(
                                    onHold = { onAppLongPress(app.key) },
                                    onDragStart = { dragKey = app.key; dragStart = it; dragShift = Offset.Zero },
                                    onDrag = { local ->
                                        val coords = tileCoords[app.key]?.takeIf { it.isAttached }
                                        val root = coords?.localToRoot(local)
                                        if (handedOff) {
                                            if (root != null) homeDrag?.move(root)
                                            return@holdOrDrag
                                        }
                                        if (root != null && coords != null) {
                                            val screenW = coords.findRootCoordinates().size.width
                                            val left = !panelBounds.inflate(exitPx).contains(root) ||
                                                root.x <= edgePx || root.x >= screenW - edgePx
                                            if (left && onDragOut(app.key, root)) {
                                                handedOff = true
                                                dragKey = null
                                                dragShift = Offset.Zero
                                                order.clear(); order.addAll(apps)
                                                return@holdOrDrag
                                            }
                                        }
                                        // local is in the tile's current slot; the slot moves as the others make room.
                                        dragShift = local - dragStart
                                        val slots = gridState.layoutInfo.visibleItemsInfo
                                        val mine = slots.firstOrNull { it.key == app.key.toString() } ?: return@holdOrDrag
                                        val finger = mine.offset.toOffset() + local
                                        val over = slots.firstOrNull {
                                            finger.x >= it.offset.x && finger.x < it.offset.x + it.size.width &&
                                                finger.y >= it.offset.y && finger.y < it.offset.y + it.size.height
                                        }
                                        val from = order.indexOfFirst { it.key == app.key }
                                        if (over != null && over.key != mine.key && from >= 0) order.add(over.index, order.removeAt(from))
                                    },
                                    onDrop = {
                                        if (handedOff) {
                                            homeDrag?.end()
                                            return@holdOrDrag
                                        }
                                        dragKey = null
                                        dragShift = Offset.Zero
                                        val at = order.indexOfFirst { it.key == app.key }
                                        val target = apps.getOrNull(at)?.key
                                        if (target != null && target != app.key) onMove(app.key, target)
                                        else { order.clear(); order.addAll(apps) }
                                    },
                                    onCancel = {
                                        if (handedOff) homeDrag?.cancel()
                                        dragKey = null
                                        dragShift = Offset.Zero
                                        order.clear(); order.addAll(apps)
                                    },
                                )
                                .graphicsLayer { if (dragged) { translationX = dragShift.x; translationY = dragShift.y } }
                                .size(width = 88.dp, height = 80.dp)
                                .semantics { role = Role.Button; contentDescription = app.label; customActions = actions },
                        )
                    }
                }
            }
        }
    }
}
