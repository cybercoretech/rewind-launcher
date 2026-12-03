package net.cybercoretech.rewind.settings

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
import net.cybercoretech.rewind.theme.ui.RewindTheme

/**
 * The icon chooser: "Rewind", "System", then each installed icon pack by label. Stateless: [onPick] reports the
 * choice, [onClose] (or Back) leaves.
 */
@Composable
fun IconChooser(
    installed: List<IconPack>,
    choice: IconChoice,
    onPick: (IconChoice) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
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
                Modifier.testTag("icons-close").heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        IconRow(stringResource(R.string.icons_rewind), "icons-rewind", choice == IconChoice.Rewind) { onPick(IconChoice.Rewind) }
        IconRow(stringResource(R.string.icons_system), "icons-system", choice == IconChoice.System) { onPick(IconChoice.System) }
        for (pack in installed) {
            IconRow(pack.label, "icons-pack-${pack.packageName}", (choice as? IconChoice.External)?.packageName == pack.packageName) {
                onPick(IconChoice.External(pack.packageName))
            }
        }
    }
}

@Composable
private fun IconRow(label: String, tag: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 48.dp).testTag(tag)
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, color = RewindTheme.current.tokens.surfaceText, fontSize = 16.sp)
    }
}
