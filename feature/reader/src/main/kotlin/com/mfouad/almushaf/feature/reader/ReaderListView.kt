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
import androidx.compose.foundation.gestures.calculateZoom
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
import com.mfouad.almushaf.core.model.AutoScrollMath
import com.mfouad.almushaf.core.model.AutoScrollState
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.designsystem.displayName
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import com.mfouad.almushaf.core.model.TajweedRule
import com.mfouad.almushaf.core.model.TajweedSpan
import com.mfouad.almushaf.core.designsystem.TajweedPalette
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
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
    /** Saves the text size chosen by pinching. */
    onFontScale: (Float) -> Unit = {},
    startAyahId: Int,
    jumpToPage: Int,
    onJumped: () -> Unit,
    onAyahVisible: (Int, AyahKey) -> Unit,
    playback: PlaybackState,
    autoScrollLevel: Int,
    followAudio: Boolean,
    keepScreenOn: Boolean,
    onAutoScrollLevel: (Int) -> Unit,
    onToggleChrome: () -> Unit,
    /** Hands the auto-scroll control to the screen, which shows it above the bottom bar; null when this view leaves. */
    onControl: ((@Composable () -> Unit)?) -> Unit = {},
    onShowChrome: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val ayat by produceState<List<Ayah>>(emptyList()) { value = viewModel.allAyat() }
    if (ayat.isEmpty()) return
    val spans by produceState<Map<Int, List<TajweedSpan>>>(emptyMap(), tajweedColors) {
        value = if (tajweedColors) viewModel.tajweedSpans() else emptyMap()
    }
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = (startAyahId - 1).coerceIn(0, ayat.lastIndex))
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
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

    // While pinching, the size follows the fingers; the saved size takes over once it arrives.
    var pinchScale by remember { mutableStateOf<Float?>(null) }
    val latestScale by rememberUpdatedState(fontScale)
    val onSaveScale by rememberUpdatedState(onFontScale)
    LaunchedEffect(fontScale) { pinchScale = null }
    val shownScale = pinchScale ?: fontScale
    val textStyle = TextStyle(
        fontFamily = quranFont,
        fontSize = (26 * shownScale).sp,
        lineHeight = (52 * shownScale).sp,
        color = palette.ink,
        textAlign = TextAlign.Start,
    )
    // ---- automatic scroll
    var auto by remember { mutableStateOf(AutoScrollState()) }
    // Surah the current run started in: the scroll stops when the text moves on to the next one.
    var runSurah by remember { mutableStateOf(0) }
    val density = LocalDensity.current.density
    val level by rememberUpdatedState(autoScrollLevel)
    val nowPlaying by rememberUpdatedState(playback)
    val follow by rememberUpdatedState(followAudio)
    val view = LocalView.current
    DisposableEffect(auto.enabled) {
        // The screen must not dim while the text is moving by itself.
        if (auto.enabled) view.keepScreenOn = true
        onDispose { if (auto.enabled) view.keepScreenOn = keepScreenOn }
    }
    LaunchedEffect(auto.enabled) {
        if (!auto.enabled) return@LaunchedEffect
        var carry = 0f
        var last = withFrameNanos { it }
        while (true) {
            val now = withFrameNanos { it }
            val frameMs = (now - last) / 1_000_000
            last = now
            if (!auto.isMoving(System.currentTimeMillis())) {
                carry = 0f
                continue
            }
            val p = nowPlaying
            val playingIndex = if (follow && p.playing && p.ayahToMs > p.ayahFromMs && playingAyahId != null) playingAyahId - 1 else -1
            if (playingIndex >= 0) {
                // Keep pace with the reciter: the ayah slides past a reading line as it is recited.
                val item = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == playingIndex }
                if (item == null) {
                    listState.scrollToItem(playingIndex)
                } else {
                    val line = listState.layoutInfo.viewportEndOffset * 0.3f
                    val wanted = line - AutoScrollMath.followOffset(item.size, p.positionMs, p.ayahFromMs, p.ayahToMs)
                    // Ease towards the target so corrections are never abrupt.
                    listState.scrollBy((item.offset - wanted) * 0.12f)
                }
            } else {
                carry += AutoScrollMath.step(level, density, frameMs)
                if (carry >= 1f) {
                    val whole = carry.toInt().toFloat()
                    val moved = listState.scrollBy(whole)
                    carry -= whole
                    if (moved < whole) auto = auto.toggled() // the end of the Quran
                }
            }
            val top = ayat.getOrNull(listState.firstVisibleItemIndex)
            if (top != null && runSurah != 0 && top.key.surah != runSurah && playingIndex < 0) auto = auto.reachedSurahEnd()
        }
    }

    Box(
        modifier.pointerInput(Unit) {
            // A finger on the text holds the scroll; lifting lets it resume after a moment.
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                auto = auto.touchDown()
                waitForUpOrCancellation(pass = PointerEventPass.Initial)
                auto = auto.touchUp(System.currentTimeMillis())
            }
        },
    ) {
    Column(Modifier.fillMaxSize()) {
    if (tajweedColors) {
        // The colour key sits above the text, in the UI's own direction.
        Box(Modifier.padding(top = 4.dp)) { tajweedLegend { rule -> onTajweedRule(rule, 0) } }
    }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        LazyColumn(
            state = listState,
            modifier = Modifier.weight(1f).testTag("reader_list")
                // Two fingers: pinch to make the text smaller or larger. One finger still scrolls.
                .pointerInput(Unit) {
                    awaitEachGesture {
                        var changed = false
                        do {
                            val event = awaitPointerEvent(PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } >= 2) {
                                val zoom = event.calculateZoom()
                                if (zoom != 1f) {
                                    pinchScale = ((pinchScale ?: latestScale) * zoom).coerceIn(MIN_FONT_SCALE, MAX_FONT_SCALE)
                                    changed = true
                                }
                                event.changes.forEach { it.consume() }
                            }
                        } while (event.changes.any { it.pressed })
                        // Saved once, when the fingers lift.
                        if (changed) pinchScale?.let(onSaveScale)
                    }
                },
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
                    val ayahSpans = if (tajweedColors) spans[ayah.id].orEmpty() else emptyList()
                    // In tajweed mode the letters carry their rule's colour.
                    val shown = remember(ayah.id, ayahSpans, palette.isDark) {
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
                        text = shown,
                        style = textStyle,
                        onTextLayout = { layout = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 2.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(fill)
                            .pointerInput(ayah.id, ayahSpans) {
                                detectTapGestures(
                                    onTap = { raw ->
                                        // The text sits inside this block's inner padding.
                                        val position = raw - androidx.compose.ui.geometry.Offset(10.dp.toPx(), 6.dp.toPx())
                                        // A tap beside the text (short last line, padding) is not a tap on a word.
                                        val l = layout
                                        val line = l?.getLineForVerticalPosition(position.y)
                                        val onText = l != null && line != null &&
                                            position.x >= l.getLineLeft(line) && position.x <= l.getLineRight(line)
                                        val offset = if (onText) l?.getOffsetForPosition(position) else null
                                        val rule = offset?.let { o -> ayahSpans.firstOrNull { o >= it.start && o < it.end } }
                                        when {
                                            // A coloured letter explains its tajweed rule.
                                            rule != null -> onTajweedRule(rule.rule, ayah.id)
                                            else -> onToggleChrome()
                                        }
                                    },
                                    onLongPress = { raw ->
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        // A long press on a word opens the ayah's sheet with that word's details beside the actions.
                                        val position = raw - androidx.compose.ui.geometry.Offset(10.dp.toPx(), 6.dp.toPx())
                                        val l = layout
                                        val line = l?.getLineForVerticalPosition(position.y)
                                        val onText = l != null && line != null &&
                                            position.x >= l.getLineLeft(line) && position.x <= l.getLineRight(line)
                                        val offset = if (onText) l?.getOffsetForPosition(position) else null
                                        scope.launch {
                                            val word = offset?.let { viewModel.wordPositionAt(ayah.id, ayah.text, it) } ?: 0
                                            viewModel.select(ayah.id, ayah.key, word)
                                        }
                                    },
                                )
                            }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                            .testTag("list_ayah_${ayah.id}"),
                    )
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
    // The control is drawn by the reader screen, above its bottom bar, and comes and goes with
    // the bars. It is handed up once; what it shows is read from state each time it is drawn.
    val surahsNow by rememberUpdatedState(state.surahs)
    val ayatNow by rememberUpdatedState(ayat)
    val control: @Composable () -> Unit = remember {
        {
            val topSurah = ayatNow.getOrNull(listState.firstVisibleItemIndex)?.key?.surah ?: 0
            AutoScrollControl(
                state = auto,
                level = level,
                nextSurahName = surahsNow.getOrNull(topSurah - 1)?.displayName(),
                onToggle = {
                    auto = auto.toggled()
                    runSurah = topSurah
                },
                onLevel = onAutoScrollLevel,
                onContinue = {
                    runSurah = topSurah
                    auto = auto.continued()
                },
            )
        }
    }
    DisposableEffect(Unit) {
        onControl(control)
        onDispose { onControl(null) }
    }
    // Stopped at the end of a surah: bring the bars back so "continue" can be seen.
    LaunchedEffect(auto.enabled && auto.atSurahEnd) {
        if (auto.enabled && auto.atSurahEnd) onShowChrome()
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

private const val MIN_FONT_SCALE = 0.7f
private const val MAX_FONT_SCALE = 2f
