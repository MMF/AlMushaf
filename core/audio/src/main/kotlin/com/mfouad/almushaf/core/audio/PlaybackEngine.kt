package com.mfouad.almushaf.core.audio

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.annotation.MainThread
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.extractor.DefaultExtractorsFactory
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/**
 * The recitation player. Owns the ExoPlayer, turns its position into "which ayah, which word",
 * and applies repeat, pause-for-repetition and sleep-timer rules.
 *
 * Each surah is one gapless audio file; the queue runs from the starting surah to an-Nas.
 * All methods must be called on the main thread.
 */
@Singleton
class PlaybackEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reciters: ReciterRepository,
    private val timings: TimingRepository,
    private val quran: QuranRepository,
    private val preferences: UserPreferencesStore,
    private val downloads: AudioDownloadRepository,
) {
    private var playJob: Job? = null
    /** Last surah in the player's queue; later surahs are fetched and verified when reached. */
    private var lastQueuedSurah = 0
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    /** The player on this device; created on first use. */
    private var local: ExoPlayer? = null
    /** A player on another device (a Cast session). While set, it replaces the local one. */
    private var remote: Player? = null
    private var forwarding: Player? = null
    /** The player in use right now, if any. */
    private val exo: Player? get() = remote ?: local

    /** True while recitation is sent to another device. */
    val isRemote: Boolean get() = remote != null

    /** Asked to play a library item by id when a media controller (car, assistant) requests one. */
    var onLibraryRequest: ((mediaId: String) -> Unit)? = null

    /** Supplies the picture shown with a surah in the car and the notification (PNG or JPEG bytes). */
    var artwork: ((surah: Int, reciter: Reciter) -> ByteArray?)? = null

    /** Told when a passage set with a range has been recited to its end, with all its repeats. */
    var onPassageEnded: (() -> Unit)? = null

    /** Told when the player behind the media session changes (casting starts or ends). */
    var onSessionPlayerChanged: ((Player) -> Unit)? = null
    private var tickJob: Job? = null
    private var waitJob: Job? = null
    private var timingJob: Job? = null

    private var reciter: Reciter? = null
    private var firstSurah = 1
    private var timing: SurahTiming? = null
    /** The ayah the rules currently treat as "playing", and how often it and the range have played. */
    private var currentAyah: AyahTiming? = null
    private var ayahPlays = 1
    private var rangePlays = 1
    /** Ayah to start from once the timings of its surah are known. */
    private var pendingAyah = 0

    /** The player exposed to the media session: next/previous move by ayah, not by surah. */
    @get:MainThread
    val sessionPlayer: Player
        get() = forwarding ?: object : ForwardingPlayer(player()) {
            override fun getAvailableCommands(): Player.Commands = super.getAvailableCommands().buildUpon()
                .add(Player.COMMAND_SEEK_TO_NEXT).add(Player.COMMAND_SEEK_TO_PREVIOUS).build()

            override fun isCommandAvailable(command: Int): Boolean =
                command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_PREVIOUS ||
                    super.isCommandAvailable(command)

            // A car, a watch or the assistant asked for something from the library: the library
            // decides what that means (a surah, a juz, a plan) instead of the raw items being queued.
            override fun setMediaItems(mediaItems: MutableList<MediaItem>) = requested(mediaItems)
            override fun setMediaItems(mediaItems: MutableList<MediaItem>, resetPosition: Boolean) = requested(mediaItems)
            override fun setMediaItems(mediaItems: MutableList<MediaItem>, startIndex: Int, startPositionMs: Long) = requested(mediaItems)
            override fun setMediaItem(mediaItem: MediaItem) = requested(listOf(mediaItem))
            override fun setMediaItem(mediaItem: MediaItem, startPositionMs: Long) = requested(listOf(mediaItem))
            override fun setMediaItem(mediaItem: MediaItem, resetPosition: Boolean) = requested(listOf(mediaItem))
            override fun addMediaItems(mediaItems: MutableList<MediaItem>) = requested(mediaItems)
            override fun addMediaItems(index: Int, mediaItems: MutableList<MediaItem>) = requested(mediaItems)

            private fun requested(items: List<MediaItem>) {
                items.firstOrNull()?.mediaId?.takeIf { it.isNotEmpty() }?.let { onLibraryRequest?.invoke(it) }
            }

            override fun seekToNext() = nextAyah()
            override fun seekToPrevious() = previousAyah()
            override fun seekToNextMediaItem() = nextAyah()
            override fun seekToPreviousMediaItem() = previousAyah()
        }.also { forwarding = it }

    private fun player(): Player = remote ?: localPlayer()

    private fun localPlayer(): ExoPlayer = local ?: ExoPlayer.Builder(context)
        .setMediaSourceFactory(
            // Surah files are long constant-bitrate MP3s; this makes seeking to an ayah instant.
            DefaultMediaSourceFactory(context, DefaultExtractorsFactory().setConstantBitrateSeekingEnabled(true)),
        )
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_SPEECH).build(),
            true,
        )
        .setHandleAudioBecomingNoisy(true)
        .setWakeMode(C.WAKE_MODE_NETWORK)
        .build()
        .also { p ->
            local = p
            p.addListener(listener)
        }

    private val listener = object : Player.Listener {
        override fun onIsPlayingChanged(isPlaying: Boolean) {
            _state.update { it.copy(playing = isPlaying || waitJob?.isActive == true) }
            if (isPlaying) startTicking() else tickJob?.cancel()
        }

        override fun onPlaybackStateChanged(playbackState: Int) {
            _state.update { it.copy(buffering = playbackState == Player.STATE_BUFFERING) }
            if (playbackState == Player.STATE_ENDED) onQueueEnded()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            val surah = mediaItem?.mediaId?.substringAfter('/')?.toIntOrNull() ?: return
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO) {
                // The file ended: that is the end of the surah's last ayah.
                val finished = currentAyah
                val previousSurah = _state.value.surah
                if (finished != null && previousSurah > 0 && onAyahFinished(previousSurah, finished, surahEnded = true)) return
            }
            onSurahChanged(surah)
        }

        override fun onPlayerError(error: PlaybackException) {
            _state.update { it.copy(error = true, playing = false, buffering = false) }
        }
    }

    /** The last verified surah in the queue finished: apply the repeat rules, then go on to the next surah. */
    private fun onQueueEnded() {
        val s = _state.value
        val finished = currentAyah
        if (finished != null && s.surah > 0 && onAyahFinished(s.surah, finished, surahEnded = true)) return
        if (s.active && s.surah in 1..113) {
            play(AyahKey(s.surah + 1, 1))
        } else {
            _state.update { it.copy(playing = false) }
        }
    }

    // ---------------------------------------------------------------- commands

    /** Starts reciting at [from] with the given reciter (the user's default when null). */
    fun play(from: AyahKey, reciterId: Int? = null, repeat: RepeatSettings? = null) {
        playJob?.cancel()
        playJob = scope.launch {
            val prefs = preferences.preferences.first()
            val r = reciters.reciterOrDefault(reciterId ?: reciter?.id ?: prefs.reciterId)
            val surahs = quran.surahs()
            reciter = r
            waitJob?.cancel()
            exo?.pause()
            resetCounters()
            timing = null
            currentAyah = null
            pendingAyah = from.ayah
            _state.update {
                PlaybackState(
                    active = true, buffering = true, reciter = r, surah = from.surah, ayah = from.ayah,
                    speed = prefs.playbackSpeed, repeat = repeat ?: it.repeat, sleepAt = it.sleepAt,
                    preparing = !reciters.isDownloaded(r.id, from.surah),
                )
            }
            val casting = remote != null
            // Recitation is played only from files whose checksum has been verified, so a surah
            // that is not on the device yet is downloaded and checked first. When casting, the
            // receiver fetches the file itself and does the same check there.
            val ready = casting || downloads.ensureDownloaded(r.id, from.surah) { fraction ->
                _state.update { it.copy(prepareProgress = fraction) }
            }
            if (!ready) {
                _state.update { it.copy(preparing = false, buffering = false, playing = false, error = true) }
                return@launch
            }
            _state.update { it.copy(preparing = false, prepareProgress = 0f) }
            firstSurah = from.surah
            // Queue this surah and those after it that are already verified on the device.
            var last = from.surah
            if (casting) last = 114 else while (last < 114 && reciters.isDownloaded(r.id, last + 1)) last++
            lastQueuedSurah = last
            // Shown under the surah's name in the car and the notification when a passage is set.
            val range = repeat ?: _state.value.repeat
            fun rangeLabel(s: Int): String? {
                val start = range.rangeStart ?: return null
                val end = range.rangeEnd ?: return null
                if (s !in start.surah..end.surah) return null
                val first = if (s == start.surah) start.ayah else 1
                val lastAyah = if (s == end.surah) end.ayah else surahs[s - 1].ayahCount
                return context.getString(R.string.library_ayah_range, first, lastAyah)
            }
            val items = (from.surah..last).map { s ->
                MediaItem.Builder()
                    .setMediaId("${r.id}/$s")
                    .setUri(if (casting) Uri.parse(r.url(s)) else Uri.fromFile(reciters.audioFile(r.id, s)))
                    .setMimeType("audio/mpeg")
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(surahs[s - 1].nameArabic)
                            .setArtist(r.nameAr)
                            .setAlbumTitle(rangeLabel(s) ?: r.nameEn)
                            .setSubtitle(rangeLabel(s))
                            .setTrackNumber(s)
                            .apply { artwork?.invoke(s, r)?.let { setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) } }
                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                            .build(),
                    )
                    .build()
            }
            context.startService(Intent(context, PlaybackService::class.java))
            onBeforeRemoteLoad?.invoke(r, from.surah..last)
            val p = player()
            p.setPlaybackSpeed(prefs.playbackSpeed)
            p.setMediaItems(items, 0, 0L)
            p.prepare()
            // Find where the ayah starts before making a sound, so playback begins on it.
            val t = timings.get(r.id, from.surah)
            if (_state.value.surah == from.surah && reciter?.id == r.id) {
                applyTiming(from.surah, t)
            }
            p.play()
            // Have the following surah ready by the time this one ends.
            if (!casting && last < 114) downloads.enqueue(r.id, listOf(last + 1))
        }
    }

    fun togglePlayPause() {
        val p = exo ?: return
        if (waitJob?.isActive == true) {
            waitJob?.cancel()
            _state.update { it.copy(waitingForRepeat = false, playing = false) }
            return
        }
        if (p.isPlaying) {
            p.pause()
        } else {
            if (p.playbackState == Player.STATE_IDLE) p.prepare()
            if (p.playbackState == Player.STATE_ENDED) p.seekTo(0, 0L)
            _state.update { it.copy(error = false) }
            p.play()
        }
    }

    fun pause() {
        waitJob?.cancel()
        exo?.pause()
        _state.update { it.copy(waitingForRepeat = false, playing = false) }
    }

    /** Stops playback and dismisses the player. */
    fun stop() {
        playJob?.cancel()
        waitJob?.cancel()
        tickJob?.cancel()
        exo?.let {
            it.stop()
            it.clearMediaItems()
        }
        timing = null
        currentAyah = null
        _state.value = PlaybackState(repeat = RepeatSettings())
    }

    fun nextAyah() {
        val s = _state.value
        if (!s.active) return
        val t = timing
        val next = t?.ayah(s.ayah + 1)
        when {
            next != null -> seekWithin(next)
            s.surah < 114 -> goToSurah(s.surah + 1, 1)
        }
    }

    fun previousAyah() {
        val s = _state.value
        if (!s.active) return
        val t = timing ?: return
        val current = t.ayah(s.ayah)
        // Like a music player: go back to the start of this ayah first, then to the one before.
        val target = if (current != null && s.positionMs - current.fromMs > 1500) current else t.ayah(s.ayah - 1) ?: current
        target?.let(::seekWithin)
    }

    fun seekTo(key: AyahKey) {
        val s = _state.value
        if (!s.active) return
        if (key.surah == s.surah) {
            timing?.ayah(key.ayah)?.let(::seekWithin)
        } else {
            goToSurah(key.surah, key.ayah)
        }
    }

    fun setSpeed(speed: Float) {
        val v = speed.coerceIn(0.5f, 2f)
        exo?.setPlaybackSpeed(v)
        _state.update { it.copy(speed = v) }
        scope.launch { preferences.setPlaybackSpeed(v) }
    }

    fun setRepeat(repeat: RepeatSettings) {
        resetCounters()
        _state.update { it.copy(repeat = repeat) }
    }

    /** Stops playback after [minutes]; null or 0 cancels the timer. */
    fun setSleepTimer(minutes: Int?) {
        _state.update {
            it.copy(sleepAt = if (minutes != null && minutes > 0) System.currentTimeMillis() + minutes * 60_000L else null)
        }
    }

    /** Switches reciter, keeping the place. */
    fun setReciter(reciterId: Int) {
        scope.launch { preferences.setReciter(reciterId) }
        val s = _state.value
        if (s.active && s.reciter?.id != reciterId) {
            play(AyahKey(s.surah, s.ayah.coerceAtLeast(1)), reciterId)
        }
    }

    /** Lets the Cast bridge tell the receiver the checksums of the files it is about to be asked to load. */
    var onBeforeRemoteLoad: ((Reciter, IntRange) -> Unit)? = null

    /**
     * Hands playback to a player on another device, or (with null) takes it back. What was
     * being recited carries on from the same ayah on the new player.
     */
    fun attachRemote(player: Player?) {
        if (player === remote) return
        val s = _state.value
        val resume = if (s.active && s.surah > 0) AyahKey(s.surah, s.ayah.coerceAtLeast(1)) else null
        val wasPlaying = s.playing
        playJob?.cancel()
        waitJob?.cancel()
        tickJob?.cancel()
        exo?.let {
            it.pause()
            it.stop()
            it.clearMediaItems()
        }
        remote?.removeListener(listener)
        remote = player
        player?.addListener(listener)
        forwarding = null
        onSessionPlayerChanged?.invoke(sessionPlayer)
        if (resume != null) {
            play(resume)
            if (!wasPlaying) scope.launch { playJob?.join(); exo?.pause() }
        }
    }

    /** Called by the service when it is destroyed. */
    fun release() {
        stop()
        local?.removeListener(listener)
        local?.release()
        local = null
        forwarding = null
    }

    // ---------------------------------------------------------------- internals

    private fun resetCounters() {
        ayahPlays = 1
        rangePlays = 1
    }

    private fun seekWithin(target: AyahTiming) {
        waitJob?.cancel()
        resetCountersForManualSeek()
        currentAyah = target
        exo?.seekTo(target.fromMs)
        _state.update { it.copy(ayah = target.ayah, word = 0, positionMs = target.fromMs, waitingForRepeat = false) }
        exo?.let { if (!it.isPlaying) it.play() }
    }

    private fun resetCountersForManualSeek() {
        ayahPlays = 1
    }

    /** Moves to another surah: inside the queue when it is there, otherwise by starting a new one. */
    private fun goToSurah(surah: Int, ayah: Int) {
        if (surah in firstSurah..lastQueuedSurah) seekToSurah(surah, ayah) else play(AyahKey(surah, ayah))
    }

    private fun seekToSurah(surah: Int, ayah: Int) {
        val p = exo ?: return
        val index = surah - firstSurah
        if (index !in 0 until p.mediaItemCount) return
        waitJob?.cancel()
        ayahPlays = 1
        pendingAyah = ayah
        timing = null
        currentAyah = null
        p.seekTo(index, 0L)
        _state.update { it.copy(surah = surah, ayah = ayah, word = 0, positionMs = 0, waitingForRepeat = false) }
        loadTiming(surah)
        if (!p.isPlaying) p.play()
    }

    private fun onSurahChanged(surah: Int) {
        if (_state.value.surah == surah && timing?.surah == surah) return
        if (timing?.surah != surah) {
            timing = null
            currentAyah = null
            if (pendingAyah == 0) pendingAyah = 1
            _state.update { it.copy(surah = surah, ayah = pendingAyah, word = 0, positionMs = 0) }
            loadTiming(surah)
        }
    }

    private fun loadTiming(surah: Int) {
        val r = reciter ?: return
        timingJob?.cancel()
        timingJob = scope.launch {
            val t = timings.get(r.id, surah)
            if (_state.value.surah == surah && reciter?.id == r.id) applyTiming(surah, t)
        }
    }

    private fun applyTiming(surah: Int, t: SurahTiming?) {
        timing = t
        val wanted = pendingAyah
        pendingAyah = 0
        if (t == null) return
        val p = exo ?: return
        if (wanted > 1) {
            t.ayah(wanted)?.let { target ->
                currentAyah = target
                // Only jump when playback has not already moved past the start of the file on its own.
                if (p.currentMediaItemIndex == surah - firstSurah) p.seekTo(target.fromMs)
                _state.update { it.copy(ayah = target.ayah, positionMs = target.fromMs) }
                return
            }
        }
        currentAyah = t.ayahAt(p.currentPosition)
        _state.update { it.copy(ayah = currentAyah?.ayah ?: 0) }
    }

    private fun startTicking() {
        tickJob?.cancel()
        tickJob = scope.launch {
            while (isActive) {
                tick()
                delay(TICK_MS)
            }
        }
    }

    private fun tick() {
        val p = exo ?: return
        val s = _state.value
        val now = System.currentTimeMillis()
        if (s.sleepAt != null && now >= s.sleepAt) {
            pause()
            _state.update { it.copy(sleepAt = null) }
            return
        }
        val position = p.currentPosition
        val duration = p.duration.takeIf { it > 0 } ?: 0L
        val t = timing
        if (t == null) {
            _state.update { it.copy(positionMs = position, durationMs = duration) }
            return
        }
        val playing = currentAyah ?: t.ayahAt(position).also { currentAyah = it } ?: return
        // The ayah has run its course (or playback has flowed into the next one).
        if (position >= playing.toMs - BOUNDARY_MS) {
            if (onAyahFinished(s.surah, playing, surahEnded = false)) return
            val natural = t.ayahAt(position)
            if (natural != null && natural.ayah != playing.ayah && natural.fromMs <= position) {
                currentAyah = natural
                ayahPlays = 1
            }
        } else if (position < playing.fromMs - 400) {
            // The listener scrubbed backwards.
            currentAyah = t.ayahAt(position)
            ayahPlays = 1
        }
        val shown = currentAyah ?: playing
        _state.update {
            it.copy(
                ayah = shown.ayah, word = shown.wordAt(position), positionMs = position, durationMs = duration,
                ayahFromMs = shown.fromMs, ayahToMs = shown.toMs,
            )
        }
    }

    /**
     * Applies the repeat rules at the end of an ayah.
     * @return true when playback was redirected (seek, pause or stop) and the caller should not advance.
     */
    private fun onAyahFinished(surah: Int, finished: AyahTiming, surahEnded: Boolean): Boolean {
        val p = exo ?: return false
        val repeat = _state.value.repeat
        val index = surah - firstSurah
        val key = AyahKey(surah, finished.ayah)

        if (ayahPlays < repeat.ayahRepeats) {
            ayahPlays++
            replayAfterPause(repeat, finished) { p.seekTo(index, finished.fromMs) }
            return true
        }
        if (repeat.rangeEnd != null && key >= repeat.rangeEnd) {
            val start = repeat.rangeStart
            if (rangePlays < repeat.rangeRepeats && start != null && start.surah >= firstSurah) {
                rangePlays++
                ayahPlays = 1
                replayAfterPause(repeat, finished) {
                    if (start.surah == surah) {
                        val target = timing?.ayah(start.ayah)
                        currentAyah = target
                        p.seekTo(index, target?.fromMs ?: 0L)
                    } else {
                        goToSurah(start.surah, start.ayah)
                    }
                }
            } else {
                // End of the passage: stop here, ready to start it again.
                p.pause()
                if (surahEnded) p.seekTo(index, finished.fromMs)
                resetCounters()
                _state.update { it.copy(playing = false) }
                // A playlist (a plan, a juz) moves on to its next passage from here.
                onPassageEnded?.invoke()
            }
            return true
        }
        ayahPlays = 1
        if (repeat.pauseBetweenAyat && !surahEnded) {
            replayAfterPause(repeat, finished) {
                currentAyah = timing?.ayah(finished.ayah + 1)
            }
            return true
        }
        return false
    }

    /** Runs [then] at once, or after a silence the length of the ayah when the listener wants to repeat it. */
    private fun replayAfterPause(repeat: RepeatSettings, finished: AyahTiming, then: () -> Unit) {
        val p = exo ?: return
        if (!repeat.pauseBetweenAyat) {
            currentAyah = finished
            then()
            return
        }
        p.pause()
        waitJob?.cancel()
        waitJob = scope.launch {
            _state.update { it.copy(waitingForRepeat = true, playing = true) }
            val length = ((finished.toMs - finished.fromMs) / _state.value.speed).toLong()
            delay(length.coerceIn(1500L, 60_000L))
            _state.update { it.copy(waitingForRepeat = false) }
            currentAyah = finished
            then()
            p.play()
        }
    }

    companion object {
        private const val TICK_MS = 50L
        /** How close to an ayah's end counts as its end; a little more than one tick. */
        private const val BOUNDARY_MS = 60L
    }
}
