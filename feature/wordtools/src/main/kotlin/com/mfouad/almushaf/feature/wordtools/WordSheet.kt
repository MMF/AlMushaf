package com.mfouad.almushaf.feature.wordtools

import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.WordInfo
import com.mfouad.almushaf.core.designsystem.AppAssistChip
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** What the sheet's buttons do to the ayah the word belongs to; the reader supplies them. */
class WordSheetActions(
    val bookmarked: Boolean,
    val hasNote: Boolean,
    val onShare: () -> Unit,
    val onBookmark: () -> Unit,
    val onNote: () -> Unit,
    /** The ayah's other actions (highlight, copy, recite from here). */
    val onMore: () -> Unit,
    val onTafsir: () -> Unit,
    val onListen: () -> Unit,
)

/**
 * The sheet a word opens. From the top: a brown header with the place of the ayah and its
 * actions; the whole ayah on one line that scrolls sideways, a meaning under every word, the
 * pressed word marked; a box of fixed height with what is known about the chosen word, one
 * tab for each kind of fact, and a button that says the word aloud; and, always in view at
 * the bottom, the tafsir and the recitation of the ayah.
 *
 * It leaves as any sheet does: drag it down, touch outside it, or go back.
 *
 * @param onOpenAyah open another occurrence of the root in the reader
 * @param onSearchRoot open the full root search
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WordSheet(
    ayahId: Int,
    position: Int,
    actions: WordSheetActions,
    onDismiss: () -> Unit,
    onOpenAyah: (surah: Int, ayah: Int) -> Unit,
    onSearchRoot: (String) -> Unit,
    viewModel: WordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(ayahId, position) { viewModel.show(ayahId, position) }
    val quranFont = remember { FontFamily(viewModel.quranTypeface) }
    val context = LocalContext.current
    val failed = stringResource(R.string.word_speak_failed)
    LaunchedEffect(state.speakFailed) {
        if (state.speakFailed) {
            Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
            viewModel.speakFailureShown()
        }
    }
    val corner = 28.dp
    ModalBottomSheet(
        onDismissRequest = {
            viewModel.stopSpeaking()
            onDismiss()
        },
        // The sheet is as tall as its content: there is nothing half-open to stop at.
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = AppTheme.colors.background,
        shape = RoundedCornerShape(topStart = corner, topEnd = corner),
        // The header is the handle.
        dragHandle = null,
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().testTag("word_sheet")) {
            Header(state, actions)
            AyahWords(state, quranFont, onSelect = viewModel::select)
            WordBox(state, quranFont, onSpeak = viewModel::speak, onOpenAyah = onOpenAyah, onSearchRoot = onSearchRoot)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp).padding(top = 10.dp, bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                OutlinedButton(onClick = actions.onTafsir, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("action_tafsir")) {
                    Icon(AppIcons.Tafsir, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.word_tafsir), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
                Button(onClick = actions.onListen, modifier = Modifier.weight(1f).heightIn(min = 52.dp).testTag("action_play")) {
                    Icon(AppIcons.Play, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.word_listen_ayah), style = MaterialTheme.typography.titleSmall, maxLines = 1)
                }
            }
        }
    }
}

/** The brown field at the top: where the ayah is, and what can be done with it. */
@Composable
private fun Header(state: WordUiState, actions: WordSheetActions) {
    val colors = AppTheme.colors
    Column(Modifier.fillMaxWidth().background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))) {
        // A pill to pull the sheet down by.
        Box(Modifier.fillMaxWidth().padding(top = 8.dp), contentAlignment = Alignment.Center) {
            Box(Modifier.size(width = 36.dp, height = 4.dp).clip(CircleShape).background(colors.onHero.copy(alpha = 0.45f)))
        }
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val surah = state.key?.let { state.surahs.getOrNull(it.surah - 1) }
            Column(Modifier.weight(1f).testTag("word_reference")) {
                Text(
                    surah?.let { stringResource(DesignR.string.common_surah_name, it.displayName()) }.orEmpty(),
                    style = MaterialTheme.typography.titleMedium, color = colors.onHero, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
                Text(
                    listOf(
                        stringResource(DesignR.string.common_ayah, localizedNumber(state.key?.ayah ?: 0)),
                        stringResource(DesignR.string.common_juz, localizedNumber(state.juz)),
                    ).joinToString("  ·  "),
                    style = MaterialTheme.typography.bodySmall, color = colors.onHeroSecondary, maxLines = 1,
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                HeaderAction(AppIcons.Share, stringResource(R.string.word_share), "action_share", onClick = actions.onShare)
                HeaderAction(
                    if (actions.bookmarked) AppIcons.BookmarkFilled else AppIcons.Bookmark,
                    stringResource(if (actions.bookmarked) R.string.word_bookmarked else R.string.word_bookmark),
                    "action_bookmark", marked = actions.bookmarked, onClick = actions.onBookmark,
                )
                HeaderAction(AppIcons.Note, stringResource(R.string.word_note), "action_note", marked = actions.hasNote, onClick = actions.onNote)
                HeaderAction(AppIcons.MoreHorizontal, stringResource(R.string.word_more), "word_more", onClick = actions.onMore)
            }
        }
    }
}

/** An action of the header: a brown icon on a white disc; gold when the ayah already has it. */
@Composable
private fun HeaderAction(icon: ImageVector, label: String, tag: String, marked: Boolean = false, onClick: () -> Unit) {
    Box(
        Modifier.size(40.dp).clip(CircleShape).background(Color.White)
            .clickable(role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label }.testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Icon(icon, null, tint = if (marked) Color(0xFFB8860B) else Color(0xFF5A3A22), modifier = Modifier.size(20.dp))
    }
}

/** The whole ayah on one line: it scrolls sideways only, and is never cut short. */
@Composable
private fun AyahWords(state: WordUiState, quranFont: FontFamily, onSelect: (Int) -> Unit) {
    val colors = AppTheme.colors
    val listState = rememberLazyListState()
    LaunchedEffect(state.ayahId, state.selected) {
        if (state.selected > 0) listState.animateScrollToItem((state.selected - 2).coerceAtLeast(0))
    }
    Box(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 12.dp).clip(MaterialTheme.shapes.large)
            .background(colors.surface).border(1.dp, colors.divider, MaterialTheme.shapes.large).heightIn(min = 104.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (state.words.isEmpty()) {
            CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
            return@Box
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            LazyRow(
                state = listState,
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp).testTag("sheet_words"),
                contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                items(state.words.size, key = { it }) { i ->
                    val position = i + 1
                    val chosen = position == state.selected
                    val field by animateColorAsState(if (chosen) colors.primary else Color.Transparent, tween(Motion.STANDARD), label = "word")
                    val ink by animateColorAsState(if (chosen) colors.onPrimary else colors.text, tween(Motion.STANDARD), label = "wordInk")
                    val small by animateColorAsState(if (chosen) colors.onPrimary else colors.textSecondary, tween(Motion.STANDARD), label = "wordMeaning")
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .background(field)
                            .clickable(role = Role.Button) { onSelect(position) }
                            .semantics { selected = chosen }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                            .testTag("sheet_word_$position"),
                    ) {
                        Text(state.words[i], style = TextStyle(fontFamily = quranFont, fontSize = 27.sp, lineHeight = 48.sp, color = ink))
                        // A small mark under words that have an Arabic explanation.
                        if (state.glosses.any { position in it }) {
                            Box(Modifier.padding(bottom = 2.dp).size(5.dp).clip(CircleShape).background(colors.gold))
                        }
                        val meaning = state.meanings.getOrNull(i).orEmpty()
                        if (meaning.isNotBlank()) {
                            Text(
                                meaning,
                                style = MaterialTheme.typography.bodySmall, color = small, maxLines = 2,
                                textAlign = TextAlign.Center, modifier = Modifier.widthIn(max = 120.dp),
                            )
                        }
                    }
                }
                item(key = "marker") {
                    Text(
                        state.marker,
                        style = TextStyle(fontFamily = quranFont, fontSize = 27.sp, lineHeight = 48.sp, color = colors.gold),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    )
                }
            }
        }
    }
}

private enum class WordTab(val label: Int, val tag: String) {
    MEANING(R.string.word_tab_meaning, "word_tab_meaning"),
    MORPHOLOGY(R.string.word_tab_morphology, "word_tab_morphology"),
    FORM(R.string.word_tab_form, "word_tab_form"),
    PARTS(R.string.word_tab_parts, "word_tab_parts"),
}

/** The chosen word: itself and the button that says it, then its facts, a tab for each kind. The height never changes. */
@Composable
private fun WordBox(
    state: WordUiState,
    quranFont: FontFamily,
    onSpeak: () -> Unit,
    onOpenAyah: (Int, Int) -> Unit,
    onSearchRoot: (String) -> Unit,
) {
    val colors = AppTheme.colors
    var tab by rememberSaveable { mutableIntStateOf(0) }
    Column(
        Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, top = 10.dp).height(BOX_HEIGHT).clip(MaterialTheme.shapes.large)
            .background(colors.surface).border(1.dp, colors.divider, MaterialTheme.shapes.large),
    ) {
        val word = state.word
        Row(Modifier.fillMaxWidth().padding(start = 16.dp, end = 12.dp, top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    word?.text ?: state.words.getOrNull(state.selected - 1).orEmpty(),
                    style = TextStyle(fontFamily = quranFont, fontSize = 34.sp, lineHeight = 58.sp, color = colors.text),
                    maxLines = 1,
                    modifier = Modifier.testTag("word_text"),
                )
                if (!word?.transliteration.isNullOrBlank()) {
                    Text(word!!.transliteration, style = MaterialTheme.typography.bodySmall, color = colors.textSecondary, maxLines = 1)
                }
            }
            Button(onClick = onSpeak, enabled = state.selected > 0, modifier = Modifier.heightIn(min = 48.dp).testTag("word_speak")) {
                if (state.speaking) {
                    CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp, color = colors.onPrimary)
                } else {
                    Icon(AppIcons.Volume, null, Modifier.size(20.dp))
                }
                Spacer(Modifier.width(8.dp))
                Text(stringResource(if (state.speaking) R.string.word_speak_stop else R.string.word_speak), maxLines = 1)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 10.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            WordTab.entries.forEachIndexed { i, t ->
                val chosen = tab == i
                val field by animateColorAsState(if (chosen) colors.primary else colors.raised, tween(Motion.QUICK), label = "tab")
                val ink by animateColorAsState(if (chosen) colors.onPrimary else colors.text, tween(Motion.QUICK), label = "tabInk")
                Box(
                    Modifier.weight(1f).heightIn(min = 40.dp).clip(CircleShape).background(field)
                        .selectable(selected = chosen, role = Role.Tab) { tab = i }.testTag(t.tag),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(stringResource(t.label), style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
                }
            }
        }
        Hairline()
        AnimatedContent(
            targetState = tab to state.selected,
            transitionSpec = { fadeIn(tween(Motion.STANDARD)) togetherWith fadeOut(tween(Motion.QUICK)) },
            modifier = Modifier.fillMaxWidth().weight(1f),
            label = "wordTab",
        ) { (shown, _) ->
            when {
                word == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    if (state.loading) {
                        CircularProgressIndicator(Modifier.size(24.dp), strokeWidth = 2.dp)
                    } else {
                        Text(stringResource(R.string.word_unavailable), color = colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
                    }
                }
                shown == WordTab.MEANING.ordinal -> Meaning(state, word, quranFont)
                shown == WordTab.MORPHOLOGY.ordinal -> Root(state, word, quranFont, onOpenAyah, onSearchRoot)
                shown == WordTab.FORM.ordinal -> Form(word, quranFont)
                else -> Parts(word, quranFont)
            }
        }
    }
}

private val BOX_HEIGHT = 312.dp

/** What the word means: the word-by-word meaning, and the Arabic explanation where the book has one. */
@Composable
private fun Meaning(state: WordUiState, word: WordInfo, quranFont: FontFamily) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (word.meaningEn.isNotBlank()) {
            Column {
                Label(stringResource(R.string.word_meaning_en))
                // The word-by-word meaning dataset is English; it is shown in both interface languages.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    Text(
                        word.meaningEn,
                        style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.text,
                        modifier = Modifier.fillMaxWidth().testTag("word_meaning"),
                    )
                }
            }
        }
        state.glosses.firstOrNull { state.selected in it }?.let { gloss ->
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Column(Modifier.fillMaxWidth().testTag("word_gloss")) {
                    Label(stringResource(R.string.word_gloss_title))
                    Text(gloss.phrase, style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, lineHeight = 40.sp, color = AppTheme.colors.primary))
                    Text(
                        gloss.meaning,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = 18.sp, lineHeight = 32.sp), color = AppTheme.colors.text,
                        modifier = Modifier.testTag("word_gloss_meaning"),
                    )
                    Text(
                        stringResource(R.string.word_gloss_source),
                        style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, modifier = Modifier.padding(top = 6.dp),
                    )
                }
            }
        }
    }
}

/** The root the word is built on, and where else in the Quran that root is found. */
@Composable
private fun Root(state: WordUiState, word: WordInfo, quranFont: FontFamily, onOpenAyah: (Int, Int) -> Unit, onSearchRoot: (String) -> Unit) {
    val root = word.root
    if (root == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.word_no_root), color = AppTheme.colors.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.padding(24.dp))
        }
        return
    }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = androidx.compose.foundation.layout.PaddingValues(vertical = 12.dp)) {
        item(key = "root") {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                Fact(stringResource(R.string.word_root), root.toCharArray().joinToString(" "), quranFont, Modifier.weight(1f).testTag("word_root")) { onSearchRoot(root) }
                Spacer(Modifier.width(10.dp))
                AppAssistChip(
                    onClick = { onSearchRoot(root) },
                    label = { Text(stringResource(R.string.word_all_occurrences), maxLines = 2) },
                    leadingIcon = { Icon(AppIcons.Search, null, Modifier.size(18.dp)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        item(key = "count") {
            Label(stringResource(R.string.word_occurrences, localizedNumber(word.rootOccurrences)), Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp))
        }
        items(state.occurrences, key = { "${it.ayahId}/${it.position}" }) { o ->
            val surah = state.surahs.getOrNull(o.key.surah - 1)
            Row(
                Modifier.fillMaxWidth().clickable(role = Role.Button) { onOpenAyah(o.key.surah, o.key.ayah) }
                    .heightIn(min = 48.dp).padding(horizontal = 16.dp).testTag("occurrence_${o.ayahId}_${o.position}"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    stringResource(DesignR.string.common_surah_ayah, surah?.displayName().orEmpty(), localizedNumber(o.key.ayah)),
                    style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary, modifier = Modifier.weight(1f),
                )
                Text(o.text, style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, color = AppTheme.colors.text))
            }
            Hairline(Modifier.padding(start = 16.dp))
        }
    }
}

/** The form of the word: how it is entered in a dictionary, the pattern of a verb, how it is said. */
@Composable
private fun Form(word: WordInfo, quranFont: FontFamily) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        val pattern = word.segments.firstOrNull { !it.isPrefix && !it.isSuffix }?.let { MorphologyLabels.verbPattern(it) }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            word.lemma?.let { Fact(stringResource(R.string.word_lemma), it, quranFont, Modifier.weight(1f).testTag("word_lemma"), null) }
            pattern?.let { Fact(stringResource(R.string.word_pattern), stringResource(it), quranFont, Modifier.weight(1f).testTag("word_pattern"), null) }
        }
        if (word.transliteration.isNotBlank()) {
            Fact(stringResource(R.string.word_transliteration), word.transliteration, FontFamily.Default, Modifier.fillMaxWidth(), null)
        }
        if (word.lemma == null && pattern == null && word.transliteration.isBlank()) {
            Text(stringResource(R.string.word_unavailable), color = AppTheme.colors.textSecondary)
        }
    }
}

/** The parts the word is made of, each with its grammar. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Parts(word: WordInfo, quranFont: FontFamily) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 10.dp)) {
        word.segments.forEach { segment ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    segment.form,
                    style = TextStyle(fontFamily = quranFont, fontSize = 24.sp, color = AppTheme.colors.primary),
                    modifier = Modifier.padding(end = 16.dp),
                )
                FlowRow(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MorphologyLabels.describe(segment).forEach { label -> Tag(label) }
                }
            }
        }
        Text(
            stringResource(R.string.word_grammar_note),
            style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

@Composable
private fun Label(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.textSecondary, modifier = modifier.padding(bottom = 2.dp))
}

@Composable
private fun Fact(label: String, value: String, font: FontFamily, modifier: Modifier, onClick: (() -> Unit)?) {
    Surface(
        color = AppTheme.colors.raised,
        shape = MaterialTheme.shapes.medium,
        modifier = modifier.then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier),
    ) {
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(label, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.textSecondary)
            Text(value, style = TextStyle(fontFamily = font, fontSize = 22.sp, lineHeight = 38.sp, color = AppTheme.colors.text))
        }
    }
}

@Composable
private fun Tag(text: String) {
    Surface(color = AppTheme.colors.primarySoft, shape = MaterialTheme.shapes.small) {
        Text(text, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.text, modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp))
    }
}
