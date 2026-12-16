package com.mfouad.almushaf.feature.home

import android.icu.text.SimpleDateFormat
import android.icu.util.ULocale
import android.text.format.DateUtils
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.width
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.KhatmahStatus
import com.mfouad.almushaf.core.designsystem.StatusBarVeil
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.IconDisc
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.designsystem.ProgressLine
import com.mfouad.almushaf.core.designsystem.ProgressRing
import com.mfouad.almushaf.core.designsystem.ScreenHeader
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.SharedKeys
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.geometricPattern
import com.mfouad.almushaf.core.designsystem.illuminatedBorder
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.designsystem.pressScale
import com.mfouad.almushaf.core.designsystem.rememberEnterStagger
import com.mfouad.almushaf.core.designsystem.sharedSurface
import com.mfouad.almushaf.core.designsystem.staggeredEnter
import com.mfouad.almushaf.core.model.ReadingSummary
import com.mfouad.almushaf.core.mushaf.MushafPage
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.designsystem.isArabicUi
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
    onOpenStats: () -> Unit = {},
    onOpenAyah: (surah: Int, ayah: Int) -> Unit = { _, _ -> },
    /** The ready-made plans section, supplied by the app. */
    plansSection: @Composable () -> Unit = {},
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val daily by viewModel.dailyAyah.collectAsStateWithLifecycle()
    val miniature by viewModel.miniature.collectAsStateWithLifecycle()
    val reading by viewModel.readingToday.collectAsStateWithLifecycle()
    val spacing = AppTheme.spacing
    val stagger = rememberEnterStagger()

    Box(modifier) {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(AppTheme.colors.background).testTag("home"),
            contentPadding = PaddingValues(bottom = spacing.xl),
        ) {
            item(key = "header") {
                ScreenHeader(title = stringResource(R.string.home_title), subtitle = hijriDate())
            }
            item(key = "continue") {
                ContinueCard(
                    place = state.lastRead,
                    pageCount = state.pageCount,
                    miniature = miniature,
                    nameFont = remember { FontFamily(viewModel.surahNameTypeface) },
                    onClick = onContinue,
                    modifier = Modifier.padding(horizontal = spacing.gutter).padding(top = spacing.sm).staggeredEnter(stagger, 0),
                )
            }
            item(key = "plans") {
                Column(
                    Modifier.padding(horizontal = spacing.gutter).padding(top = spacing.lg).staggeredEnter(stagger, 1),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    WirdCard(state.wird, onOpenPage, onOpenKhatmah)
                    state.wird?.let { KhatmahCard(it, onOpenKhatmah) }
                    reading?.let { ReadingCard(it, onOpenStats) }
                }
            }
            item(key = "quick") {
                // A tidy grid: three across, two down.
                val actions = listOf(
                    QuickAction(AppIcons.Index, R.string.home_quick_surahs, "quick_surahs") { onOpenIndex(0) },
                    QuickAction(AppIcons.Juz, R.string.home_quick_juz, "quick_juz") { onOpenIndex(1) },
                    QuickAction(AppIcons.Bookmark, R.string.home_quick_bookmarks, "quick_bookmarks") { onOpenIndex(5) },
                    QuickAction(AppIcons.Headphones, R.string.home_quick_recitations, "quick_recitations", onOpenRecitations),
                    QuickAction(AppIcons.Jump, R.string.home_quick_jump, "quick_jump", onJump),
                    QuickAction(AppIcons.Memorize, R.string.home_quick_memorize, "memorize_card", onOpenMemorize),
                )
                Column(
                    Modifier.padding(horizontal = spacing.gutter).padding(top = spacing.lg).staggeredEnter(stagger, 2),
                    verticalArrangement = Arrangement.spacedBy(spacing.md),
                ) {
                    actions.chunked(3).forEach { row ->
                        Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                            row.forEach { action ->
                                val memorize = action.tag == "memorize_card"
                                QuickTile(
                                    action = action,
                                    badge = state.reviewsDue?.takeIf { memorize && it > 0 },
                                    state = if (memorize) memorizeStatus(state.reviewsDue) else null,
                                    modifier = Modifier.weight(1f),
                                )
                            }
                        }
                    }
                }
            }
            daily?.let { d ->
                item(key = "daily_ayah") {
                    val shareContext = androidx.compose.ui.platform.LocalContext.current
                    val shareScope = androidx.compose.runtime.rememberCoroutineScope()
                    val chooser = stringResource(R.string.home_share_ayah)
                    DailyAyahCard(
                        ayah = d,
                        font = remember { FontFamily(viewModel.quranTypeface) },
                        onClick = { onOpenAyah(d.key.surah, d.key.ayah) },
                        onShare = {
                            shareScope.launch {
                                val send = android.content.Intent(android.content.Intent.ACTION_SEND)
                                    .setType("text/plain")
                                    .putExtra(android.content.Intent.EXTRA_TEXT, viewModel.shareText(d))
                                shareContext.startActivity(android.content.Intent.createChooser(send, chooser))
                            }
                        },
                        modifier = Modifier.padding(horizontal = spacing.gutter).padding(top = spacing.xl).staggeredEnter(stagger, 3),
                    )
                }
            }
            item(key = "ready_plans") {
                Column(Modifier.padding(top = spacing.xl)) { plansSection() }
            }
            if (!state.loading && !state.download.complete) {
                item(key = "download") {
                    DownloadCard(
                        state = state,
                        onStart = viewModel::startDownload,
                        onCancel = viewModel::cancelDownload,
                        modifier = Modifier.padding(horizontal = spacing.gutter).padding(top = spacing.xl),
                    )
                }
            }
            if (state.recent.isNotEmpty()) {
                item(key = "recent_title") {
                    SectionTitle(stringResource(R.string.home_recent), Modifier.padding(top = spacing.xl, bottom = spacing.xs))
                }
                items(state.recent, key = { "r${it.timestamp}" }) { place ->
                    RecentRow(place) { onOpenPage(place.page) }
                }
            }
        }
        // The title scrolls away with the list here, so nothing else covers what passes the clock.
        StatusBarVeil()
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

/**
 * The hero of the home screen: a brown field with the page last read drawn small on it. The
 * miniature is the real page, and it is what grows into the reader when the card is opened.
 */
@Composable
private fun ContinueCard(
    place: ReadingPlace?,
    pageCount: Int,
    miniature: PageMiniature?,
    nameFont: FontFamily,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val interaction = remember { MutableInteractionSource() }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.extraLarge,
        color = Color.Transparent,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressScale(interaction, 0.985f).testTag("continue_reading"),
    ) {
        Row(
            Modifier
                .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))
                // The lattice thins out towards the words and is strongest behind the page's corner.
                .geometricPattern(
                    color = colors.heroGold.copy(alpha = 0.16f),
                    fade = Brush.horizontalGradient(
                        if (rtl) listOf(Color.Black, Color.Transparent) else listOf(Color.Transparent, Color.Black),
                    ),
                )
                .padding(AppTheme.spacing.gutter),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f).padding(end = AppTheme.spacing.lg)) {
                Text(
                    stringResource(if (place != null) R.string.home_continue else R.string.home_start),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.heroGold,
                )
                Spacer(Modifier.height(AppTheme.spacing.xs))
                val name = place?.surah?.displayName() ?: stringResource(R.string.home_start_title)
                if (isArabicUi()) {
                    // In Arabic the name is in the mushaf's own calligraphy, as in the index;
                    // the plain name is what TalkBack reads.
                    Text(
                        text = MushafTypefaces.surahNameGlyph(place?.surah?.number ?: 1),
                        style = TextStyle(fontFamily = nameFont, fontSize = 46.sp, lineHeight = 58.sp, color = colors.onHero),
                        maxLines = 1,
                        modifier = Modifier.semantics { contentDescription = name },
                    )
                } else {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.displaySmall,
                        color = colors.onHero,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = if (place != null) {
                        stringResource(DesignR.string.common_page, localizedNumber(place.page)) + "  ·  " +
                            stringResource(DesignR.string.common_juz, localizedNumber(place.juz))
                    } else {
                        stringResource(R.string.home_start_body)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.onHeroSecondary,
                )
                if (place != null) {
                    Text(relativeTime(place.timestamp), style = MaterialTheme.typography.bodySmall, color = colors.onHeroSecondary)
                }
                Spacer(Modifier.height(AppTheme.spacing.lg))
                ProgressLine(
                    progress = if (place != null) place.page.toFloat() / pageCount else 0f,
                    color = colors.heroGold,
                    track = colors.onHero.copy(alpha = 0.16f),
                    height = 3.dp,
                )
                Spacer(Modifier.height(AppTheme.spacing.lg))
                Row(
                    Modifier
                        .clip(CircleShape)
                        .background(colors.onHero.copy(alpha = 0.12f))
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        stringResource(if (place != null) R.string.home_continue_action else R.string.home_start_action),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.onHero,
                        maxLines = 1,
                    )
                    Icon(AppIcons.ArrowForward, null, tint = colors.heroGold, modifier = Modifier.padding(start = 8.dp).size(18.dp))
                }
            }
            PageMiniatureView(miniature, onClick)
        }
    }
}

/** The page, small. Shares its bounds with the reader, so opening the card grows it to full size. */
@Composable
private fun PageMiniatureView(miniature: PageMiniature?, onClick: () -> Unit) {
    val shape = RoundedCornerShape(10.dp)
    val palette = PagePalette.of(miniature?.background ?: com.mfouad.almushaf.core.model.PageBackground.WHITE, LocalIsDark.current)
    val description = stringResource(R.string.home_page_preview)
    Box(
        Modifier
            .size(width = 108.dp, height = 172.dp)
            .sharedSurface(SharedKeys.READER_PAGE, cornerRadius = 10.dp)
            .clip(shape)
            .background(palette.background)
            .border(1.dp, AppTheme.colors.heroGold.copy(alpha = 0.7f), shape)
            .clearAndSetSemantics { contentDescription = description },
    ) {
        if (miniature != null) {
            MushafPage(
                layout = miniature.layout,
                fonts = miniature.fonts,
                palette = palette,
                horizontalPadding = 7.dp,
                modifier = Modifier.fillMaxSize().padding(vertical = 8.dp),
            )
        }
        // The page takes taps for its own words; here a tap anywhere opens the card.
        Box(Modifier.fillMaxSize().clickable(interactionSource = null, indication = null, onClick = onClick))
    }
}

/** Today's portion of the running khatmah, or an invitation to plan one. */
@Composable
private fun WirdCard(wird: KhatmahStatus?, onOpenPage: (Int) -> Unit, onOpenKhatmah: () -> Unit) {
    AppCard(modifier = Modifier.fillMaxWidth().testTag("wird_card"), onClick = onOpenKhatmah) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            val portion = wird?.portion
            if (wird == null) {
                IconDisc(AppIcons.Khatmah, size = 56.dp)
            } else {
                // The ring is today: what has been read of what today asks.
                val asked = wird.pagesReadToday + (portion?.pagesToday ?: 0)
                val today = if (portion?.doneToday == true || asked == 0) 1f else wird.pagesReadToday.toFloat() / asked
                ProgressRing(progress = today, size = 56.dp, stroke = 5.dp) {
                    if (today >= 1f) {
                        Icon(AppIcons.Check, null, tint = AppTheme.colors.primary, modifier = Modifier.size(22.dp))
                    } else {
                        Text(localizedNumber(portion?.pagesToday ?: 0), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
                    }
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(stringResource(R.string.home_wird_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
                Text(
                    text = when {
                        wird == null -> stringResource(R.string.home_wird_none)
                        portion?.fromPage != null && portion.toPage != null ->
                            stringResource(R.string.home_wird_pages, localizedNumber(portion.fromPage!!), localizedNumber(portion.toPage!!))
                        else -> stringResource(R.string.home_wird_done)
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
            val from = wird?.portion?.fromPage
            if (from != null) {
                Button(onClick = { onOpenPage(from) }, modifier = Modifier.testTag("wird_read")) { Text(stringResource(R.string.home_wird_read)) }
            } else if (wird == null) {
                Icon(AppIcons.ChevronForward, null, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(20.dp))
            }
        }
    }
}

/** The running khatmah as a whole: how far through, and how long is left. */
@Composable
private fun KhatmahCard(status: KhatmahStatus, onOpen: () -> Unit) {
    val k = status.khatmah
    AppCard(modifier = Modifier.fillMaxWidth().testTag("khatmah_card"), onClick = onOpen) {
        Column(Modifier.padding(AppTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(AppIcons.Khatmah, null, tint = AppTheme.colors.primary, modifier = Modifier.size(20.dp))
                Text(
                    k.name.ifBlank { stringResource(R.string.home_khatmah_unnamed) },
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.text,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f).padding(horizontal = AppTheme.spacing.sm),
                )
                Text(
                    stringResource(R.string.home_khatmah_percent, localizedNumber((k.fraction * 100).toInt())),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.goldInk,
                )
            }
            ProgressLine(progress = k.fraction, modifier = Modifier.padding(top = AppTheme.spacing.md))
            Row(Modifier.padding(top = AppTheme.spacing.sm)) {
                Text(
                    stringResource(R.string.home_khatmah_pages, localizedNumber(k.pagesRead), localizedNumber(k.totalPages)),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.weight(1f),
                )
                Text(
                    pluralStringResource(R.plurals.home_khatmah_days_left, status.portion.daysLeft, localizedNumber(status.portion.daysLeft)),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
    }
}

/** Today's reading time against the goal, and the days in a row; opens the statistics. */
@Composable
private fun ReadingCard(summary: ReadingSummary, onOpen: () -> Unit) {
    val colors = AppTheme.colors
    AppCard(modifier = Modifier.fillMaxWidth().testTag("stats_card"), onClick = onOpen) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = summary.goalFraction, size = 56.dp, stroke = 5.dp) {
                if (summary.goalMet) {
                    Icon(AppIcons.Check, null, tint = colors.primary, modifier = Modifier.size(22.dp))
                } else {
                    Icon(AppIcons.Stats, null, tint = colors.primary, modifier = Modifier.size(22.dp))
                }
            }
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(stringResource(R.string.home_reading_title), style = MaterialTheme.typography.titleMedium, color = colors.text)
                val time = if (summary.goalMinutes > 0) {
                    stringResource(R.string.home_reading_of_goal, localizedNumber(summary.today.minutes), localizedNumber(summary.goalMinutes))
                } else {
                    stringResource(R.string.home_reading_minutes, localizedNumber(summary.today.minutes))
                }
                val streak = if (summary.streak >= 2) {
                    "  ·  " + stringResource(R.string.home_reading_streak, localizedNumber(summary.streak))
                } else {
                    ""
                }
                Text(time + streak, style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
            }
            Icon(AppIcons.ChevronForward, null, tint = colors.textSecondary, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun memorizeStatus(due: Int?): String = when {
    due == null -> stringResource(R.string.home_memorize_none)
    due == 0 -> stringResource(R.string.home_memorize_clear)
    else -> stringResource(R.string.home_memorize_due, localizedNumber(due))
}

private class QuickAction(val icon: ImageVector, val label: Int, val tag: String, val onClick: () -> Unit)

/** One tile of the quick-action grid; [badge] is a small count at its corner. */
@Composable
private fun QuickTile(action: QuickAction, badge: Int?, state: String?, modifier: Modifier = Modifier) {
    AppCard(
        modifier = modifier.testTag(action.tag).semantics { if (state != null) stateDescription = state },
        onClick = action.onClick,
    ) {
        Box(Modifier.fillMaxWidth()) {
            Column(
                Modifier.fillMaxWidth().heightIn(min = 96.dp).padding(vertical = 14.dp, horizontal = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                IconDisc(action.icon, size = 40.dp)
                Spacer(Modifier.height(8.dp))
                Text(
                    stringResource(action.label),
                    style = MaterialTheme.typography.labelLarge,
                    color = AppTheme.colors.text,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (badge != null) {
                Box(
                    Modifier.align(Alignment.TopEnd).padding(10.dp).heightIn(min = 22.dp).clip(CircleShape)
                        .background(AppTheme.colors.goldSoft).padding(horizontal = 7.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(localizedNumber(badge), style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.text)
                }
            }
        }
    }
}

/** Today's ayah inside a thin illuminated border. The border is the only ornament; the text sits on a plain surface. */
@Composable
private fun DailyAyahCard(ayah: DailyAyahUi, font: FontFamily, onClick: () -> Unit, onShare: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        shape = MaterialTheme.shapes.large,
        color = AppTheme.colors.surface,
        interactionSource = interaction,
        modifier = modifier.fillMaxWidth().pressScale(interaction, 0.985f)
            .illuminatedBorder(cornerRadius = 20.dp, color = AppTheme.colors.gold).testTag("daily_ayah"),
    ) {
        Column(Modifier.padding(horizontal = 22.dp, vertical = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text(stringResource(R.string.home_daily_ayah), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.goldInk)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    ayah.text,
                    style = TextStyle(
                        fontFamily = font,
                        fontSize = 24.sp,
                        lineHeight = 46.sp,
                        color = AppTheme.colors.text,
                        textAlign = TextAlign.Center,
                    ),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).testTag("daily_ayah_text"),
                )
            }
            Text(
                stringResource(DesignR.string.common_surah_ayah, ayah.surah?.displayName().orEmpty(), localizedNumber(ayah.key.ayah)),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
            TextButton(onClick = onShare, modifier = Modifier.padding(top = 6.dp).testTag("daily_ayah_share")) {
                Icon(AppIcons.Share, null, Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(stringResource(R.string.home_share_ayah))
            }
        }
    }
}

@Composable
private fun DownloadCard(state: HomeUiState, onStart: () -> Unit, onCancel: () -> Unit, modifier: Modifier = Modifier) {
    AppCard(modifier = modifier.fillMaxWidth().testTag("download_card")) {
        Column(Modifier.padding(AppTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconDisc(AppIcons.Download, size = 40.dp)
                Text(
                    stringResource(R.string.home_download_title),
                    style = MaterialTheme.typography.titleMedium,
                    color = AppTheme.colors.text,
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
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.padding(top = 10.dp),
            )
            if (state.downloading) {
                ProgressLine(progress = state.download.fraction, modifier = Modifier.padding(top = 12.dp))
                TextButton(onClick = onCancel, modifier = Modifier.align(Alignment.End)) {
                    Text(stringResource(DesignR.string.common_cancel))
                }
            } else {
                Button(onClick = onStart, modifier = Modifier.padding(top = 12.dp).testTag("download_start")) {
                    Text(stringResource(R.string.home_download_action))
                }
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
            Icon(AppIcons.History, null, tint = AppTheme.colors.textSecondary)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(place.surah.displayName(), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.text)
                Text(
                    stringResource(DesignR.string.common_page, localizedNumber(place.page)) + "  ·  " + relativeTime(place.timestamp),
                    style = MaterialTheme.typography.bodySmall,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
        Hairline(Modifier.padding(start = 58.dp))
    }
}
