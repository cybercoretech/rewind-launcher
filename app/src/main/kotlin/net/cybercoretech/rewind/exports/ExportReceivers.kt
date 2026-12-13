package net.cybercoretech.rewind.exports

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.os.Bundle
import net.cybercoretech.rewind.model.RetroWidget

/** One exported kind: redraws on add, update, resize and app update; forgets a removed widget's theme. */
abstract class RetroExportReceiver(private val kind: RetroWidget) : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { updateExport(context, manager, it, kind) }
    }

    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        updateExport(context, manager, id, kind)
    }

    override fun onDeleted(context: Context, ids: IntArray) {
        ExportThemes(context).clear(ids)
    }
}

class FlipClockExportReceiver : RetroExportReceiver(RetroWidget.FLIP_CLOCK)
class LcdClockExportReceiver : RetroExportReceiver(RetroWidget.LCD_CLOCK)
class AnalogClockExportReceiver : RetroExportReceiver(RetroWidget.ANALOG_CLOCK)
/** Also keeps the 15-minute refresh while any battery is placed (onUpdate runs again after a reboot). */
class BatteryExportReceiver : RetroExportReceiver(RetroWidget.BATTERY) {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        super.onUpdate(context, manager, ids)
        readBattery(context)?.let { LastBattery(context).set(it.shown()) }
        scheduleBatteryRefresh(context)
    }

    override fun onDisabled(context: Context) = cancelBatteryRefresh(context)
}
