package com.mfouad.almushaf.feature.tajweed

import com.mfouad.almushaf.core.designsystem.AppIcons
import android.graphics.Typeface
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.audio.PlaybackEngine
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.data.QuranRepository
import com.mfouad.almushaf.core.data.TajweedExample
import com.mfouad.almushaf.core.data.TajweedRepository
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.TajweedPalette
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.exceptBottom
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.partialSheetProperties
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.TajweedRule
import com.mfouad.almushaf.core.model.TajweedSpan
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import javax.inject.Inject
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Serializable
data object TajweedRoute

fun TajweedRule.nameRes(): Int = when (this) {
    TajweedRule.HAMZAT_WASL -> R.string.tajweed_name_hamzat_wasl
    TajweedRule.SILENT -> R.string.tajweed_name_silent
    TajweedRule.LAM_SHAMSIYYAH -> R.string.tajweed_name_lam_shamsiyyah
    TajweedRule.MADD_NORMAL -> R.string.tajweed_name_madd_normal
    TajweedRule.MADD_PERMISSIBLE -> R.string.tajweed_name_madd_permissible
    TajweedRule.MADD_OBLIGATORY -> R.string.tajweed_name_madd_obligatory
    TajweedRule.MADD_NECESSARY -> R.string.tajweed_name_madd_necessary
    TajweedRule.QALQALAH -> R.string.tajweed_name_qalqalah
    TajweedRule.GHUNNAH -> R.string.tajweed_name_ghunnah
    TajweedRule.IKHFA -> R.string.tajweed_name_ikhfa
    TajweedRule.IKHFA_SHAFAWI -> R.string.tajweed_name_ikhfa_shafawi
    TajweedRule.IDGHAM_GHUNNAH -> R.string.tajweed_name_idgham_ghunnah
    TajweedRule.IDGHAM_NO_GHUNNAH -> R.string.tajweed_name_idgham_no_ghunnah
    TajweedRule.IDGHAM_SHAFAWI -> R.string.tajweed_name_idgham_shafawi
    TajweedRule.IDGHAM_MUTAJANISAYN -> R.string.tajweed_name_idgham_mutajanisayn
    TajweedRule.IDGHAM_MUTAQARIBAYN -> R.string.tajweed_name_idgham_mutaqaribayn
    TajweedRule.IQLAB -> R.string.tajweed_name_iqlab
}

fun TajweedRule.aboutRes(): Int = when (this) {
    TajweedRule.HAMZAT_WASL -> R.string.tajweed_about_hamzat_wasl
    TajweedRule.SILENT -> R.string.tajweed_about_silent
    TajweedRule.LAM_SHAMSIYYAH -> R.string.tajweed_about_lam_shamsiyyah
    TajweedRule.MADD_NORMAL -> R.string.tajweed_about_madd_normal
    TajweedRule.MADD_PERMISSIBLE -> R.string.tajweed_about_madd_permissible
    TajweedRule.MADD_OBLIGATORY -> R.string.tajweed_about_madd_obligatory
    TajweedRule.MADD_NECESSARY -> R.string.tajweed_about_madd_necessary
    TajweedRule.QALQALAH -> R.string.tajweed_about_qalqalah
    TajweedRule.GHUNNAH -> R.string.tajweed_about_ghunnah
    TajweedRule.IKHFA -> R.string.tajweed_about_ikhfa
    TajweedRule.IKHFA_SHAFAWI -> R.string.tajweed_about_ikhfa_shafawi
    TajweedRule.IDGHAM_GHUNNAH -> R.string.tajweed_about_idgham_ghunnah
    TajweedRule.IDGHAM_NO_GHUNNAH -> R.string.tajweed_about_idgham_no_ghunnah
    TajweedRule.IDGHAM_SHAFAWI -> R.string.tajweed_about_idgham_shafawi
    TajweedRule.IDGHAM_MUTAJANISAYN -> R.string.tajweed_about_idgham_mutajanisayn
    TajweedRule.IDGHAM_MUTAQARIBAYN -> R.string.tajweed_about_idgham_mutaqaribayn
    TajweedRule.IQLAB -> R.string.tajweed_about_iqlab
}

/** Ayah text with each tajweed span in its rule's colour; [only] dims every other rule. */
fun tajweedText(text: String, spans: List<TajweedSpan>, dark: Boolean, only: TajweedRule? = null): AnnotatedString = buildAnnotatedString {
    append(text)
    for (span in spans) {
        if (only != null && span.rule != only) continue
        if (span.end <= text.length) addStyle(SpanStyle(color = TajweedPalette.color(span.rule, dark)), span.start, span.end)
    }
}

@HiltViewModel
class TajweedViewModel @Inject constructor(
    private val tajweed: TajweedRepository,
    private val quran: QuranRepository,
    private val engine: PlaybackEngine,
    typefaces: MushafTypefaces,
) : ViewModel() {
    val quranTypeface: Typeface = typefaces.unicodeHafs

    private val _examples = MutableStateFlow<Map<TajweedRule, List<TajweedExample>>>(emptyMap())
    val examples: StateFlow<Map<TajweedRule, List<TajweedExample>>> = _examples.asStateFlow()

    private val _surahs = MutableStateFlow<List<Surah>>(emptyList())
    val surahs: StateFlow<List<Surah>> = _surahs.asStateFlow()

    init {
        viewModelScope.launch { _surahs.value = quran.surahs() }
    }

    private val _inAyah = MutableStateFlow<TajweedExample?>(null)
    /** The ayah the reader tapped, when a rule is opened from the text. */
    val inAyah: StateFlow<TajweedExample?> = _inAyah.asStateFlow()

    fun loadAyah(ayahId: Int?) {
        _inAyah.value = null
        if (ayahId == null) return
        viewModelScope.launch {
            val ayah = quran.ayahById(ayahId) ?: return@launch
            _inAyah.value = TajweedExample(ayah, tajweed.spans(ayahId))
        }
    }

    fun loadExamples(rule: TajweedRule) {
        if (rule in _examples.value) return
        viewModelScope.launch {
            val list = tajweed.examples(rule)
            _examples.value = _examples.value + (rule to list)
        }
    }

    /** Recites one ayah, as the audio example of a rule. */
    fun listen(key: AyahKey) = engine.play(key, repeat = RepeatSettings(rangeStart = key, rangeEnd = key))
}

@Composable
private fun RuleDot(rule: TajweedRule) {
    Box(Modifier.size(18.dp).clip(CircleShape).background(TajweedPalette.color(rule, LocalIsDark.current)))
}

/** Lessons: every rule with its colour, what it means, and examples from the mushaf that can be played. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedScreen(onBack: () -> Unit, viewModel: TajweedViewModel = hiltViewModel()) {
    var open by rememberSaveable { mutableStateOf<Int?>(null) }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.tajweed_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding.exceptBottom()).testTag("tajweed_lessons"), contentPadding = PaddingValues(bottom = 24.dp + padding.calculateBottomPadding())) {
            item {
                Text(
                    stringResource(R.string.tajweed_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
                )
            }
            items(TajweedRule.entries, key = { it.name }) { rule ->
                Column(Modifier.clickable(role = Role.Button) { open = rule.ordinal }.testTag("tajweed_rule_${rule.name}")) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        RuleDot(rule)
                        Column(Modifier.padding(start = 14.dp)) {
                            Text(stringResource(rule.nameRes()), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(rule.aboutRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                            )
                        }
                    }
                    Hairline(Modifier.padding(start = 52.dp))
                }
            }
        }
    }
    open?.let { index -> TajweedRuleSheet(TajweedRule.entries[index], ayahId = null, onDismiss = { open = null }, viewModel = viewModel) }
}

/**
 * One rule explained: name, colour, meaning, and examples from the mushaf with audio.
 *
 * @param ayahId when opened from an ayah in the reader, that ayah is shown first as "in this ayah"
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TajweedRuleSheet(
    rule: TajweedRule,
    ayahId: Int?,
    onDismiss: () -> Unit,
    onOpenLessons: (() -> Unit)? = null,
    viewModel: TajweedViewModel = hiltViewModel(),
) {
    val examples by viewModel.examples.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val inAyah by viewModel.inAyah.collectAsStateWithLifecycle()
    LaunchedEffect(rule) { viewModel.loadExamples(rule) }
    LaunchedEffect(ayahId) { viewModel.loadAyah(ayahId) }
    val font = remember { FontFamily(viewModel.quranTypeface) }
    val dark = LocalIsDark.current

    ModalBottomSheet(onDismissRequest = onDismiss, properties = partialSheetProperties(), containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp).testTag("tajweed_rule_sheet")) {
            Row(Modifier.padding(horizontal = AppTheme.spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
                RuleDot(rule)
                Text(
                    stringResource(rule.nameRes()),
                    style = MaterialTheme.typography.titleLarge,
                    modifier = Modifier.padding(start = 12.dp).semantics { heading() }.testTag("tajweed_rule_name"),
                )
            }
            Text(
                stringResource(rule.aboutRes()),
                style = MaterialTheme.typography.bodyLarge,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp),
            )
            val shown = listOfNotNull(inAyah) + examples[rule].orEmpty().filter { it.ayah.id != inAyah?.ayah?.id }
            shown.forEachIndexed { i, example ->
                // A heading before the ayah the reader came from, and one before the other examples.
                val heading = when {
                    i == 0 && inAyah != null -> R.string.tajweed_rule_in_ayah
                    i == (if (inAyah != null) 1 else 0) -> R.string.tajweed_examples
                    else -> null
                }
                if (heading != null) {
                    Text(
                        stringResource(heading),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(top = 8.dp),
                    )
                }
                Row(Modifier.padding(start = AppTheme.spacing.gutter, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                // Only this rule is coloured, so the eye finds it at once.
                                text = tajweedText(example.ayah.text, example.spans, dark, only = rule),
                                style = TextStyle(fontFamily = font, fontSize = 24.sp, lineHeight = 46.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                        Text(
                            stringResource(
                                DesignR.string.common_surah_ayah,
                                surahs.getOrNull(example.ayah.key.surah - 1)?.displayName().orEmpty(),
                                localizedNumber(example.ayah.key.ayah),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    IconButton(onClick = { viewModel.listen(example.ayah.key) }) {
                        Icon(AppIcons.Volume, stringResource(R.string.tajweed_listen))
                    }
                }
                Hairline(Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp))
            }
            if (onOpenLessons != null) {
                TextButton(onClick = onOpenLessons, modifier = Modifier.padding(horizontal = 12.dp)) { Text(stringResource(R.string.tajweed_open_lessons)) }
            }
        }
    }
}

/** A row of coloured chips naming the rules; shown above the ayah list in tajweed mode. */
@Composable
fun TajweedLegend(onRule: (TajweedRule) -> Unit, modifier: Modifier = Modifier) {
    // One chip per colour family keeps the legend short; the lessons list every rule.
    val shown = listOf(
        TajweedRule.MADD_NORMAL, TajweedRule.MADD_OBLIGATORY, TajweedRule.MADD_NECESSARY, TajweedRule.GHUNNAH, TajweedRule.QALQALAH,
        TajweedRule.IKHFA, TajweedRule.IDGHAM_GHUNNAH, TajweedRule.IDGHAM_NO_GHUNNAH, TajweedRule.IQLAB, TajweedRule.HAMZAT_WASL,
    )
    Row(
        modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp).testTag("tajweed_legend"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        shown.forEach { rule ->
            Row(
                Modifier
                    .clip(MaterialTheme.shapes.small)
                    .clickable(role = Role.Button) { onRule(rule) }
                    .heightIn(min = 48.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(12.dp).clip(CircleShape).background(TajweedPalette.color(rule, LocalIsDark.current)))
                Text(stringResource(rule.nameRes()), style = MaterialTheme.typography.labelMedium, maxLines = 1, modifier = Modifier.padding(start = 6.dp))
            }
        }
    }
}
