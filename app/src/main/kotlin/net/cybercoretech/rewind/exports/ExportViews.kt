package net.cybercoretech.rewind.exports

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.util.TypedValue
import android.widget.RemoteViews
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.toArgb
import java.io.File
import java.text.NumberFormat
import net.cybercoretech.rewind.model.RetroWidget
import net.cybercoretech.rewind.model.RewindConfig
import net.cybercoretech.rewind.model.RewindJson
import net.cybercoretech.rewind.pages.R as PagesR
import net.cybercoretech.rewind.pages.widgets.retro.BatteryState
import net.cybercoretech.rewind.pages.widgets.retro.batteryStateOf
import net.cybercoretech.rewind.pages.widgets.retro.drawAnalogCap
import net.cybercoretech.rewind.pages.widgets.retro.drawStill
import net.cybercoretech.rewind.pages.widgets.retro.StillSpec
import net.cybercoretech.rewind.pages.widgets.retro.widgetInk
import net.cybercoretech.rewind.R
import net.cybercoretech.rewind.theme.ThemePack
import net.cybercoretech.rewind.theme.ui.assetReader
import net.cybercoretech.rewind.theme.ui.PackCatalog
import net.cybercoretech.rewind.theme.ui.widgetTokens

/** The kinds Rewind offers to other launchers (no Cassette or Pager: they need notification access). */
fun exportedKinds(): List<RetroWidget> = listOf(RetroWidget.FLIP_CLOCK, RetroWidget.LCD_CLOCK, RetroWidget.ANALOG_CLOCK, RetroWidget.BATTERY)

/** Each exported kind's provider. */
internal val exportReceivers: Map<RetroWidget, Class<out RetroExportReceiver>> = mapOf(
    RetroWidget.FLIP_CLOCK to FlipClockExportReceiver::class.java,
    RetroWidget.LCD_CLOCK to LcdClockExportReceiver::class.java,
    RetroWidget.ANALOG_CLOCK to AnalogClockExportReceiver::class.java,
    RetroWidget.BATTERY to BatteryExportReceiver::class.java,
)

/** The kind a placed widget shows, from its provider's class name; null for anything else. */
internal fun kindOfProvider(className: String?): RetroWidget? = exportReceivers.entries.firstOrNull { it.value.name == className }?.key

/**
 * Rewind's saved setup, read without side effects (the launcher's ConfigStore.load moves a bad file aside; a widget
 * redraw must never do that). Null when missing or unreadable: themes then resolve to built-ins or Plain.
 */
internal fun readConfigQuietly(context: Context): RewindConfig? = runCatching {
    RewindJson.decodeFromString(RewindConfig.serializer(), File(context.filesDir, "config.json").readText())
}.getOrNull()

/** The battery now, from the system's sticky broadcast (no receiver is kept). */
internal fun readBattery(context: Context): BatteryState? =
    context.applicationContext.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))?.let(::batteryStateOf)

/** A starting size when the launcher gives none, in dp. */
private fun defaultSizeDp(kind: RetroWidget): Pair<Int, Int> = when (kind) {
    RetroWidget.FLIP_CLOCK -> 250 to 110
    RetroWidget.LCD_CLOCK -> 250 to 60
    RetroWidget.ANALOG_CLOCK -> 110 to 110
    else -> 110 to 60
}

/**
 * The widget's size in dp as the launcher reports it: portrait uses min width x max height, landscape max width x
 * min height (the documented pairing). The kind's default when the launcher gives none.
 */
internal fun widgetSizeDp(options: Bundle, kind: RetroWidget, landscape: Boolean): Pair<Int, Int> {
    val w = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH else AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
    val h = options.getInt(if (landscape) AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT else AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT)
    return if (w > 0 && h > 0) w to h else defaultSizeDp(kind)
}

private fun tap(context: Context, kind: RetroWidget): PendingIntent {
    val intent = if (kind == RetroWidget.BATTERY) Intent(Intent.ACTION_POWER_USAGE_SUMMARY) else Intent(AlarmClock.ACTION_SHOW_ALARMS)
    return PendingIntent.getActivity(
        context, kind.ordinal, intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )
}

/**
 * The widget for [kind] in [pack] at [widthDp] x [heightDp]: Rewind's still image with the system's own clocks (or
 * the battery's percentage) on top. The clocks tick by themselves; nothing here runs again until a redraw.
 */
fun buildExportViews(context: Context, kind: RetroWidget, pack: ThemePack, widthDp: Int, heightDp: Int, battery: BatteryState?): RemoteViews {
    val t = pack.widgetTokens()
    val density = context.resources.displayMetrics.density
    val still = drawStill(
        StillSpec(kind, t, pack.surface.panel, (widthDp * density).toInt(), (heightDp * density).toInt(), battery, density),
    ).asAndroidBitmap()
    val innerW = (widthDp - 16).coerceAtLeast(8).toFloat()
    val innerH = (heightDp - 16).coerceAtLeast(8).toFloat()
    val layout = when (kind) {
        RetroWidget.FLIP_CLOCK -> R.layout.export_flip
        RetroWidget.LCD_CLOCK -> R.layout.export_lcd
        RetroWidget.ANALOG_CLOCK -> R.layout.export_analog
        else -> R.layout.export_battery
    }
    val v = RemoteViews(context.packageName, layout)
    v.setImageViewBitmap(R.id.export_still, still)
    v.setOnClickPendingIntent(R.id.export_root, tap(context, kind))
    fun size(id: Int, dp: Float) = v.setTextViewTextSize(id, TypedValue.COMPLEX_UNIT_DIP, dp)
    when (kind) {
        RetroWidget.FLIP_CLOCK -> {
            val cardW = (innerW - 6) / 2
            val cardH = minOf(innerH, cardW * 1.1f)
            val ink = t.text.toArgb()
            for (id in listOf(R.id.export_hour, R.id.export_minute)) { v.setTextColor(id, ink); size(id, minOf(cardH * 0.6f, cardW * 0.55f)) }
            v.setTextColor(R.id.export_ampm, ink)
            size(R.id.export_ampm, minOf(cardH * 0.13f, cardW * 0.1f).coerceAtLeast(8f))
            val top = ((innerH - cardH) / 2 + 4) * density
            v.setViewPadding(R.id.export_ampm, (4 * density).toInt(), top.toInt(), 0, 0)
        }
        RetroWidget.LCD_CLOCK -> {
            val ink = t.widgetInk(t.accent).toArgb()
            v.setTextColor(R.id.export_time, ink)
            size(R.id.export_time, minOf(innerH * 0.62f, innerW / 3.4f))
            v.setTextColor(R.id.export_ampm, ink)
            size(R.id.export_ampm, (innerH * 0.22f).coerceAtLeast(8f))
        }
        RetroWidget.ANALOG_CLOCK -> {
            v.setImageViewBitmap(R.id.export_cap, drawAnalogCap(t, (widthDp * density).toInt(), (heightDp * density).toInt(), density).asAndroidBitmap())
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val ink = ColorStateList.valueOf(t.surfaceText.toArgb())
                v.setColorStateList(R.id.export_analog, "setHourHandTintList", ink)
                v.setColorStateList(R.id.export_analog, "setMinuteHandTintList", ink)
            }
        }
        else -> {
            val text = battery?.let { NumberFormat.getPercentInstance().format(it.level / 100.0) } ?: "--"
            v.setTextViewText(R.id.export_level, text)
            v.setTextColor(R.id.export_level, t.surfaceText.toArgb())
            val rightW = innerW * 0.38f
            size(R.id.export_level, minOf(innerH * 0.5f, rightW * 0.32f))
            v.setViewPadding(R.id.export_level, ((8 + innerW * 0.62f + 4) * density).toInt(), 0, (8 * density).toInt(), 0)
            val cd = battery?.let {
                context.getString(
                    if (it.charging) PagesR.string.widget_battery_charging_cd else PagesR.string.widget_battery_cd,
                    it.level,
                )
            }
            v.setContentDescription(R.id.export_root, cd ?: context.getString(PagesR.string.retro_battery))
        }
    }
    return v
}

/**
 * Redraws placed widgets of [kind] in their saved themes at their current sizes. Rewind's setup, the pack catalogue
 * and the battery are read once for the whole batch (receivers run this on the main thread).
 */
internal fun updateExports(
    context: Context,
    manager: AppWidgetManager,
    ids: IntArray,
    kind: RetroWidget,
    readConfig: () -> RewindConfig? = { readConfigQuietly(context) },
) {
    if (ids.isEmpty()) return
    val config = readConfig()
    val catalog = PackCatalog(assetReader(context))
    val themes = ExportThemes(context)
    val landscape = context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val battery = if (kind == RetroWidget.BATTERY) readBattery(context) else null
    for (id in ids) {
        val pack = resolveExportPack(config, themes.packId(id), catalog::load)
        val (w, h) = widgetSizeDp(manager.getAppWidgetOptions(id), kind, landscape)
        manager.updateAppWidget(id, buildExportViews(context, kind, pack, w, h, battery))
    }
}

/** Redraws one placed widget. */
internal fun updateExport(context: Context, manager: AppWidgetManager, widgetId: Int, kind: RetroWidget) =
    updateExports(context, manager, intArrayOf(widgetId), kind)

/** Redraws every placed Rewind widget on other launchers (after a My theme is edited or deleted); reads the setup once. */
fun refreshExports(context: Context) {
    val manager = AppWidgetManager.getInstance(context) ?: return
    val config = readConfigQuietly(context)
    for ((kind, cls) in exportReceivers) {
        updateExports(context, manager, manager.getAppWidgetIds(ComponentName(context, cls)), kind) { config }
    }
}
