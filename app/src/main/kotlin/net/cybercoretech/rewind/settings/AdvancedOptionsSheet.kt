package net.cybercoretech.rewind.settings

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Switch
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
import net.cybercoretech.rewind.model.GestureAction
import net.cybercoretech.rewind.model.IconScale
import net.cybercoretech.rewind.model.LabelScale
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.drawerReachable
import net.cybercoretech.rewind.theme.ui.RewindTheme

private val SWIPE_UP = listOf(GestureAction.DRAWER, GestureAction.SEARCH, GestureAction.NOTIFICATIONS, GestureAction.NOTHING)
private val SWIPE_DOWN = listOf(GestureAction.SEARCH, GestureAction.NOTIFICATIONS, GestureAction.DRAWER, GestureAction.NOTHING)

/**
 * This page (or Settings) → Advanced options: home-wide layout lock, icon and label size, infinite scroll, hidden
 * apps and swipe actions. Every change goes to [onApply] at once; [onHiddenApps] opens the hidden apps picker.
 */
@Composable
fun AdvancedOptionsSheet(
    config: RewindConfig,
    onApply: ((RewindConfig) -> RewindConfig) -> Unit,
    onHiddenApps: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onClose)
    val tokens = RewindTheme.current.tokens
    val text = tokens.surfaceText
    Column(
        modifier.fillMaxSize().testTag("advanced-options").background(tokens.surface)
            .pointerInput(Unit) { detectTapGestures { } }
            .statusBarsPadding().navigationBarsPadding()
            .verticalScroll(rememberScrollState()).padding(vertical = 8.dp),
    ) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.advanced_title),
                Modifier.weight(1f).semantics { heading() },
                color = text, fontFamily = RewindTheme.current.display, fontWeight = FontWeight.SemiBold, fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("advanced-close").heightIn(min = 48.dp)
                    .clickable(role = Role.Button, onClick = onClose).padding(horizontal = 8.dp, vertical = 12.dp),
                color = text, fontSize = 16.sp,
            )
        }
        HintSwitch(R.string.advanced_lock, R.string.advanced_lock_hint, "adv-lock", config.layoutLocked) { on -> onApply { it.copy(layoutLocked = on) } }

        Section(R.string.advanced_icon_size)
        ChipRow {
            IconScale.entries.forEach { s ->
                SourceChip(s.name, "adv-icon-${s.name}", config.iconScale == s) { onApply { it.copy(iconScale = s) } }
            }
        }
        Section(R.string.advanced_label_size)
        ChipRow {
            LabelScale.entries.forEach { s ->
                SourceChip(s.name, "adv-label-${s.name}", config.labelScale == s) { onApply { it.copy(labelScale = s) } }
            }
        }
        SizePreview(config.iconScale.factor, config.labelScale.factor)

        HintSwitch(R.string.advanced_infinite, R.string.advanced_infinite_hint, "adv-infinite", config.infiniteScroll) { on -> onApply { it.copy(infiniteScroll = on) } }

        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("adv-hidden")
                .clickable(role = Role.Button, onClick = onHiddenApps).padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.advanced_hidden, config.hiddenApps.size), Modifier.weight(1f), color = text, fontSize = 16.sp)
            Text("›", color = text, fontSize = 20.sp)
        }

        Section(R.string.advanced_gestures)
        Text(stringResource(R.string.advanced_swipe_up), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
        Column(Modifier.selectableGroup()) {
            SWIPE_UP.forEach { a -> Choice(gestureLabel(a), "adv-swipe-up-${a.name}", config.swipeUp == a) { onApply { it.copy(swipeUp = a) } } }
        }
        Text(stringResource(R.string.advanced_swipe_down), Modifier.padding(horizontal = 16.dp, vertical = 4.dp), color = text.copy(alpha = 0.8f), fontSize = 14.sp)
        Column(Modifier.selectableGroup()) {
            SWIPE_DOWN.forEach { a -> Choice(gestureLabel(a), "adv-swipe-down-${a.name}", config.swipeDown == a) { onApply { it.copy(swipeDown = a) } } }
        }
        if (!config.drawerReachable) {
            Text(stringResource(R.string.advanced_no_drawer_hint), Modifier.padding(16.dp), color = tokens.accent, fontSize = 14.sp)
        }
    }
}

private fun gestureLabel(a: GestureAction): Int = when (a) {
    GestureAction.DRAWER -> R.string.gesture_drawer
    GestureAction.SEARCH -> R.string.gesture_search
    GestureAction.NOTIFICATIONS -> R.string.gesture_notifications
    GestureAction.NOTHING -> R.string.gesture_nothing
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).selectableGroup(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun HintSwitch(label: Int, hint: Int, tag: String, checked: Boolean, onChange: (Boolean) -> Unit) {
    val text = RewindTheme.current.tokens.surfaceText
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 8.dp).testTag(tag)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(stringResource(label), color = text, fontSize = 16.sp)
            Text(stringResource(hint), color = text.copy(alpha = 0.75f), fontSize = 14.sp)
        }
        // The row is the control; the switch only shows its state.
        Switch(checked = checked, onCheckedChange = null)
    }
}

/** Three icon-sized tiles with labels at the chosen sizes. */
@Composable
private fun SizePreview(icon: Float, label: Float) {
    val tokens = RewindTheme.current.tokens
    Row(
        Modifier.fillMaxWidth().padding(16.dp).testTag("adv-preview"),
        horizontalArrangement = Arrangement.SpaceEvenly,
        verticalAlignment = Alignment.Bottom,
    ) {
        listOf(R.string.advanced_preview_a, R.string.advanced_preview_b, R.string.advanced_preview_c).forEach { name ->
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size((48 * icon).dp).background(tokens.accent.copy(alpha = 0.35f), RoundedCornerShape(12.dp)))
                Text(stringResource(name), Modifier.padding(top = 4.dp), color = tokens.surfaceText, fontSize = (12 * label).sp)
            }
        }
    }
}
