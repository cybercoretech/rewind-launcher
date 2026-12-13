package net.cybercoretech.rewind.widgets

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.widgets.retro.RetroWidgetView
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.widgets.host.ProviderEntry
import net.cybercoretech.rewind.widgets.host.cells

/** The tag of the picker row for [entry], for tests: `widget-pick-<flattened short provider>`. */
internal fun ProviderEntry.pickTag(): String = "widget-pick-${provider.flattenToShortString()}"

/** The tag of the picker row for Rewind's own [kind], for tests: `widget-pick-rewind:<kind>`. */
internal fun RetroWidget.pickTag(): String = "widget-pick-rewind:$id"

/** A Rewind widget's preview size: its shape, at most 96 x 56 dp. */
private fun RetroWidget.previewSize(): DpSize = when (this) {
    RetroWidget.FLIP_CLOCK -> DpSize(96.dp, 52.dp)
    RetroWidget.LCD_CLOCK -> DpSize(96.dp, 36.dp)
    RetroWidget.ANALOG_CLOCK -> DpSize(56.dp, 56.dp)
    RetroWidget.BATTERY -> DpSize(84.dp, 40.dp)
    RetroWidget.CASSETTE -> DpSize(96.dp, 56.dp)
    RetroWidget.PAGER -> DpSize(96.dp, 40.dp)
}

/** A Rewind widget's name in the picker. */
@Composable
private fun RetroWidget.label(): String = stringResource(
    when (this) {
        RetroWidget.FLIP_CLOCK -> net.cybercoretech.rewind.pages.R.string.retro_flip_clock
        RetroWidget.LCD_CLOCK -> net.cybercoretech.rewind.pages.R.string.retro_lcd_clock
        RetroWidget.ANALOG_CLOCK -> net.cybercoretech.rewind.pages.R.string.retro_analog_clock
        RetroWidget.BATTERY -> net.cybercoretech.rewind.pages.R.string.retro_battery
        RetroWidget.CASSETTE -> net.cybercoretech.rewind.pages.R.string.retro_cassette
        RetroWidget.PAGER -> net.cybercoretech.rewind.pages.R.string.retro_pager
    },
)

/**
 * With [onPickBuiltin], Rewind's own widgets come first, under "Rewind", each with a live preview and its default
 * size in cells. Then the installed widgets, grouped under their app's name (apps and widgets alphabetical). Each row shows the
 * widget's preview, its name and its minimum size in cells of [cellDp] (width, height in dp). While [busy] (a bind
 * is in flight) the rows are disabled. A tap hands the provider to [onPick]; the caller closes the sheet.
 */
@Composable
fun WidgetPickerSheet(
    providers: List<ProviderEntry>,
    cellDp: Pair<Float, Float>,
    preview: (ProviderEntry, Int) -> ImageBitmap?,
    busy: Boolean,
    onPick: (ProviderEntry) -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
    onPickBuiltin: ((RetroWidget) -> Unit)? = null,
) {
    BackHandler(onBack = onClose)
    val groups = remember(providers) {
        providers.groupBy { it.appLabel }.toSortedMap(String.CASE_INSENSITIVE_ORDER)
            .mapValues { (_, list) -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label }) }
    }
    val title = stringResource(R.string.widget_picker_title)
    val closeLabel = stringResource(R.string.widget_picker_close)
    val tokens = RewindTheme.current.tokens
    val textColor = tokens.surfaceText
    val previewPx = with(LocalDensity.current) { 56.dp.roundToPx() }
    Box(modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.fillMaxSize().testTag("widget-picker-scrim").background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onClose)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("widget-picker").padding(12.dp).fillMaxWidth().fillMaxHeight(0.85f), title = title) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelTitle(title, size = 20.sp)
                if (groups.isEmpty() && onPickBuiltin == null) Text(stringResource(R.string.widget_picker_empty), color = textColor, fontSize = 16.sp)
                LazyColumn(Modifier.weight(1f).testTag("widget-picker-list")) {
                    if (onPickBuiltin != null) {
                        item(key = "group-rewind-own") {
                            Text(
                                stringResource(R.string.widget_group_rewind), color = textColor.copy(alpha = 0.8f), fontSize = 14.sp,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).testTag("widget-group").semantics { heading() },
                            )
                        }
                        items(RetroWidget.entries, key = { it.pickTag() }) { kind ->
                            val cells = stringResource(R.string.widget_cells, kind.gridW / 2, kind.gridH / 2)
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(kind.pickTag())
                                    .clickable(enabled = !busy, role = Role.Button) { onPickBuiltin(kind) }
                                    .semantics(mergeDescendants = true) {}
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                // Out of sight: the preview shows the time it opened with and listens to nothing.
                                Box(Modifier.size(width = 96.dp, height = 56.dp), contentAlignment = Alignment.Center) {
                                    RetroWidgetView(kind, visible = false, modifier = Modifier.size(kind.previewSize()), interactive = false)
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(kind.label(), color = textColor, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(cells, color = textColor.copy(alpha = 0.75f), fontSize = 14.sp)
                                }
                            }
                        }
                    }
                    groups.forEach { (app, list) ->
                        item(key = "group-$app") {
                            Text(
                                app, color = textColor.copy(alpha = 0.8f), fontSize = 14.sp,
                                modifier = Modifier.padding(top = 12.dp, bottom = 4.dp).testTag("widget-group").semantics { heading() },
                            )
                        }
                        items(list, key = { it.pickTag() + "/" + it.userSerial }) { entry ->
                            val (w, h) = entry.cells(cellDp.first, cellDp.second)
                            val cells = stringResource(R.string.widget_cells, w, h)
                            Row(
                                Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag(entry.pickTag())
                                    .clickable(enabled = !busy, role = Role.Button) { onPick(entry) }
                                    .semantics(mergeDescendants = true) {}
                                    .padding(vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                val image by produceState<ImageBitmap?>(null, entry) {
                                    value = withContext(Dispatchers.IO) { runCatching { preview(entry, previewPx) }.getOrNull() }
                                }
                                Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) {
                                    image?.let { Image(it, contentDescription = null, modifier = Modifier.size(56.dp)) }
                                }
                                Column(Modifier.weight(1f)) {
                                    Text(entry.label, color = textColor, fontSize = 16.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    Text(cells, color = textColor.copy(alpha = 0.75f), fontSize = 14.sp)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
