package com.mfouad.almushaf.feature.memorize

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.MushafRepository
import com.mfouad.almushaf.core.data.PageFontStore
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.datastore.UserPreferencesStore
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.AppTopBar
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.PageWord
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.Concealment
import com.mfouad.almushaf.core.mushaf.MushafPage
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.mushaf.PageFonts
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import javax.inject.Inject
import kotlin.random.Random
import com.mfouad.almushaf.core.designsystem.R as DesignR

/**
 * A test of what is known by heart, on the page itself: one ayah is shown where it stands in
 * the mushaf and everything around it is hidden. A touch after it uncovers the ayah that
 * follows, a touch before it the ayah that precedes.
 */
@Serializable
data object PageTestRoute

class TestPage(val layout: PageLayout, val fonts: PageFonts)

data class PageTestState(
    val ready: Boolean = false,
    val surahs: List<Surah> = emptyList(),
    /** The surah the ayat are drawn from; 0 for the whole Quran. */
    val scope: Int = 0,
    val background: PageBackground = PageBackground.WHITE,
    /** The ayat uncovered so far, a run without gaps: first and last ayah id. */
    val first: Int = 0,
    val last: Int = 0,
    /** The ayah the test began with. */
    val start: Int = 0,
    val page: TestPage? = null,
) {
    val revealed: Set<Int> get() = if (first == 0) emptySet() else (first..last).toSet()
    val canGoBack: Boolean get() = first > 1
    val canGoOn: Boolean get() = last in 1 until TOTAL_AYAT

    /** Surah and ayah of an ayah id. */
    fun key(ayahId: Int): AyahKey? {
        val surah = surahs.lastOrNull { it.firstAyahId <= ayahId } ?: return null
        return AyahKey(surah.number, ayahId - surah.firstAyahId + 1)
    }

    companion object {
        const val TOTAL_AYAT = 6236
    }
}

@HiltViewModel
class PageTestViewModel @Inject constructor(
    private val quran: QuranRepository,
    private val mushafRepository: MushafRepository,
    private val fontStore: PageFontStore,
    private val typefaces: MushafTypefaces,
    private val preferences: UserPreferencesStore,
) : ViewModel() {
    private val _state = MutableStateFlow(PageTestState())
    val state: StateFlow<PageTestState> = _state.asStateFlow()

    private var mushaf = MushafId("")
    private var lineWidthEm = 15.75f
    private var basmala: List<PageWord> = emptyList()
    private var pageJob: Job? = null

    /** Tests can make the choice of ayah predictable. */
    var random: Random = Random.Default

    init {
        viewModelScope.launch {
            val prefs = preferences.preferences.first()
            mushaf = mushafRepository.descriptor(prefs.mushaf).id
            lineWidthEm = fontStore.catalog(mushaf).lineWidthEm
            basmala = mushafRepository.page(mushaf, 1)?.lines
                ?.firstOrNull { it.type == LineType.AYAH }?.words
                ?.filter { it.key == AyahKey(1, 1) && !it.isAyahEnd }.orEmpty()
            _state.update { it.copy(surahs = quran.surahs(), background = prefs.pageBackground) }
            another()
        }
    }

    /** Limits the test to one surah (0: the whole Quran) and asks a new ayah from it. */
    fun setScope(surah: Int) {
        _state.update { it.copy(scope = surah) }
        another()
    }

    /** Another ayah, picked at random from the scope. */
    fun another() {
        val s = _state.value
        if (s.surahs.isEmpty()) return
        val scope = s.surahs.getOrNull(s.scope - 1)
        val ids = if (scope != null) scope.firstAyahId until scope.firstAyahId + scope.ayahCount else 1..PageTestState.TOTAL_AYAT
        // Not the one just asked, where there is another to ask.
        var id = ids.random(random)
        if (id == s.start && ids.count() > 1) id = if (id == ids.last) ids.first else id + 1
        startAt(id)
    }

    /** Begins the test with one ayah uncovered. */
    fun startAt(ayahId: Int) {
        _state.update { it.copy(first = ayahId, last = ayahId, start = ayahId) }
        show(ayahId)
    }

    /** Uncovers the ayah after those shown; the page follows it. */
    fun revealNext() {
        val s = _state.value
        if (!s.canGoOn) return
        _state.update { it.copy(last = s.last + 1) }
        show(s.last + 1)
    }

    /** Uncovers the ayah before those shown; the page follows it. */
    fun revealPrevious() {
        val s = _state.value
        if (!s.canGoBack) return
        _state.update { it.copy(first = s.first - 1) }
        show(s.first - 1)
    }

    /** A touch on the page: after what is shown asks for the next ayah, before it for the previous one. */
    fun onTouched(ayahId: Int) {
        val s = _state.value
        when {
            ayahId > s.last -> revealNext()
            ayahId < s.first -> revealPrevious()
        }
    }

    /** Puts the page holding [ayahId] on screen, with whatever font is on the device, then with the page's own. */
    private fun show(ayahId: Int) {
        pageJob?.cancel()
        pageJob = viewModelScope.launch {
            val number = mushafRepository.pageOfAyah(mushaf, ayahId)
            if (_state.value.page?.layout?.page == number) {
                _state.update { it.copy(ready = true) }
                return@launch
            }
            val layout = mushafRepository.page(mushaf, number) ?: return@launch
            val (basmalaFont, local) = withContext(Dispatchers.IO) {
                fontStore.local(mushaf, 1)?.let(typefaces::load) to fontStore.local(mushaf, number)?.let(typefaces::load)
            }
            fun page(font: android.graphics.Typeface?) = TestPage(
                layout,
                PageFonts(
                    page = font, fallback = typefaces.unicodeHafs, surahNames = typefaces.surahNames, basmalaFont = basmalaFont,
                    basmala = basmala, lineWidthEm = lineWidthEm, colorGlyphs = false, banner = typefaces.surahBanner,
                ),
            )
            _state.update { it.copy(ready = true, page = page(local)) }
            if (local == null) {
                val downloaded = withContext(Dispatchers.IO) { runCatching { fontStore.ensure(mushaf, number) }.getOrNull()?.let(typefaces::load) }
                if (downloaded != null) _state.update { it.copy(page = page(downloaded)) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PageTestScreen(onBack: () -> Unit, viewModel: PageTestViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var choosingScope by remember { mutableStateOf(false) }
    val palette = PagePalette.of(state.background, LocalIsDark.current)
    val scopeName = state.surahs.getOrNull(state.scope - 1)?.let { stringResource(DesignR.string.common_surah_name, it.displayName()) }
        ?: stringResource(R.string.page_test_whole_quran)

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            AppTopBar(stringResource(R.string.page_test_title), onBack) {
                TextButton(onClick = { choosingScope = true }, modifier = Modifier.testTag("page_test_scope")) {
                    Text(scopeName, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Icon(AppIcons.ChevronDown, null)
                }
            }
        },
        bottomBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background).navigationBarsPadding()) {
                Text(
                    stringResource(R.string.page_test_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
                )
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedButton(
                        onClick = viewModel::revealPrevious, enabled = state.canGoBack,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("page_test_previous"),
                    ) { Text(stringResource(R.string.page_test_previous), maxLines = 1) }
                    Button(
                        onClick = viewModel::another,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("page_test_another"),
                    ) { Text(stringResource(R.string.page_test_another), maxLines = 1) }
                    OutlinedButton(
                        onClick = viewModel::revealNext, enabled = state.canGoOn,
                        modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("page_test_next"),
                    ) { Text(stringResource(R.string.page_test_next), maxLines = 1) }
                }
            }
        },
    ) { padding ->
        val page = state.page
        // What is uncovered, for tests and for screen readers: the hidden text itself stays unread.
        val shown = listOfNotNull(state.key(state.first), state.key(state.last).takeIf { state.last != state.first })
            .joinToString("-") { it.toString() }
        androidx.compose.foundation.layout.BoxWithConstraints(
            Modifier.fillMaxSize().padding(padding).background(palette.background)
                .semantics { contentDescription = shown }.testTag("page_test"),
            contentAlignment = Alignment.TopCenter,
        ) {
            // The whole page in view, as in the mushaf: where the screen is too short for a page
            // as wide as itself, the page is drawn narrower rather than left to scroll.
            val pageWidth = minOf(maxWidth, maxHeight * PAGE_WIDTH_TO_HEIGHT)
            if (page != null) {
                // A mushaf page reads right to left whatever the language of the app.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    MushafPage(
                        layout = page.layout,
                        fonts = page.fonts,
                        palette = palette,
                        fills = mapOf(state.start to palette.selection),
                        concealment = remember(state.first, state.last) { Concealment(state.revealed, firstWordHint = false) },
                        onTap = { word, _ -> if (word != null) viewModel.onTouched(word.ayahId) },
                        modifier = Modifier.width(pageWidth).fillMaxHeight().testTag("page_test_page_${page.layout.page}"),
                    )
                }
            }
        }
    }

    if (choosingScope) {
        ModalBottomSheet(onDismissRequest = { choosingScope = false }, containerColor = MaterialTheme.colorScheme.surface) {
            LazyColumn(state = rememberLazyListState((state.scope - 2).coerceAtLeast(0)), modifier = Modifier.testTag("page_test_scopes")) {
                item(key = 0) {
                    ScopeRow(stringResource(R.string.page_test_whole_quran), state.scope == 0, "page_test_scope_0") {
                        viewModel.setScope(0)
                        choosingScope = false
                    }
                }
                items(state.surahs, key = { it.number }) { surah ->
                    ScopeRow("${localizedNumber(surah.number)}  ${surah.displayName()}", state.scope == surah.number, "page_test_scope_${surah.number}") {
                        viewModel.setScope(surah.number)
                        choosingScope = false
                    }
                }
            }
        }
    }
}

/** Width of a full fifteen-line page for each unit of its height, a little under what it measures. */
private const val PAGE_WIDTH_TO_HEIGHT = 0.52f

@Composable
private fun ScopeRow(title: String, selected: Boolean, tag: String, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .heightIn(min = 54.dp).padding(horizontal = AppTheme.spacing.gutter).testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        if (selected) Icon(AppIcons.Check, null, tint = AppTheme.colors.primary)
    }
    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
}
