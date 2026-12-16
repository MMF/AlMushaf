package com.mfouad.almushaf.feature.stats

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.IconDisc
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.ProgressRing
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.exceptBottom
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.model.ReadingDay
import com.mfouad.almushaf.core.model.ReadingStats
import com.mfouad.almushaf.core.model.ReadingSummary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.DecimalStyle
import java.time.format.TextStyle
import com.mfouad.almushaf.core.designsystem.R as DesignR

/**
 * How much the reader reads: today against the goal they set, days in a row, each day of the
 * last week or month, and totals. Words are plain and report what happened; nothing here
 * states a virtue or promises a reward.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StatsScreen(
    onBack: () -> Unit,
    onRead: () -> Unit,
    viewModel: StatsViewModel = hiltViewModel(),
) {
    val summary by viewModel.summary.collectAsStateWithLifecycle()
    var confirmClear by rememberSaveable { mutableStateOf(false) }
    val spacing = AppTheme.spacing

    Scaffold(
        containerColor = AppTheme.colors.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.stats_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = AppTheme.colors.background),
            )
        },
    ) { padding ->
        val s = summary ?: return@Scaffold
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding.exceptBottom())
                .verticalScroll(rememberScrollState())
                .padding(bottom = padding.calculateBottomPadding())
                .padding(horizontal = spacing.gutter)
                .padding(bottom = spacing.xl)
                .testTag("stats"),
            verticalArrangement = Arrangement.spacedBy(spacing.md),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Column(Modifier.widthIn(max = 560.dp), verticalArrangement = Arrangement.spacedBy(spacing.md)) {
                TodayCard(s, onRead)
                GoalCard(s.goalMinutes, viewModel::setGoal)
                if (s.hasAnyReading) {
                    Row(horizontalArrangement = Arrangement.spacedBy(spacing.md)) {
                        FigureTile(
                            AppIcons.Streak, stringResource(R.string.stats_streak),
                            pluralStringResource(R.plurals.stats_days, s.streak, localizedNumber(s.streak)),
                            Modifier.weight(1f).testTag("stats_streak"),
                        )
                        FigureTile(
                            AppIcons.Check, stringResource(R.string.stats_longest_streak),
                            pluralStringResource(R.plurals.stats_days, s.longestStreak, localizedNumber(s.longestStreak)),
                            Modifier.weight(1f),
                        )
                    }
                    ChartCard(s)
                    Totals(s)
                } else {
                    EmptyCard()
                }
                HowCard()
                if (s.hasAnyReading) {
                    TextButton(onClick = { confirmClear = true }, modifier = Modifier.align(Alignment.CenterHorizontally).testTag("stats_clear")) {
                        Text(stringResource(R.string.stats_clear), color = AppTheme.colors.textSecondary)
                    }
                }
            }
        }
    }

    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.stats_clear_title)) },
            text = { Text(stringResource(R.string.stats_clear_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.clear()
                        confirmClear = false
                    },
                    modifier = Modifier.testTag("stats_clear_confirm"),
                ) { Text(stringResource(R.string.stats_clear)) }
            },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

private fun dayFormatter(locale: java.util.Locale): DateTimeFormatter =
    DateTimeFormatter.ofPattern("EEEE d MMMM", locale).withDecimalStyle(DecimalStyle.of(numberLocale(locale)))

/** A length of time as the interface says it: "12 min", "1 h 5 min". Under a minute is "0 min". */
@Composable
fun readingDuration(seconds: Int): String {
    val minutes = seconds / 60
    return if (minutes < 60) {
        stringResource(R.string.stats_minutes_short, localizedNumber(minutes))
    } else {
        stringResource(R.string.stats_hours_minutes_short, localizedNumber(minutes / 60), localizedNumber(minutes % 60))
    }
}

/** Today against the goal: a ring that fills, the time, and what is left. */
@Composable
private fun TodayCard(s: ReadingSummary, onRead: () -> Unit) {
    val colors = AppTheme.colors
    AppCard(Modifier.fillMaxWidth().testTag("stats_today"), onClick = onRead) {
        Row(Modifier.padding(AppTheme.spacing.gutter), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = if (s.goalMinutes > 0) s.goalFraction else 0f, size = 104.dp, stroke = 8.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(localizedNumber(s.today.minutes), style = MaterialTheme.typography.headlineLarge, color = colors.text)
                    Text(
                        stringResource(R.string.stats_minutes_unit),
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary,
                    )
                }
            }
            Column(Modifier.weight(1f).padding(start = AppTheme.spacing.gutter)) {
                Text(stringResource(R.string.stats_today), style = MaterialTheme.typography.titleMedium, color = colors.text)
                Text(
                    text = when {
                        s.goalMinutes <= 0 -> stringResource(R.string.stats_no_goal)
                        s.goalMet -> stringResource(R.string.stats_goal_met)
                        else -> stringResource(R.string.stats_goal_left, readingDuration(s.goalMinutes * 60 - s.today.seconds + 59))
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (s.goalMet) colors.primary else colors.textSecondary,
                    modifier = Modifier.testTag("stats_today_status"),
                )
                if (s.today.pages > 0) {
                    Text(
                        pluralStringResource(R.plurals.stats_pages, s.today.pages, localizedNumber(s.today.pages)),
                        style = MaterialTheme.typography.bodySmall,
                        color = colors.textSecondary,
                    )
                }
                Row(
                    Modifier.padding(top = AppTheme.spacing.md).clip(CircleShape).background(colors.primarySoft).padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(AppIcons.Mushaf, null, tint = colors.primary, modifier = Modifier.size(18.dp))
                    Text(
                        stringResource(DesignR.string.common_read),
                        style = MaterialTheme.typography.labelLarge,
                        color = colors.text,
                        modifier = Modifier.padding(start = 8.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun GoalCard(goal: Int, onGoal: (Int) -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        CardTitle(AppIcons.Khatmah, stringResource(R.string.stats_goal_title))
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg).padding(bottom = AppTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
        ) {
            ReadingStats.GOALS.forEach { minutes ->
                Pill(
                    selected = goal == minutes,
                    label = if (minutes == 0) stringResource(R.string.stats_goal_none) else stringResource(R.string.stats_minutes_short, localizedNumber(minutes)),
                    tag = "stats_goal_$minutes",
                ) { onGoal(minutes) }
            }
        }
    }
}

@Composable
private fun CardTitle(icon: ImageVector, title: String, trailing: @Composable () -> Unit = {}) {
    Row(
        Modifier.fillMaxWidth().padding(start = AppTheme.spacing.lg, end = AppTheme.spacing.sm, top = AppTheme.spacing.md, bottom = AppTheme.spacing.sm).heightIn(min = 40.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, null, tint = AppTheme.colors.primary, modifier = Modifier.size(20.dp))
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = AppTheme.colors.text,
            modifier = Modifier.weight(1f).padding(horizontal = AppTheme.spacing.sm).semantics { heading() },
        )
        trailing()
    }
}

@Composable
private fun Pill(selected: Boolean, label: String, tag: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val field by animateColorAsState(if (selected) colors.primary else colors.raised, Motion.fade(), label = "pill")
    val ink by animateColorAsState(if (selected) colors.onPrimary else colors.text, Motion.fade(), label = "pillInk")
    Box(
        Modifier.heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, interactionSource = null, indication = null, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.heightIn(min = 38.dp).widthIn(min = 52.dp).clip(CircleShape).background(field).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
        }
    }
}

@Composable
private fun FigureTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    // Read as one item: the figure and what it counts.
    AppCard(modifier.semantics(mergeDescendants = true) {}) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            IconDisc(icon, size = 40.dp)
            Column(Modifier.padding(start = 12.dp)) {
                Text(value, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text, maxLines = 1)
                Text(label, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }
    }
}

/** Time read on each of the last seven or thirty days. Touch a day to read its figure. */
@Composable
private fun ChartCard(s: ReadingSummary) {
    var month by rememberSaveable { mutableStateOf(false) }
    val days = if (month) s.month else s.week
    // The day whose figure is shown: today until another is touched.
    var selected by rememberSaveable(month) { mutableIntStateOf(days.lastIndex) }
    val day = days[selected.coerceIn(0, days.lastIndex)]
    val locale = currentLocale()
    val dateText = remember(day.day, locale) {
        // The day's name and date in words and in the language's own digits: "الأحد ٢٩ نوفمبر".
        LocalDate.ofEpochDay(day.day).format(dayFormatter(locale))
    }
    AppCard(Modifier.fillMaxWidth().testTag("stats_chart")) {
        CardTitle(AppIcons.Stats, stringResource(R.string.stats_chart_title)) {
            Row {
                Pill(!month, stringResource(R.string.stats_range_week), "stats_range_week") { month = false }
                Spacer(Modifier.size(6.dp))
                Pill(month, stringResource(R.string.stats_range_month), "stats_range_month") { month = true }
            }
        }
        Row(Modifier.padding(horizontal = AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Text(
                stringResource(R.string.stats_chart_day, dateText, readingDuration(day.seconds)),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                modifier = Modifier.weight(1f).testTag("stats_chart_readout"),
            )
            if (s.goalMinutes > 0) {
                // Names the dashed line.
                val gold = AppTheme.colors.gold
                Canvas(Modifier.size(width = 18.dp, height = 2.dp)) {
                    drawLine(
                        gold, Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 1.dp.toPx(),
                        pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
                    )
                }
                Text(
                    stringResource(R.string.stats_chart_goal),
                    style = MaterialTheme.typography.labelMedium,
                    color = AppTheme.colors.textSecondary,
                    modifier = Modifier.padding(start = 6.dp),
                )
            }
        }
        val description = stringResource(
            R.string.stats_chart_description, localizedNumber(days.size), readingDuration(days.sumOf { it.seconds }),
        )
        DayBars(
            days = days,
            goalSeconds = s.goalMinutes * 60,
            selected = selected,
            onSelect = { selected = it },
            modifier = Modifier
                .fillMaxWidth()
                .height(168.dp)
                .padding(horizontal = AppTheme.spacing.lg)
                .padding(top = AppTheme.spacing.md)
                .semantics { contentDescription = description },
        )
        // Under the bars: the weekdays for a week, the first and last dates for a month.
        Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.lg).padding(top = 6.dp, bottom = AppTheme.spacing.lg)) {
            if (month) {
                val formatter = remember(locale) {
                    DateTimeFormatter.ofPattern("d MMM", locale).withDecimalStyle(DecimalStyle.of(numberLocale(locale)))
                }
                Text(LocalDate.ofEpochDay(days.first().day).format(formatter), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textSecondary, modifier = Modifier.weight(1f))
                Text(LocalDate.ofEpochDay(days.last().day).format(formatter), style = MaterialTheme.typography.labelSmall, color = AppTheme.colors.textSecondary)
            } else {
                days.forEachIndexed { i, d ->
                    Text(
                        LocalDate.ofEpochDay(d.day).dayOfWeek.getDisplayName(TextStyle.SHORT, locale),
                        style = MaterialTheme.typography.labelSmall,
                        color = if (i == selected) AppTheme.colors.text else AppTheme.colors.textSecondary,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier.weight(1f),
                    )
                }
            }
        }
    }
}

/**
 * One bar a day, oldest at the start of the line and today at its end, in the reading
 * direction. One colour: the bars are one measure. The goal is a dashed gold line; the day
 * touched is the full primary colour and the others are quieter.
 */
@Composable
private fun DayBars(days: List<ReadingDay>, goalSeconds: Int, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    val top = maxOf(days.maxOf { it.seconds }, goalSeconds, 60).toFloat()
    Canvas(
        modifier.pointerInput(days.size, rtl) {
            detectTapGestures { offset ->
                val slot = size.width / days.size.toFloat()
                val index = (offset.x / slot).toInt().coerceIn(0, days.lastIndex)
                onSelect(if (rtl) days.lastIndex - index else index)
            }
        },
    ) {
        val slot = size.width / days.size
        // A surface gap between neighbours, and bars no wider than they need to be.
        val gap = if (days.size > 10) 2.dp.toPx() else slot * 0.34f
        val width = (slot - gap).coerceAtMost(28.dp.toPx())
        val baseline = size.height - 1.dp.toPx()
        val room = baseline - 12.dp.toPx()
        val radius = minOf(4.dp.toPx(), width / 2)
        days.forEachIndexed { i, day ->
            val position = if (rtl) days.lastIndex - i else i
            val x = position * slot + (slot - width) / 2
            val h = if (day.seconds <= 0) 0f else maxOf(room * (day.seconds / top), 3.dp.toPx())
            val color = if (i == selected) colors.primary else colors.primary.copy(alpha = 0.45f)
            if (h > 0f) {
                // Rounded at the data end, square on the baseline.
                val bar = Path().apply {
                    addRoundRect(
                        androidx.compose.ui.geometry.RoundRect(
                            left = x, top = baseline - h, right = x + width, bottom = baseline,
                            topLeftCornerRadius = CornerRadius(radius), topRightCornerRadius = CornerRadius(radius),
                        ),
                    )
                }
                drawPath(bar, color)
            } else if (i == selected) {
                drawCircle(colors.primary, 2.5.dp.toPx(), Offset(x + width / 2, baseline - 4.dp.toPx()))
            }
        }
        drawLine(colors.divider, Offset(0f, baseline), Offset(size.width, baseline), 1.dp.toPx())
        if (goalSeconds > 0) {
            val y = baseline - room * (goalSeconds / top)
            drawLine(
                colors.gold, Offset(0f, y), Offset(size.width, y), 1.dp.toPx(),
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(4.dp.toPx(), 4.dp.toPx())),
            )
        }
    }
}

@Composable
private fun Totals(s: ReadingSummary) {
    val spacing = AppTheme.spacing
    val figures = listOf(
        stringResource(R.string.stats_week_total) to readingDuration(s.weekSeconds),
        stringResource(R.string.stats_week_average) to readingDuration(s.weekAverageSeconds),
        stringResource(R.string.stats_week_days) to stringResource(R.string.stats_days_of_seven, localizedNumber(s.activeDaysThisWeek)),
        stringResource(R.string.stats_week_pages) to localizedNumber(s.weekPages),
        stringResource(R.string.stats_best_day) to (s.best?.let { readingDuration(it.seconds) } ?: "–"),
        stringResource(R.string.stats_all_time) to readingDuration(s.totalSeconds.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
    )
    AppCard(Modifier.fillMaxWidth().testTag("stats_totals")) {
        Column(Modifier.padding(spacing.lg), verticalArrangement = Arrangement.spacedBy(spacing.lg)) {
            figures.chunked(2).forEach { pair ->
                Row {
                    pair.forEach { (label, value) ->
                        Column(Modifier.weight(1f)) {
                            Text(value, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text, maxLines = 1)
                            Text(label, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary, maxLines = 1)
                        }
                    }
                }
            }
            // Against the week before, said plainly either way.
            val difference = s.weekSeconds - s.previousWeekSeconds
            if (s.previousWeekSeconds > 0 && kotlin.math.abs(difference) >= 60) {
                Text(
                    stringResource(
                        if (difference > 0) R.string.stats_more_than_last_week else R.string.stats_less_than_last_week,
                        readingDuration(kotlin.math.abs(difference)),
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            }
        }
    }
}

@Composable
private fun EmptyCard() {
    AppCard(Modifier.fillMaxWidth().testTag("stats_empty")) {
        Column(Modifier.fillMaxWidth().padding(AppTheme.spacing.xl), horizontalAlignment = Alignment.CenterHorizontally) {
            IconDisc(AppIcons.Stats, size = 56.dp)
            Text(
                stringResource(R.string.stats_empty_title),
                style = MaterialTheme.typography.titleMedium,
                color = AppTheme.colors.text,
                modifier = Modifier.padding(top = AppTheme.spacing.md),
            )
            Text(
                stringResource(R.string.stats_empty_body),
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = AppTheme.spacing.xs),
            )
        }
    }
}

@Composable
private fun HowCard() {
    Column(Modifier.padding(horizontal = AppTheme.spacing.xs, vertical = AppTheme.spacing.sm)) {
        Text(stringResource(R.string.stats_how_title), style = MaterialTheme.typography.titleSmall, color = AppTheme.colors.text, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.stats_how_body), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
    }
}
