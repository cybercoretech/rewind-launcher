package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.ICON_OWN
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.ICON_RETRO80
import net.cybercoretech.rewind.model.ICON_RETRO90
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.model.REWIND_GLYPHS
import net.cybercoretech.rewind.model.REWIND_GLYPH_GROUPS
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val PREVIEW = 72.dp

/** Sources whose icons are the 20 glyph kinds, listed without reading anything. */
private val GLYPH_SOURCES = setOf(ICON_REWIND, ICON_RETRO80, ICON_RETRO90)
private val CELL = 52.dp

/**
 * Long-press an app → Change icon: the app's own icon, one of Rewind's glyphs or an icon from an installed pack, with a
 * live preview on top. A pack's icons ([iconNames]) are searched by name, its own match for the app ([suggested])
 * first. Stateless: a pick goes to [onPick] at once, [onReset] takes a custom icon away, [onClose] (or Back) leaves.
 */
@Composable
fun ChangeIconSheet(
    app: AppEntry,
    current: IconOverride?,
    packs: List<IconPack>,
    iconNames: (String) -> List<String>,
    suggested: (String) -> String?,
    icons: IconLoader,
    onPick: (IconOverride) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    var source by rememberSaveable {
        mutableStateOf(current?.source?.takeIf { s -> s in GLYPH_SOURCES || packs.any { it.packageName == s } } ?: ICON_REWIND)
    }
    var query by rememberSaveable { mutableStateOf("") }
    // A pack's list is read off the main thread (a pack can hold thousands); the result carries its source, so a stale
    // list never shows under another source.
    val loaded by produceState<Triple<String, List<String>, String?>?>(null, source) {
        value = if (source in GLYPH_SOURCES) Triple(source, REWIND_GLYPHS, null) else withContext(Dispatchers.IO) {
            val all = runCatching { iconNames(source) }.getOrDefault(emptyList())
            Triple(source, all, runCatching { suggested(source) }.getOrNull()?.takeIf { it in all })
        }
    }
    val ready = loaded?.takeIf { it.first == source }
    val names = ready?.second.orEmpty()
    val suggestion = ready?.third
    val shown = remember(names, query, suggestion) { names.filter { it != suggestion && it.matches(query) } }
    val showSuggestion = suggestion != null && suggestion.matches(query)

    Column(
        modifier.fillMaxSize().testTag("change-icon").background(tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.change_icon_title),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("change-icon-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp).testTag("change-icon-preview"),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            AppImage(app.key, PREVIEW, current?.let(icons::withOverride) ?: icons)
            Column(Modifier.weight(1f)) {
                Text(app.label, color = text, fontSize = 18.sp)
                if (current != null) {
                    Text(
                        stringResource(R.string.change_icon_reset),
                        Modifier.testTag("ci-reset").heightIn(min = comfortTarget)
                            .clickable(role = Role.Button, onClick = onReset).padding(vertical = 12.dp),
                        color = tokens.accent, fontSize = 16.sp,
                    )
                }
            }
        }
        LazyRow(
            Modifier.fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            item { SourceChip(stringResource(R.string.change_icon_own), "ci-source-own", current?.source == ICON_OWN) { onPick(IconOverride(app.key, ICON_OWN)) } }
            item { SourceChip(stringResource(R.string.icons_rewind), "ci-source-rewind", source == ICON_REWIND) { source = ICON_REWIND } }
            item { SourceChip(stringResource(R.string.icons_retro80), "ci-source-retro80", source == ICON_RETRO80) { source = ICON_RETRO80 } }
            item { SourceChip(stringResource(R.string.icons_retro90), "ci-source-retro90", source == ICON_RETRO90) { source = ICON_RETRO90 } }
            items(packs.size) { i ->
                val pack = packs[i]
                SourceChip(pack.label, "ci-source-${pack.packageName}", source == pack.packageName) { source = pack.packageName }
            }
        }
        val searchLabel = stringResource(R.string.change_icon_search)
        Box(
            Modifier.fillMaxWidth().padding(16.dp).heightIn(min = comfortTarget)
                .border(1.dp, text.copy(alpha = 0.3f), RoundedCornerShape(12.dp)).padding(horizontal = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (query.isEmpty()) Text(searchLabel, color = text.copy(alpha = 0.5f), fontSize = 16.sp)
            BasicTextField(
                value = query,
                onValueChange = { query = it },
                singleLine = true,
                textStyle = TextStyle(color = text, fontSize = 16.sp),
                cursorBrush = SolidColor(text),
                modifier = Modifier.fillMaxWidth().testTag("ci-search").semantics { contentDescription = searchLabel },
            )
        }
        if (ready != null && !showSuggestion && shown.isEmpty()) {
            Text(stringResource(R.string.change_icon_none), Modifier.padding(16.dp), color = text.copy(alpha = 0.7f), fontSize = 16.sp)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(CELL + 16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("ci-grid"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
        ) {
            if (showSuggestion) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text(stringResource(R.string.change_icon_suggested), Modifier.padding(4.dp).testTag("ci-suggested"), color = text, fontSize = 14.sp)
                }
                item { IconCell(app, IconOverride(app.key, source, suggestion!!), current, icons, onPick) }
                item(span = { GridItemSpan(maxLineSpan) }) { Box(Modifier.heightIn(min = 8.dp)) }
            }
            if (source in GLYPH_SOURCES && query.isBlank()) {
                // Rewind's glyphs by group: a heading, then its glyphs; empty groups are skipped.
                for (group in REWIND_GLYPH_GROUPS) {
                    val inGroup = group.glyphs.filter { it in shown }
                    if (inGroup.isEmpty()) continue
                    item(key = "group-${group.id}", span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(glyphGroupLabel(group.id)), Modifier.padding(4.dp).testTag("ci-group-${group.id}"), color = text, fontSize = 14.sp)
                    }
                    items(inGroup, key = { it }) { name -> IconCell(app, IconOverride(app.key, source, name), current, icons, onPick) }
                }
            } else {
                items(shown, key = { it }) { name -> IconCell(app, IconOverride(app.key, source, name), current, icons, onPick) }
            }
        }
    }
}

/** A search match: [query]'s words all appear in the name, underscores read as spaces, case ignored. */
internal fun String.matches(query: String): Boolean {
    val name = replace('_', ' ')
    return query.trim().split(' ').filter { it.isNotEmpty() }.all { name.contains(it, ignoreCase = true) }
}

@Composable
internal fun SourceChip(label: String, tag: String, selected: Boolean, onClick: () -> Unit) {
    val tokens = RewindTheme.current.tokens
    Text(
        label,
        Modifier.testTag(tag).heightIn(min = comfortTarget)
            .background(if (selected) tokens.accent.copy(alpha = 0.25f) else tokens.surface, RoundedCornerShape(24.dp))
            .border(1.dp, tokens.surfaceText.copy(alpha = if (selected) 0.8f else 0.3f), RoundedCornerShape(24.dp))
            .clickable(role = Role.Tab, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        color = tokens.surfaceText, fontSize = 15.sp,
    )
}

@Composable
private fun IconCell(app: AppEntry, o: IconOverride, current: IconOverride?, icons: IconLoader, onPick: (IconOverride) -> Unit) {
    val tokens = RewindTheme.current.tokens
    val label = o.name.replace('_', ' ')
    Box(
        Modifier.padding(4.dp).testTag("ci-icon-${o.name}")
            .border(2.dp, if (o == current) tokens.accent else tokens.surface, RoundedCornerShape(12.dp))
            .clickable(onClickLabel = label, role = Role.Button) { onPick(o) }
            .semantics { contentDescription = label }
            .padding(6.dp),
        contentAlignment = Alignment.Center,
    ) {
        AppImage(app.key, CELL, remember(o) { icons.withOverride(o) })
    }
}

/** The picker heading for a glyph group id from [REWIND_GLYPH_GROUPS]. */
internal fun glyphGroupLabel(id: String): Int = when (id) {
    "people" -> R.string.glyph_group_people
    "office" -> R.string.glyph_group_office
    "ai" -> R.string.glyph_group_ai
    "safety" -> R.string.glyph_group_safety
    "dev" -> R.string.glyph_group_dev
    "automation" -> R.string.glyph_group_automation
    "media" -> R.string.glyph_group_media
    "money" -> R.string.glyph_group_money
    "tools" -> R.string.glyph_group_tools
    "creative" -> R.string.glyph_group_creative
    else -> R.string.glyph_group_life
}
