package app.hilal

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

/** Fired by an exact alarm at each prayer time. It hands the work to [AdhanService], which keeps running. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val time = intent.getStringExtra("time") ?: ""
        val service = Intent(ctx, AdhanService::class.java)
            .putExtra("name", name)
            .putExtra("time", time)
        try {
            ContextCompat.startForegroundService(ctx, service)
        } catch (_: Exception) {
            // The system refused to start the service. At least show the prayer alert.
            Notifier.alert(ctx, name, time)
        }
    }
}

/** Runs after boot, an app update, or a clock/timezone change, since those clear or shift the alarms. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val action = intent.action ?: return
        if (action !in RESCHEDULE_ACTIONS) return
        val pending = goAsync()
        Thread {
            try {
                Refresh.run(ctx)
            } finally {
                pending.finish()
            }
        }.start()
    }

    companion object {
        private val RESCHEDULE_ACTIONS = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
        )
    }
}

/** The daily refresh alarm (00:10 Algeria time): fetches the newest times and rebuilds the alarm window. */
class RefreshReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        // Queue tomorrow's refresh first, so the chain continues even if this run fails.
        Alarms.scheduleDailyRefresh(ctx)
        val pending = goAsync()
        Thread {
            try {
                Refresh.run(ctx)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

/** Loads the saved city's times (cache first, network when needed) and sets the alarms from them. */
object Refresh {
    /** Returns false when no times are known for the saved city, and keeps the current alarms then. */
    fun run(ctx: Context): Boolean {
        val y = java.time.LocalDate.now(ALGERIA_ZONE).year
        val pack = PrayerRepo.load(ctx, savedCity(ctx), listOf(y, y + 1)) ?: return false
        Alarms.scheduleAll(ctx, pack.days)
        Alarms.scheduleDailyRefresh(ctx)
        return true
    }
}
