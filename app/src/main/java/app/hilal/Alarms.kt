package app.hilal

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate

/**
 * Prayer alarms. Every alarm this app sets is recorded, so a city change or a refresh can cancel
 * all of them before scheduling again. A daily refresh alarm keeps the window rolling forward.
 */
object Alarms {
    /** Algeria local time, so alarms follow the prayer times whatever the phone's timezone. */
    val ZONE = ALGERIA_ZONE

    private const val PREFS = "hilal"
    private const val KEY_CODES = "alarm_codes"
    private const val REFRESH_CODE = 7001

    private fun manager(ctx: Context): AlarmManager? = ctx.getSystemService(AlarmManager::class.java)

    /** True when exact alarms are allowed (always true before Android 12). */
    fun canExact(ctx: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return manager(ctx)?.canScheduleExactAlarms() ?: false
    }

    private fun prayerIntent(ctx: Context, name: String, time: String) =
        Intent(ctx, PrayerReceiver::class.java).putExtra("name", name).putExtra("time", time)

    /** Cancels every prayer alarm this app has set. */
    fun cancelAll(ctx: Context) {
        val am = manager(ctx)
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val codes = HashSet(prefs.getStringSet(KEY_CODES, emptySet()) ?: emptySet())
        for (c in codes) {
            val code = c.toIntOrNull() ?: continue
            val existing = PendingIntent.getBroadcast(
                ctx, code, Intent(ctx, PrayerReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (existing != null) {
                am?.cancel(existing)
                existing.cancel()
            }
        }
        prefs.edit().remove(KEY_CODES).apply()
    }

    /**
     * Replaces all prayer alarms with the prayers in [days] that fall within the next
     * [ALARM_HORIZON_DAYS] days. Earlier alarms (for another city or an old window) are cancelled first.
     */
    fun scheduleAll(ctx: Context, days: List<DayTimes>) {
        val am = manager(ctx) ?: return
        cancelAll(ctx)
        val now = System.currentTimeMillis()
        val today = LocalDate.now(ZONE)
        val until = today.plusDays(ALARM_HORIZON_DAYS)
        val codes = HashSet<String>()
        for (d in days) {
            if (d.date.isBefore(today) || d.date.isAfter(until)) continue
            PRAYERS.forEachIndexed { idx, name ->
                val t = d.times[name] ?: return@forEachIndexed
                val at = parseTime(d.date, t)?.atZone(ZONE)?.toInstant()?.toEpochMilli() ?: return@forEachIndexed
                if (at <= now) return@forEachIndexed
                val code = alarmCode(d.date, idx)
                val pi = PendingIntent.getBroadcast(
                    ctx, code, prayerIntent(ctx, name, t),
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                if (canExact(ctx)) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    // Without exact-alarm permission the prayer can ring a few minutes late. The Today screen says so.
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
                codes += code.toString()
            }
        }
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putStringSet(KEY_CODES, codes).apply()
    }

    /** Sets the next daily refresh for 00:10 Algeria time. */
    fun scheduleDailyRefresh(ctx: Context) {
        val am = manager(ctx) ?: return
        val next = LocalDate.now(ZONE).plusDays(1).atTime(0, 10).atZone(ZONE).toInstant().toEpochMilli()
        val pi = PendingIntent.getBroadcast(
            ctx, REFRESH_CODE, Intent(ctx, RefreshReceiver::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, next, pi)
    }
}
