package com.mfouad.almushaf.feature.index

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mfouad.almushaf.core.data.PageInfo
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.formatNumber
import com.mfouad.almushaf.core.designsystem.NumberBadge
import com.mfouad.almushaf.core.designsystem.StarBadge
import com.mfouad.almushaf.core.designsystem.drawDiamond
import com.mfouad.almushaf.core.designsystem.rememberEnterStagger
import com.mfouad.almushaf.core.designsystem.staggeredEnter
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.TextUnit
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.RevelationPlace
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.designsystem.R as DesignR

private val ListPadding = PaddingValues(bottom = 24.dp)

@Composable
private fun IndexRow(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    divider: Boolean = true,
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Box(Modifier.weight(1f).padding(horizontal = 14.dp)) { content() }
            trailing()
        }
        if (divider) Hairline(Modifier.padding(start = 78.dp, end = AppTheme.spacing.gutter))
    }
}

@Composable
private fun PageNumber(page: Int) {
    Text(
        text = localizedNumber(page),
        style = MaterialTheme.typography.labelLarge,
        color = AppTheme.colors.textSecondary,
        textAlign = TextAlign.End,
    )
}

/**
 * The surahs under the juz each one begins in. The number sits in an eight-point star, the name
 * is in the mushaf's own calligraphy, and what else there is to say stays quiet beside them.
 */
@Composable
internal fun SurahList(rows: List<SurahRow>, juzOfPage: (Int) -> Int, nameTypeface: Typeface, onOpenPage: (SurahRow) -> Unit) {
    val nameFont = remember(nameTypeface) { FontFamily(nameTypeface) }
    val arabic = isArabicUi()
    val listState = rememberLazyListState()
    val stagger = rememberEnterStagger()
    val locale = currentLocale()
    val groups = remember(rows, juzOfPage(1)) { rows.groupBy { juzOfPage(it.page) }.toSortedMap() }
    // What the fast scroller's bubble says at each item of the list: the juz that item is in.
    val juzAtItem = remember(groups) { groups.flatMap { (juz, inJuz) -> List(inJuz.size + 1) { juz } } }

    Box(Modifier.fillMaxSize()) {
        LazyColumn(Modifier.fillMaxSize().testTag("surah_list"), state = listState, contentPadding = ListPadding) {
            groups.forEach { (juz, inJuz) ->
                stickyHeader(key = "juz$juz") { JuzHeader(juz) }
                itemsIndexed(inJuz, key = { _, row -> row.surah.number }) { i, row ->
                    val place = stringResource(
                        if (row.surah.revelationPlace == RevelationPlace.MAKKAH) DesignR.string.common_makki else DesignR.string.common_madani,
                    )
                    val count = pluralStringResource(DesignR.plurals.common_ayah_count, row.surah.ayahCount, localizedNumber(row.surah.ayahCount))
                    IndexRow(
                        onClick = { onOpenPage(row) },
                        modifier = Modifier.testTag("surah_${row.surah.number}").staggeredEnter(stagger, row.surah.number - 1),
                        // The next juz's heading draws the line after the last surah of this one.
                        divider = i < inJuz.lastIndex,
                        leading = { StarBadge(localizedNumber(row.surah.number)) },
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (!arabic) {
                                    // The Arabic name in calligraphy, for readers using the English interface.
                                    SurahCalligraphy(row.surah.number, nameFont, 28.sp, Modifier.padding(end = 14.dp))
                                }
                                PageNumber(row.page)
                            }
                        },
                    ) {
                        Column {
                            if (arabic) {
                                // In Arabic the calligraphy is the name; the plain name is what TalkBack reads.
                                val name = row.surah.displayName()
                                SurahCalligraphy(row.surah.number, nameFont, 30.sp, Modifier.semantics { contentDescription = name })
                            } else {
                                Text(
                                    row.surah.displayName(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = AppTheme.colors.text,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Text(
                                "$place  ·  $count",
                                style = MaterialTheme.typography.bodySmall,
                                color = AppTheme.colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        FastScroller(
            state = listState,
            label = { index -> juzAtItem.getOrNull(index)?.let { formatNumber(it, locale) }.orEmpty() },
            modifier = Modifier.align(Alignment.CenterEnd),
        )
    }
}

/** A surah's name as one glyph of the surah-name font. */
@Composable
private fun SurahCalligraphy(surah: Int, font: FontFamily, size: TextUnit, modifier: Modifier = Modifier) {
    Text(
        text = MushafTypefaces.surahNameGlyph(surah),
        style = TextStyle(fontFamily = font, fontSize = size, color = AppTheme.colors.text),
        maxLines = 1,
        modifier = modifier,
    )
}

/** Stays at the top of the list while its juz is on screen. */
@Composable
private fun JuzHeader(juz: Int) {
    val gold = AppTheme.colors.gold
    Row(
        Modifier.fillMaxWidth().background(AppTheme.colors.background).padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Canvas(Modifier.size(8.dp)) { drawDiamond(Offset(size.width / 2, size.height / 2), size.width / 2, gold) }
        Text(
            stringResource(DesignR.string.common_juz, localizedNumber(juz)),
            style = MaterialTheme.typography.labelLarge,
            color = AppTheme.colors.goldInk,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.sm).semantics { heading() },
        )
        Hairline(Modifier.weight(1f))
    }
}

/**
 * A handle at the edge of a long list. It shows while the list moves; dragging it moves through
 * the whole list at once, with a star beside it saying where the list has got to.
 */
@Composable
internal fun FastScroller(state: LazyListState, label: (firstVisibleItem: Int) -> String, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val scope = rememberCoroutineScope()
    var dragging by remember { mutableStateOf(false) }
    var trackHeight by remember { mutableIntStateOf(0) }
    val total = state.layoutInfo.totalItemsCount
    val visible = state.layoutInfo.visibleItemsInfo.size
    if (total == 0 || visible >= total) return

    val active = dragging || state.isScrollInProgress
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(active) {
        if (active) {
            shown = true
        } else {
            delay(1200)
            shown = false
        }
    }
    val alpha by animateFloatAsState(if (shown) 1f else 0f, Motion.fade(), label = "scroller")
    val thumb = 52.dp
    val fraction = (state.firstVisibleItemIndex.toFloat() / (total - visible).coerceAtLeast(1)).coerceIn(0f, 1f)
    val density = LocalDensity.current
    val travel = with(density) { (trackHeight - thumb.toPx()).coerceAtLeast(0f) }

    Box(
        modifier
            .fillMaxHeight()
            .width(28.dp)
            .padding(vertical = 8.dp)
            .onSizeChanged { trackHeight = it.height }
            .graphicsLayer { this.alpha = alpha }
            .pointerInput(total, visible) {
                detectVerticalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    val f = ((change.position.y - thumb.toPx() / 2) / (size.height - thumb.toPx())).coerceIn(0f, 1f)
                    scope.launch { state.scrollToItem((f * (total - visible)).roundToInt()) }
                }
            }
            .clearAndSetSemantics {},
    ) {
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .offset { IntOffset(0, (travel * fraction).roundToInt()) }
                .size(width = 5.dp, height = thumb)
                .clip(CircleShape)
                .background(if (dragging) colors.gold else colors.textSecondary.copy(alpha = 0.55f)),
        )
        if (dragging) {
            StarBadge(
                text = label(state.firstVisibleItemIndex),
                emphasized = true,
                size = 52.dp,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .offset { IntOffset(-64.dp.roundToPx(), (travel * fraction).roundToInt()) }
                    .wrapContentSize(unbounded = true),
            )
        }
    }
}

@Composable
private fun QuranPreview(text: String, typeface: Typeface) {
    val font = remember(typeface) { FontFamily(typeface) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
        Text(
            text = text,
            style = TextStyle(fontFamily = font, fontSize = 19.sp, lineHeight = 34.sp, color = MaterialTheme.colorScheme.onSurface),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
internal fun JuzList(rows: List<JuzRow>, typeface: Typeface, onOpen: (JuzRow) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("juz_list"), contentPadding = ListPadding) {
        items(rows, key = { it.juz }) { row ->
            IndexRow(
                onClick = { onOpen(row) },
                modifier = Modifier.testTag("juz_${row.juz}"),
                leading = { NumberBadge(localizedNumber(row.juz)) },
                trailing = { PageNumber(row.page) },
            ) {
                Column {
                    Text(stringResource(DesignR.string.common_juz, localizedNumber(row.juz)), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(DesignR.string.common_surah_ayah, row.surah.displayName(), localizedNumber(row.ayah)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
internal fun QuarterList(rows: List<QuarterRow>, typeface: Typeface, onOpen: (QuarterRow) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("quarter_list"), contentPadding = ListPadding) {
        rows.groupBy { it.hizb }.forEach { (hizb, quarters) ->
            stickyHeader(key = "h$hizb") {
                Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = Modifier.fillMaxWidth()) {
                    Row(Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp)) {
                        Text(
                            stringResource(DesignR.string.common_hizb, localizedNumber(hizb)),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        Text(
                            stringResource(DesignR.string.common_juz, localizedNumber((hizb - 1) / 2 + 1)),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            items(quarters, key = { it.index }) { row ->
                IndexRow(
                    onClick = { onOpen(row) },
                    modifier = Modifier.testTag("quarter_${row.index}"),
                    leading = { QuarterMark(row.part) },
                    trailing = { PageNumber(row.page) },
                ) {
                    Column {
                        QuranPreview(row.preview, typeface)
                        Text(
                            stringResource(row.partLabelRes()) + "  ·  " +
                                stringResource(DesignR.string.common_surah_ayah, row.surah.displayName(), localizedNumber(row.ayah)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

private fun QuarterRow.partLabelRes(): Int = when (part) {
    0 -> R.string.index_hizb_start
    1 -> R.string.index_hizb_quarter
    2 -> R.string.index_hizb_half
    else -> R.string.index_hizb_three_quarters
}

/** A ring filled by a quarter, a half or three quarters; full at the start of a hizb. */
@Composable
private fun QuarterMark(part: Int) {
    val gold = AppTheme.extra.gold
    val track = MaterialTheme.colorScheme.surfaceContainerHighest
    Canvas(Modifier.size(40.dp).padding(5.dp)) {
        drawCircle(track)
        val sweep = if (part == 0) 360f else part * 90f
        drawArc(gold, -90f, sweep, true, Offset.Zero, Size(size.width, size.height))
        drawCircle(gold, style = Stroke(1.dp.toPx()))
    }
}

@Composable
internal fun PageGrid(pages: List<PageInfo>, onOpenPage: (Int) -> Unit) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(64.dp),
        modifier = Modifier.fillMaxSize().testTag("page_grid"),
        contentPadding = PaddingValues(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        pages.groupBy { it.juz }.forEach { (juz, inJuz) ->
            item(key = "j$juz", span = { GridItemSpan(maxLineSpan) }) {
                Text(
                    stringResource(DesignR.string.common_juz, localizedNumber(juz)),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(top = 12.dp, bottom = 2.dp, start = 4.dp).semantics { heading() },
                )
            }
            items(inJuz, key = { it.page }) { info ->
                Surface(
                    onClick = { onOpenPage(info.page) },
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    modifier = Modifier.heightIn(min = 52.dp).testTag("page_${info.page}"),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(localizedNumber(info.page), style = MaterialTheme.typography.titleSmall)
                    }
                }
            }
        }
    }
}

@Composable
internal fun SajdaList(rows: List<SajdaRow>, onOpen: (SajdaRow) -> Unit) {
    LazyColumn(Modifier.fillMaxSize().testTag("sajda_list"), contentPadding = ListPadding) {
        items(rows.withIndex().toList(), key = { it.index }) { (i, row) ->
            IndexRow(
                onClick = { onOpen(row) },
                leading = { NumberBadge(localizedNumber(i + 1)) },
                trailing = { PageNumber(row.page) },
            ) {
                Column {
                    Text(row.surah.displayName(), style = MaterialTheme.typography.titleMedium)
                    Text(
                        stringResource(DesignR.string.common_ayah, localizedNumber(row.ayah)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}
