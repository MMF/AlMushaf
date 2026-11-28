package com.mfouad.almushaf.feature.home

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.FormatListNumbered
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.NearMe
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.KhatmahStatus
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.ProgressRing
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import java.util.Date
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
fun HomeScreen(
    onContinue: () -> Unit,
    onOpenPage: (Int) -> Unit,
    onOpenIndex: (tab: Int) -> Unit,
    onJump: () -> Unit,
    onOpenKhatmah: () -> Unit,
    onOpenMemorize: () -> Unit,
    onOpenRecitations: () -> Unit = {},
    onOpenAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** The ready-made plans section, supplied by the app. */
    plansSection: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val daily by viewModel.dailyAyah.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing

    LazyColumn(
        modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).testTag("home"),
        contentPadding = PaddingValues(bottom = spacing.xl),
    ) {
        item(key = "header") {
            Column(
                Modifier
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .padding(start = spacing.gutter, end = spacing.gutter, top = spacing.xl, bottom = spacing.lg),
            ) {
                Text(
                    stringResource(R.string.home_title),
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.semantics { heading() },
                )
                Text(
                    hijriDate(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        item(key = "continue") {
            ContinueCard(
                place = state.lastRead,
                pageCount = state.pageCount,
                nameTypeface = remember { FontFamily(viewModel.surahNameTypeface) },
                onClick = onContinue,
                modifier = Modifier.padding(horizontal = spacing.gutter),
            )
        }
        item(key = "quick") {
            Row(
                Modifier.fillMaxWidth().padding(horizontal = spacing.gutter, vertical = spacing.lg),
                horizontalArrangement = Arrangement.spacedBy(spacing.md),
            ) {
                QuickAction(Icons.Outlined.FormatListNumbered, stringResource(R.string.home_quick_surahs), Modifier.weight(1f).testTag("quick_surahs")) { onOpenIndex(0) }
                QuickAction(Icons.Outlined.GridView, stringResource(R.string.home_quick_juz), Modifier.weight(1f).testTag("quick_juz")) { onOpenIndex(1) }
                QuickAction(Icons.Outlined.BookmarkBorder, stringResource(R.string.home_quick_bookmarks), Modifier.weight(1f).testTag("quick_bookmarks")) { onOpenIndex(5) }
                QuickAction(Icons.Outlined.Headphones, stringResource(R.string.home_quick_recitations), Modifier.weight(1f).testTag("quick_recitations"), onOpenRecitations)
                QuickAction(Icons.Outlined.NearMe, stringResource(R.string.home_quick_jump), Modifier.weight(1f).testTag("quick_jump"), onJump)
            }
        }
        daily?.let { d ->
            item(key = "daily_ayah") {
                AppCard(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = spacing.gutter).padding(bottom = spacing.lg).testTag("daily_ayah"),
                    onClick = { onOpenAyah(d.key.surah, d.key.ayah) },
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text(stringResource(R.string.home_daily_ayah), style = MaterialTheme.typography.labelLarge, color = AppTheme.extra.gold)
                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                            Text(
                                d.text,
                                style = TextStyle(
                                    fontFamily = remember { FontFamily(viewModel.quranTypeface) },
                                    fontSize = 24.sp,
                                    lineHeight = 46.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    textAlign = TextAlign.Center,
                                ),
                                modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("daily_ayah_text"),
                            )
                        }
                        Text(
                            stringResource(DesignR.string.common_surah_ayah, d.surah?.displayName().orEmpty(), localizedNumber(d.key.ayah)),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
        item(key = "ready_plans") {
            Column(Modifier.padding(bottom = spacing.lg)) { plansSection() }
        }
        item(key = "plans") {
            Column(Modifier.padding(horizontal = spacing.gutter).padding(bottom = spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                WirdCard(state.wird, onOpenPage, onOpenKhatmah)
                MemorizeCard(state.reviewsDue, onOpenMemorize)
            }
        }
        if (!state.loading && !state.download.complete) {
            item(key = "download") {
                DownloadCard(
                    state = state,
                    onStart = viewModel::startDownload,
                    onCancel = viewModel::cancelDownload,
                    modifier = Modifier.padding(horizontal = spacing.gutter).padding(bottom = spacing.lg),
                )
            }
        }
        if (state.recent.isNotEmpty()) {
            item(key = "recent_title") {
                SectionTitle(stringResource(R.string.home_recent), Modifier.padding(top = spacing.sm, bottom = spacing.xs))
            }
            items(state.recent, key = { "r${it.timestamp}" }) { place ->
                RecentRow(place) { onOpenPage(place.page) }
            }
        }
    }
}

@Composable
private fun relativeTime(timestamp: Long): String {
    val now = System.currentTimeMillis()
    return if (now - timestamp < DateUtils.MINUTE_IN_MILLIS) {
        stringResource(R.string.home_just_now)
    } else {
        DateUtils.getRelativeTimeSpanString(timestamp, now, DateUtils.MINUTE_IN_MILLIS).toString()
    }
}

@Composable
private fun hijriDate(): String {
    val locale = currentLocale()
    return remember(locale) {
        val ulocale = ULocale.forLocale(numberLocale(locale)).setKeywordValue("calendar", "islamic-umalqura")
        SimpleDateFormat("EEEE d MMMM y G", ulocale).format(Date())
    }
}

@Composable
private fun ContinueCard(
    place: ReadingPlace?,
    pageCount: Int,
    nameTypeface: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val green = Color(0xFF0F4C3A)
    val greenDeep = Color(0xFF0A3629)
    val gold = Color(0xFFE0C38A)
    val onGreen = Color(0xFFF6F2E8)
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        modifier = modifier.fillMaxWidth().testTag("continue_reading"),
    ) {
        Column(
            Modifier
                .background(Brush.linearGradient(listOf(green, greenDeep)))
                .padding(AppTheme.spacing.xl),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(if (place != null) R.string.home_continue else R.string.home_start),
                    style = MaterialTheme.typography.labelLarge,
                    color = gold,
                    modifier = Modifier.weight(1f),
                )
                if (place != null) {
                    Text(
                        relativeTime(place.timestamp),
                        style = MaterialTheme.typography.labelMedium,
                        color = onGreen.copy(alpha = 0.7f),
                    )
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.md))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = place?.surah?.displayName() ?: stringResource(R.string.home_start_title),
                        style = MaterialTheme.typography.headlineSmall,
                        color = onGreen,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (place != null) {
                            stringResource(DesignR.string.common_page, localizedNumber(place.page)) + "  ·  " +
                                stringResource(DesignR.string.common_juz, localizedNumber(place.juz))
                        } else {
                            stringResource(R.string.home_start_body)
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = onGreen.copy(alpha = 0.8f),
                    )
                }
                // The surah name in mushaf calligraphy.
                Text(
                    text = MushafTypefaces.surahNameGlyph(place?.surah?.number ?: 1),
                    style = TextStyle(fontFamily = nameTypeface, fontSize = 40.sp, color = gold),
                    modifier = Modifier.clearAndSetSemantics {},
                )
            }
            Spacer(Modifier.height(AppTheme.spacing.lg))
            val progress = if (place != null) place.page.toFloat() / pageCount else 0f
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = gold,
                trackColor = onGreen.copy(alpha = 0.18f),
                drawStopIndicator = {},
                gapSize = 0.dp,
            )
            Spacer(Modifier.height(AppTheme.spacing.lg))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, tint = onGreen, modifier = Modifier.size(20.dp))
                Text(
                    stringResource(if (place != null) R.string.home_continue_action else R.string.home_start_action),
                    style = MaterialTheme.typography.labelLarge,
                    color = onGreen,
                    modifier = Modifier.padding(start = 8.dp).weight(1f),
                )
                Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = onGreen, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** Today's portion of the running khatmah, or an invitation to plan one. */
@Composable
private fun WirdCard(wird: KhatmahStatus?, onOpenPage: (Int) -> Unit, onOpenKhatmah: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth().testTag("wird_card"), onClick = onOpenKhatmah) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = wird?.khatmah?.fraction ?: 0f, size = 56.dp, stroke = 5.dp) {
                if (wird != null) {
                    Text(localizedNumber((wird.khatmah.fraction * 100).toInt()), style = MaterialTheme.typography.labelLarge)
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(stringResource(R.string.home_wird_title), style = MaterialTheme.typography.titleMedium)
                val portion = wird?.portion
                Text(
                    text = when {
                        wird == null -> stringResource(R.string.home_wird_none)
                        portion?.fromPage != null && portion.toPage != null ->
                            stringResource(R.string.home_wird_pages, localizedNumber(portion.fromPage!!), localizedNumber(portion.toPage!!))
                        else -> stringResource(R.string.home_wird_done)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            val from = wird?.portion?.fromPage
            if (from != null) {
                TextButton(onClick = { onOpenPage(from) }, modifier = Modifier.testTag("wird_read")) { Text(stringResource(R.string.home_wird_read)) }
            }
        }
    }
}

@Composable
private fun MemorizeCard(due: Int?, onOpen: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth().testTag("memorize_card"), onClick = onOpen) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.Psychology, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(32.dp))
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(stringResource(R.string.home_memorize_title), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when {
                        due == null -> stringResource(R.string.home_memorize_none)
                        due == 0 -> stringResource(R.string.home_memorize_clear)
                        else -> stringResource(R.string.home_memorize_due, localizedNumber(due))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun QuickAction(icon: ImageVector, label: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    AppCard(modifier = modifier, onClick = onClick) {
        Column(
            Modifier.fillMaxWidth().heightIn(min = 84.dp).padding(vertical = 14.dp, horizontal = 4.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1, textAlign = TextAlign.Center, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun DownloadCard(state: HomeUiState, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth().testTag("download_card")) {
        Column(Modifier.padding(AppTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.CloudDownload, null, tint = MaterialTheme.colorScheme.primary)
                Text(
                    stringResource(R.string.home_download_title),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = 12.dp),
                )
            }
            val remainingMb = ((state.download.totalBytes - state.download.downloadedBytes) / 1_000_000L).toInt().coerceAtLeast(1)
            Text(
                text = if (state.downloading) {
                    stringResource(
                        R.string.home_download_progress,
                        localizedNumber(state.download.availablePages), localizedNumber(state.download.totalPages),
                    )
                } else {
                    stringResource(R.string.home_download_body, localizedNumber(remainingMb))
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp),
            )
            if (state.downloading) {
                LinearProgressIndicator(
                    progress = { state.download.fraction },
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp).height(4.dp).clip(CircleShape),
                    drawStopIndicator = {},
                    gapSize = 0.dp,
                )
                TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(DesignR.string.common_cancel))
                }
            } else {
                Button(
                    onClick = onStart,
                    modifier = Modifier.padding(top = 12.dp).testTag("download_start"),
                    colors = ButtonDefaults.buttonColors(),
                ) { Text(stringResource(R.string.home_download_action)) }
            }
        }
    }
}

@Composable
private fun RecentRow(place: ReadingPlace, onClick: () -> Unit) {
    Column(Modifier.clickable(role = Role.Button, onClick = onClick)) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Outlined.History, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(place.surah.displayName(), style = MaterialTheme.typography.titleSmall)
                Text(
                    stringResource(DesignR.string.common_page, localizedNumber(place.page)) + "  ·  " + relativeTime(place.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Hairline(Modifier.padding(start = 58.dp))
    }
}
