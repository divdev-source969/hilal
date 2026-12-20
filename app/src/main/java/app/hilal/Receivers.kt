package app.hilal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import java.time.LocalDate

/** Fires at each prayer time: shows the notification and, if set, plays the adhan from the saved link. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val time = intent.getStringExtra("time") ?: ""
        val url = ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getString("adhan", "") ?: ""
        Notifier.show(ctx, name, time, silent = url.isNotBlank())
        if (url.isNotBlank()) AdhanPlayer.play(url)
    }
}

/** Reschedules the alarms after the phone restarts, using the saved city and cached times. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED) return
        val pending = goAsync()
        Thread {
            try {
                val y = LocalDate.now(Alarms.ZONE).year
                val pack = PrayerRepo.load(ctx, savedCity(ctx), listOf(y, y + 1))
                if (pack != null) Alarms.scheduleAll(ctx, pack.days)
            } finally {
                pending.finish()
            }
        }.start()
    }
}

object Notifier {
    private const val CHANNEL = "adhan"

    fun show(ctx: Context, name: String, time: String, silent: Boolean) {
        val nm = ctx.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, "Adhan", NotificationManager.IMPORTANCE_HIGH).apply {
                    description = "Prayer time alerts"
                }
            )
        }
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(ctx, CHANNEL)
        } else {
            @Suppress("DEPRECATION") Notification.Builder(ctx)
        }
        val n = builder
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle("$name · $time")
            .setContentText("It's time for $name")
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .apply { if (silent) setSound(null) }
            .build()
        try {
            nm.notify(name.hashCode(), n)
        } catch (_: SecurityException) {
            // Notification permission not granted yet.
        }
    }
}

/** Plays the adhan from an online link. Streams it, so it needs internet at prayer time. */
object AdhanPlayer {
    private var player: MediaPlayer? = null

    fun play(url: String) {
        try {
            player?.release()
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(url)
                setOnPreparedListener { it.start() }
                setOnCompletionListener {
                    it.release()
                    player = null
                }
                setOnErrorListener { mp, _, _ ->
                    mp.release()
                    player = null
                    true
                }
                prepareAsync()
            }
        } catch (_: Exception) {
            player = null
        }
    }
}
