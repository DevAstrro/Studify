package app.studify

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object StudyPrefs {
    private const val FILE = "studify_local"
    private fun prefs(context: Context) = context.getSharedPreferences(FILE, Context.MODE_PRIVATE)

    fun active(context: Context) = prefs(context).getBoolean("active", false)
    fun running(context: Context) = prefs(context).getBoolean("running", false)
    fun startedAt(context: Context) = prefs(context).getLong("started_at", 0L)
    fun elapsedBefore(context: Context) = prefs(context).getLong("elapsed_before", 0L)
    fun blocked(context: Context): Set<String> = prefs(context).getStringSet("blocked", emptySet())?.toSet() ?: emptySet()

    fun start(context: Context) {
        prefs(context).edit().putBoolean("active", true).putBoolean("running", true)
            .putLong("started_at", System.currentTimeMillis()).putLong("elapsed_before", 0L).apply()
    }

    fun pause(context: Context) {
        val total = elapsed(context)
        prefs(context).edit().putBoolean("running", false).putLong("elapsed_before", total).apply()
    }

    fun resume(context: Context) {
        prefs(context).edit().putBoolean("running", true).putLong("started_at", System.currentTimeMillis()).apply()
    }

    fun elapsed(context: Context): Long {
        val base = elapsedBefore(context)
        return if (running(context)) base + (System.currentTimeMillis() - startedAt(context)).coerceAtLeast(0L) else base
    }

    fun end(context: Context): Long {
        val total = elapsed(context)
        val key = dayKey()
        val p = prefs(context)
        p.edit().putLong("day_$key", p.getLong("day_$key", 0L) + total)
            .putBoolean("active", false).putBoolean("running", false)
            .putLong("started_at", 0L).putLong("elapsed_before", 0L).apply()
        return total
    }

    fun today(context: Context) = prefs(context).getLong("day_${dayKey()}", 0L)
    fun saveBlocked(context: Context, packages: Set<String>) {
        prefs(context).edit().putStringSet("blocked", packages.toSet()).apply()
    }

    fun dayTotal(context: Context, offset: Int): Long {
        val cal = java.util.Calendar.getInstance().apply { add(java.util.Calendar.DAY_OF_YEAR, -offset) }
        val key = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(cal.time)
        return prefs(context).getLong("day_$key", 0L)
    }

    private fun dayKey() = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
}
