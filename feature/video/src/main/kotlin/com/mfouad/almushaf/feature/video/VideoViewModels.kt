package com.mfouad.almushaf.feature.video

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.video.RefreshResult
import com.mfouad.almushaf.core.data.video.VideoFetchException
import com.mfouad.almushaf.core.data.video.VideoRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.VideoLesson
import com.mfouad.almushaf.core.model.VideoSeries
import com.mfouad.almushaf.core.model.WatchRules
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject

@Serializable data object VideoHomeRoute
@Serializable data class VideoSeriesRoute(val seriesId: String)
@Serializable data class VideoPlayerRoute(val seriesId: String, val videoId: String)

/** What went wrong loading a lesson list, in the terms the screen explains. */
enum class VideoError { NETWORK, QUOTA, NOT_SET_UP, PLAYLIST }

internal fun Throwable.toVideoError(): VideoError = when (this) {
    is VideoFetchException.QuotaExceeded -> VideoError.QUOTA
    is VideoFetchException.NotConfigured, is VideoFetchException.KeyRefused -> VideoError.NOT_SET_UP
    is VideoFetchException.PlaylistNotFound -> VideoError.PLAYLIST
    else -> VideoError.NETWORK
}

data class SeriesCard(val series: VideoSeries, val lessons: Int, val watched: Int)

data class VideoHomeUiState(
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val series: List<SeriesCard> = emptyList(),
    val continueWatching: List<VideoLesson> = emptyList(),
)

/** The list of series and the "continue watching" row (also shown on the home screen). */
@HiltViewModel
class VideoHomeViewModel @Inject constructor(private val repository: VideoRepository) : ViewModel() {
    private val catalog = MutableStateFlow<List<VideoSeries>?>(null)
    private val refreshing = MutableStateFlow(false)

    val state: StateFlow<VideoHomeUiState> = combine(catalog, repository.counts(), repository.continueWatching(), refreshing) { series, counts, resume, busy ->
        VideoHomeUiState(
            loading = series == null,
            refreshing = busy,
            series = series.orEmpty().map { s -> SeriesCard(s, counts[s.id]?.first ?: 0, counts[s.id]?.second ?: 0) },
            // A lesson of a series that has left the catalog is not offered.
            continueWatching = if (series == null) emptyList() else resume.filter { l -> series.any { it.id == l.seriesId } },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VideoHomeUiState())

    init {
        viewModelScope.launch { catalog.value = repository.series() }
    }

    fun refresh() {
        viewModelScope.launch {
            refreshing.value = true
            catalog.value = repository.series(forceRefresh = true)
            refreshing.value = false
        }
    }
}

data class VideoSeriesUiState(
    val series: VideoSeries? = null,
    val loading: Boolean = true,
    val refreshing: Boolean = false,
    val lessons: List<VideoLesson> = emptyList(),
    /** Lessons matching [query]; all of them when it is empty. */
    val shown: List<VideoLesson> = emptyList(),
    val query: String = "",
    val error: VideoError? = null,
    val surahs: List<Surah> = emptyList(),
)

@HiltViewModel
class VideoSeriesViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: VideoRepository,
    private val quran: QuranRepository,
) : ViewModel() {
    private val seriesId = savedState.toRoute<VideoSeriesRoute>().seriesId
    private val extra = MutableStateFlow(VideoSeriesUiState())

    val state: StateFlow<VideoSeriesUiState> = combine(extra, repository.lessons(seriesId)) { s, lessons ->
        s.copy(lessons = lessons, shown = VideoRepository.search(lessons, s.query))
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VideoSeriesUiState())

    init {
        viewModelScope.launch {
            val series = repository.seriesById(seriesId)
            extra.update { it.copy(series = series, surahs = quran.surahs()) }
            if (series != null) load(series, force = false)
            extra.update { it.copy(loading = false) }
        }
    }

    /** Pull to refresh, or "try again". */
    fun refresh() {
        val series = extra.value.series ?: return
        viewModelScope.launch {
            extra.update { it.copy(refreshing = true) }
            load(series, force = true)
            extra.update { it.copy(refreshing = false) }
        }
    }

    private suspend fun load(series: VideoSeries, force: Boolean) {
        val result = repository.refresh(series, force)
        extra.update { it.copy(error = (result as? RefreshResult.Failed)?.error?.toVideoError()) }
    }

    fun setQuery(query: String) = extra.update { it.copy(query = query) }
}

data class VideoPlayerUiState(
    val series: VideoSeries? = null,
    val lessons: List<VideoLesson> = emptyList(),
    val current: VideoLesson? = null,
    /** Where the current video starts, in seconds; null until it has been looked up. */
    val startSeconds: Float? = null,
    val autoplayNext: Boolean = true,
    val surahs: List<Surah> = emptyList(),
) {
    val index: Int get() = lessons.indexOfFirst { it.videoId == current?.videoId }
    val previous: VideoLesson? get() = lessons.getOrNull(index - 1)?.takeIf { index > 0 }
    val next: VideoLesson? get() = if (index >= 0) lessons.getOrNull(index + 1) else null
}

/**
 * Keeps the place in a lesson: saves the position every few seconds, marks the lesson watched
 * at 90%, and moves to the next lesson when one ends (if the user wants that).
 */
@HiltViewModel
class VideoPlayerViewModel @Inject constructor(
    savedState: SavedStateHandle,
    private val repository: VideoRepository,
    private val preferences: UserPreferencesStore,
    private val engine: PlaybackEngine,
    private val quran: QuranRepository,
) : ViewModel() {
    private val route = savedState.toRoute<VideoPlayerRoute>()
    private val videoId = MutableStateFlow(route.videoId)
    private val start = MutableStateFlow<Pair<String, Float>?>(null)
    private val extra = MutableStateFlow<Pair<VideoSeries?, List<Surah>>>(null to emptyList())

    private var durationMs = 0L
    private var lastSavedMs = -WatchRules.SAVE_EVERY_MS
    private var lastPositionMs = 0L

    val state: StateFlow<VideoPlayerUiState> = combine(
        repository.lessons(route.seriesId), videoId, start, preferences.preferences.map { it.videoAutoplayNext }, extra,
    ) { lessons, id, startAt, autoplay, (series, surahs) ->
        VideoPlayerUiState(
            series = series,
            lessons = lessons,
            current = lessons.firstOrNull { it.videoId == id },
            startSeconds = startAt?.takeIf { it.first == id }?.second,
            autoplayNext = autoplay,
            surahs = surahs,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), VideoPlayerUiState())

    init {
        // Recitation and a lesson never sound together.
        engine.pause()
        viewModelScope.launch { extra.value = repository.seriesById(route.seriesId) to quran.surahs() }
        open(route.videoId)
    }

    /** Switches to another lesson of the series, saving the place in the one being left. */
    fun open(id: String) {
        saveNow()
        durationMs = 0
        lastPositionMs = 0
        lastSavedMs = -WatchRules.SAVE_EVERY_MS
        videoId.value = id
        viewModelScope.launch { start.value = id to repository.resumePosition(id) / 1000f }
    }

    /** Where the player should start now: the live position after a rotation, else the saved one. */
    fun resumeSeconds(): Float = if (lastPositionMs > 0) lastPositionMs / 1000f else state.value.startSeconds ?: 0f

    fun onDuration(seconds: Float) {
        durationMs = (seconds * 1000).toLong()
    }

    /** Called by the player about once a second while playing. */
    fun onPosition(seconds: Float) {
        lastPositionMs = (seconds * 1000).toLong()
        if (durationMs > 0 && WatchRules.shouldSave(lastSavedMs, lastPositionMs)) saveNow()
    }

    /** The video played to its end. Returns the lesson to play next, if any. */
    fun onEnded(): VideoLesson? {
        if (durationMs > 0) lastPositionMs = durationMs
        saveNow()
        val s = state.value
        return s.next?.takeIf { s.autoplayNext }?.also { open(it.videoId) }
    }

    /** Paused, left the screen, or the app went to the background. */
    fun saveNow() {
        val id = videoId.value
        val position = lastPositionMs
        val duration = durationMs
        if (duration <= 0) return
        lastSavedMs = position
        viewModelScope.launch { repository.saveProgress(route.seriesId, id, position, duration) }
    }

    fun setAutoplayNext(on: Boolean) {
        viewModelScope.launch { preferences.setVideoAutoplayNext(on) }
    }

    override fun onCleared() {
        // viewModelScope is already cancelled here; the screen saves on pause and on leaving.
        super.onCleared()
    }
}
