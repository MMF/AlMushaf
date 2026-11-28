package com.mfouad.almushaf.feature.wordtools

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.selected
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.widthIn
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.WordInfo
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

/**
 * Everything known about one word: meaning, root, lemma, its parts and their grammar, and the
 * other places the same root occurs.
 *
 * @param onOpenAyah open another occurrence in the reader
 * @param onSearchRoot open the full root search
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    ayahId: Int,
    position: Int,
    onDismiss: () -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    onSearchRoot: (String) -> Unit,
    viewModel: WordViewModel = hiltViewModel(),
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = false),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        WordContent(ayahId, position, onOpenAyah, onSearchRoot, Modifier.fillMaxHeight(0.9f), viewModel)
    }
}

/** The word details on their own, for placing inside another sheet (the ayah's long-press sheet). */
@Composable
fun WordContent(
    ayahId: Int,
    position: Int,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    onSearchRoot: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(ayahId, position) { viewModel.show(ayahId, position) }
    val quranFont = remember { FontFamily(viewModel.quranTypeface) }
    run {
        val word = state.word
        if (state.words.isEmpty()) {
            Box(Modifier.fillMaxWidth().padding(48.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
            return
        }
        LazyColumn(modifier.fillMaxWidth().navigationBarsPadding().testTag("word_sheet")) {
            item(key = "ayah") { AyahWords(state, quranFont, onSelect = viewModel::select) }
            if (state.topics.isNotEmpty()) {
                item(key = "topics") { Topics(state, onOpen = viewModel::openTopic) }
            }
            if (word == null) {
                item(key = "none") {
                    if (!state.loading) Text(stringResource(R.string.word_unavailable), modifier = Modifier.padding(AppTheme.spacing.xl))
                }
                return@LazyColumn
            }
            item(key = "head") { Head(word, quranFont) }
            state.glosses.firstOrNull { state.selected in it }?.let { gloss ->
                item(key = "gloss") { ArabicMeaning(gloss, quranFont) }
            }
            item(key = "morph") { Morphology(word, quranFont, onSearchRoot) }
            val root = word.root
            if (state.occurrences.isNotEmpty() && root != null) {
                item(key = "occ_title") {
                    SectionLabel(stringResource(R.string.word_occurrences, localizedNumber(word.rootOccurrences)))
                }
                items(state.occurrences, key = { "${it.ayahId}/${it.position}" }) { o ->
                    val surah = state.surahs.getOrNull(o.key.surah - 1)
                    Column(Modifier.clickable(role = Role.Button) { onOpenAyah(o.key.surah, o.key.ayah) }.testTag("occurrence_${o.ayahId}_${o.position}")) {
                        Row(
                            Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(horizontal = AppTheme.spacing.gutter),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(o.key.ayah)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.weight(1f),
                            )
                            Text(o.text, style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, color = MaterialTheme.colorScheme.onSurface))
                        }
                        Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                    }
                }
                if (word.rootOccurrences > state.occurrences.size) {
                    item(key = "occ_more") {
                        AssistChip(
                            onClick = { onSearchRoot(root) },
                            label = { Text(stringResource(R.string.word_all_occurrences)) },
                            leadingIcon = { Icon(Icons.Outlined.Search, null, Modifier.size(18.dp)) },
                            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp),
                        )
                    }
                }
            }
        }
    }
}

/** The whole ayah; the chosen word stands out in the accent colour, and any other word can be tapped. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AyahWords(state: WordUiState, quranFont: FontFamily, onSelect: (Int) -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 12.dp)) {
        val surah = state.key?.let { state.surahs.getOrNull(it.surah - 1) }
        Text(
            stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(state.key?.ayah ?: 0)),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 8.dp).testTag("word_reference"),
        )
        // The ayah on one line that scrolls sideways, each word with its meaning beneath it.
        val listState = androidx.compose.foundation.lazy.rememberLazyListState()
        LaunchedEffect(state.ayahId, state.selected) {
            if (state.selected > 0) listState.animateScrollToItem((state.selected - 2).coerceAtLeast(0))
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            androidx.compose.foundation.lazy.LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp).testTag("sheet_words"),
                verticalAlignment = Alignment.Top,
            ) {
                items(state.words.size, key = { it }) { i ->
                    val position = i + 1
                    val chosen = position == state.selected
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .then(if (chosen) Modifier.background(MaterialTheme.colorScheme.secondaryContainer) else Modifier)
                            .clickable(role = Role.Button) { onSelect(position) }
                            .semantics { selected = chosen }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("sheet_word_$position"),
                    ) {
                        Text(
                            text = state.words[i],
                            style = TextStyle(
                                fontFamily = quranFont, fontSize = 27.sp, lineHeight = 48.sp,
                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            ),
                        )
                        // A small mark under words that have an Arabic explanation.
                        if (state.glosses.any { position in it }) {
                            Box(Modifier.padding(bottom = 2.dp).size(5.dp).clip(androidx.compose.foundation.shape.CircleShape).background(AppTheme.extra.gold))
                        }
                        val meaning = state.meanings.getOrNull(i).orEmpty()
                        if (meaning.isNotBlank()) {
                            Text(
                                text = meaning,
                                style = MaterialTheme.typography.bodySmall,
                                color = if (chosen) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                modifier = Modifier.widthIn(max = 120.dp),
                            )
                        }
                    }
                }
                item(key = "marker") {
                    Text(state.marker, style = TextStyle(fontFamily = quranFont, fontSize = 27.sp, lineHeight = 48.sp, color = AppTheme.extra.gold), modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
        }
        Hairline()
    }
}

/** Thematic classification of the ayah. Shown only when a topic dataset is installed. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Topics(state: WordUiState, onOpen: (com.mfouad.almushaf.core.data.Topic) -> Unit) {
    Column(Modifier.fillMaxWidth().testTag("word_topics")) {
        SectionLabel(stringResource(R.string.word_topics))
        FlowRow(Modifier.padding(horizontal = AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            state.topics.forEach { topic ->
                AssistChip(onClick = { onOpen(topic) }, label = { Text(topic.name) })
            }
        }
        state.topicAyat?.let { open ->
            Text(open.topic.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp))
            open.segments.forEach { segment ->
                val surah = state.surahs.getOrNull(segment.from.surah - 1)
                Text(
                    stringResource(R.string.word_topic_range, surah?.displayName().orEmpty(), localizedNumber(segment.from.ayah), localizedNumber(segment.to.ayah)),
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 4.dp),
                )
            }
        }
        Hairline(Modifier.padding(top = 8.dp))
    }
}

@Composable
private fun Head(word: WordInfo, quranFont: FontFamily) {
    Column(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            word.text,
            style = TextStyle(fontFamily = quranFont, fontSize = 44.sp, lineHeight = 80.sp, color = MaterialTheme.colorScheme.onSurface),
            textAlign = TextAlign.Center,
            modifier = Modifier.testTag("word_text"),
        )
        if (word.transliteration.isNotBlank()) {
            Text(word.transliteration, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (word.meaningEn.isNotBlank()) {
            // The word-by-word meaning dataset is English; it is shown in both interface languages.
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Text(
                    word.meaningEn,
                    style = MaterialTheme.typography.titleMedium,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp, bottom = 12.dp).testTag("word_meaning"),
                )
            }
        }
        Hairline()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Morphology(word: WordInfo, quranFont: FontFamily, onSearchRoot: (String) -> Unit) {
    Column(Modifier.fillMaxWidth()) {
        SectionLabel(stringResource(R.string.word_morphology))
        Row(Modifier.padding(horizontal = AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            word.root?.let { root ->
                Fact(stringResource(R.string.word_root), root.toCharArray().joinToString(" "), quranFont, Modifier.weight(1f).testTag("word_root")) { onSearchRoot(root) }
            }
            word.lemma?.let { lemma ->
                Fact(stringResource(R.string.word_lemma), lemma, quranFont, Modifier.weight(1f).testTag("word_lemma"), null)
            }
        }
        val stem = word.segments.firstOrNull { !it.isPrefix && !it.isSuffix }
        stem?.let { s ->
            MorphologyLabels.verbPattern(s)?.let { pattern ->
                Row(Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(top = 12.dp)) {
                    Fact(stringResource(R.string.word_pattern), stringResource(pattern), quranFont, Modifier.weight(1f).testTag("word_pattern"), null)
                }
            }
        }

        SectionLabel(stringResource(R.string.word_grammar))
        word.segments.forEach { segment ->
            Row(
                Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    segment.form,
                    style = TextStyle(fontFamily = quranFont, fontSize = 24.sp, color = MaterialTheme.colorScheme.primary),
                    modifier = Modifier.padding(end = 16.dp),
                )
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MorphologyLabels.describe(segment).forEach { label -> Tag(label) }
                }
            }
        }
        Text(
            stringResource(R.string.word_grammar_note),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
        )
        Hairline()
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 16.dp, bottom = 8.dp).semantics { heading() },
    )
}

@Composable
private fun Fact(label: String, value: String, quranFont: FontFamily, modifier: Modifier, onClick: (() -> Unit)?) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(value, style = TextStyle(fontFamily = quranFont, fontSize = 24.sp, lineHeight = 40.sp, color = MaterialTheme.colorScheme.onSurface))
        }
    }
}

@Composable
private fun Tag(text: String) {
    Surface(color = MaterialTheme.colorScheme.secondaryContainer, shape = MaterialTheme.shapes.small) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSecondaryContainer, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}

/** The Arabic explanation of the chosen word or the phrase it belongs to, exactly as the book gives it. */
@Composable
private fun ArabicMeaning(gloss: com.mfouad.almushaf.core.data.WordGloss, quranFont: FontFamily) {
    Column(Modifier.fillMaxWidth().testTag("word_gloss")) {
        SectionLabel(stringResource(R.string.word_gloss_title))
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Column(
                Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter)
                    .clip(MaterialTheme.shapes.large).background(MaterialTheme.colorScheme.surfaceContainerHigh).padding(16.dp),
            ) {
                Text(gloss.phrase, style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, lineHeight = 40.sp, color = MaterialTheme.colorScheme.primary))
                Text(
                    gloss.meaning,
                    style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 32.sp),
                    modifier = Modifier.padding(top = 4.dp).testTag("word_gloss_meaning"),
                )
            }
        }
        Text(
            stringResource(R.string.word_gloss_source),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
        )
    }
}
