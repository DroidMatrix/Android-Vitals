package org.droidmatrix.androidvitals

import android.content.Context
import android.os.BatteryManager
import org.json.JSONArray
import org.json.JSONObject

internal object BatteryEstimate {
    private const val MIN_SPACING_MS = 5 * 60 * 1000L
    private const val MAX_AGE_MS = 6 * 60 * 60 * 1000L
    private const val MAX_SAMPLES = 12

    // A coarse projection of remaining charge at the measured average current, not a promise.
    fun projectMinutes(chargeMicroAh: Long, samples: List<Long>): Long? {
        if (chargeMicroAh <= 0 || chargeMicroAh > 100_000_000L || samples.size < 3 || samples.any { it !in 25_000L..10_000_000L }) return null
        val current = samples.average()
        val minutes = (chargeMicroAh / current * 60).toLong()
        return minutes.takeIf { it in 1..10080 }
    }

    fun read(context: Context, batteryStatus: Int, now: Long = System.currentTimeMillis()): String {
        val prefs = context.getSharedPreferences("battery_estimate", Context.MODE_PRIVATE)
        if (batteryStatus != BatteryManager.BATTERY_STATUS_DISCHARGING) {
            prefs.edit().remove("samples").apply()
            return "Time remaining unavailable"
        }
        val manager = context.getSystemService(Context.BATTERY_SERVICE) as BatteryManager
        val charge = manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CHARGE_COUNTER)
        val current = manager.getLongProperty(BatteryManager.BATTERY_PROPERTY_CURRENT_AVERAGE)
        if (charge <= 0 || charge > 100_000_000L || current == Long.MIN_VALUE || current >= -25_000L || current < -10_000_000L) return "Time remaining unavailable"
        val raw = try { JSONArray(prefs.getString("samples", "[]")) } catch (_: Exception) { JSONArray() }
        val samples = mutableListOf<Pair<Long, Long>>()
        for (index in 0 until raw.length()) {
            val item = raw.optJSONObject(index) ?: continue
            val time = item.optLong("time", -1)
            val draw = item.optLong("draw", -1)
            if (time in (now - MAX_AGE_MS)..now && draw in 25_000L..10_000_000L) samples.add(time to draw)
        }
        samples.sortBy { it.first }
        if (samples.isEmpty() || now - samples.last().first >= MIN_SPACING_MS) samples.add(now to -current)
        val kept = samples.takeLast(MAX_SAMPLES)
        val saved = JSONArray()
        kept.forEach { (time, draw) -> saved.put(JSONObject().put("time", time).put("draw", draw)) }
        prefs.edit().putString("samples", saved.toString()).apply()
        if (kept.size < 3 || kept.last().first - kept.first().first < 2 * MIN_SPACING_MS) return "Learning usage"
        val minutes = projectMinutes(charge, kept.map { it.second }) ?: return "Time remaining unavailable"
        return if (minutes < 60) "About ${minutes}m remaining" else "About ${minutes / 60}h ${minutes % 60}m remaining"
    }
}
