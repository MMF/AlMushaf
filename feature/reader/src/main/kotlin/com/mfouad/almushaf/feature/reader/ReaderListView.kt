package com.mfouad.almushaf.feature.reader

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mfouad.almushaf.core.designsystem.MarkerColors
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.model.Ayah
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.QuranText
import com.mfouad.almushaf.core.model.TajweedRule
import com.mfouad.almushaf.core.model.TajweedSpan
import com.mfouad.almushaf.core.designsystem.TajweedPalette
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.buildAnnotatedString
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import kotlinx.coroutines.flow.distinctUntilChanged

/** Continuous, scrolling view of the whole Quran, one ayah per row. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ReaderListView(
    viewModel: ReaderViewModel,
    state: ReaderUiState,
    palette: PagePalette,
    highlights: Map<AyahKey, Int>,
    playingAyahId: Int?,
    tajweedColors: Boolean,
    tajweedLegend: @Composable (onRule: (TajweedRule) -> Unit) -> Unit,
    onTajweedRule: (TajweedRule, ayahId: Int) -> Unit,
    showTranslation: Boolean,
    translationId: String,
    secondaryFontScale: Float,
    fontScale: Float,
    startAyahId: Int,
    jumpToPage: Int,
    onJumped: () -> Unit,
    onAyahVisible: (Int, AyahKey) -> Unit,
    onToggleChrome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val ayat by produceState<List<Ayah>>(emptyList()) { value = viewModel.allAyat() }
    if (ayat.isEmpty()) return
    val spans by produceState<Map<Int, List<TajweedSpan>>>(emptyMap(), tajweedColors) {
        value = if (tajweedColors) viewModel.tajweedSpans() else emptyMap()
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (startAyahId - 1).coerceIn(0, ayat.lastIndex))
    val haptics = LocalHapticFeedback.current
    val quranFont = remember { FontFamily(viewModel.listTypeface) }
    val surahFont = remember { FontFamily(viewModel.surahNameTypeface) }
    // The basmala shown above a surah is the text of 1:1 without its ayah marker.
    val basmala = remember(ayat) { QuranText.withoutMarker(ayat.first().text) }

    LaunchedEffect(listState) {
        snapshotFlow { listState.firstVisibleItemIndex }.distinctUntilChanged().collect { index ->
            ayat.getOrNull(index)?.let { onAyahVisible(it.id, it.key) }
        }
    }
    // Keep the ayah being recited in view.
    LaunchedEffect(playingAyahId) {
        if (playingAyahId != null) {
            val visible = listState.layoutInfo.visibleItemsInfo
            val index = playingAyahId - 1
            if (visible.isNotEmpty() && (index < visible.first().index || index >= visible.last().index)) {
                listState.animateScrollToItem(index)
            }
        }
    }
    LaunchedEffect(jumpToPage) {
        if (jumpToPage > 0) {
            state.pages.getOrNull(jumpToPage - 1)?.let { listState.scrollToItem(it.firstAyahId - 1) }
            onJumped()
        }
    }

    val textStyle = TextStyle(
        fontFamily = quranFont,
        fontSize = (26 * fontScale).sp,
        lineHeight = (52 * fontScale).sp,
        color = palette.ink,
        textAlign = TextAlign.Start,
    )
    Column(modifier) {
    if (tajweedColors) {
        // The colour key sits above the text, in the UI's own direction.
        Box(Modifier.padding(top = 4.dp)) { tajweedLegend { rule -> onTajweedRule(rule, 0) } }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).testTag("reader_list"),
            contentPadding = PaddingValues(top = if (tajweedColors) 8.dp else 72.dp, bottom = 120.dp),
        ) {
            itemsIndexed(ayat, key = { _, a -> a.id }, contentType = { _, _ -> 0 }) { _, ayah ->
                Column(Modifier.fillMaxWidth()) {
                    if (ayah.key.ayah == 1) {
                        val surah = state.surahs.getOrNull(ayah.key.surah - 1)
                        SurahBanner(
                            glyphs = MushafTypefaces.surahNameGlyph(ayah.key.surah) + MushafTypefaces.SURAH_WORD_GLYPH,
                            font = surahFont,
                            palette = palette,
                        )
                        if (surah?.hasBasmala == true) {
                            Text(
                                text = basmala,
                                style = textStyle.copy(textAlign = TextAlign.Center),
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                            )
                        }
                    }
                    val selected = state.selected?.ayahId == ayah.id || state.targetAyahId == ayah.id || playingAyahId == ayah.id
                    val fill = when {
                        selected -> palette.selection
                        else -> highlights[ayah.key]?.let { MarkerColors.highlight(it) } ?: Color.Transparent
                    }
                    val ayahSpans = spans[ayah.id]
                    if (tajweedColors && ayahSpans != null) {
                        // Coloured by rule; a tap on a coloured letter explains that rule.
                        val colored = remember(ayah.id, ayahSpans, palette.isDark) {
                            buildAnnotatedString {
                                append(ayah.text)
                                for (span in ayahSpans) {
                                    if (span.end <= ayah.text.length) {
                                        addStyle(SpanStyle(color = TajweedPalette.color(span.rule, palette.isDark)), span.start, span.end)
                                    }
                                }
                            }
                        }
                        var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
                        Text(
                            text = colored,
                            style = textStyle,
                            onTextLayout = { layout = it },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 2.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(fill)
                                .pointerInput(ayah.id, ayahSpans) {
                                    detectTapGestures(
                                        onTap = { position ->
                                            val offset = layout?.getOffsetForPosition(position)
                                            val hit = offset?.let { o -> ayahSpans.firstOrNull { o >= it.start && o < it.end } }
                                            if (hit != null) onTajweedRule(hit.rule, ayah.id) else onToggleChrome()
                                        },
                                        onLongPress = {
                                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            viewModel.select(ayah.id, ayah.key)
                                        },
                                    )
                                }
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                                .testTag("list_ayah_${ayah.id}"),
                        )
                    } else {
                    Text(
                        text = ayah.text,
                        style = textStyle,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(fill)
                            .combinedClickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = onToggleChrome,
                                onLongClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    viewModel.select(ayah.id, ayah.key)
                                },
                            )
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("list_ayah_${ayah.id}"),
                    )
                    }
                    if (showTranslation) {
                        val translation by produceState<String?>(null, ayah.id, translationId) { value = viewModel.translation(ayah.key) }
                        translation?.let { text ->
                            // Translations are left-to-right text under the right-to-left ayah.
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                Text(
                                    text = text,
                                    style = TextStyle(
                                        fontFamily = com.mfouad.almushaf.core.designsystem.UiFontFamily,
                                        fontSize = (15 * secondaryFontScale).sp,
                                        lineHeight = (24 * secondaryFontScale).sp,
                                        color = palette.muted,
                                    ),
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 12.dp).testTag("list_translation_${ayah.id}"),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun SurahBanner(glyphs: String, font: FontFamily, palette: PagePalette) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 14.dp)
            .height(56.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(palette.accent.copy(alpha = 0.12f)),
        contentAlignment = Alignment.Center,
    ) {
        // Private-use glyphs: keep them left to right so "surah" sits to the right of the name.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            Text(text = glyphs, style = TextStyle(fontFamily = font, fontSize = 30.sp, color = palette.ink))
        }
    }
}
