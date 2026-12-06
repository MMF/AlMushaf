package com.mfouad.almushaf.feature.wordtools

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import com.mfouad.almushaf.core.model.AyahKey
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.Locale
import javax.inject.Inject

/**
 * Says one word of the Quran aloud, from Quran.com's word-by-word recordings
 * (audio.qurancdn.com/wbw/SSS_AAA_WWW.mp3: surah, ayah and word, three digits each).
 * The recording is streamed and nothing is kept. A recitation that is playing gives way for
 * the length of the word and carries on after it.
 */
class WordPronouncer @Inject constructor(@ApplicationContext private val context: Context) {
    private var player: MediaPlayer? = null
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_MEDIA).setContentType(AudioAttributes.CONTENT_TYPE_SPEECH).build()
    private val focus = AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN_TRANSIENT).setAudioAttributes(attributes).build()

    /** @param onEnd called once, with whether the word was heard to its end */
    fun say(key: AyahKey, position: Int, onEnd: (ok: Boolean) -> Unit) {
        stop()
        var ended = false
        fun end(ok: Boolean) {
            if (ended) return
            ended = true
            stop()
            onEnd(ok)
        }
        val p = MediaPlayer()
        player = p
        try {
            p.setAudioAttributes(attributes)
            p.setDataSource(url(key, position))
            p.setOnPreparedListener {
                audio.requestAudioFocus(focus)
                it.start()
            }
            p.setOnCompletionListener { end(true) }
            p.setOnErrorListener { _, _, _ ->
                end(false)
                true
            }
            p.prepareAsync()
        } catch (_: Exception) {
            end(false)
        }
    }

    fun stop() {
        player?.let {
            runCatching { it.release() }
            audio.abandonAudioFocusRequest(focus)
        }
        player = null
    }

    companion object {
        fun url(key: AyahKey, position: Int): String =
            String.format(Locale.ROOT, "https://audio.qurancdn.com/wbw/%03d_%03d_%03d.mp3", key.surah, key.ayah, position)
    }
}
