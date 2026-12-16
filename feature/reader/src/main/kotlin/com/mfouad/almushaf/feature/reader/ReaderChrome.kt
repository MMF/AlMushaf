package com.mfouad.almushaf.feature.reader

import androidx.compose.ui.unit.sp
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.animation.togetherWith
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.pointerInput
import com.mfouad.almushaf.core.designsystem.AppIcons
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.ReaderMode
import kotlin.math.roundToInt
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderTopBar(
    title: String,
    subtitle: String,
    bookmarked: Boolean,
    onBack: () -> Unit,
    onToggleBookmark: () -> Unit,
    onAppearance: () -> Unit,
    castButton: @Composable () -> Unit = {},
    readerMode: ReaderMode = ReaderMode.PAGE,
    onToggleMode: () -> Unit = {},
) {
    // Translucent: the page shows faintly through, so the bar reads as laid over it.
    Surface(color = AppTheme.colors.surface.copy(alpha = 0.9f), modifier = Modifier.testTag("reader_top_bar")) {
        Column {
            Row(
                Modifier
                    .fillMaxWidth()
                    // The bars' room even while they are hidden, so the title does not jump as they go.
                    .windowInsetsPadding(
                        WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal),
                    )
                    .height(64.dp)
                    .padding(horizontal = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack) {
                    Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back))
                }
                Column(Modifier.weight(1f).padding(horizontal = 8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        // Narrow phones: smaller rather than without its page number, which comes last.
                        autoSize = TextAutoSize.StepBased(8.sp, MaterialTheme.typography.bodySmall.fontSize, 0.5.sp),
                    )
                }
                castButton()
                // Switches between the mushaf page and the list of ayat.
                IconButton(onClick = onToggleMode, modifier = Modifier.testTag("reader_toggle_mode")) {
                    if (readerMode == ReaderMode.PAGE) {
                        Icon(AppIcons.ListView, stringResource(R.string.reader_mode_list))
                    } else {
                        Icon(AppIcons.Mushaf, stringResource(R.string.reader_mode_page))
                    }
                }
                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                IconButton(
                    onClick = {
                        com.mfouad.almushaf.core.designsystem.Haptics.tick(haptic)
                        onToggleBookmark()
                    },
                    modifier = Modifier.testTag("reader_bookmark_page"),
                ) {
                    // The ribbon drops in from above when the page is marked, and lifts away when it is not.
                    androidx.compose.animation.AnimatedContent(
                        targetState = bookmarked,
                        transitionSpec = {
                            if (targetState) {
                                (androidx.compose.animation.slideInVertically(com.mfouad.almushaf.core.designsystem.Motion.spatial()) { -it } +
                                    androidx.compose.animation.fadeIn(com.mfouad.almushaf.core.designsystem.Motion.quick())) togetherWith
                                    androidx.compose.animation.fadeOut(com.mfouad.almushaf.core.designsystem.Motion.quick())
                            } else {
                                androidx.compose.animation.fadeIn(com.mfouad.almushaf.core.designsystem.Motion.quick()) togetherWith
                                    (androidx.compose.animation.slideOutVertically(com.mfouad.almushaf.core.designsystem.Motion.fade()) { -it } +
                                        androidx.compose.animation.fadeOut(com.mfouad.almushaf.core.designsystem.Motion.quick()))
                            }
                        },
                        label = "bookmarkRibbon",
                    ) { marked ->
                        if (marked) {
                            Icon(AppIcons.BookmarkFilled, stringResource(R.string.reader_remove_page_bookmark), tint = AppTheme.colors.gold)
                        } else {
                            Icon(AppIcons.Bookmark, stringResource(R.string.reader_bookmark_page))
                        }
                    }
                }
                IconButton(onClick = onAppearance, modifier = Modifier.testTag("reader_appearance")) {
                    Icon(AppIcons.Palette, stringResource(R.string.reader_appearance))
                }
            }
            Hairline()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReaderBottomBar(
    page: Int,
    pageCount: Int,
    readerMode: ReaderMode,
    onPageSelected: (Int) -> Unit,
    /** The first page of each juz, for the marks on the slider. */
    juzStartPages: List<Int> = emptyList(),
    /** The app's main navigation (home, index, mushaf, search, settings), supplied by the app. */
    navBar: @Composable () -> Unit = {},
) {
    // The bar draws its own background, hairline and the rise around its centre button, which
    // reaches above its box: nothing here may clip it.
    Column(Modifier.testTag("reader_bottom_bar")) {
        PageSlider(
            page = page,
            pageCount = pageCount,
            juzStartPages = juzStartPages,
            onPageSelected = onPageSelected,
            // Clear of the rise around the bar's centre button.
            modifier = Modifier
                .windowInsetsPadding(
                    WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout).only(WindowInsetsSides.Horizontal),
                )
                .padding(start = 16.dp, end = 16.dp, bottom = 34.dp),
        )
        navBar()
    }
}

/**
 * Moves through the whole mushaf: a thin line with a mark where each juz begins and a handle
 * at the page that is open. It runs in the direction of the book, the first page on the right.
 * While the handle is dragged the page and juz under it are shown; the page opens on release.
 */
@Composable
private fun PageSlider(
    page: Int,
    pageCount: Int,
    juzStartPages: List<Int>,
    onPageSelected: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (pageCount <= 1) return
    val colors = AppTheme.colors
    val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
    var dragPage by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<Int?>(null) }
    val shown = dragPage ?: page
    val juz = juzStartPages.indexOfLast { it <= shown } + 1
    val currentOnSelected by androidx.compose.runtime.rememberUpdatedState(onPageSelected)
    val label = stringResource(DesignR.string.common_page, localizedNumber(shown)) +
        if (juz > 0) "  ·  " + stringResource(DesignR.string.common_juz, localizedNumber(juz)) else ""
    val description = stringResource(R.string.reader_page_slider)

    Surface(
        color = colors.surface.copy(alpha = 0.94f),
        shape = MaterialTheme.shapes.large,
        border = androidx.compose.foundation.BorderStroke(1.dp, colors.divider),
        modifier = modifier.fillMaxWidth().testTag("reader_page_slider"),
    ) {
        Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelMedium,
                color = if (dragPage != null) colors.text else colors.textSecondary,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            )
            androidx.compose.foundation.Canvas(
                Modifier
                    .fillMaxWidth()
                    .height(32.dp)
                    .semantics {
                        contentDescription = description
                        progressBarRangeInfo = androidx.compose.ui.semantics.ProgressBarRangeInfo(shown.toFloat(), 1f..pageCount.toFloat())
                        setProgress { value ->
                            currentOnSelected(value.toInt().coerceIn(1, pageCount))
                            true
                        }
                    }
                    .pointerInput(pageCount) {
                        // Page 1 is at the right edge, the last page at the left: the order of the book.
                        fun pageAt(x: Float): Int {
                            val inset = 10.dp.toPx()
                            val f = 1f - ((x - inset) / (size.width - 2 * inset)).coerceIn(0f, 1f)
                            return (1 + f * (pageCount - 1)).toInt().coerceIn(1, pageCount)
                        }
                        awaitEachGesture {
                            val down = awaitFirstDown()
                            dragPage = pageAt(down.position.x)
                            var juzUnder = 0
                            do {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull() ?: break
                                change.consume()
                                val p = pageAt(change.position.x)
                                dragPage = p
                                // A light tick as the handle crosses into another juz.
                                val j = juzStartPages.indexOfLast { it <= p }
                                if (j != juzUnder) {
                                    if (juzUnder != 0) com.mfouad.almushaf.core.designsystem.Haptics.tick(haptic)
                                    juzUnder = j
                                }
                            } while (event.changes.any { it.pressed })
                            dragPage?.let { currentOnSelected(it) }
                            dragPage = null
                        }
                    },
            ) {
                val inset = 10.dp.toPx()
                val y = size.height / 2
                val span = size.width - 2 * inset
                fun x(p: Int) = inset + span * (1f - (p - 1f) / (pageCount - 1f))
                drawLine(colors.raised, androidx.compose.ui.geometry.Offset(inset, y), androidx.compose.ui.geometry.Offset(size.width - inset, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                // What has been passed, from the first page to the handle.
                drawLine(colors.gold, androidx.compose.ui.geometry.Offset(x(shown), y), androidx.compose.ui.geometry.Offset(size.width - inset, y), 4.dp.toPx(), cap = androidx.compose.ui.graphics.StrokeCap.Round)
                juzStartPages.drop(1).forEach { start ->
                    val passed = start <= shown
                    drawLine(
                        if (passed) colors.gold else colors.textSecondary.copy(alpha = 0.5f),
                        androidx.compose.ui.geometry.Offset(x(start), y - 9.dp.toPx()),
                        androidx.compose.ui.geometry.Offset(x(start), y - 4.dp.toPx()),
                        1.dp.toPx(),
                    )
                }
                drawCircle(colors.primary, 8.dp.toPx(), androidx.compose.ui.geometry.Offset(x(shown), y))
                drawCircle(colors.surface, 3.dp.toPx(), androidx.compose.ui.geometry.Offset(x(shown), y))
            }
        }
    }
}
