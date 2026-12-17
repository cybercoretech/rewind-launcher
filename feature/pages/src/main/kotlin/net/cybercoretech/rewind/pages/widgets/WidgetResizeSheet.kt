package net.cybercoretech.rewind.pages.widgets

import androidx.compose.foundation.layout.heightIn
import net.cybercoretech.rewind.theme.ui.comfortTarget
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme

/** Half-cells per step: one whole cell. */
private const val STEP = 2

/**
 * Resizes a widget one cell at a time. [width] null hides the width row (strip widgets are always full width).
 * Sizes are in half-cells; [allowed] says whether a size can be taken (inside the grid, overlapping nothing, at least
 * one cell). Done reports the chosen size through [onDone]; Back or the scrim close without a change.
 */
@Composable
fun WidgetResizeSheet(
    width: Int?,
    height: Int,
    allowed: (w: Int?, h: Int) -> Boolean,
    onDone: (w: Int?, h: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    BackHandler(onBack = onDismiss)
    var w by rememberSaveable { mutableIntStateOf(width ?: 0) }
    var h by rememberSaveable { mutableIntStateOf(height) }
    val wOrNull = if (width == null) null else w
    val tokens = RewindTheme.current.tokens
    val title = stringResource(R.string.widget_menu_resize)
    Box(Modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.Center) {
        Box(
            Modifier.fillMaxSize().background(tokens.background.copy(alpha = 0.55f))
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("widget-resize").padding(24.dp).fillMaxWidth(), title = title) {
            Column(Modifier.padding(16.dp)) {
                PanelTitle(title)
                if (width != null) {
                    Stepper(
                        stringResource(R.string.widget_resize_width), w / STEP, "resize-width",
                        canLess = allowed(w - STEP, h), canMore = allowed(w + STEP, h),
                        onLess = { w -= STEP }, onMore = { w += STEP },
                    )
                }
                Stepper(
                    stringResource(R.string.widget_resize_height), h / STEP, "resize-height",
                    canLess = allowed(wOrNull, h - STEP), canMore = allowed(wOrNull, h + STEP),
                    onLess = { h -= STEP }, onMore = { h += STEP },
                )
                Text(
                    stringResource(R.string.widget_resize_done),
                    color = tokens.accent, fontSize = 16.sp,
                    modifier = Modifier.align(Alignment.End).heightIn(min = comfortTarget).testTag("resize-done")
                        .clickable { onDone(wOrNull, h) }.semantics { role = Role.Button }
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                )
            }
        }
    }
}

@Composable
private fun Stepper(label: String, cells: Int, tag: String, canLess: Boolean, canMore: Boolean, onLess: () -> Unit, onMore: () -> Unit) {
    val tokens = RewindTheme.current.tokens
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        Text("$label: $cells", color = tokens.surfaceText, fontSize = 16.sp)
        Row {
            StepButton("−", stringResource(R.string.widget_resize_less, label), "$tag-minus", canLess, onLess)
            StepButton("+", stringResource(R.string.widget_resize_more, label), "$tag-plus", canMore, onMore)
        }
    }
}

@Composable
private fun StepButton(text: String, description: String, tag: String, enabled: Boolean, onClick: () -> Unit) {
    val tokens = RewindTheme.current.tokens
    Box(
        Modifier.size(comfortTarget).testTag(tag)
            .clickable(enabled = enabled, onClick = onClick)
            .semantics {
                role = Role.Button
                contentDescription = description
                if (!enabled) disabled()
            },
        contentAlignment = Alignment.Center,
    ) { Text(text, color = if (enabled) tokens.accent else tokens.surfaceText.copy(alpha = 0.35f), fontSize = 22.sp) }
}
