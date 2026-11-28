package com.mfouad.almushaf.feature.reader

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.SoundPool
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext

/** The rules for the page-turn sound, kept apart from Android so they can be tested. */
object PageTurnSoundRules {
    /**
     * @param ringerNormal the device is not in silent or vibrate mode
     * @param recitationPlaying a recitation is sounding; the paper sound must never talk over it
     */
    fun shouldPlay(enabled: Boolean, ringerNormal: Boolean, recitationPlaying: Boolean): Boolean =
        enabled && ringerNormal && !recitationPlaying
}

/** Plays the short paper sound of a page turn. */
class PageTurnSound(private val context: Context) {
    private val audio = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(2)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()
    private var loaded = false
    private val id = pool.load(context, R.raw.page_turn, 1)

    init {
        pool.setOnLoadCompleteListener { _, _, status -> loaded = status == 0 }
    }

    fun play(enabled: Boolean, recitationPlaying: Boolean) {
        val ringerNormal = audio.ringerMode == AudioManager.RINGER_MODE_NORMAL
        if (loaded && PageTurnSoundRules.shouldPlay(enabled, ringerNormal, recitationPlaying)) {
            pool.play(id, VOLUME, VOLUME, 1, 0, 1f)
        }
    }

    fun release() = pool.release()
}

@Composable
internal fun rememberPageTurnSound(): PageTurnSound {
    val context = LocalContext.current.applicationContext
    val sound = remember { PageTurnSound(context) }
    DisposableEffect(sound) { onDispose { sound.release() } }
    return sound
}

/** True when the system "remove animations" setting is on: the curl falls back to a plain slide. */
internal fun animationsRemoved(context: Context): Boolean =
    Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f

/** Loudness of the page-turn sound, as a share of the system-sounds volume. Kept very quiet: lowered twice at the owner's request. */
private const val VOLUME = 0.07f
