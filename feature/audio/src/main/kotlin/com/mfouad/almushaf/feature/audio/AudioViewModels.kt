package com.mfouad.almushaf.feature.audio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.audio.AudioDownload
import com.mfouad.almushaf.core.audio.AudioDownloadRepository
import com.mfouad.almushaf.core.audio.DownloadState
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.ReciterRepository
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Surah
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
import javax.inject.Inject

data class ReciterRow(val reciter: Reciter, val selected: Boolean, val downloadedSurahs: Int, val storedBytes: Long)

data class RecitersUiState(val reciters: List<ReciterRow> = emptyList(), val pending: Int = 0)

@HiltViewModel
class RecitersViewModel @Inject constructor(
    private val reciterRepository: ReciterRepository,
    private val downloads: AudioDownloadRepository,
    private val preferences: UserPreferencesStore,
) : ViewModel() {

    private val catalogue = MutableStateFlow<List<Reciter>>(emptyList())

    val state: StateFlow<RecitersUiState> =
        combine(catalogue, preferences.preferences.map { it.reciterId }, downloads.all) { reciters, selected, all ->
            val done = all.filter { it.state == DownloadState.DONE }.groupBy { it.reciterId }
            RecitersUiState(
                reciters = reciters.map { r ->
                    val mine = done[r.id].orEmpty()
                    ReciterRow(r, r.id == selected, mine.size, mine.sumOf { it.totalBytes })
                },
                pending = all.count { it.state != DownloadState.DONE },
            )
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), RecitersUiState())

    init {
        viewModelScope.launch { catalogue.value = reciterRepository.reciters() }
    }

    fun select(reciterId: Int) = viewModelScope.launch { preferences.setReciter(reciterId) }
}

data class SurahAudioRow(val surah: Surah, val durationMs: Long, val sizeBytes: Long, val download: AudioDownload?)

data class ReciterUiState(
    val reciter: Reciter? = null,
    val rows: List<SurahAudioRow> = emptyList(),
    val downloadedCount: Int = 0,
    val storedBytes: Long = 0,
)

@HiltViewModel
class ReciterViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val reciterRepository: ReciterRepository,
    private val downloads: AudioDownloadRepository,
    private val quran: QuranRepository,
    private val engine: PlaybackEngine,
    private val preferences: UserPreferencesStore,
) : ViewModel() {

    private val reciterId = savedStateHandle.toRoute<ReciterRoute>().reciterId
    private val base = MutableStateFlow<Pair<Reciter, List<Surah>>?>(null)

    val playback: StateFlow<PlaybackState> = engine.state

    val state: StateFlow<ReciterUiState> = combine(base, downloads.forReciter(reciterId)) { base, byId ->
        if (base == null) return@combine ReciterUiState()
        val (reciter, surahs) = base
        val done = byId.values.filter { it.state == DownloadState.DONE }
        ReciterUiState(
            reciter = reciter,
            rows = surahs.map { s ->
                SurahAudioRow(s, reciter.durationsMs[s.number - 1], reciter.size(s.number), byId[s.number])
            },
            downloadedCount = done.size,
            storedBytes = done.sumOf { it.totalBytes },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ReciterUiState())

    /** First and last surah of each juz, for "download a juz". */
    private val _juzSurahs = MutableStateFlow<List<IntRange>>(emptyList())
    val juzSurahs: StateFlow<List<IntRange>> = _juzSurahs.asStateFlow()

    init {
        viewModelScope.launch {
            val reciter = reciterRepository.reciter(reciterId) ?: return@launch
            base.value = reciter to quran.surahs()
            val starts = quran.quarterStarts().filterIndexed { i, _ -> i % 8 == 0 }.map { it.key }
            _juzSurahs.update {
                starts.mapIndexed { i, start ->
                    val next = starts.getOrNull(i + 1)
                    // A juz that ends mid-surah still needs that surah's file.
                    val last = when {
                        next == null -> 114
                        next.ayah == 1 -> next.surah - 1
                        else -> next.surah
                    }
                    start.surah..last
                }
            }
        }
    }

    fun play(surah: Int) {
        viewModelScope.launch { preferences.setReciter(reciterId) }
        engine.play(AyahKey(surah, 1), reciterId)
    }

    fun download(surah: Int) = viewModelScope.launch { downloads.enqueue(reciterId, listOf(surah)) }
    fun downloadJuz(juz: Int) = viewModelScope.launch {
        _juzSurahs.value.getOrNull(juz - 1)?.let { downloads.enqueue(reciterId, it.toList()) }
    }
    fun downloadAll() = viewModelScope.launch { downloads.enqueue(reciterId, (1..114).toList()) }
    fun delete(surah: Int) = viewModelScope.launch { downloads.delete(reciterId, surah) }
    fun deleteAll() = viewModelScope.launch { downloads.deleteReciter(reciterId) }
}

data class DownloadsUiState(
    val queue: List<DownloadRow> = emptyList(),
    val storage: List<StorageRow> = emptyList(),
    val paused: Boolean = false,
    val totalBytes: Long = 0,
)

data class DownloadRow(val download: AudioDownload, val reciter: Reciter, val surah: Surah)
data class StorageRow(val reciter: Reciter, val bytes: Long, val surahs: Int)

@HiltViewModel
class DownloadsViewModel @Inject constructor(
    private val reciterRepository: ReciterRepository,
    private val downloads: AudioDownloadRepository,
    private val quran: QuranRepository,
) : ViewModel() {

    val state: StateFlow<DownloadsUiState> = downloads.all.map { all ->
        val reciters = reciterRepository.reciters().associateBy { it.id }
        val surahs = quran.surahs()
        val pending = all.filter { it.state != DownloadState.DONE }
        val done = all.filter { it.state == DownloadState.DONE }.groupBy { it.reciterId }
        DownloadsUiState(
            queue = pending.mapNotNull { d ->
                val r = reciters[d.reciterId] ?: return@mapNotNull null
                DownloadRow(d, r, surahs[d.surah - 1])
            },
            storage = done.mapNotNull { (id, list) ->
                val r = reciters[id] ?: return@mapNotNull null
                StorageRow(r, list.sumOf { it.totalBytes }, list.size)
            }.sortedByDescending { it.bytes },
            paused = pending.isNotEmpty() && pending.none { it.state == DownloadState.QUEUED || it.state == DownloadState.DOWNLOADING },
            totalBytes = done.values.flatten().sumOf { it.totalBytes },
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), DownloadsUiState())

    fun pause() = viewModelScope.launch { downloads.pauseAll() }
    fun resume() = viewModelScope.launch { downloads.resumeAll() }
    fun cancelPending() = viewModelScope.launch { downloads.cancelPending() }
    fun cancel(row: DownloadRow) = viewModelScope.launch { downloads.delete(row.download.reciterId, row.download.surah) }
    fun deleteReciter(reciterId: Int) = viewModelScope.launch { downloads.deleteReciter(reciterId) }
}
