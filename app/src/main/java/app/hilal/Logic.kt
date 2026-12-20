package app.hilal

import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

// Pure Kotlin (no Android classes) so these rules can be unit tested on the JVM.

/** Algeria local time, so alarms follow the prayer times whatever the phone's timezone. */
val ALGERIA_ZONE: ZoneId = ZoneId.of("Africa/Algiers")

/** How many days ahead prayer alarms are set. A daily refresh keeps this window rolling forward. */
const val ALARM_HORIZON_DAYS = 60L

data class Next(val name: String, val time: String, val at: LocalDateTime)

/** The first prayer after [now] (Fajr to Isha, Sunrise excluded), or null when no times are known. */
fun nextPrayer(days: List<DayTimes>, now: LocalDateTime): Next? {
    for (d in days.sortedBy { it.date }) {
        for (name in PRAYERS) {
            val t = d.times[name] ?: continue
            val at = parseTime(d.date, t) ?: continue
            if (at.isAfter(now)) return Next(name, t, at)
        }
    }
    return null
}

/** "HH:mm" on [date] as a local date-time, or null when the text is not a valid time. */
fun parseTime(date: LocalDate, hm: String): LocalDateTime? = try {
    LocalDateTime.of(date, LocalTime.parse(hm))
} catch (_: Exception) {
    null
}

/** A unique alarm request code per (date, prayer). Different days and prayers never share one. */
fun alarmCode(date: LocalDate, prayerIndex: Int): Int = (date.toEpochDay() * 10 + prayerIndex).toInt()

/** Initial bearing from (lat, lng) to the Kaaba, in degrees from true north. */
fun qiblaBearing(lat: Double, lng: Double): Double {
    val kLat = Math.toRadians(21.4225)
    val kLng = Math.toRadians(39.8262)
    val phi = Math.toRadians(lat)
    val dl = kLng - Math.toRadians(lng)
    val y = sin(dl)
    val x = cos(phi) * tan(kLat) - sin(phi) * cos(dl)
    return (Math.toDegrees(atan2(y, x)) + 360.0) % 360.0
}
