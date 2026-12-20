package app.hilal

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

class YearPack(val lat: Double, val lng: Double, val days: List<DayTimes>)

/**
 * Prayer times from the Aladhan API (method 19 = Algeria). Each year is fetched once
 * and cached on the phone, so the app keeps working offline after the first download.
 */
object PrayerRepo {
    private const val METHOD = 19

    /** Returns current year and next year for [city], from cache when possible. */
    fun load(ctx: Context, city: City, years: List<Int>): YearPack? {
        val days = mutableListOf<DayTimes>()
        var lat = 0.0
        var lng = 0.0
        for (y in years) {
            val pack = readCache(ctx, city, y) ?: fetchYear(city, y)?.also { writeCache(ctx, city, y, it) } ?: continue
            days += pack.days
            lat = pack.lat
            lng = pack.lng
        }
        return if (days.isEmpty()) null else YearPack(lat, lng, days)
    }

    private fun cacheFile(ctx: Context, city: City, year: Int) =
        File(ctx.filesDir, "cal_${city.api.replace(' ', '_')}_$year.json")

    private fun readCache(ctx: Context, city: City, year: Int): YearPack? = try {
        val f = cacheFile(ctx, city, year)
        if (f.exists()) fromJson(JSONObject(f.readText())) else null
    } catch (_: Exception) {
        null
    }

    private fun writeCache(ctx: Context, city: City, year: Int, pack: YearPack) {
        try {
            cacheFile(ctx, city, year).writeText(toJson(pack).toString())
        } catch (_: Exception) {
        }
    }

    private fun fetchYear(city: City, year: Int): YearPack? {
        val days = mutableListOf<DayTimes>()
        var lat = 0.0
        var lng = 0.0
        val cityParam = URLEncoder.encode(city.api, "UTF-8")
        for (month in 1..12) {
            val url = "https://api.aladhan.com/v1/calendarByCity?city=$cityParam&country=Algeria" +
                "&method=$METHOD&month=$month&year=$year"
            val body = get(url) ?: return null
            val data = JSONObject(body).optJSONArray("data") ?: return null
            for (i in 0 until data.length()) {
                val item = data.getJSONObject(i)
                val g = item.getJSONObject("date").getJSONObject("gregorian").getString("date")
                val date = LocalDate.of(g.substring(6, 10).toInt(), g.substring(3, 5).toInt(), g.substring(0, 2).toInt())
                val t = item.getJSONObject("timings")
                val times = mapOf(
                    "Fajr" to t.getString("Fajr").substringBefore(' '),
                    "Sunrise" to t.getString("Sunrise").substringBefore(' '),
                    "Dhuhr" to t.getString("Dhuhr").substringBefore(' '),
                    "Asr" to t.getString("Asr").substringBefore(' '),
                    "Maghrib" to t.getString("Maghrib").substringBefore(' '),
                    "Isha" to t.getString("Isha").substringBefore(' '),
                )
                val h = item.getJSONObject("date").getJSONObject("hijri")
                val hijri = "${h.getString("day")} ${h.getJSONObject("month").getString("en")} ${h.getString("year")} AH"
                days += DayTimes(date, times, hijri)
                if (lat == 0.0) {
                    val meta = item.getJSONObject("meta")
                    lat = meta.getDouble("latitude")
                    lng = meta.getDouble("longitude")
                }
            }
        }
        return YearPack(lat, lng, days)
    }

    private fun get(url: String): String? = try {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 15_000
        c.readTimeout = 15_000
        c.inputStream.bufferedReader().use { it.readText() }.also { c.disconnect() }
    } catch (_: Exception) {
        null
    }

    private fun toJson(pack: YearPack): JSONObject {
        val arr = JSONArray()
        for (d in pack.days) {
            val times = JSONObject()
            d.times.forEach { (k, v) -> times.put(k, v) }
            arr.put(JSONObject().put("date", d.date.toString()).put("hijri", d.hijri).put("times", times))
        }
        return JSONObject().put("lat", pack.lat).put("lng", pack.lng).put("days", arr)
    }

    private fun fromJson(o: JSONObject): YearPack {
        val arr = o.getJSONArray("days")
        val days = (0 until arr.length()).map { i ->
            val item = arr.getJSONObject(i)
            val t = item.getJSONObject("times")
            val times = t.keys().asSequence().associateWith { t.getString(it) }
            DayTimes(LocalDate.parse(item.getString("date")), times, item.getString("hijri"))
        }
        return YearPack(o.getDouble("lat"), o.getDouble("lng"), days)
    }
}
