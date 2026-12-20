package app.hilal

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.PowerManager
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.io.File

/** Plays the adhan: the chosen built-in sound, an imported file, or an online link. */
object Adhan {
    private val failedFlag = MutableStateFlow(false)

    /** True after a preview could not be played; the Settings screen shows a message for it. */
    val failed: StateFlow<Boolean> = failedFlag.asStateFlow()

    private var preview: MediaPlayer? = null

    fun choice(ctx: Context): String =
        ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getString("adhan_choice", "preset:1") ?: "preset:1"

    fun url(ctx: Context): String =
        ctx.getSharedPreferences("hilal", Context.MODE_PRIVATE).getString("adhan", "") ?: ""

    /**
     * Creates a player for [url] if it is set, otherwise for [choice]. [onDone] runs once with
     * true when the sound finishes, or false when it could not be played. The player is released
     * before [onDone] runs. Returns null when the player could not even be created.
     */
    fun create(ctx: Context, url: String, choice: String, onDone: (Boolean) -> Unit): MediaPlayer? {
        var finished = false
        fun done(ok: Boolean, mp: MediaPlayer) {
            if (finished) return
            finished = true
            mp.release()
            onDone(ok)
        }
        val mp = MediaPlayer()
        return try {
            mp.setWakeMode(ctx, PowerManager.PARTIAL_WAKE_LOCK)
            mp.setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build()
            )
            setSource(ctx, mp, url, choice)
            mp.setOnPreparedListener { it.start() }
            mp.setOnCompletionListener { done(true, it) }
            mp.setOnErrorListener { m, _, _ -> done(false, m); true }
            mp.prepareAsync()
            mp
        } catch (_: Exception) {
            if (!finished) {
                finished = true
                mp.release()
                onDone(false)
            }
            null
        }
    }

    /** Plays one sound from the Settings list (or the URL field) and reports whether it worked. */
    fun preview(ctx: Context, choice: String, url: String = "") {
        preview?.release()
        preview = null
        failedFlag.value = false
        preview = create(ctx, url, choice) { ok ->
            preview = null
            if (!ok) failedFlag.value = true
        }
    }

    /** True when the file is a real audio file the system can decode. Used before importing. */
    fun isPlayable(file: File): Boolean {
        val mp = MediaPlayer()
        return try {
            mp.setDataSource(file.absolutePath)
            mp.prepare()
            true
        } catch (_: Exception) {
            false
        } finally {
            mp.release()
        }
    }

    /** Where the chosen source comes from. Throws when the source is missing, so the caller reports it. */
    fun setSource(ctx: Context, mp: MediaPlayer, url: String, choice: String) {
        if (url.isNotBlank()) {
            mp.setDataSource(url)
            return
        }
        if (choice == "custom") {
            val f = customAdhanFile(ctx)
            require(f.exists()) { "imported adhan file is missing" }
            mp.setDataSource(f.absolutePath)
            return
        }
        val raw = ADHAN_PRESETS.firstOrNull { "preset:${it.id}" == choice }?.raw ?: ADHAN_PRESETS[0].raw
        ctx.resources.openRawResourceFd(raw).use { fd ->
            mp.setDataSource(fd.fileDescriptor, fd.startOffset, fd.length)
        }
    }
}
