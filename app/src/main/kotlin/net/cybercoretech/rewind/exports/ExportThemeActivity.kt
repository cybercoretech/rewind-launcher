package net.cybercoretech.rewind.exports

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.pages.widgets.retro.BatteryState
import net.cybercoretech.rewind.pages.widgets.retro.StillSpec
import net.cybercoretech.rewind.pages.widgets.retro.drawStill
import net.cybercoretech.rewind.theme.BuiltInPacks
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.RewindTheme
import net.cybercoretech.rewind.theme.ui.assetReader
import net.cybercoretech.rewind.theme.ui.widgetTokens

/**
 * "Choose a theme": opened by the launcher when a Rewind widget is added (and on Reconfigure, Android 12+). A tap
 * saves the theme for that widget, draws it and closes; Back cancels the add.
 */
class ExportThemeActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val widgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
        val result = Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId)
        setResult(Activity.RESULT_CANCELED, result)
        if (widgetId == AppWidgetManager.INVALID_APPWIDGET_ID) { finish(); return }
        val manager = AppWidgetManager.getInstance(this)
        val kind = kindOfProvider(manager?.getAppWidgetInfo(widgetId)?.provider?.className)
        val choices = exportChoices(readConfigQuietly(this), PackCatalog(assetReader(this))::all)
        setContent {
            RewindTheme(BuiltInPacks.PLAIN, plainFont = true, reducedMotion = true) {
                ThemeList(kind ?: RetroWidget.FLIP_CLOCK, choices) { pack ->
                    ExportThemes(this).set(widgetId, pack.id)
                    if (kind != null && manager != null) updateExport(this, manager, widgetId, kind)
                    setResult(Activity.RESULT_OK, result)
                    finish()
                }
            }
        }
    }
}

@androidx.compose.runtime.Composable
private fun ThemeList(kind: RetroWidget, choices: List<ThemePack>, onPick: (ThemePack) -> Unit) {
    val t = RewindTheme.current.tokens
    // Clear of the status and navigation bars (Android 15 draws apps edge to edge).
    Column(Modifier.fillMaxSize().background(t.background).safeDrawingPadding().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text(
            androidx.compose.ui.res.stringResource(R.string.export_choose_theme), color = t.text, fontSize = 22.sp,
            modifier = Modifier.padding(bottom = 12.dp).semantics { heading() },
        )
        val density = androidx.compose.ui.platform.LocalDensity.current.density
        for (pack in choices) {
            val preview = androidx.compose.runtime.remember(pack, kind) {
                drawStill(StillSpec(kind, pack.widgetTokens(), pack.surface.panel, (120 * density).toInt(), (56 * density).toInt(), BatteryState(76, false), density))
            }
            Row(
                Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button) { onPick(pack) }.padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Image(preview, contentDescription = null, modifier = Modifier.size(120.dp, 56.dp))
                Text(pack.name, color = t.text, fontSize = 18.sp)
            }
        }
        androidx.compose.foundation.layout.Spacer(Modifier.height(16.dp))
    }
}
