package app.hilal

import android.app.Application
import android.content.Context
import android.net.Uri
import androidx.core.app.NotificationManagerCompat
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.Locale

enum class LoadStatus { LOADING, NEED_INTERNET, READY }

class HilalVM(private val app: Application) : AndroidViewModel(app) {
    private val prefs = app.getSharedPreferences("hilal", Context.MODE_PRIVATE)

    /** Serializes loads, so two city changes can never leave the alarms of the older one behind. */
    private val loadLock = Mutex()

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

    /** "preset:<id>" for a built-in sound, or "custom" for the imported file. */
    var adhanChoice by mutableStateOf(prefs.getString("adhan_choice", "preset:1") ?: "preset:1")
        private set
    var hasCustom by mutableStateOf(customAdhanFile(app).exists())
        private set

    /** Set when an imported file could not be played, so the Settings screen can say so. */
    var importFailed by mutableStateOf(false)
        private set
    /** Set when the online link does not start with http:// or https://. */
    var urlInvalid by mutableStateOf(false)
        private set

    /** False on Android 12+ while the user has not allowed exact alarms. */
    var exactAlarms by mutableStateOf(Alarms.canExact(app))
        private set
    /** False while notifications are turned off for the app. */
    var notifOn by mutableStateOf(NotificationManagerCompat.from(app).areNotificationsEnabled())
        private set

    init {
        if (setupDone) reload()
    }

    /** Re-checks permissions the user can change in system settings (called when the app comes back to the front). */
    fun refreshPermissions() {
        val now = Alarms.canExact(app)
        val gained = now && !exactAlarms
        exactAlarms = now
        notifOn = NotificationManagerCompat.from(app).areNotificationsEnabled()
        // Exact alarms were just allowed: re-set the alarms so they become exact.
        if (gained && setupDone) reload()
    }

    /** Loads the current and next year for the selected city and sets the prayer alarms from them. */
    fun reload() {
        viewModelScope.launch {
            loadLock.withLock {
                status = LoadStatus.LOADING
                val y = LocalDate.now(Alarms.ZONE).year
                val pack = withContext(Dispatchers.IO) { PrayerRepo.load(app, city, listOf(y, y + 1)) }
                if (pack == null) {
                    days = emptyList()
                    status = LoadStatus.NEED_INTERNET
                    // No times for this city means no alarms; this also clears any older city's alarms.
                    withContext(Dispatchers.IO) { Alarms.cancelAll(app) }
                    return@withLock
                }
                days = pack.days
                lat = pack.lat
                lng = pack.lng
                status = LoadStatus.READY
                withContext(Dispatchers.IO) {
                    Alarms.scheduleAll(app, pack.days)
                    Alarms.scheduleDailyRefresh(app)
                }
            }
        }
    }

    /** Switching city cancels the old city's alarms straight away, then loads the new city. */
    fun selectCity(i: Int) {
        Alarms.cancelAll(app)
        prefs.edit().putInt("city", i).apply()
        cityIndex = i
        days = emptyList()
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

    fun chooseAdhan(choice: String) {
        prefs.edit().putString("adhan_choice", choice).apply()
        adhanChoice = choice
    }

    /**
     * Copies the picked file into the app, checks the system can play it, and only then selects it.
     * A file that cannot be read or played is reported and nothing is changed.
     */
    fun importCustom(uri: Uri) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                val tmp = File(app.filesDir, "custom_adhan.tmp")
                try {
                    val copied = app.contentResolver.openInputStream(uri)?.use { input ->
                        tmp.outputStream().use { out -> input.copyTo(out) }
                        true
                    } ?: false
                    if (!copied || tmp.length() == 0L) return@withContext false
                    if (!Adhan.isPlayable(tmp)) return@withContext false
                    val target = customAdhanFile(app)
                    if (!tmp.renameTo(target)) return@withContext false
                    true
                } catch (_: Exception) {
                    false
                } finally {
                    if (tmp.exists()) tmp.delete()
                }
            }
            if (ok) {
                importFailed = false
                hasCustom = true
                chooseAdhan("custom")
            } else {
                importFailed = true
            }
        }
    }

    /** Saves the online link. Empty clears it; anything else must be an http or https address. */
    fun saveAdhan(url: String): Boolean {
        val clean = url.trim()
        if (clean.isNotEmpty() && !(clean.startsWith("http://") || clean.startsWith("https://"))) {
            urlInvalid = true
            return false
        }
        urlInvalid = false
        prefs.edit().putString("adhan", clean).apply()
        adhanUrl = clean
        return true
    }

    fun shiftMonth(delta: Long) {
        calMonth = calMonth.plusMonths(delta)
    }
}
