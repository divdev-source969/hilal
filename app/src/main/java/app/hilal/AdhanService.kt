package app.hilal

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaPlayer
import android.os.IBinder
import androidx.core.app.ServiceCompat

/**
 * Plays the adhan at prayer time. Running as a foreground "media playback" service keeps the
 * sound playing when the phone is asleep or the app is closed, which a plain BroadcastReceiver
 * cannot do. If an online link fails, it plays the chosen local sound instead.
 */
class AdhanService : Service() {
    private var player: MediaPlayer? = null
    private var prayerKey = "Fajr"
    private var prayerTime = ""

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        prayerKey = intent?.getStringExtra("name") ?: "Fajr"
        prayerTime = intent?.getStringExtra("time") ?: ""

        try {
            ServiceCompat.startForeground(
                this,
                Notifier.SERVICE_ID,
                Notifier.playing(this, prayerKey, prayerTime),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
            )
        } catch (_: Exception) {
            // Foreground start refused by the system: still try to play, and post the alert at the end.
        }

        player?.release()
        player = null
        play(Adhan.url(this), Adhan.choice(this))
        return START_NOT_STICKY
    }

    private fun play(url: String, choice: String) {
        player = Adhan.create(this, url, choice) { ok ->
            player = null
            if (!ok && url.isNotBlank()) {
                // The online link failed (offline or bad link): fall back to the chosen local sound.
                play("", choice)
            } else {
                finish()
            }
        }
    }

    private fun finish() {
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        Notifier.alert(this, prayerKey, prayerTime)
        stopSelf()
    }

    override fun onDestroy() {
        player?.release()
        player = null
        super.onDestroy()
    }
}
