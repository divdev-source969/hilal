package app.hilal

import android.app.Application
import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth

class HilalVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("hilal", Context.MODE_PRIVATE)

    var cityIndex by mutableIntStateOf(prefs.getInt("city", 0).coerceIn(0, CITIES.lastIndex))
        private set
    val city: City get() = CITIES[cityIndex]

    var days by mutableStateOf<List<DayTimes>>(emptyList())
        private set
    var lat by mutableStateOf(0.0)
        private set
    var lng by mutableStateOf(0.0)
        private set
    var status by mutableStateOf("Loading prayer times…")
        private set
    var calMonth by mutableStateOf(YearMonth.now(Alarms.ZONE))
        private set
    var adhanUrl by mutableStateOf(prefs.getString("adhan", "") ?: "")
        private set

    init {
        reload()
    }

    fun reload() {
        viewModelScope.launch {
            status = "Loading prayer times…"
            val y = LocalDate.now(Alarms.ZONE).year
            val pack = withContext(Dispatchers.IO) { PrayerRepo.load(app, city, listOf(y, y + 1)) }
            if (pack == null) {
                days = emptyList()
                status = "No prayer times yet. Connect to the internet once."
                return@launch
            }
            days = pack.days
            lat = pack.lat
            lng = pack.lng
            status = ""
            withContext(Dispatchers.IO) { Alarms.scheduleAll(app, pack.days) }
        }
    }

    fun selectCity(i: Int) {
        prefs.edit().putInt("city", i).apply()
        cityIndex = i
        reload()
    }

    fun saveAdhan(url: String) {
        val clean = url.trim()
        prefs.edit().putString("adhan", clean).apply()
        adhanUrl = clean
    }

    fun shiftMonth(delta: Long) {
        calMonth = calMonth.plusMonths(delta)
    }
}
