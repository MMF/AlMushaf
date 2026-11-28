package com.mfouad.almushaf.feature.search

import android.graphics.Typeface
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.navigation.toRoute
import com.mfouad.almushaf.core.data.LibraryRepository
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.SearchMode
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.data.TextSearchHit
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.SearchFilter
import com.mfouad.almushaf.core.data.SearchRepository
import com.mfouad.almushaf.core.data.SearchResults
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Where to look: the Quran itself, or the stored text of translations or tafasir. */
enum class SearchScope { QURAN, TRANSLATIONS, TAFSIR }

private data class Request(val query: String, val filter: SearchFilter, val mode: SearchMode, val scope: SearchScope)

data class SearchUiState(
    val query: String = "",
    val filter: SearchFilter = SearchFilter(),
    val mode: SearchMode = SearchMode.TEXT,
    val scope: SearchScope = SearchScope.QURAN,
    /** Results when searching translations or tafasir; null when searching the Quran. */
    val textHits: List<TextSearchHit>? = null,
    val results: SearchResults? = null,
    val searching: Boolean = false,
    val surahs: List<Surah> = emptyList(),
    /** Page of each hit's ayah, by ayah id. */
    val pages: Map<Int, Int> = emptyMap(),
)

@OptIn(FlowPreview::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val library: LibraryRepository,
    private val search: SearchRepository,
    private val quran: QuranRepository,
    private val mushaf: MushafRepository,
    private val preferences: UserPreferencesStore,
    typefaces: MushafTypefaces,
) : ViewModel() {

    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _state = MutableStateFlow(SearchUiState())
    val state: StateFlow<SearchUiState> = _state.asStateFlow()

    val history: StateFlow<List<String>> =
        search.recentQueries.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val request = MutableStateFlow(Request("", SearchFilter(), SearchMode.TEXT, SearchScope.QURAN))

    init {
        val route = savedStateHandle.toRoute<SearchRoute>()
        if (route.query.isNotBlank()) {
            val mode = SearchMode.entries.getOrElse(route.mode) { SearchMode.TEXT }
            _state.update { it.copy(query = route.query, mode = mode, searching = true) }
            request.value = Request(route.query, SearchFilter(), mode, SearchScope.QURAN)
        }
        viewModelScope.launch { _state.update { it.copy(surahs = quran.surahs()) } }
        viewModelScope.launch {
            // Search as the user types, without running a query for every keystroke.
            request.debounce(180).collectLatest { (query, filter, mode, scope) ->
                if (query.isBlank()) {
                    _state.update { it.copy(results = null, textHits = null, searching = false) }
                    return@collectLatest
                }
                if (scope != SearchScope.QURAN) {
                    val kind = if (scope == SearchScope.TAFSIR) TextKind.TAFSIR else TextKind.TRANSLATION
                    val hits = library.search(query, kind)
                    _state.update { it.copy(results = null, textHits = hits, searching = false) }
                    return@collectLatest
                }
                val results = if (mode == SearchMode.TEXT) search.search(query, filter) else search.searchMorphology(query, mode, filter)
                val mushafId = preferences.preferences.first().mushaf
                val pages = results.hits.associate { it.ayahId to mushaf.pageOfAyah(mushafId, it.ayahId) }
                _state.update { it.copy(results = results, textHits = null, pages = pages, searching = false) }
            }
        }
    }

    fun setQuery(query: String) = submit { it.copy(query = query) }
    fun setFilter(filter: SearchFilter) = submit { it.copy(filter = filter) }
    fun setMode(mode: SearchMode) = submit { it.copy(mode = mode) }
    fun setScope(scope: SearchScope) = submit { it.copy(scope = scope) }

    private fun submit(change: (SearchUiState) -> SearchUiState) {
        _state.update { change(it).let { s -> s.copy(searching = s.query.isNotBlank()) } }
        val s = _state.value
        request.value = Request(s.query, s.filter, s.mode, s.scope)
    }

    /** Called when the user acts on a result: that query is worth remembering. */
    fun rememberQuery() {
        val q = _state.value.query
        viewModelScope.launch { search.remember(q) }
    }

    fun forget(query: String) = viewModelScope.launch { search.forget(query) }
    fun clearHistory() = viewModelScope.launch { search.clearHistory() }
}
