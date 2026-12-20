package app.hilal

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context

/** Prayer notifications. The sound itself is played by [AdhanService], so notifications stay silent. */
object Notifier {
    private const val CHANNEL = "adhan"

    private fun manager(c: Context): NotificationManager? {
        val nm = c.getSystemService(NotificationManager::class.java) ?: return null
        if (nm.getNotificationChannel(CHANNEL) == null) {
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL, c.getString(R.string.notif_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                    description = c.getString(R.string.notif_channel_desc)
                    setSound(null, null)
                }
            )
        }
        return nm
    }

    /** The ongoing notification shown while the adhan plays. */
    fun playing(ctx: Context, key: String, time: String): Notification {
        val c = Lang.wrap(ctx)
        manager(c)
        return build(c, key, time, ongoing = true)
    }

    /** Posts the prayer alert once the adhan has finished (or could not play). */
    fun alert(ctx: Context, key: String, time: String) {
        val c = Lang.wrap(ctx)
        val nm = manager(c) ?: return
        try {
            nm.notify(key.hashCode(), build(c, key, time, ongoing = false))
        } catch (_: SecurityException) {
            // Notification permission is not granted; the adhan still plays.
        }
    }

    private fun build(c: Context, key: String, time: String, ongoing: Boolean): Notification {
        val label = c.getString(prayerRes(key))
        return Notification.Builder(c, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(c.getString(R.string.notif_title, label, time))
            .setContentText(c.getString(R.string.notif_text, label))
            .setCategory(Notification.CATEGORY_ALARM)
            .setOngoing(ongoing)
            .setAutoCancel(!ongoing)
            .setSound(null)
            .build()
    }

    /** Notification id used by the foreground service while the adhan plays. */
    const val SERVICE_ID = 1001
}
