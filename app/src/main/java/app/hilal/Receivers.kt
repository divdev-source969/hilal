package app.hilal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import java.time.LocalDate

/** Fires at each prayer time: shows the notification and plays the adhan. */
class PrayerReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        val name = intent.getStringExtra("name") ?: return
        val time = intent.getStringExtra("time") ?: ""
        val url = ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getString("adhan", "") ?: ""
        Notifier.show(ctx, name, time)
        AdhanPlayer.play(ctx, url)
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

    /** [key] is the prayer key from the data ("Fajr", ...); the text is shown in the app language. */
    fun show(ctx: Context, key: String, time: String) {
        val c = Lang.wrap(ctx)
        val nm = c.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, c.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = c.getString(R.string.notif_channel_desc)
                }
            )
        }
        val label = c.getString(prayerRes(key))
        val n = Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(c.getString(R.string.notif_title, label, time))
            .setContentText(c.getString(R.string.notif_text, label))
            .setCategory(Notification.CATEGORY_ALARM)
            .setAutoCancel(true)
            .setSound(null) // the adhan audio plays instead
            .build()
        try {
            nm.notify(key.hashCode(), n)
        } catch (_: SecurityException) {
            // Notification permission not granted yet.
        }
    }
}

/** Plays the adhan: the link the user saved, or the built-in recording when no link is set. */
object AdhanPlayer {
    private var player: MediaPlayer? = null

    /** At prayer time: the online link if one is saved, otherwise the sound the user chose. */
    fun play(ctx: Context, url: String) = start(ctx, url, currentChoice(ctx))

    /** One-click test of a single sound. [choice] is "preset:<id>" or "custom". */
    fun preview(ctx: Context, choice: String) = start(ctx, "", choice)

    private fun currentChoice(ctx: Context): String =
        ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getString("adhan_choice", "preset:1") ?: "preset:1"

    private fun start(ctx: Context, url: String, choice: String) {
        try {
            player?.release()
            player = null
            val mp = MediaPlayer()
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            val imported = customAdhanFile(ctx)
            when {
                url.isNotBlank() -> mp.setDataSource(url)
                choice == "custom" && imported.exists() -> mp.setDataSource(imported.absolutePath)
                else -> {
                    val raw = ADHAN_PRESETS.firstOrNull { "preset:${it.id}" == choice }?.raw ?: ADHAN_PRESETS[0].raw
                    ctx.resources.openRawResourceFd(raw).use { fd ->
                        mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
                    }
                }
            }
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener {
                it.release()
                if (player === it) player = null
            }
            mp.setOnErrorListener { m, _, _ ->
                m.release()
                if (player === m) player = null
                true
            }
            player = mp
            mp.prepareAsync()
        } catch (_: Exception) {
            player = null
        }
    }
}
