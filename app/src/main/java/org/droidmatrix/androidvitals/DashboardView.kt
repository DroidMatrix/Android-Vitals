package org.droidmatrix.androidvitals

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.util.Locale

class DashboardView(context: Context) : ScrollView(context) {
    private val density = resources.displayMetrics.density
    private fun dp(value: Int) = (density * value + 0.5f).toInt()
    private val content = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(90)) }
    private var expanded = false

    init { isFillViewport = false; clipToPadding = false; addView(content); refresh() }
    private fun surface() = GradientDrawable().apply { setColor(Color.rgb(240, 238, 235)); cornerRadius = dp(18).toFloat() }
    private fun label(text: String, size: Float = 14f, bold: Boolean = false) = TextView(context).apply {
        this.text = text; textSize = size; setTextColor(if (bold) Color.BLACK else Color.DKGRAY)
        if (bold) setTypeface(null, Typeface.BOLD)
    }
    private fun card() = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(18), dp(16), dp(18), dp(16)); background = surface() }
    private fun separator() = View(context).apply { setBackgroundColor(Color.rgb(211, 209, 205)); layoutParams = LinearLayout.LayoutParams(-1, dp(1)).apply { topMargin = dp(8); bottomMargin = dp(8) } }
    private fun bytes(value: Long): String = String.format(Locale.getDefault(), "%.1f GiB", value / 1073741824.0)
    private fun row(parent: LinearLayout, key: String, value: String) {
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(key), LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label(value.ifBlank { "Unknown" }, 14f, true).apply { gravity = Gravity.END }, LinearLayout.LayoutParams(0, -2, 1f))
        parent.addView(row)
    }
    private fun memoryStats(): Map<String, Long> = try {
        File("/proc/meminfo").readLines().mapNotNull { line ->
            val match = Regex("^([A-Za-z_()]+):\\s+(\\d+)\\s+kB.*").find(line)
            match?.let { it.groupValues[1] to it.groupValues[2].toLong() * 1024 }
        }.toMap()
    } catch (_: Exception) { emptyMap() }
    private fun zramUsed(): Long? = try {
        val devices = File("/sys/block").listFiles()?.filter { it.name.matches(Regex("zram\\d+")) }.orEmpty()
        if (devices.isEmpty()) null else devices.map { File(it, "mm_stat").readText().trim().split(Regex("\\s+"))[2].toLong() }.sum()
    } catch (_: Exception) { null }

    fun refresh() {
        content.removeAllViews()
        val info = card()
        info.addView(label("Device information", 18f, true))
        val details = mutableListOf("Manufacturer" to Build.MANUFACTURER, "Model" to Build.MODEL, "Device codename" to Build.DEVICE, "Android version" to Build.VERSION.RELEASE, "API level" to Build.VERSION.SDK_INT.toString(), "Security patch" to Build.VERSION.SECURITY_PATCH)
        if (Build.VERSION.SDK_INT >= 31 && Build.SOC_MODEL != Build.UNKNOWN) details.add("Processor" to Build.SOC_MODEL)
        details.forEach { (key, value) -> info.addView(separator()); row(info, key, value) }
        content.addView(info)

        val memory = ActivityManager.MemoryInfo().also { (context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager).getMemoryInfo(it) }
        val fs = StatFs(Environment.getDataDirectory().path)
        val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val batteryLevel = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val batteryScale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, -1) ?: -1
        val temp = battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, Int.MIN_VALUE) ?: Int.MIN_VALUE
        val stats = memoryStats()
        val swapTotal = stats["SwapTotal"]
        val swapFree = stats["SwapFree"]
        val swapUsed = if (swapTotal != null && swapFree != null && swapFree <= swapTotal) swapTotal - swapFree else null
        val grid = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL }
        val first = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        val second = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL }
        fun tile(title: String, value: String, click: (() -> Unit)? = null): LinearLayout {
            return card().apply {
                addView(label(title, 15f, true)); addView(separator()); addView(label(value, 16f))
                if (click != null) { isClickable = true; isFocusable = true; contentDescription = "$title, $value, ${if (expanded) "collapse" else "expand"} details"; setOnClickListener { click() } }
            }
        }
        fun addTile(parent: LinearLayout, child: LinearLayout, right: Boolean) { parent.addView(child, LinearLayout.LayoutParams(0, -2, 1f).apply { if (right) marginStart = dp(8) else marginEnd = dp(8) }) }
        addTile(first, tile("RAM", "${bytes(memory.availMem)} available") { expanded = !expanded; refresh() }, false)
        addTile(first, tile("Storage", "${bytes(fs.totalBytes - fs.availableBytes)} / ${bytes(fs.totalBytes)}"), true)
        addTile(second, tile("Battery", if (batteryLevel >= 0 && batteryScale > 0) "${batteryLevel * 100 / batteryScale}%" else "Unavailable"), false)
        addTile(second, tile("Battery temperature", if (temp != Int.MIN_VALUE) String.format(Locale.getDefault(), "%.1f °C", temp / 10.0) else "Unavailable"), true)
        grid.addView(first, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        grid.addView(second, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        content.addView(grid)
        if (expanded) {
            val detail = card(); detail.addView(label("Memory", 18f, true)); detail.addView(separator())
            detail.addView(label("Physical RAM", 15f, true))
            detail.addView(label("${bytes(memory.totalMem)} total · ${bytes(memory.availMem)} available"))
            detail.addView(label(if (memory.lowMemory) "Android reports low memory" else "Android memory status: normal"))
            detail.addView(separator()); detail.addView(label("Swap", 15f, true))
            detail.addView(label(if (swapUsed != null && swapTotal != null) "${bytes(swapUsed)} used / ${bytes(swapTotal)} total" else "Unavailable"))
            detail.addView(separator()); detail.addView(label("ZRAM", 15f, true))
            detail.addView(label(zramUsed()?.let { "${bytes(it)} physical RAM used" } ?: "Physical RAM used: unavailable"))
            detail.addView(label("Compressed swap stored in RAM"))
            content.addView(detail, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })
        }
    }
}
