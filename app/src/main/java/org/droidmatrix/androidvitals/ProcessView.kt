package org.droidmatrix.androidvitals

import android.app.ActivityManager
import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Process
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.util.Locale

class ProcessView(context: Context) : ScrollView(context) {
    private val density = resources.displayMetrics.density
    private fun dp(n: Int) = (n * density + 0.5f).toInt()
    private val list = LinearLayout(context).apply { orientation = LinearLayout.VERTICAL; setPadding(dp(16), dp(16), dp(16), dp(90)) }
    init { addView(list); refresh() }
    private fun text(value: String, bold: Boolean = false) = TextView(context).apply {
        text = value; textSize = 12f; setTextColor(if (bold) Color.BLACK else Color.DKGRAY)
        if (bold) setTypeface(null, Typeface.BOLD)
    }
    private fun separator() = View(context).apply { setBackgroundColor(Color.rgb(211, 209, 205)); layoutParams = LinearLayout.LayoutParams(-1, dp(1)) }
    private fun addRow(parent: LinearLayout, cells: List<String>, header: Boolean = false) {
        val row = LinearLayout(context).apply { orientation = LinearLayout.HORIZONTAL; gravity = Gravity.CENTER_VERTICAL; setPadding(0, dp(12), 0, dp(12)) }
        val weights = floatArrayOf(1.15f, 1.35f, 0.8f, 0.7f)
        cells.forEachIndexed { index, value ->
            row.addView(text(value, header).apply { if (index >= 2) gravity = Gravity.END; maxLines = if (header) 1 else 3 }, LinearLayout.LayoutParams(0, -2, weights[index]))
        }
        parent.addView(row)
    }
    fun refresh() {
        list.removeAllViews()
        val table = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL; setPadding(dp(12), dp(4), dp(12), dp(4))
            background = GradientDrawable().apply { setColor(Color.rgb(240, 238, 235)); cornerRadius = dp(18).toFloat() }
        }
        addRow(table, listOf("Title", "Description", "RAM", "CPU"), true)
        table.addView(separator())
        val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val ownPid = Process.myPid()
        val processes = manager.runningAppProcesses?.filter { it.pid == ownPid }.orEmpty()
        if (processes.isEmpty()) addRow(table, listOf("Unavailable", "Process data unavailable", "—", "—"))
        else processes.forEach { process ->
            val pss = try { manager.getProcessMemoryInfo(intArrayOf(process.pid)).firstOrNull()?.totalPss } catch (_: Exception) { null }
            val ram = if (pss != null && pss > 0) String.format(Locale.getDefault(), "%.1f MB", pss / 1024.0) else "—"
            addRow(table, listOf("Android Vitals", "This app", ram, "—"))
        }
        list.addView(table)
        list.addView(text("Android limits process visibility. Only this app is shown; CPU usage is unavailable.").apply { setPadding(dp(4), dp(12), dp(4), 0) })
    }
}
