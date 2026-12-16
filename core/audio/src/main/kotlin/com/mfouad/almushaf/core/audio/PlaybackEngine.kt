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
import kotlinx.coroutines.withContext

/**
 * The recitation player. Owns the ExoPlayer, turns its position into "which ayah, which word",
 * and applies repeat, pause-for-repetition and sleep-timer rules.
 *
 * Each surah is one gapless audio file; the queue runs from the starting surah to an-Nas.
 * A surah recited from its beginning opens with the basmala (never al-Fatihah, whose first ayah
 * it is, nor at-Tawbah). Where the surah's file does not contain it, the reciter's own basmala
 * is queued before the surah: the first ayah of al-Fatihah, cut out of that file.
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
    private val artwork: SurahArtwork,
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

    /** Told when a passage set with a range has been recited to its end, with all its repeats. */
    var onPassageEnded: (() -> Unit)? = null

    /** Told when the player behind the media session changes (casting starts or ends). */
    var onSessionPlayerChanged: ((Player) -> Unit)? = null
    private var tickJob: Job? = null
    private var waitJob: Job? = null
    private var timingJob: Job? = null

    private var reciter: Reciter? = null
    private var firstSurah = 1
    /** What the player's queue holds, item by item: surahs, some with their basmala before them. */
    private var queue: List<QueueEntry> = emptyList()
    /** The item being played is a basmala, not a surah file: positions are not ayah timings. */
    private var inBasmala = false

    private data class QueueEntry(val surah: Int, val basmala: Boolean)

    private fun indexOfSurah(surah: Int): Int = queue.indexOfFirst { it.surah == surah && !it.basmala }
    private fun indexOfBasmala(surah: Int): Int = queue.indexOfFirst { it.surah == surah && it.basmala }
    private var timing: SurahTiming? = null
    /** The ayah the rules currently treat as "playing", and how often it and the range have played. */
    private var currentAyah: AyahTiming? = null
    /** The ayah whose end was just passed without repeating it; see [tick]. */
    private var movedOnFrom: AyahTiming? = null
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
            // "reciter/surah" for a surah file, "reciter/surah/basmala" for the basmala before it.
            val parts = mediaItem?.mediaId?.split('/') ?: return
            val surah = parts.getOrNull(1)?.toIntOrNull() ?: return
            val basmala = parts.size > 2
            val afterBasmala = inBasmala
            if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO && !afterBasmala) {
                // The file ended: that is the end of the surah's last ayah.
                val finished = currentAyah
                val previousSurah = _state.value.surah
                if (finished != null && previousSurah > 0 && onAyahFinished(previousSurah, finished, surahEnded = true)) return
            }
            inBasmala = basmala
            if (basmala) onBasmalaStarted(surah) else onSurahChanged(surah)
        }

        override fun onPlayerError(error: PlaybackException) {
            // The basmala could not be fetched (al-Fatihah is not on the device and there is no
            // connection): the surah itself may well be stored, so go on to it.
            val p = exo
            if (inBasmala && p != null && p.currentMediaItemIndex + 1 < p.mediaItemCount) {
                inBasmala = false
                p.seekTo(p.currentMediaItemIndex + 1, 0L)
                p.prepare()
                p.play()
                return
            }
            _state.update { it.copy(error = true, playing = false, buffering = false) }
        }
    }

    /** The last verified surah in the queue finished: apply the repeat rules, then go on to the next surah. */
    private fun onQueueEnded() {
        val s = _state.value
        val finished = currentAyah
        if (finished != null && s.surah > 0 && onAyahFinished(s.surah, finished, surahEnded = true)) return
        if (s.active && s.surah in 1..113) {
            // Still the same recitation: a passage being repeated keeps its count.
            start(AyahKey(s.surah + 1, 1), rangePlaysSoFar = rangePlays)
        } else {
            _state.update { it.copy(playing = false) }
        }
    }

    // ---------------------------------------------------------------- commands

    /** Starts reciting at [from] with the given reciter (the user's default when null). */
    fun play(from: AyahKey, reciterId: Int? = null, repeat: RepeatSettings? = null) = start(from, reciterId, repeat)

    /**
     * @param rangePlaysSoFar how often the repeated passage has been played, when this start is
     * the engine itself moving on (the queue ran out, or the passage begins again further back
     * than the queue reaches) rather than the listener asking for something new
     */
    private fun start(from: AyahKey, reciterId: Int? = null, repeat: RepeatSettings? = null, rangePlaysSoFar: Int = 1) {
        playJob?.cancel()
        playJob = scope.launch {
            val prefs = preferences.preferences.first()
            val r = reciters.reciterOrDefault(reciterId ?: reciter?.id ?: prefs.reciterId)
            val surahs = quran.surahs()
            reciter = r
            waitJob?.cancel()
            exo?.pause()
            resetCounters()
            rangePlays = rangePlaysSoFar
            timing = null
            currentAyah = null
            pendingAyah = from.ayah
            _state.update {
                PlaybackState(
                    active = true, buffering = true, reciter = r, surah = from.surah, ayah = from.ayah,
                    speed = prefs.playbackSpeed, repeat = repeat ?: it.repeat.keptFor(from), sleepAt = it.sleepAt,
                    preparing = false,
                )
            }
            val casting = remote != null
            // A surah already downloaded (and verified then) plays from the device. Anything else
            // is streamed straight from its host so recitation starts at once (owner's decision):
            // a streamed surah is not checksum-verified.
            _state.update { it.copy(preparing = false, prepareProgress = 0f) }
            firstSurah = from.surah
            // Queue this surah and those after it that are already verified on the device.
            var last = from.surah
            // The next surahs are queued so one runs into the other; the rest follow when these end.
            last = if (casting) 114 else minOf(114, from.surah + 2)
            lastQueuedSurah = last
            // Shown under the surah's name in the car and the notification when a passage is set.
            val range = _state.value.repeat
            fun rangeLabel(s: Int): String? {
                val start = range.rangeStart ?: return null
                val end = range.rangeEnd ?: return null
                if (s !in start.surah..end.surah) return null
                val first = if (s == start.surah) start.ayah else 1
                val lastAyah = if (s == end.surah) end.ayah else surahs[s - 1].ayahCount
                return context.getString(R.string.library_ayah_range, first, lastAyah)
            }
            fun uri(s: Int): Uri =
                if (!casting && reciters.isDownloaded(r.id, s)) Uri.fromFile(reciters.audioFile(r.id, s)) else Uri.parse(r.url(s))
            // The basmala comes before every surah recited from its first ayah. A Cast receiver
            // cannot play part of a file, so there it is left out.
            val entries = (from.surah..last).flatMap { s ->
                val opens = !casting && r.needsBasmalaBefore(s) && (s != from.surah || from.ayah <= 1)
                if (opens) listOf(QueueEntry(s, true), QueueEntry(s, false)) else listOf(QueueEntry(s, false))
            }
            // A stored surah should not need the network for its basmala: fetch al-Fatihah to go with it.
            if (entries.any { it.basmala } && reciters.isDownloaded(r.id, from.surah) && !reciters.isDownloaded(r.id, 1)) {
                scope.launch { downloads.enqueue(r.id, listOf(1)) }
            }
            // The picture shown with each surah in the notification, on the lock screen and in the car.
            val pictures = withContext(Dispatchers.Default) {
                entries.map { it.surah }.distinct().associateWith { artwork.get(it, null, surahs[it - 1].nameArabic) }
            }
            val items = entries.map { (s, basmala) ->
                MediaItem.Builder()
                    .setMediaId(if (basmala) "${r.id}/$s/basmala" else "${r.id}/$s")
                    .setUri(uri(if (basmala) 1 else s))
                    .setMimeType("audio/mpeg")
                    .apply {
                        if (basmala) {
                            setClippingConfiguration(
                                MediaItem.ClippingConfiguration.Builder()
                                    .setStartPositionMs(r.basmalaFromMs ?: 0L)
                                    .setEndPositionMs(r.basmalaToMs ?: 0L)
                                    .build(),
                            )
                        }
                    }
                    .setMediaMetadata(
                        MediaMetadata.Builder()
                            .setTitle(surahs[s - 1].nameArabic)
                            .setArtist(r.nameAr)
                            .setAlbumTitle(rangeLabel(s) ?: r.nameEn)
                            .setSubtitle(rangeLabel(s))
                            .setTrackNumber(s)
                            .apply { pictures[s]?.let { setArtworkData(it, MediaMetadata.PICTURE_TYPE_FRONT_COVER) } }
                            .setMediaType(MediaMetadata.MEDIA_TYPE_MUSIC)
                            .build(),
                    )
                    .build()
            }
            context.startService(Intent(context, PlaybackService::class.java))
            onBeforeRemoteLoad?.invoke(r, from.surah..last)
            val p = player()
            p.setPlaybackSpeed(prefs.playbackSpeed)
            queue = entries
            inBasmala = entries.first().basmala
            p.setMediaItems(items, 0, 0L)
            p.prepare()
            // Find where the ayah starts before making a sound, so playback begins on it.
            val t = timings.get(r.id, from.surah)
            if (_state.value.surah == from.surah && reciter?.id == r.id) {
                applyTiming(from.surah, t)
            }
            p.play()
            // Have the following surah ready by the time this one ends.
            // Nothing is downloaded behind the listener's back; downloads are chosen in the recitations screen.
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
        queue = emptyList()
        inBasmala = false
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
        if (inBasmala) {
            exo?.seekTo(0L) // the basmala again
            return
        }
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
            if (key.ayah == 1) goToSurah(key.surah, 1) else timing?.ayah(key.ayah)?.let(::seekWithin)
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
        queue = emptyList()
        inBasmala = false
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

    /**
     * The repeat settings to carry over when something new is started at [from]: a passage set
     * earlier stays only if [from] lies inside it. Otherwise playing another surah would stop at
     * once, being "past the end" of a passage that is no longer being listened to.
     */
    private fun RepeatSettings.keptFor(from: AyahKey): RepeatSettings {
        val start = rangeStart
        val end = rangeEnd
        val inside = (start == null || from >= start) && (end == null || from <= end)
        return if (inside) this else copy(rangeStart = null, rangeEnd = null, rangeRepeats = 1)
    }

    private fun resetCounters() {
        ayahPlays = 1
        rangePlays = 1
    }

    private fun seekWithin(target: AyahTiming) {
        waitJob?.cancel()
        resetCountersForManualSeek()
        currentAyah = target
        // Named by item: the player may be on the basmala before this surah.
        val index = indexOfSurah(_state.value.surah)
        inBasmala = false
        if (index >= 0) exo?.seekTo(index, target.fromMs) else exo?.seekTo(target.fromMs)
        _state.update { it.copy(ayah = target.ayah, word = 0, positionMs = target.fromMs, waitingForRepeat = false) }
        exo?.let { if (!it.isPlaying) it.play() }
    }

    private fun resetCountersForManualSeek() {
        ayahPlays = 1
    }

    /**
     * Moves to [ayah] of [surah]: inside the queue when it is there, otherwise by starting a new one.
     * Going to a first ayah is beginning the surah, so it is recited from its opening.
     */
    private fun goToSurah(surah: Int, ayah: Int, rangePlaysSoFar: Int = 1) {
        val queued = indexOfSurah(surah) >= 0
        val basmalaNotQueued = ayah <= 1 && remote == null && reciter?.needsBasmalaBefore(surah) == true && indexOfBasmala(surah) < 0
        if (queued && !basmalaNotQueued) seekToSurah(surah, ayah) else start(AyahKey(surah, ayah), rangePlaysSoFar = rangePlaysSoFar)
    }

    private fun seekToSurah(surah: Int, ayah: Int) {
        val p = exo ?: return
        val opening = if (ayah <= 1) indexOfBasmala(surah) else -1
        val index = if (opening >= 0) opening else indexOfSurah(surah)
        if (index !in 0 until p.mediaItemCount) return
        waitJob?.cancel()
        ayahPlays = 1
        pendingAyah = ayah
        timing = null
        currentAyah = null
        inBasmala = opening >= 0
        p.seekTo(index, 0L)
        _state.update { it.copy(surah = surah, ayah = ayah, word = 0, positionMs = 0, waitingForRepeat = false) }
        loadTiming(surah)
        if (!p.isPlaying) p.play()
    }

    /** The basmala before [surah] has begun: the surah is shown, and its timings are fetched meanwhile. */
    private fun onBasmalaStarted(surah: Int) {
        currentAyah = null
        if (timing?.surah != surah) {
            timing = null
            pendingAyah = 1
            _state.update { it.copy(surah = surah, ayah = 1, word = 0, positionMs = 0) }
            loadTiming(surah)
        } else {
            _state.update { it.copy(surah = surah, ayah = 1, word = 0, positionMs = 0) }
        }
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
        if (inBasmala) {
            // Positions are those of the basmala for now; ayah 1 follows it.
            currentAyah = null
            _state.update { it.copy(ayah = 1) }
            return
        }
        if (wanted > 1) {
            t.ayah(wanted)?.let { target ->
                currentAyah = target
                // Only jump when playback has not already moved past the start of the file on its own.
                if (p.currentMediaItemIndex == indexOfSurah(surah)) p.seekTo(target.fromMs)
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
        if (inBasmala) {
            _state.update { it.copy(ayah = 1, word = 0, positionMs = 0) }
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
            // The end counts a little before the ayah's last moment, so the next ticks can still
            // fall inside it. Once its repeats are done and playback is moving on, it must not be
            // finished again: its count had been reset, so it was replayed, again and again.
            if (movedOnFrom !== playing) {
                if (onAyahFinished(s.surah, playing, surahEnded = false)) return
                movedOnFrom = playing
            }
            val natural = t.ayahAt(position)
            if (natural != null && natural.ayah != playing.ayah && natural.fromMs <= position) {
                currentAyah = natural
                ayahPlays = 1
            }
        } else {
            movedOnFrom = null
        }
        if (position < playing.fromMs - 400) {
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
        val index = indexOfSurah(surah)
        if (index < 0) return false
        val key = AyahKey(surah, finished.ayah)

        if (ayahPlays < repeat.ayahRepeats) {
            ayahPlays++
            replayAfterPause(repeat, finished) { p.seekTo(index, finished.fromMs) }
            return true
        }
        if (repeat.rangeEnd != null && key >= repeat.rangeEnd) {
            val start = repeat.rangeStart
            if (rangePlays < repeat.rangeRepeats && start != null) {
                rangePlays++
                ayahPlays = 1
                replayAfterPause(repeat, finished) {
                    if (start.surah == surah && start.ayah > 1) {
                        val target = timing?.ayah(start.ayah)
                        currentAyah = target
                        p.seekTo(index, target?.fromMs ?: 0L)
                    } else if (start.surah == surah) {
                        // The passage starts the surah: recite it from its opening again.
                        val opening = indexOfBasmala(surah)
                        currentAyah = if (opening >= 0) null else timing?.ayah(1)
                        inBasmala = opening >= 0
                        p.seekTo(if (opening >= 0) opening else index, 0L)
                    } else {
                        // Another surah, perhaps one the queue no longer holds.
                        goToSurah(start.surah, start.ayah, rangePlaysSoFar = rangePlays)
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
