package org.droidmatrix.androidvitals

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import android.view.View
import android.util.TypedValue
import android.widget.RemoteViews
import java.util.Locale

class BatteryWidget : AppWidgetProvider() {
    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        ids.forEach { update(context, manager, it, manager.getAppWidgetOptions(it)) }
    }
    override fun onAppWidgetOptionsChanged(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        update(context, manager, id, options)
    }
    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == Intent.ACTION_POWER_CONNECTED || intent.action == Intent.ACTION_POWER_DISCONNECTED || intent.action == Intent.ACTION_BATTERY_LOW || intent.action == Intent.ACTION_BATTERY_OKAY) {
            val manager = AppWidgetManager.getInstance(context)
            onUpdate(context, manager, manager.getAppWidgetIds(android.content.ComponentName(context, BatteryWidget::class.java)))
        }
    }
    private fun update(context: Context, manager: AppWidgetManager, id: Int, options: Bundle) {
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val status = when (battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1)) {
            BatteryManager.BATTERY_STATUS_CHARGING -> "Charging"
            BatteryManager.BATTERY_STATUS_DISCHARGING -> "Discharging"
            BatteryManager.BATTERY_STATUS_FULL -> "Full"
            BatteryManager.BATTERY_STATUS_NOT_CHARGING -> "Not charging"
            else -> "Status unavailable"
        }
        val height = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT, 70)
        val width = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH, 110)
        val views = RemoteViews(context.packageName, R.layout.battery_widget).apply {
            val percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else 0
            setTextViewText(R.id.widget_level, if (level >= 0 && scale > 0) "$percent%" else "—")
            setViewVisibility(R.id.widget_title, if (width >= 190) View.VISIBLE else View.GONE)
            setTextViewTextSize(R.id.widget_level, TypedValue.COMPLEX_UNIT_SP, if (width < 150) 20f else 30f)
            setProgressBar(R.id.widget_progress, 100, percent, false)
            setViewVisibility(R.id.widget_progress, if (height >= 110) View.VISIBLE else View.GONE)
            setTextViewText(R.id.widget_status, status)
            setTextViewText(R.id.widget_temperature, if (temp != Int.MIN_VALUE) String.format(Locale.getDefault(), "Battery temperature: %.1f °C", temp / 10.0) else "Temperature unavailable")
            setViewVisibility(R.id.widget_status, if (height >= 110) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_temperature, if (height >= 150) View.VISIBLE else View.GONE)
            val refresh = Intent(context, BatteryWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
            setOnClickPendingIntent(R.id.widget_root, PendingIntent.getBroadcast(context, id, refresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        manager.updateAppWidget(id, views)
    }
}
