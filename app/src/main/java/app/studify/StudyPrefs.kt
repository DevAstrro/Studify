package app.studify

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

object StudyPrefs {
    private const val FILE = "studify_local"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)
    data class Session(val start: Long, val end: Long, val duration: Long, val startLabel: String, val endLabel: String)
    data class DayRow(val key: String, val label: String, val total: Long, val sessions: List<Session>)
    fun active(context: Context) = prefs(context).getBoolean("active", false)
    fun running(context: Context) = prefs(context).getBoolean("running", false)
    fun startedAt(context: Context) = prefs(context).getLong("started_at", 0L)
    fun elapsedBefore(context: Context) = prefs(context).getLong("elapsed_before", 0L)
    fun blocked(context: Context): Set<String> = prefs(context).getStringSet("blocked", emptySet())?.toSet() ?: emptySet()
    fun start(context: Context) {
        val now = System.currentTimeMillis()
        prefs(context).edit().putBoolean("active", true).putBoolean("running", true).putLong("started_at", now).putLong("session_started_at", now).putLong("elapsed_before", 0L).apply()
    }
    fun pause(context: Context) { prefs(context).edit().putBoolean("running", false).putLong("elapsed_before", elapsed(context)).apply() }
    fun resume(context: Context) { prefs(context).edit().putBoolean("running", true).putLong("started_at", System.currentTimeMillis()).apply() }
    fun elapsed(context: Context): Long {
        val base = elapsedBefore(context)
        return if (running(context)) base + (System.currentTimeMillis() - startedAt(context)).coerceAtLeast(0L) else base
    }
    fun end(context: Context): Long {
        val now = System.currentTimeMillis(); val total = elapsed(context); val p = prefs(context)
        val start = p.getLong("session_started_at", now); val date = dayKey(now)
        val array = try { JSONArray(p.getString("sessions", "[]")) } catch (_: Exception) { JSONArray() }
        array.put(JSONObject().put("start", start).put("end", now).put("duration", total).put("date", date).put("startLabel", timeLabel(start)).put("endLabel", timeLabel(now)))
        p.edit().putString("sessions", array.toString()).putLong("day_$date", p.getLong("day_$date", 0L) + total)
            .putBoolean("active", false).putBoolean("running", false).putLong("started_at", 0L).putLong("session_started_at", 0L).putLong("elapsed_before", 0L).apply()
        return total
    }
    fun today(context: Context) = prefs(context).getLong("day_${dayKey(System.currentTimeMillis())}", 0L)
    fun saveBlocked(context: Context, packages: Set<String>) { prefs(context).edit().putStringSet("blocked", packages.toSet()).apply() }
    fun allDays(context: Context): List<DayRow> {
        val p = prefs(context)
        val first = try { context.packageManager.getPackageInfo(context.packageName, 0).firstInstallTime } catch (_: Exception) { System.currentTimeMillis() }
        val start = Calendar.getInstance().apply { timeInMillis = first; set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val cal = Calendar.getInstance().apply { set(Calendar.HOUR_OF_DAY, 0); set(Calendar.MINUTE, 0); set(Calendar.SECOND, 0); set(Calendar.MILLISECOND, 0) }
        val grouped = mutableMapOf<String, MutableList<Session>>()
        val array = try { JSONArray(p.getString("sessions", "[]")) } catch (_: Exception) { JSONArray() }
        for (i in 0 until array.length()) {
            val o = array.optJSONObject(i) ?: continue; val key = o.optString("date")
            grouped.getOrPut(key) { mutableListOf() }.add(Session(o.optLong("start"), o.optLong("end"), o.optLong("duration"), o.optString("startLabel"), o.optString("endLabel")))
        }
        val result = mutableListOf<DayRow>()
        while (!cal.before(start)) {
            val key = dayKey(cal.timeInMillis); val sessions = grouped[key].orEmpty().sortedBy { it.start }
            result.add(DayRow(key, SimpleDateFormat("EEE, dd MMM yyyy", Locale.getDefault()).format(cal.time), p.getLong("day_$key", 0L), sessions))
            cal.add(Calendar.DAY_OF_YEAR, -1)
        }
        return result
    }
    private fun dayKey(time: Long) = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date(time))
    private fun timeLabel(time: Long) = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(time))
}
