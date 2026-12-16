package com.mfouad.almushaf.feature.reader

import com.mfouad.almushaf.core.designsystem.SystemBarsBehind
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import com.mfouad.almushaf.core.mushaf.pageBorder

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsIgnoringVisibility
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.PageInfo
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.MarkerColors
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.designsystem.SharedKeys
import com.mfouad.almushaf.core.designsystem.UiFontFamily
import com.mfouad.almushaf.core.designsystem.sharedSurface
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.LineType
import com.mfouad.almushaf.core.model.ReaderMode
import com.mfouad.almushaf.core.model.TajweedRule
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.model.PageTurnStyle
import com.mfouad.almushaf.core.model.PageWord
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import com.mfouad.almushaf.core.mushaf.Concealment
import com.mfouad.almushaf.core.mushaf.MushafPage
import com.mfouad.almushaf.core.mushaf.WordFill
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReaderScreen(
    onBack: () -> Unit,
    onOpenIndex: () -> Unit,
    miniPlayer: @Composable () -> Unit = {},
    castButton: @Composable () -> Unit = {},
    navBar: @Composable () -> Unit = {},
    tafsir: @Composable (key: AyahKey, asPane: Boolean, onClose: () -> Unit, onAyahChanged: (AyahKey) -> Unit) -> Unit = { _, _, _, _ -> },
    wordSheet: @Composable (WordSheetRequest) -> Unit = {},
    tajweedLegend: @Composable (onRule: (TajweedRule) -> Unit) -> Unit = {},
    tajweedRuleSheet: @Composable (rule: TajweedRule, ayahId: Int?, onDismiss: () -> Unit) -> Unit = { _, _, _ -> },
    viewModel: ReaderViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val highlights by viewModel.highlights.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val revealed by viewModel.revealed.collectAsStateWithLifecycle()
    val concealment = remember(prefs.hideText, prefs.firstWordHint, revealed) {
        if (prefs.hideText) Concealment(revealed, prefs.firstWordHint) else null
    }
    // Leaving the mushaf (another screen, or the app put away) ends memorising and the ayah
    // list; turning the device does not count as leaving.
    val activity = LocalContext.current as? android.app.Activity
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_STOP) {
        if (activity?.isChangingConfigurations != true) viewModel.resetModesOnLeaving()
    }
    val appDark = LocalIsDark.current
    val palette = PagePalette.of(prefs.pageBackground, appDark)

    var chromeVisible by rememberSaveable { mutableStateOf(true) }
    // The ayah list's auto-scroll control, drawn above the bottom bar while the bars are showing.
    var listControl by remember { mutableStateOf<(@Composable () -> Unit)?>(null) }
    var showAppearance by rememberSaveable { mutableStateOf(false) }
    var currentPage by rememberSaveable { mutableIntStateOf(0) }
    // Page the pager / list should jump to (slider, mode switch); 0 = none pending.
    var jumpToPage by remember { mutableIntStateOf(0) }
    val twoPages = isTwoPageLayout() && prefs.readerMode == ReaderMode.PAGE
    // Ayah whose tafsir is open (surah, ayah), and word whose details are open (ayah id, position).
    var tafsirSurah by rememberSaveable { mutableIntStateOf(0) }
    var tafsirAyah by rememberSaveable { mutableIntStateOf(0) }
    val tafsirKey = if (tafsirSurah > 0) AyahKey(tafsirSurah, tafsirAyah) else null
    // On tablets the tafsir sits beside the page instead of covering it.
    val tafsirAsPane = LocalConfiguration.current.screenWidthDp >= 840
    val onTafsirAyahChanged: (AyahKey) -> Unit = { key ->
        tafsirSurah = key.surah
        tafsirAyah = key.ayah
        viewModel.pointAt(key)
        state.surahs.ayahId(key)?.let { id -> if (state.pages.isNotEmpty()) jumpToPage = pageOfAyah(state.pages, id) }
    }
    val closeTafsir = { tafsirSurah = 0 }
    // Ayah whose share preview is open.
    var shareSurah by rememberSaveable { mutableIntStateOf(0) }
    var shareAyah by rememberSaveable { mutableIntStateOf(0) }
    // Tajweed rule being explained (ordinal, -1 = none) and the ayah it was tapped in (0 = from the legend).
    var tajweedRule by rememberSaveable { mutableIntStateOf(-1) }
    var tajweedAyahId by rememberSaveable { mutableIntStateOf(0) }

    // Reading time: counted only while the reader is in front, and stopped when it is left alone.
    androidx.lifecycle.compose.LifecycleResumeEffect(Unit) {
        viewModel.readingResumed()
        onPauseOrDispose { viewModel.readingPaused() }
    }
    LaunchedEffect(currentPage, chromeVisible, state.selected, prefs.readerMode, tafsirSurah) { viewModel.readingActivity(currentPage) }

    // A sheet is its own window, which shows the system bars. Hiding them in the reader at the
    // same time makes the two windows fight over the status bar: it flickers, and the sheet
    // re-measures and jumps with every flip. So while a sheet is up the bars stay shown.
    val sheetOpen = showAppearance || state.selected != null || (tafsirKey != null && !tafsirAsPane) ||
        shareSurah > 0 || tajweedRule >= 0
    ReaderWindowEffects(barsVisible = chromeVisible || sheetOpen, keepScreenOn = prefs.keepScreenOn)
    // While the chrome is up the bars lie on the app-coloured reader bars, otherwise on the page.
    SystemBarsBehind(statusDark = if (chromeVisible) appDark else palette.isDark)

    // Opened to resume reading, the reader grows out of the page miniature on the home screen.
    val shared = if (viewModel.resumes) Modifier.sharedSurface(SharedKeys.READER_PAGE) else Modifier
    Row(Modifier.fillMaxSize().then(shared)) {
    Box(Modifier.weight(1f).fillMaxHeight().background(palette.background)) {
        if (state.ready) {
            if (currentPage == 0) currentPage = state.initialPage

            // Show the chrome briefly on entry so its existence is discoverable, then get out of the way.
            LaunchedEffect(Unit) {
                delay(2500)
                chromeVisible = false
            }
            // Left showing with nothing happening, the bars step aside again: they cover the first
            // and last lines. Turning the page, switching view or opening a sheet restarts the wait.
            LaunchedEffect(chromeVisible, currentPage, prefs.readerMode, showAppearance, state.selected, tafsirSurah, shareSurah) {
                if (chromeVisible && !showAppearance && state.selected == null && tafsirSurah == 0 && shareSurah == 0) {
                    delay(CHROME_IDLE_MS)
                    chromeVisible = false
                }
            }
            LaunchedEffect(state.targetAyahId) {
                if (state.targetAyahId != null) {
                    delay(2600)
                    viewModel.clearTarget()
                }
            }

            val allInsets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
            // With the tafsir beside the page, that edge of the screen is the tafsir's.
            val stableInsets = if (tafsirKey != null && tafsirAsPane) {
                allInsets.only(WindowInsetsSides.Vertical + WindowInsetsSides.Start)
            } else {
                allInsets
            }
            val playingAyahId = playback.ayahKey?.let { state.surahs.ayahId(it) }
            // Leave room for the mini player so it never covers the last lines of the page.
            val playerSpace = if (playback.active) MiniPlayerSpace else 0.dp

            // Follow the reciter: when the ayah being recited is on another page, go there.
            LaunchedEffect(playingAyahId, prefs.followAudio) {
                if (playingAyahId != null && prefs.followAudio && playback.playing) {
                    val page = pageOfAyah(state.pages, playingAyahId)
                    val perScreenStart = if (currentPage % 2 == 1) currentPage else currentPage - 1
                    val visible = page == currentPage || (twoPages && page in perScreenStart..perScreenStart + 1)
                    if (!visible) jumpToPage = page
                }
            }
            if (prefs.readerMode == ReaderMode.PAGE) {
                PagedMushaf(
                    viewModel = viewModel,
                    state = state,
                    palette = palette,
                    highlights = highlights,
                    playingAyahId = playingAyahId,
                    playingWord = playback.word,
                    concealment = concealment,
                    // While memorising (text hidden) the plain page is used: colours would give words away.
                    tajweedColors = prefs.tajweedColors && concealment == null,
                    pageBorder = prefs.pageBorder,
                    turnStyle = prefs.pageTurnStyle,
                    startPage = currentPage,
                    jumpToPage = jumpToPage,
                    onJumped = { jumpToPage = 0 },
                    onPageChanged = { page ->
                        currentPage = page
                        viewModel.onPageSettled(page)
                    },
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    modifier = Modifier.fillMaxSize().windowInsetsPadding(stableInsets).padding(bottom = playerSpace),
                )
            } else {
                ReaderListView(
                    viewModel = viewModel,
                    state = state,
                    palette = palette,
                    highlights = highlights,
                    playingAyahId = playingAyahId,
                    tajweedColors = prefs.tajweedColors,
                    tajweedLegend = tajweedLegend,
                    onTajweedRule = { rule, ayahId ->
                        tajweedRule = rule.ordinal
                        tajweedAyahId = ayahId
                    },
                    showTranslation = prefs.translationInList,
                    translationId = prefs.translationId,
                    secondaryFontScale = prefs.secondaryFontScale,
                    fontScale = prefs.listFontScale,
                    onFontScale = viewModel::setListFontScale,
                    startAyahId = state.targetAyahId ?: state.pages[currentPage - 1].firstAyahId,
                    jumpToPage = jumpToPage,
                    onJumped = { jumpToPage = 0 },
                    playback = playback,
                    autoScrollLevel = prefs.autoScrollLevel,
                    followAudio = prefs.autoScrollFollowsAudio,
                    keepScreenOn = prefs.keepScreenOn,
                    onAutoScrollLevel = viewModel::setAutoScrollLevel,
                    onControl = { listControl = it },
                    onShowChrome = { chromeVisible = true },
                    onAyahVisible = { ayahId, key ->
                        currentPage = pageOfAyah(state.pages, ayahId)
                        viewModel.onAyahSettled(key)
                    },
                    onToggleChrome = { chromeVisible = !chromeVisible },
                    modifier = Modifier.fillMaxSize().windowInsetsPadding(stableInsets).padding(bottom = playerSpace),
                )
            }

            val info = state.pages.getOrNull(currentPage - 1)
            val surah = info?.let { state.surahs.getOrNull(it.surah - 1) }
            val pageBookmarked = info != null && bookmarks.any { it.isPage && state.surahs.ayahId(it.ayah) == info.firstAyahId }

            androidx.compose.animation.AnimatedVisibility(
                visible = chromeVisible,
                enter = fadeIn(tween(Motion.STANDARD)) + slideInVertically(tween(Motion.STANDARD)) { -it / 2 },
                exit = fadeOut(tween(Motion.QUICK)) + slideOutVertically(tween(Motion.STANDARD)) { -it / 2 },
                modifier = Modifier.align(Alignment.TopCenter),
            ) {
                ReaderTopBar(
                    title = surah?.displayName().orEmpty(),
                    subtitle = info?.let {
                        stringResource(DesignR.string.common_juz, localizedNumber(it.juz)) + "  ·  " +
                            stringResource(DesignR.string.common_page, localizedNumber(it.page))
                    }.orEmpty(),
                    bookmarked = pageBookmarked,
                    onBack = onBack,
                    onToggleBookmark = { viewModel.togglePageBookmark(currentPage) },
                    onAppearance = { showAppearance = true },
                    castButton = castButton,
                    readerMode = prefs.readerMode,
                    onToggleMode = {
                        viewModel.setReaderMode(if (prefs.readerMode == ReaderMode.PAGE) ReaderMode.LIST else ReaderMode.PAGE)
                    },
                )
            }
            Column(Modifier.align(Alignment.BottomCenter)) {
                // The mini player stays while reciting; the rest of the chrome comes and goes.
                val sides = stableInsets.only(WindowInsetsSides.Horizontal)
                Box(Modifier.windowInsetsPadding(if (chromeVisible) sides else sides.union(WindowInsets.navigationBarsIgnoringVisibility))) {
                    miniPlayer()
                }
                AnimatedVisibility(
                    visible = chromeVisible,
                    // Slides, not grows: growing would clip the rise around the bar's centre button.
                    enter = fadeIn(tween(Motion.STANDARD)) + slideInVertically(tween(Motion.STANDARD)) { it / 2 },
                    exit = fadeOut(tween(Motion.QUICK)) + slideOutVertically(tween(Motion.STANDARD)) { it / 2 },
                ) {
                  Column {
                    // Auto-scroll (ayah list only): start, pause and speed, just above the bar.
                    if (prefs.readerMode == ReaderMode.LIST) {
                        listControl?.let { control ->
                            Box(Modifier.fillMaxWidth().testTag("auto_scroll_bar"), contentAlignment = Alignment.CenterEnd) { control() }
                        }
                    }
                    ReaderBottomBar(
                        page = currentPage,
                        pageCount = state.mushaf.pageCount,
                        readerMode = prefs.readerMode,
                        onPageSelected = { jumpToPage = it },
                        juzStartPages = remember(state.pages) {
                            state.pages.groupBy { it.juz }.toSortedMap().values.map { inJuz -> inJuz.minOf { it.page } }
                        },
                        navBar = navBar,
                    )
                  }
                }
            }
        }
    }

    if (tafsirKey != null && tafsirAsPane) tafsir(tafsirKey, true, closeTafsir, onTafsirAyahChanged)
    }
    if (tafsirKey != null && !tafsirAsPane) tafsir(tafsirKey, false, closeTafsir, onTafsirAyahChanged)
    if (shareSurah > 0) {
        state.surahs.getOrNull(shareSurah - 1)?.let { surah ->
            ShareImageDialog(viewModel = viewModel, surah = surah, startAyah = shareAyah, onDismiss = { shareSurah = 0 })
        }
    }
    TajweedRule.entries.getOrNull(tajweedRule)?.let { rule ->
        tajweedRuleSheet(rule, tajweedAyahId.takeIf { it > 0 }) { tajweedRule = -1 }
    }

    state.selected?.let { selected ->
        if (state.editingNote) {
            NoteDialog(
                initial = selected.note.orEmpty(),
                onDismiss = { viewModel.editNote(false) },
                onSave = viewModel::saveNote,
            )
        } else if (selected.wordPosition > 0) {
            // A word was pressed: its own sheet, which also carries the ayah's main actions.
            wordSheet(
                WordSheetRequest(
                    ayahId = selected.ayahId,
                    position = selected.wordPosition,
                    bookmarked = selected.bookmarked,
                    hasNote = selected.note != null,
                    onShare = {
                        shareSurah = selected.key.surah
                        shareAyah = selected.key.ayah
                        viewModel.clearSelection()
                    },
                    onBookmark = viewModel::toggleAyahBookmark,
                    onNote = { viewModel.editNote(true) },
                    onTafsir = {
                        tafsirSurah = selected.key.surah
                        tafsirAyah = selected.key.ayah
                        viewModel.clearSelection()
                    },
                    onDismiss = viewModel::clearSelection,
                ),
            )
        } else {
            AyahActionsSheet(
                selected = selected,
                viewModel = viewModel,
                palette = palette,
                onTafsir = {
                    tafsirSurah = selected.key.surah
                    tafsirAyah = selected.key.ayah
                    viewModel.clearSelection()
                },
                onShare = {
                    shareSurah = selected.key.surah
                    shareAyah = selected.key.ayah
                    viewModel.clearSelection()
                },
                onDismiss = viewModel::clearSelection,
            )
        }
    }

    if (showAppearance) {
        AppearanceSheet(
            background = prefs.pageBackground,
            readerMode = prefs.readerMode,
            listFontScale = prefs.listFontScale,
            translationInList = prefs.translationInList,
            secondaryFontScale = prefs.secondaryFontScale,
            onBackground = viewModel::setPageBackground,
            pageBorder = prefs.pageBorder,
            onPageBorder = viewModel::setPageBorder,
            onListFontScale = viewModel::setListFontScale,
            tajweedColors = prefs.tajweedColors,
            onTajweedColors = viewModel::setTajweedColors,
            autoScrollFollowsAudio = prefs.autoScrollFollowsAudio,
            onAutoScrollFollowsAudio = viewModel::setAutoScrollFollowsAudio,
            hideText = prefs.hideText,
            firstWordHint = prefs.firstWordHint,
            onHideText = viewModel::setHideText,
            onFirstWordHint = viewModel::setFirstWordHint,
            onTranslationInList = viewModel::setTranslationInList,
            onSecondaryFontScale = viewModel::setSecondaryFontScale,
            onDismiss = { showAppearance = false },
        )
    }
}

/** Height reserved at the bottom of the page while the mini player is showing. */
private val MiniPlayerSpace = 76.dp

internal fun pageOfAyah(pages: List<PageInfo>, ayahId: Int): Int {
    var lo = 0
    var hi = pages.lastIndex
    while (lo < hi) {
        val mid = (lo + hi) / 2
        if (pages[mid].lastAyahId < ayahId) lo = mid + 1 else hi = mid
    }
    return pages[lo].page
}

/** Two facing pages on tablets and in landscape, like an open mushaf. */
@Composable
private fun isTwoPageLayout(): Boolean {
    val config = LocalConfiguration.current
    return config.screenWidthDp >= 600 && config.screenWidthDp > config.screenHeightDp
}

internal fun List<Surah>.ayahId(key: AyahKey): Int? = getOrNull(key.surah - 1)?.let { it.firstAyahId + key.ayah - 1 }

@Composable
private fun PagedMushaf(
    viewModel: ReaderViewModel,
    state: ReaderUiState,
    palette: PagePalette,
    highlights: Map<AyahKey, Int>,
    playingAyahId: Int?,
    playingWord: Int,
    concealment: Concealment?,
    tajweedColors: Boolean,
    pageBorder: Boolean,
    turnStyle: PageTurnStyle,
    startPage: Int,
    jumpToPage: Int,
    onJumped: () -> Unit,
    onPageChanged: (Int) -> Unit,
    onToggleChrome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val perScreen = if (isTwoPageLayout()) 2 else 1
    val pageCount = state.mushaf.pageCount
    val screens = (pageCount + perScreen - 1) / perScreen
    val haptics = LocalHapticFeedback.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    // With system animations removed, a curl would only flash: slide instead.
    val style = if (turnStyle == PageTurnStyle.CURL && remember { animationsRemoved(context) }) PageTurnStyle.SLIDE else turnStyle

    /** A tap near the outer edge of a page turns it; anywhere else toggles the chrome. Words open on a long press. */
    fun handleTap(word: PageWord?, xFraction: Float, slot: Int, turn: (Int) -> Unit) {
        // The free edge of the leaf is on the left: of the only page, or of the left-hand page of two.
        val leftmost = slot == perScreen - 1
        val rightmost = slot == 0
        when {
            leftmost && xFraction < EDGE_ZONE -> turn(+1)
            rightmost && xFraction > 1f - EDGE_ZONE -> turn(-1)
            word != null && !word.isAyahEnd && concealment != null -> viewModel.toggleRevealed(word.ayahId)
            else -> onToggleChrome()
        }
    }

    @Composable
    fun Screen(index: Int, turn: (Int) -> Unit) {
        // A mushaf reads right to left: the lower page number is on the right.
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
            Row(Modifier.fillMaxSize().background(palette.background)) {
                for (slot in 0 until perScreen) {
                    val page = index * perScreen + 1 + slot
                    if (page <= pageCount) {
                        MushafPageItem(
                            page = page,
                            viewModel = viewModel,
                            state = state,
                            palette = palette,
                            highlights = highlights,
                            playingAyahId = playingAyahId,
                            playingWord = playingWord,
                            concealment = concealment,
                            tajweedColors = tajweedColors,
                            pageBorder = pageBorder,
                            onTap = { word, x -> handleTap(word, x, slot, turn) },
                            onLongPress = { ayahId, key, word ->
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.select(ayahId, key, word)
                            },
                            modifier = Modifier.weight(1f).fillMaxHeight(),
                        )
                    } else {
                        Box(Modifier.weight(1f))
                    }
                }
            }
        }
    }

    fun pageOfScreen(index: Int): Int {
        val page = index * perScreen + 1
        // Keep the exact page when it is one of the two on screen.
        return if (startPage in page until page + perScreen) startPage else page
    }

    key(perScreen, style == PageTurnStyle.SLIDE) {
        if (style == PageTurnStyle.SLIDE) {
            val pagerState = rememberPagerState(initialPage = (startPage - 1) / perScreen) { screens }
            LaunchedEffect(pagerState) {
                var first = true
                snapshotFlow { pagerState.settledPage }.distinctUntilChanged().collect { index ->
                    // A light tick as a page turns, by hand or following a recitation.
                    if (!first) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    first = false
                    onPageChanged(pageOfScreen(index))
                }
            }
            LaunchedEffect(jumpToPage) {
                if (jumpToPage > 0) {
                    val target = (jumpToPage - 1) / perScreen
                    // Neighbouring pages slide; far jumps are instant.
                    if (kotlin.math.abs(target - pagerState.currentPage) == 1) pagerState.animateScrollToPage(target) else pagerState.scrollToPage(target)
                    onJumped()
                }
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                HorizontalPager(
                    state = pagerState,
                    modifier = modifier.testTag("mushaf_pager"),
                    beyondViewportPageCount = 1,
                    key = { it },
                ) { index ->
                    Screen(index) { dir ->
                        val target = pagerState.currentPage + dir
                        if (target in 0 until screens) scope.launch { pagerState.animateScrollToPage(target) }
                    }
                }
            }
        } else {
            val curl = style == PageTurnStyle.CURL
            val turnState = remember { PageTurnState((startPage - 1) / perScreen, screens) }
            LaunchedEffect(turnState) {
                var first = true
                snapshotFlow { turnState.current }.distinctUntilChanged().collect { index ->
                    if (!first) haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    first = false
                    onPageChanged(pageOfScreen(index))
                }
            }
            LaunchedEffect(jumpToPage) {
                if (jumpToPage > 0) {
                    val target = (jumpToPage - 1) / perScreen
                    val step = target - turnState.current
                    // A neighbouring page turns like paper (e.g. following a recitation); far jumps are instant.
                    if (kotlin.math.abs(step) == 1) {
                        turnState.animateTurn(step, animate = curl)
                    } else if (step != 0) {
                        turnState.jumpTo(target)
                    }
                    onJumped()
                }
            }
            CurlPager(
                state = turnState,
                spread = perScreen == 2,
                curl = curl,
                paper = palette.background,
                darkPage = palette.isDark,
                onTurned = {},
                modifier = modifier.testTag("mushaf_pager"),
            ) { index ->
                Screen(index) { dir ->
                    scope.launch(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { turnState.animateTurn(dir, animate = curl) }
                }
            }
        }
    }
}

/** How long the reader's bars stay up without the reader doing anything. */
private const val CHROME_IDLE_MS = 10_000L

/** Width of the strip along a page's outer edge where a tap turns the page, as a fraction of the page. */
private const val EDGE_ZONE = 0.09f

@Composable
private fun MushafPageItem(
    page: Int,
    viewModel: ReaderViewModel,
    state: ReaderUiState,
    palette: PagePalette,
    highlights: Map<AyahKey, Int>,
    playingAyahId: Int?,
    playingWord: Int,
    concealment: Concealment?,
    tajweedColors: Boolean,
    pageBorder: Boolean,
    onTap: (PageWord?, Float) -> Unit,
    onLongPress: (ayahId: Int, key: AyahKey, wordPosition: Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val content by remember(page, state.mushaf.id, tajweedColors) { viewModel.pageContent(page, tajweedColors) }
        .collectAsStateWithLifecycle(initialValue = null)
    val info = state.pages.getOrNull(page - 1)
    val surah = info?.let { state.surahs.getOrNull(it.surah - 1) }
    val marginStyle = TextStyle(fontFamily = UiFontFamily, fontSize = 12.sp, color = palette.muted)

    Column(modifier) {
        Row(
            Modifier.fillMaxWidth().height(30.dp).padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = surah?.let { stringResource(DesignR.string.common_surah_name, it.displayName()) }.orEmpty(),
                style = marginStyle, maxLines = 1, overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = info?.let { stringResource(DesignR.string.common_juz, localizedNumber(it.juz)) }.orEmpty(),
                style = marginStyle, maxLines = 1,
            )
        }
        val c = content
        if (c != null) {
            val selectedId = state.selected?.ayahId
            val targetId = state.targetAyahId
            // Only the page holding the ayah being recited reacts to playback.
            val playingHere = playingAyahId?.takeIf { it in c.layout.firstAyahId..c.layout.lastAyahId }
            val wordFill = remember(playingHere, playingWord, palette) {
                if (playingHere != null && playingWord > 0) {
                    WordFill(playingHere, playingWord, palette.accent.copy(alpha = 0.32f).toArgb())
                } else {
                    null
                }
            }
            val fills = remember(c.layout, highlights, selectedId, targetId, playingHere, palette) {
                buildMap<Int, Color> {
                    if (highlights.isNotEmpty()) {
                        for (line in c.layout.lines) {
                            for (word in line.words) {
                                highlights[word.key]?.let { put(word.ayahId, MarkerColors.highlight(it)) }
                            }
                        }
                    }
                    playingHere?.let { put(it, palette.selection) }
                    targetId?.let { put(it, palette.selection) }
                    selectedId?.let { put(it, palette.selection) }
                }
            }
            val description = remember(c.layout) {
                c.layout.lines.filter { it.type == LineType.AYAH }
                    .joinToString(" ") { line -> line.words.joinToString(" ") { it.text } }
            }
            MushafPage(
                layout = c.layout,
                fonts = c.fonts,
                palette = palette,
                fills = fills,
                wordFill = wordFill,
                concealment = concealment,
                // Hidden text must stay hidden from screen readers too.
                contentDescription = if (concealment == null) description else null,
                onTap = onTap,
                // The ayah's end marker is not a word: it opens the ayah's actions only.
                onLongPress = { word -> onLongPress(word.ayahId, word.key, if (word.isAyahEnd) 0 else word.position) },
                modifier = Modifier.weight(1f).fillMaxWidth().testTag("mushaf_page_$page")
                    .then(if (pageBorder) Modifier.pageBorder(palette) else Modifier),
            )
        } else {
            Box(Modifier.weight(1f))
        }
        Box(Modifier.fillMaxWidth().height(30.dp), contentAlignment = Alignment.Center) {
            Text(text = localizedNumber(page), style = marginStyle)
        }
    }
}

/** Immersive system bars, and keep-screen-on. */
@Composable
private fun ReaderWindowEffects(barsVisible: Boolean, keepScreenOn: Boolean) {
    val view = LocalView.current
    val window = (view.context as? Activity)?.window
    DisposableEffect(barsVisible, window) {
        if (window != null) {
            val controller = WindowCompat.getInsetsController(window, view)
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            if (barsVisible) {
                controller.show(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.hide(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {}
    }
    DisposableEffect(window) {
        onDispose {
            if (window != null) {
                WindowCompat.getInsetsController(window, view).show(WindowInsetsCompat.Type.systemBars())
            }
        }
    }
    DisposableEffect(keepScreenOn) {
        view.keepScreenOn = keepScreenOn
        onDispose { view.keepScreenOn = false }
    }
}

/** What the reader asks of the word sheet, which another module draws: the word, and the ayah's actions. */
class WordSheetRequest(
    val ayahId: Int,
    val position: Int,
    val bookmarked: Boolean,
    val hasNote: Boolean,
    val onShare: () -> Unit,
    val onBookmark: () -> Unit,
    val onNote: () -> Unit,
    val onTafsir: () -> Unit,
    val onDismiss: () -> Unit,
)
