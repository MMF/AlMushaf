package com.mfouad.almushaf.core.audio

import android.content.Context
import android.net.Uri
import androidx.annotation.OptIn
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Plays a few seconds of a reciter so a voice can be chosen by ear: "al-hamdu lillahi rabbi
 * l-'alamin" (al-Fatihah 1:2), cut from that reciter's al-Fatihah file. Separate from
 * [PlaybackEngine]: no notification, no mini player, nothing remembered as last listened.
 */
@Singleton
class ReciterSampler @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reciters: ReciterRepository,
    private val timings: TimingRepository,
) {
    /** Id of the reciter being heard, or 0. */
    private val _playing = MutableStateFlow(0)
    val playing: StateFlow<Int> = _playing.asStateFlow()

    /** Id of the reciter whose sample is still being fetched, or 0. */
    private val _loading = MutableStateFlow(0)
    val loading: StateFlow<Int> = _loading.asStateFlow()

    private var player: ExoPlayer? = null

    @OptIn(UnstableApi::class)
    private fun player(): ExoPlayer = player ?: ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            // The files are constant-bitrate MP3s without a seek table: without this the start of the clip is approximate.
            DefaultMediaSourceFactory(context, DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)),
        )
        .build()
        .also { p ->
            p.addListener(object : Player.Listener {
                override fun onPlaybackStateChanged(state: Int) {
                    if (state == Player.STATE_READY) _loading.value = 0
                    if (state == Player.STATE_ENDED) stop()
                }

                override fun onPlayerError(error: PlaybackException) = stop()
            })
            player = p
        }

    /** Plays [reciterId]'s sample, or stops it when it is the one already playing. */
    suspend fun toggle(reciterId: Int) {
        if (_playing.value == reciterId) {
            stop()
            return
        }
        stop()
        val reciter = reciters.reciter(reciterId) ?: return
        _playing.value = reciterId
        _loading.value = reciterId
        val clip = clip(reciter)
        // Another reciter may have been asked for while this one's timings were fetched.
        if (_playing.value != reciterId) return
        val local = reciters.audioFile(reciterId, 1)
        val uri = if (local.isFile) Uri.fromFile(local) else Uri.parse(reciter.urls.firstOrNull() ?: return stop())
        val item = MediaItem.Builder()
            .setUri(uri)
            .setClippingConfiguration(
                MediaItem.ClippingConfiguration.Builder()
                    .setStartPositionMs(clip.first)
                    .setEndPositionMs(clip.last)
                    .build(),
            )
            .build()
        player().apply {
            setMediaItem(item)
            prepare()
            play()
        }
    }

    fun stop() {
        player?.stop()
        _playing.value = 0
        _loading.value = 0
    }

    /** Frees the player; the next sample makes a new one. */
    fun release() {
        stop()
        player?.release()
        player = null
    }

    /** Where ayah 2 lies in the al-Fatihah file: from the timings, else just after the basmala. */
    private suspend fun clip(reciter: Reciter): LongRange {
        timings.get(reciter.id, 1)?.ayat?.firstOrNull { it.ayah == 2 }?.let { return it.fromMs..it.toMs }
        val start = reciter.basmalaToMs ?: 0L
        return start..(start + SAMPLE_FALLBACK_MS)
    }

    private companion object {
        /** Length of a sample when the ayah's end is not known. */
        const val SAMPLE_FALLBACK_MS = 6_500L
    }
}
