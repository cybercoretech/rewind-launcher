package net.cybercoretech.rewind.pages.drawer.modules

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Rect
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.util.Locale
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.ModulesConfig
import net.cybercoretech.rewind.model.ModulesEdit
import net.cybercoretech.rewind.modules.AppLine
import net.cybercoretech.rewind.modules.CategoryLine
import net.cybercoretech.rewind.modules.FolderLine
import net.cybercoretech.rewind.modules.ModuleLine
import net.cybercoretech.rewind.modules.modulesLines
import net.cybercoretech.rewind.pages.AppRow
import net.cybercoretech.rewind.pages.AppRowIconSize
import net.cybercoretech.rewind.pages.BadgeFrame
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.grid.edit.MenuAction
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.WATERMARK_ALPHA
import net.cybercoretech.rewind.theme.ui.badges.LocalBadges
import net.cybercoretech.rewind.theme.ui.badges.badgeState

private const val BADGE_CAP = 999L
private val INDENT = 24.dp
private val EDGE = 16.dp

/** What a long press (or TalkBack's actions) opens: the menu of a category, a sub-folder or a row. */
sealed interface ModulesMenu {
    data class Category(val id: String) : ModulesMenu
    data class Folder(val id: String) : ModulesMenu
    data class Row(val line: AppLine) : ModulesMenu
}

/** The tag of a Modules line, for tests. */
internal fun ModuleLine.modulesTag(): String = when (this) {
    is CategoryLine -> "modules-category-$id"
    is FolderLine -> "modules-folder-$id"
    is AppLine -> "modules-row-$id"
}

/**
 * The Modules drawer below its search field: the first-run question until [ModulesConfig.setUp], then the tree.
 * Tapping a category or sub-folder opens or closes it; tapping an app row launches it. A long press calls [onMenu];
 * [actions] gives the same menu's entries, which TalkBack offers as custom actions so nothing needs a long press.
 */
@Composable
internal fun ModulesBody(
    visible: List<AppEntry>,
    modules: ModulesConfig,
    query: String,
    icons: IconLoader,
    launch: (AppKey, Rect?) -> Unit,
    onEdit: (ModulesEdit) -> Unit,
    onMenu: (ModulesMenu) -> Unit,
    modifier: Modifier = Modifier,
    actions: (ModulesMenu) -> List<MenuAction> = { emptyList() },
) {
    if (!modules.setUp) {
        FirstRun(onChoose = { auto -> onEdit(ModulesEdit.SetUp(auto, visible)) }, modifier)
        return
    }
    var expanded by rememberSaveable { mutableStateOf(listOf<String>()) }
    var lastOpened by rememberSaveable { mutableStateOf<String?>(null) }
    val locale = Locale.getDefault()
    val lines = remember(modules, visible, expanded, query) { modulesLines(modules, visible, expanded.toSet(), query, locale) }
    val otherName = stringResource(R.string.modules_other)
    fun toggle(id: String) {
        if (id in expanded) {
            expanded = expanded - id
            if (lastOpened == id) lastOpened = null
        } else {
            expanded = expanded + id
            lastOpened = id
        }
    }
    val theme = RewindTheme.current
    val reduced = theme.reducedMotion
    // The faint letter of the category opened last, behind the list.
    val watermark = lastOpened?.let { id ->
        lines.firstOrNull { it.id == id }?.let { line ->
            when (line) {
                is CategoryLine -> if (line.isOther) otherName else line.name
                is FolderLine -> line.name
                is AppLine -> null
            }
        }
    }?.firstOrNull()?.uppercaseChar()
    Box(modifier.fillMaxSize()) {
        if (watermark != null && query.isBlank()) {
            Text(
                watermark.toString(),
                color = theme.tokens.accent.copy(alpha = WATERMARK_ALPHA), fontFamily = theme.display, fontSize = 220.sp,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = 8.dp).testTag("modules-watermark").clearAndSetSemantics { },
            )
        }
        LazyColumn(Modifier.fillMaxSize().testTag("modules-list")) {
            items(lines, key = { it.id }) { line ->
                val animated = if (reduced) Modifier else Modifier.animateItem()
                when (line) {
                    is CategoryLine -> NodeRow(
                        name = if (line.isOther) otherName else line.name, glyph = line.glyph, appKeys = line.appKeys,
                        expanded = line.expanded, folder = false, depth = 0,
                        actions = if (line.isOther) emptyList() else actions(ModulesMenu.Category(line.id)),
                        onToggle = { toggle(line.id) },
                        onLongPress = if (line.isOther) null else ({ onMenu(ModulesMenu.Category(line.id)) }),
                        modifier = animated.testTag(line.modulesTag()),
                    )
                    is FolderLine -> NodeRow(
                        name = line.name, glyph = line.glyph, appKeys = line.appKeys, expanded = line.expanded, folder = true,
                        depth = 1, actions = actions(ModulesMenu.Folder(line.id)), onToggle = { toggle(line.id) },
                        onLongPress = { onMenu(ModulesMenu.Folder(line.id)) },
                        modifier = animated.testTag(line.modulesTag()),
                    )
                    is AppLine -> LeafRow(line, icons, launch, actions(ModulesMenu.Row(line)), { onMenu(ModulesMenu.Row(line)) }, animated)
                }
            }
        }
    }
}

/** The thin tree line down the left of a child row, under its parent's tile. */
private fun Modifier.treeLine(depth: Int, color: androidx.compose.ui.graphics.Color): Modifier =
    if (depth == 0) this else drawBehind {
        for (level in 0 until depth) {
            val x = (EDGE + INDENT * level + AppRowIconSize / 2).toPx()
            drawLine(color, Offset(x, 0f), Offset(x, size.height), strokeWidth = 1.dp.toPx())
        }
    }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NodeRow(
    name: String,
    glyph: String?,
    appKeys: List<AppKey>,
    expanded: Boolean,
    folder: Boolean,
    depth: Int,
    actions: List<MenuAction>,
    onToggle: () -> Unit,
    onLongPress: (() -> Unit)?,
    modifier: Modifier,
) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val badges = LocalBadges.current
    val total = if (!expanded && badges.settings.enabled) appKeys.sumOf { badges.countOf(it).toLong() }.coerceAtMost(BADGE_CAP).toInt() else 0
    val description = pluralStringResource(
        if (folder) R.plurals.modules_folder_desc else R.plurals.modules_category_desc, appKeys.size, name, appKeys.size,
    )
    val openState = stringResource(if (expanded) R.string.modules_expanded else R.string.modules_collapsed)
    val state = if (total > 0) stringResource(R.string.modules_state_with_badge, openState, badgeState(total, badges.settings.content)) else openState
    val countText = pluralStringResource(R.plurals.modules_app_count, appKeys.size, appKeys.size)
    Row(
        modifier.fillMaxWidth().heightIn(min = 56.dp)
            .treeLine(depth, tokens.accent.copy(alpha = 0.6f))
            .combinedClickable(onLongClick = onLongPress, onClick = onToggle)
            .clearAndSetSemantics {
                contentDescription = description
                stateDescription = state
                role = Role.Button
                if (!folder) heading()
                onClick { onToggle(); true }
                if (onLongPress != null) onLongClick { onLongPress(); true }
                if (actions.isNotEmpty()) customActions = actions.map { a -> CustomAccessibilityAction(a.label) { a.onClick(); true } }
            }
            .padding(start = EDGE + INDENT * depth, end = EDGE, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BadgeFrame(total, AppRowIconSize) { GlyphTile(name, glyph, AppRowIconSize) }
        Spacer(Modifier.width(16.dp))
        // Name and count share the middle; the chevron always sits at the row's end, so chevrons line up.
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Text(
                name, color = tokens.surfaceText, fontFamily = theme.body, fontSize = 18.sp, maxLines = 1,
                overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false),
            )
            Spacer(Modifier.width(10.dp))
            Text(countText, color = tokens.surfaceText.copy(alpha = 0.75f), fontFamily = theme.body, fontSize = 14.sp, maxLines = 1)
        }
        Spacer(Modifier.width(8.dp))
        Text(
            "›", color = tokens.accent, fontFamily = theme.body, fontSize = 22.sp,
            modifier = Modifier.rotate(if (expanded) 90f else 0f),
        )
    }
}

/** A category's tile: a dark tile with a glowing accent outline, holding its glyph or the first letter of its name. */
@Composable
internal fun GlyphTile(name: String, glyph: String?, size: Dp) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val shape = RoundedCornerShape(size * 0.22f)
    val context = LocalContext.current
    val glyphId = remember(glyph) { glyph?.let { glyphResource(context, it) } ?: 0 }
    Box(
        Modifier.size(size).background(tokens.background.copy(alpha = 0.85f), shape).border(1.dp, tokens.accent, shape),
        contentAlignment = Alignment.Center,
    ) {
        if (glyphId != 0) {
            Icon(painterResource(glyphId), contentDescription = null, tint = tokens.accent, modifier = Modifier.size(size * 0.6f))
        } else {
            Text(name.firstOrNull()?.uppercase() ?: "", color = tokens.accent, fontFamily = theme.display, fontSize = 18.sp)
        }
    }
}

/** `rw_glyph_<name>` by name, as the icon loader does (glyphs are kept from shrinking by `rewind_keep.xml`); 0 if absent. */
@SuppressLint("DiscouragedApi")
private fun glyphResource(context: Context, name: String): Int =
    context.resources.getIdentifier("rw_glyph_$name", "drawable", context.packageName)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LeafRow(
    line: AppLine,
    icons: IconLoader,
    launch: (AppKey, Rect?) -> Unit,
    actions: List<MenuAction>,
    onLongPress: () -> Unit,
    modifier: Modifier,
) {
    val coords = remember { arrayOfNulls<LayoutCoordinates>(1) }
    val tap = {
        val b = coords[0]?.takeIf { it.isAttached }?.boundsInWindow()
        launch(line.key, b?.let { Rect(it.left.toInt(), it.top.toInt(), it.right.toInt(), it.bottom.toInt()) })
    }
    AppRow(
        line.key, line.label, icons,
        modifier = modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(line.modulesTag())
            .treeLine(line.depth, RewindTheme.current.tokens.accent.copy(alpha = 0.6f))
            .onGloballyPositioned { coords[0] = it }
            .semantics {
                role = Role.Button
                if (actions.isNotEmpty()) customActions = actions.map { a -> CustomAccessibilityAction(a.label) { a.onClick(); true } }
            }
            .combinedClickable(onLongClick = onLongPress, onClick = tap)
            .padding(start = EDGE + INDENT * line.depth, end = EDGE, top = 4.dp, bottom = 4.dp),
    )
}

@Composable
internal fun FirstRun(onChoose: (autoSort: Boolean) -> Unit, modifier: Modifier) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    Column(modifier.fillMaxWidth().padding(24.dp).testTag("modules-first-run")) {
        Text(
            stringResource(R.string.modules_first_title), color = tokens.surfaceText, fontFamily = theme.display, fontSize = 22.sp,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.size(20.dp))
        Choice(R.string.modules_first_sort, R.string.modules_first_sort_hint, "modules-first-sort") { onChoose(true) }
        Spacer(Modifier.size(12.dp))
        Choice(R.string.modules_first_empty, R.string.modules_first_empty_hint, "modules-first-empty") { onChoose(false) }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Choice(title: Int, hint: Int, tag: String, onClick: () -> Unit) {
    val theme = RewindTheme.current
    val tokens = theme.tokens
    val shape = RoundedCornerShape(12.dp)
    Column(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).border(1.dp, tokens.accent, shape)
            .combinedClickable(onClick = onClick).semantics(mergeDescendants = true) { role = Role.Button }
            .testTag(tag).padding(16.dp),
    ) {
        Text(stringResource(title), color = tokens.surfaceText, fontFamily = theme.body, fontSize = 18.sp)
        Spacer(Modifier.size(4.dp))
        Text(stringResource(hint), color = tokens.surfaceText.copy(alpha = 0.75f), fontFamily = theme.body, fontSize = 14.sp)
    }
}
