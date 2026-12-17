package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.apps.icons.IconPack
import net.cybercoretech.rewind.model.IconChoice
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.model.FolderItem
import net.cybercoretech.rewind.model.AppItem
import net.cybercoretech.rewind.model.GridContent
import net.cybercoretech.rewind.model.ListContent
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import androidx.compose.foundation.layout.Box
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * The icon chooser: "Rewind", "System", then each installed icon pack by label, each with [previewApps] drawn in that
 * option underneath (through [IconLoader.preview], so nothing switches until a row is picked). Stateless: [onPick]
 * reports the choice, [onClose] (or Back) leaves.
 */
@Composable
fun IconChooser(
    installed: List<IconPack>,
    choice: IconChoice,
    onPick: (IconChoice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    previewApps: List<AppKey> = emptyList(),
    icons: IconLoader = IconLoader.None,
) {
    BackHandler(onBack = onClose)
    androidx.compose.runtime.DisposableEffect(icons) { onDispose { icons.endPreviews() } }
    @Composable
    fun row(label: String, tag: String, option: IconChoice) =
        IconRow(label, tag, choice == option, previewApps, icons.preview(option)) { onPick(option) }
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        modifier.fillMaxSize().testTag("icon-chooser").background(RewindTheme.current.tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.settings_icons),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("icons-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        row(stringResource(R.string.icons_rewind), "icons-rewind", IconChoice.Rewind)
        row(stringResource(R.string.icons_retro80), "icons-retro80", IconChoice.Retro80)
        row(stringResource(R.string.icons_retro90), "icons-retro90", IconChoice.Retro90)
        row(stringResource(R.string.icons_system), "icons-system", IconChoice.System)
        for (pack in installed) row(pack.label, "icons-pack-${pack.packageName}", IconChoice.External(pack.packageName))
    }
}

@Composable
private fun IconRow(label: String, tag: String, selected: Boolean, apps: List<AppKey>, icons: IconLoader, onSelect: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp, vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RadioButton(selected = selected, onClick = null)
            Text(label, color = RewindTheme.current.tokens.surfaceText, fontSize = 16.sp)
        }
        if (apps.isNotEmpty()) {
            // The same apps in every row, drawn the way this option would draw them on the home screen.
            Row(
                Modifier.padding(start = 52.dp, top = 6.dp, bottom = 4.dp).testTag("$tag-preview"),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                apps.forEach { key -> Box(Modifier.testTag("icon-preview")) { AppImage(key, PREVIEW_ICON, icons) } }
            }
        }
    }
}

private val PREVIEW_ICON = 40.dp

/** The apps the chooser previews: the dock, then the home page (List favourites; Grid apps, then folder apps), visible only, no repeats. */
internal fun previewApps(config: RewindConfig, visible: Set<AppKey>, max: Int = 5): List<AppKey> {
    val home = config.pages.firstOrNull { it.id == config.homePageId }?.content
    val fromHome = when (home) {
        is ListContent -> home.favourites
        is GridContent -> home.items.filterIsInstance<AppItem>().map { it.key } + home.items.filterIsInstance<FolderItem>().flatMap { it.apps }
        else -> emptyList()
    }
    return (config.dock + fromHome).filter { it in visible }.distinct().take(max)
}
