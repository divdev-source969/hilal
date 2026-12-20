package app.hilal

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

object Alarms {
    /** Algeria local time, so alarms follow the prayer times whatever the phone's timezone. */
    val ZONE: ZoneId = ZoneId.of("Africa/Algiers")

    /** Schedules a prayer alarm for every prayer in the next [horizonDays] days. */
    fun scheduleAll(ctx: Context, days: List<DayTimes>, horizonDays: Long = 14) {
        val am = ctx.getSystemService(AlarmManager::class.java) ?: return
        val now = System.currentTimeMillis()
        val today = LocalDate.now(ZONE)
        for (d in days) {
            if (d.date.isBefore(today) || d.date.isAfter(today.plusDays(horizonDays))) continue
            for ((idx, name) in PRAYERS.withIndex()) {
                val t = d.times[name] ?: continue
                val at = LocalDateTime.of(d.date, LocalTime.parse(t)).atZone(ZONE).toInstant().toEpochMilli()
                if (at <= now) continue
                val code = (d.date.toEpochDay() * 10 + idx).toInt()
                val intent = Intent(ctx, PrayerReceiver::class.java)
                    .putExtra("name", name)
                    .putExtra("time", t)
                val pi = PendingIntent.getBroadcast(
                    ctx, code, intent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                )
                val exactAllowed = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || am.canScheduleExactAlarms()
                if (exactAllowed) {
                    am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                } else {
                    am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, at, pi)
                }
            }
        }
    }
}
