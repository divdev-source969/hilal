package app.hilal

import android.app.Application
import android.content.Context
import android.net.Uri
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
import java.util.Locale

enum class LoadStatus { LOADING, NEED_INTERNET, READY }

class HilalVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("hilal", Context.MODE_PRIVATE)

    var setupDone by mutableStateOf(prefs.getBoolean("setup_done", false))
        private set

    var lang by mutableStateOf(Lang.code(app))
        private set
    val locale: Locale get() = Lang.locale(lang)

    var cityIndex by mutableIntStateOf(prefs.getInt("city", 0).coerceIn(0, CITIES.lastIndex))
        private set
    val city: City get() = CITIES[cityIndex]

    var days by mutableStateOf<List<DayTimes>>(emptyList())
        private set
    var lat by mutableStateOf(0.0)
        private set
    var lng by mutableStateOf(0.0)
        private set
    var status by mutableStateOf(LoadStatus.LOADING)
        private set
    var calMonth by mutableStateOf(YearMonth.now(Alarms.ZONE))
        private set
    var adhanUrl by mutableStateOf(prefs.getString("adhan", "") ?: "")
        private set

    init {
        if (setupDone) reload()
    }

    fun reload() {
        viewModelScope.launch {
            status = LoadStatus.LOADING
            val y = LocalDate.now(Alarms.ZONE).year
            val pack = withContext(Dispatchers.IO) { PrayerRepo.load(app, city, listOf(y, y + 1)) }
            if (pack == null) {
                days = emptyList()
                status = LoadStatus.NEED_INTERNET
                return@launch
            }
            days = pack.days
            lat = pack.lat
            lng = pack.lng
            status = LoadStatus.READY
            withContext(Dispatchers.IO) { Alarms.scheduleAll(app, pack.days) }
        }
    }

    fun selectCity(i: Int) {
        prefs.edit().putInt("city", i).apply()
        cityIndex = i
        reload()
    }

    fun setLanguage(code: String) {
        prefs.edit().putString("lang", code).apply()
        lang = code
    }

    fun finishSetup() {
        prefs.edit().putBoolean("setup_done", true).apply()
        setupDone = true
    }

    /** "preset:<id>" for a built-in sound, or "custom" for the imported file. */
    var adhanChoice by mutableStateOf(prefs.getString("adhan_choice", "preset:1") ?: "preset:1")
        private set
    var hasCustom by mutableStateOf(customAdhanFile(app).exists())
        private set

    fun chooseAdhan(choice: String) {
        prefs.edit().putString("adhan_choice", choice).apply()
        adhanChoice = choice
    }

    /** Copies a sound the user picked into the app's own storage, then selects it. */
    fun importCustom(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                try {
                    app.contentResolver.openInputStream(uri)?.use { input ->
                        customAdhanFile(app).outputStream().use { out -> input.copyTo(out) }
                    }
                    true
                } catch (_: Exception) {
                    false
                }
            }
            if (ok) {
                hasCustom = true
                chooseAdhan("custom")
            }
        }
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
