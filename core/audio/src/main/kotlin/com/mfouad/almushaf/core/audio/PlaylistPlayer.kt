package com.mfouad.almushaf.core.audio

import com.mfouad.almushaf.core.data.AppScope
import com.mfouad.almushaf.core.data.PlanRepository
import com.mfouad.almushaf.core.model.PlanSegment
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

/** What a playlist is: a ready-made plan, a juz, or any other run of passages. */
data class PlaylistState(
    /** Stable id, e.g. "plan/kahf_friday" or "juz/30"; null when no playlist is playing. */
    val id: String? = null,
    val title: String = "",
    val segments: List<PlanSegment> = emptyList(),
    val index: Int = 0,
    val loop: Boolean = false,
    /** Times each ayah is recited before the next (1 = no repetition). */
    val ayahRepeats: Int = 1,
    /** Stop at the end rather than going on to the next surah (always true for playlists). */
    val finished: Boolean = false,
) {
    val active: Boolean get() = id != null && !finished
    val current: PlanSegment? get() = segments.getOrNull(index)
}

/**
 * Plays passages one after another: each segment from its first ayah to its last, repeated as
 * many times as it asks, then the next. Used for plans (Ayat al-Kursi and the three short
 * surahs, al-Kahf, al-Mulk), for a juz, and for anything else that is not "from here onwards".
 * It drives the ordinary [PlaybackEngine], so the notification, the car and the lock screen
 * all see the same playback.
 */
@Singleton
class PlaylistPlayer @Inject constructor(
    private val engine: PlaybackEngine,
    private val plans: PlanRepository,
    @AppScope private val scope: CoroutineScope,
) {
    private val _state = MutableStateFlow(PlaylistState())
    val state: StateFlow<PlaylistState> = _state.asStateFlow()

    init {
        engine.onPassageEnded = { onSegmentEnded() }
    }

    /** Starts a playlist from its first passage (or [startIndex]). */
    fun play(
        id: String,
        title: String,
        segments: List<PlanSegment>,
        loop: Boolean = false,
        reciterId: Int? = null,
        startIndex: Int = 0,
        ayahRepeats: Int = 1,
    ) {
        if (segments.isEmpty()) return
        _state.value = PlaylistState(id, title, segments, startIndex.coerceIn(0, segments.lastIndex), loop, ayahRepeats.coerceAtLeast(1))
        playCurrent(reciterId)
    }

    /** Plays a ready-made plan's playlist with the user's choices for it. */
    fun playPlan(planId: String, reciterId: Int? = null) {
        scope.launch(Dispatchers.Main) {
            val plan = plans.definition(planId) ?: return@launch
            val segments = plans.playlist(planId)
            val arabic = java.util.Locale.getDefault().language == "ar"
            play("plan/$planId", if (arabic) plan.titleAr else plan.titleEn, segments, loop = plans.state(planId)?.loop == true, reciterId = reciterId)
        }
    }

    /** Forgets the playlist; playback itself is left to the engine. Called when the user starts something else. */
    fun clear() {
        if (_state.value.id != null) engine.setRepeat(RepeatSettings())
        _state.value = PlaylistState()
    }

    fun next(): Boolean = move(+1)
    fun previous(): Boolean = move(-1)

    private fun move(by: Int): Boolean {
        val s = _state.value
        if (!s.active) return false
        val target = s.index + by
        if (target !in s.segments.indices) return false
        _state.value = s.copy(index = target)
        playCurrent(null)
        return true
    }

    private fun playCurrent(reciterId: Int?) {
        val segment = _state.value.current ?: return
        engine.play(
            segment.from,
            reciterId = reciterId,
            repeat = RepeatSettings(
                ayahRepeats = _state.value.ayahRepeats, rangeStart = segment.from, rangeEnd = segment.to, rangeRepeats = segment.repeat,
            ),
        )
    }

    private fun onSegmentEnded() {
        val s = _state.value
        if (!s.active) return
        // Something else was started meanwhile (another surah, a repeat set by hand): the playlist is over.
        val repeat = engine.state.value.repeat
        val current = s.current
        if (current == null || repeat.rangeStart != current.from || repeat.rangeEnd != current.to) {
            _state.value = PlaylistState()
            return
        }
        when {
            s.index < s.segments.lastIndex -> {
                _state.value = s.copy(index = s.index + 1)
                playCurrent(null)
            }
            else -> {
                // Heard to the end: a plan records that it was done.
                s.id?.removePrefix("plan/")?.takeIf { s.id.startsWith("plan/") }?.let { planId -> scope.launch { plans.onListened(planId) } }
                if (s.loop) {
                    _state.value = s.copy(index = 0)
                    playCurrent(null)
                } else {
                    _state.value = s.copy(finished = true)
                    // What is played next starts without this passage's range.
                    engine.setRepeat(RepeatSettings())
                }
            }
        }
    }
}
