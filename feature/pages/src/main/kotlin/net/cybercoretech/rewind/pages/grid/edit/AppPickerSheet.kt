// Adapted from Ghostdeck 34bb178:app/src/main/kotlin/net/cybercoretech/ghostdeck/home/edit/AppPickerSheet.kt
// Adapted: hidden-app toggle, work/private badges, glass surface and theme tokens removed. A filter field plus
// the visible apps in alphabetical order; a tap hands the key to the page, which finds the cell.
package net.cybercoretech.rewind.pages.grid.edit

import net.cybercoretech.rewind.theme.ui.comfortTarget
import net.cybercoretech.rewind.pages.swallowHorizontalDrags
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Button
import androidx.compose.foundation.selection.toggleable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import net.cybercoretech.rewind.pages.PanelTitle
import net.cybercoretech.rewind.theme.ui.PackPanel
import net.cybercoretech.rewind.theme.ui.RewindTheme
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.pages.AppImage
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.R
import net.cybercoretech.rewind.pages.consumeNestedScrollLeftovers
import net.cybercoretech.rewind.pages.tileTag

/** The apps whose label contains [query] (plain substring, case ignored), alphabetical by label. */
internal fun pickerRows(apps: List<AppEntry>, query: String): List<AppEntry> {
    val q = query.trim()
    return apps.filter { q.isEmpty() || it.label.contains(q, ignoreCase = true) }
        .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.label })
}

/** The tag of the picker row for [key], for tests. */
internal fun AppKey.pickerTag(): String = "picker-${tileTag()}"

/**
 * A sheet listing [apps] (the visible ones) with a tick on each row. The bottom button, labelled by [doneLabel] with
 * the number ticked, is enabled from [minimum] ticks and hands [onDone] the keys in the order they were ticked.
 */
@Composable
internal fun AppPickerSheet(
    apps: List<AppEntry>,
    icons: IconLoader,
    title: String,
    doneLabel: (Int) -> String,
    minimum: Int,
    onDone: (List<AppKey>) -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onDismiss)
    var query by remember { mutableStateOf("") }
    val ticked = remember { mutableStateListOf<AppKey>() }
    val rows = remember(apps, query) { pickerRows(apps, query) }
    val closeLabel = stringResource(R.string.picker_close)
    val tokensTheme = RewindTheme.current
    val tokens = tokensTheme.tokens
    val textColor = tokens.surfaceText
    Box(modifier.fillMaxSize().consumeNestedScrollLeftovers(), contentAlignment = Alignment.BottomCenter) {
        Box(
            Modifier.fillMaxSize().testTag("picker-scrim").background(tokens.background.copy(alpha = 0.55f))
                .semantics { role = Role.Button; contentDescription = closeLabel }
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null, onClick = onDismiss)
                .swallowHorizontalDrags(),
        )
        PackPanel(Modifier.testTag("app-picker").padding(12.dp).fillMaxWidth().fillMaxHeight(0.85f), title = title) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                PanelTitle(title, size = 20.sp)
                val hint = stringResource(R.string.picker_filter_hint)
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = textColor, fontFamily = tokensTheme.body, fontSize = 16.sp),
                    cursorBrush = SolidColor(textColor),
                    modifier = Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag("picker-filter").semantics { contentDescription = hint },
                    decorationBox = { field ->
                        Box(
                            Modifier.fillMaxWidth().background(textColor.copy(alpha = 0.1f), RoundedCornerShape(12.dp)).padding(12.dp),
                        ) {
                            if (query.isEmpty()) Text(hint, color = textColor.copy(alpha = 0.75f), fontSize = 16.sp)
                            field()
                        }
                    },
                )
                LazyColumn(Modifier.weight(1f).testTag("picker-list")) {
                    items(rows, key = { it.key.toString() }) { app ->
                        val on = app.key in ticked
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag(app.key.pickerTag())
                                .toggleable(value = on, role = Role.Checkbox) { if (on) ticked.remove(app.key) else ticked.add(app.key) }
                                .semantics(mergeDescendants = true) { contentDescription = app.label }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Checkbox(checked = on, onCheckedChange = null)
                            AppImage(app.key, 40.dp, icons)
                            Text(app.label, color = textColor, fontSize = 16.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
                Button(
                    onClick = { onDone(ticked.toList()) },
                    enabled = ticked.size >= minimum,
                    modifier = Modifier.fillMaxWidth().heightIn(min = comfortTarget).testTag("picker-done"),
                ) { Text(doneLabel(ticked.size)) }
            }
        }
    }
}
