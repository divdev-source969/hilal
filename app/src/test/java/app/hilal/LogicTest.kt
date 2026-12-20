package app.hilal

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime

class LogicTest {
    private val day = LocalDate.of(2027, 3, 10)

    private fun times(fajr: String, dhuhr: String, asr: String, maghrib: String, isha: String) = mapOf(
        "Fajr" to fajr, "Sunrise" to "07:00", "Dhuhr" to dhuhr, "Asr" to asr, "Maghrib" to maghrib, "Isha" to isha,
    )

    @Test
    fun nextPrayer_picksFirstPrayerAfterNow() {
        val days = listOf(DayTimes(day, times("05:10", "12:30", "15:45", "18:20", "19:50"), "x"))
        val next = nextPrayer(days, LocalDateTime.of(day, java.time.LocalTime.of(13, 0)))
        assertEquals("Asr", next?.name)
        assertEquals("15:45", next?.time)
    }

    @Test
    fun nextPrayer_skipsSunrise() {
        val days = listOf(DayTimes(day, times("05:10", "12:30", "15:45", "18:20", "19:50"), "x"))
        val next = nextPrayer(days, LocalDateTime.of(day, java.time.LocalTime.of(5, 30)))
        assertEquals("Dhuhr", next?.name)
    }

    @Test
    fun nextPrayer_rollsOverToNextDay() {
        val days = listOf(
            DayTimes(day, times("05:10", "12:30", "15:45", "18:20", "19:50"), "x"),
            DayTimes(day.plusDays(1), times("05:09", "12:31", "15:46", "18:21", "19:51"), "x"),
        )
        val next = nextPrayer(days, LocalDateTime.of(day, java.time.LocalTime.of(23, 0)))
        assertEquals("Fajr", next?.name)
        assertEquals(day.plusDays(1), next?.at?.toLocalDate())
    }

    @Test
    fun nextPrayer_nullWhenNoTimesKnown() {
        assertNull(nextPrayer(emptyList(), LocalDateTime.of(day, java.time.LocalTime.NOON)))
    }

    @Test
    fun parseTime_rejectsMalformedText() {
        assertNull(parseTime(day, "not a time"))
        assertEquals(LocalDateTime.of(day, java.time.LocalTime.of(5, 10)), parseTime(day, "05:10"))
    }

    @Test
    fun alarmCode_isUniquePerDayAndPrayer() {
        val codes = HashSet<Int>()
        for (d in 0 until 400) {
            for (p in 0 until 5) {
                assertTrue("duplicate alarm code", codes.add(alarmCode(day.plusDays(d.toLong()), p)))
            }
        }
    }

    @Test
    fun alarmCode_differsBetweenNeighbouringDays() {
        assertNotEquals(alarmCode(day, 4), alarmCode(day.plusDays(1), 0))
    }

    @Test
    fun qiblaBearing_fromAlgiersPointsEastSoutheast() {
        // Great-circle bearing from Algiers (36.75N, 3.06E) to Makkah is about 105 degrees.
        val b = qiblaBearing(36.75, 3.06)
        assertTrue("bearing was $b", b > 102.0 && b < 108.0)
    }

    @Test
    fun qiblaBearing_isWithinZeroToThreeSixty() {
        for (lat in listOf(-50.0, 0.0, 36.0, 60.0)) {
            for (lng in listOf(-120.0, 0.0, 3.0, 150.0)) {
                val b = qiblaBearing(lat, lng)
                assertTrue("bearing $b out of range", b >= 0.0 && b < 360.0)
            }
        }
    }
}
