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
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Color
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
        val views = RemoteViews(context.packageName, R.layout.battery_widget).apply {
            val percent = if (level >= 0 && scale > 0) (level * 100 / scale).coerceIn(0, 100) else -1
            setImageViewBitmap(R.id.widget_ring, batteryRing(percent))
            setContentDescription(R.id.widget_ring, if (percent >= 0) "Battery $percent percent" else "Battery level unavailable")
            setTextViewText(R.id.widget_status, status)
            val batteryManager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
            val chargingTime = if (android.os.Build.VERSION.SDK_INT >= 28 && status == "Charging") batteryManager.computeChargeTimeRemaining() else -1L
            val estimate = if (chargingTime > 0) {
                val minutes = (chargingTime + 59999) / 60000
                "About ${minutes / 60}h ${minutes % 60}m until full"
            } else if (status == "Discharging") BatteryEstimate.read(context, BatteryManager.BATTERY_STATUS_DISCHARGING) else { BatteryEstimate.read(context, battery?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1); "Charge estimate unavailable" }
            setTextViewText(R.id.widget_estimate, estimate)
            setTextViewText(R.id.widget_temperature, if (temp != Int.MIN_VALUE) String.format(Locale.getDefault(), "Battery temperature: %.1f °C", temp / 10.0) else "Temperature unavailable")
            setViewVisibility(R.id.widget_estimate, if (height >= 110) View.VISIBLE else View.GONE)
            setViewVisibility(R.id.widget_temperature, if (height >= 150) View.VISIBLE else View.GONE)
            val refresh = Intent(context, BatteryWidget::class.java).setAction(AppWidgetManager.ACTION_APPWIDGET_UPDATE).putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, intArrayOf(id))
            setOnClickPendingIntent(R.id.widget_root, PendingIntent.getBroadcast(context, id, refresh, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE))
        }
        manager.updateAppWidget(id, views)
    }
    private fun batteryRing(percent: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(192, 192, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 15f; strokeCap = Paint.Cap.ROUND; color = Color.rgb(205, 216, 205) }
        val bounds = RectF(14f, 14f, 178f, 178f)
        canvas.drawArc(bounds, 0f, 360f, false, stroke)
        if (percent >= 0) { stroke.color = Color.rgb(39, 107, 76); canvas.drawArc(bounds, -90f, 360f * percent / 100f, false, stroke) }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.rgb(21, 38, 28); textSize = 42f; typeface = android.graphics.Typeface.create("sans-serif-medium", android.graphics.Typeface.NORMAL); textAlign = Paint.Align.CENTER }
        canvas.drawText(if (percent >= 0) "$percent%" else "—", 96f, 96f - (text.ascent() + text.descent()) / 2, text)
        return bitmap
    }

}
