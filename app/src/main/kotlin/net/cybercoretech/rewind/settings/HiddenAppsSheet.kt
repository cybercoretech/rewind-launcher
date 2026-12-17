package net.cybercoretech.rewind.settings

import net.cybercoretech.rewind.theme.ui.comfortTarget
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.catalog.AppEntry
import net.cybercoretech.rewind.model.AppKey
import net.cybercoretech.rewind.pages.AppIcon
import net.cybercoretech.rewind.pages.IconLoader
import net.cybercoretech.rewind.pages.tileTag
import net.cybercoretech.rewind.theme.ui.RewindTheme

@Composable
fun HiddenAppsSheet(
    apps: List<AppEntry>,
    hidden: List<AppKey>,
    showRow: Boolean,
    icons: IconLoader,
    onSave: (List<AppKey>) -> Unit,
    onShowRow: (Boolean) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    val hiddenSet = hidden.toSet()
    Column(
        Modifier.fillMaxSize().background(RewindTheme.current.tokens.surface)
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                stringResource(R.string.hidden_title),
                Modifier.weight(1f).semantics { heading() },
                color = text,
                fontFamily = RewindTheme.current.display,
                fontSize = 24.sp,
            )
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("hidden-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                color = text,
            )
        }
        Text(
            stringResource(R.string.hidden_note),
            Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            color = text.copy(alpha = 0.8f),
            fontSize = 14.sp,
        )
        Row(
            Modifier.fillMaxWidth().heightIn(min = 56.dp).testTag("hidden-show-row")
                .clickable(role = Role.Switch, onClick = { onShowRow(!showRow) })
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.hidden_show_row), Modifier.weight(1f), color = text)
            Switch(checked = showRow, onCheckedChange = null)
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            items(apps, key = { it.key.tileTag() }) { app ->
                val checked = app.key in hiddenSet
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 64.dp)
                        .clickable { onSave(if (checked) hidden.filterNot { it == app.key } else hidden + app.key) }
                        .padding(horizontal = 16.dp, vertical = 8.dp)
                        .testTag("hidden-${app.key.packageName}"),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AppIcon(
                        key = app.key,
                        label = app.label,
                        iconSize = 40.dp,
                        showLabel = false,
                        available = true,
                        icons = icons,
                        onTap = {},
                    )
                    Text(app.label, Modifier.weight(1f), color = text)
                    Checkbox(checked = checked, onCheckedChange = null)
                }
            }
        }
    }
}

@Composable
fun HiddenAppsLaunchSheet(
    apps: List<AppEntry>,
    icons: IconLoader,
    onLaunch: (AppKey, android.graphics.Rect?) -> Unit,
    onClose: () -> Unit,
) {
    BackHandler(onBack = onClose)
    val text = RewindTheme.current.tokens.surfaceText
    Column(
        Modifier.fillMaxSize().background(RewindTheme.current.tokens.surface)
            .statusBarsPadding().navigationBarsPadding(),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(stringResource(R.string.hidden_title), Modifier.weight(1f), color = text, fontSize = 24.sp)
            Text(
                stringResource(R.string.overlay_close),
                Modifier.testTag("hidden-launch-close").heightIn(min = comfortTarget)
                    .clickable(role = Role.Button, onClick = onClose)
                    .padding(horizontal = 8.dp, vertical = 12.dp),
                color = text,
            )
        }
        LazyColumn(Modifier.fillMaxWidth()) {
            items(apps, key = { it.key.tileTag() }) { app ->
                AppIcon(
                    key = app.key,
                    label = app.label,
                    iconSize = 48.dp,
                    showLabel = true,
                    available = true,
                    icons = icons,
                    onTap = { bounds -> onLaunch(app.key, bounds) },
                    modifier = Modifier.fillMaxWidth().heightIn(min = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 4.dp)
                        .testTag("hidden-launch-${app.key.packageName}"),
                )
            }
        }
    }
}
