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
import com.mfouad.almushaf.core.designsystem.NumberBadge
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
    leading: @Composable () -> Unit,
    trailing: @Composable () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            leading()
            Box(Modifier.weight(1f).padding(horizontal = 14.dp)) { content() }
            trailing()
        }
        Hairline(Modifier.padding(start = 74.dp))
    }
}

@Composable
private fun PageNumber(page: Int) {
    Text(
        text = localizedNumber(page),
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End,
    )
}

@Composable
internal fun SurahList(rows: List<SurahRow>, nameTypeface: Typeface, onOpenPage: (SurahRow) -> Unit) {
    val nameFont = remember(nameTypeface) { FontFamily(nameTypeface) }
    val showCalligraphy = !isArabicUi()
    LazyColumn(Modifier.fillMaxSize().testTag("surah_list"), contentPadding = ListPadding) {
        items(rows, key = { it.surah.number }) { row ->
            val place = stringResource(
                if (row.surah.revelationPlace == RevelationPlace.MAKKAH) DesignR.string.common_makki else DesignR.string.common_madani,
            )
            val count = pluralStringResource(DesignR.plurals.common_ayah_count, row.surah.ayahCount, localizedNumber(row.surah.ayahCount))
            IndexRow(
                onClick = { onOpenPage(row) },
                modifier = Modifier.testTag("surah_${row.surah.number}"),
                leading = { NumberBadge(localizedNumber(row.surah.number)) },
                trailing = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (showCalligraphy) {
                            // The Arabic name in calligraphy, for readers using the English interface.
                            Text(
                                text = MushafTypefaces.surahNameGlyph(row.surah.number),
                                style = TextStyle(fontFamily = nameFont, fontSize = 26.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier.padding(end = 14.dp).clearAndSetSemantics {},
                            )
                        }
                        PageNumber(row.page)
                    }
                },
            ) {
                Column {
                    Text(row.surah.displayName(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        "$place  ·  $count",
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
