package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.FolderIcon
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.ICON_OWN
import net.cybercoretech.rewind.model.ICON_RETRO80
import net.cybercoretech.rewind.model.ICON_RETRO90
import net.cybercoretech.rewind.model.ICON_REWIND
import net.cybercoretech.rewind.model.IconOverride
import net.cybercoretech.rewind.model.REWIND_GLYPHS
import net.cybercoretech.rewind.model.REWIND_GLYPH_GROUPS
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val FI_PREVIEW = 72.dp
private val FI_CELL = 52.dp

/**
 * A folder's menu → Change icon: one of Rewind's glyphs or an icon from an installed pack, drawn instead of the
 * folder's previews. Like [ChangeIconSheet] without the app's own icon. Stateless: a pick goes to [onPick] at once,
 * [onReset] takes the chosen icon away, [onClose] (or Back) leaves.
 */
@Composable
fun FolderIconSheet(
    folder: FolderItem,
    packs: List<IconPack>,
    iconNames: (String) -> List<String>,
    icons: IconLoader,
    onPick: (FolderIcon) -> Unit,
    onReset: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    val current = folder.options.icon
    var source by rememberSaveable { mutableStateOf(current?.source?.takeIf { s -> packs.any { it.packageName == s } } ?: ICON_REWIND) }
    var query by rememberSaveable { mutableStateOf("") }
    val loaded by produceState<Pair<String, List<String>>?>(null, source) {
        value = if (source == ICON_REWIND) source to REWIND_GLYPHS
        else withContext(Dispatchers.IO) { source to runCatching { iconNames(source) }.getOrDefault(emptyList()) }
    }
    val ready = loaded?.takeIf { it.first == source }
    val shown = remember(ready, query) { ready?.second.orEmpty().filter { it.matches(query) } }

    Column(
        modifier.fillMaxSize().testTag("folder-icon-sheet").background(tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding().padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.folder_icon_title),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("folder-icon-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        Row(
            Modifier.fillMaxWidth().padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(Modifier.size(FI_PREVIEW), contentAlignment = Alignment.Center) { current?.let { ChosenImage(it, FI_PREVIEW, icons) } }
            Column(Modifier.weight(1f)) {
                Text(folder.title, color = text, fontSize = 18.sp)
                if (current != null) {
                    Text(
                        stringResource(R.string.change_icon_reset),
                        Modifier.testTag("fi-reset").heightIn(min = comfortTarget)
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
            item { SourceChip(stringResource(R.string.icons_rewind), "fi-source-rewind", source == ICON_REWIND) { source = ICON_REWIND } }
            items(packs.size) { i ->
                val pack = packs[i]
                SourceChip(pack.label, "fi-source-${pack.packageName}", source == pack.packageName) { source = pack.packageName }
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
                modifier = Modifier.fillMaxWidth().testTag("fi-search").semantics { contentDescription = searchLabel },
            )
        }
        if (ready != null && shown.isEmpty()) {
            Text(stringResource(R.string.change_icon_none), Modifier.padding(16.dp), color = text.copy(alpha = 0.7f), fontSize = 16.sp)
        }
        LazyVerticalGrid(
            columns = GridCells.Adaptive(FI_CELL + 16.dp),
            modifier = Modifier.weight(1f).fillMaxWidth().testTag("fi-grid"),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 12.dp),
        ) {
            if (source == ICON_REWIND && query.isBlank()) {
                for (group in REWIND_GLYPH_GROUPS) {
                    val inGroup = group.glyphs.filter { it in shown }
                    if (inGroup.isEmpty()) continue
                    item(key = "group-${group.id}", span = { GridItemSpan(maxLineSpan) }) {
                        Text(stringResource(glyphGroupLabel(group.id)), Modifier.padding(4.dp), color = text, fontSize = 14.sp)
                    }
                    items(inGroup, key = { it }) { name -> FolderIconCell(FolderIcon(source, name), current, icons, onPick) }
                }
            } else {
                items(shown, key = { it }) { name -> FolderIconCell(FolderIcon(source, name), current, icons, onPick) }
            }
        }
    }
}

@Composable
private fun FolderIconCell(icon: FolderIcon, current: FolderIcon?, icons: IconLoader, onPick: (FolderIcon) -> Unit) {
    val tokens = RewindTheme.current.tokens
    val label = icon.name.replace('_', ' ')
    Box(
        Modifier.padding(4.dp).testTag("fi-icon-${icon.name}")
            .border(2.dp, if (icon == current) tokens.accent else tokens.surface, RoundedCornerShape(12.dp))
            .clickable(onClickLabel = label, role = Role.Button) { onPick(icon) }
            .semantics { contentDescription = label }
            .padding(6.dp)
            .size(FI_CELL),
        contentAlignment = Alignment.Center,
    ) { ChosenImage(icon, FI_CELL, icons) }
}

/** [icon] drawn by [icons] off the main thread; nothing while it loads or when it's missing. */
@Composable
private fun ChosenImage(icon: FolderIcon, size: Dp, icons: IconLoader) {
    val px = with(LocalDensity.current) { size.roundToPx() }
    val generation by icons.generation.collectAsState()
    val bitmap by produceState<ImageBitmap?>(null, icon, px, generation) {
        value = withContext(Dispatchers.Default) { icons.folderIcon(icon, px) }
    }
    bitmap?.let { Image(it, contentDescription = null, modifier = Modifier.size(size)) }
}
