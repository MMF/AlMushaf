package com.mfouad.almushaf.feature.plans

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Headphones
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.PlanOverview
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.SectionTitle
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.model.CompletionSource
import com.mfouad.almushaf.core.model.PlanKind
import com.mfouad.almushaf.core.model.PlanRhythm
import com.mfouad.almushaf.core.model.RamadanPace
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
private fun PlanOverview.title(): String = if (isArabicUi()) plan.titleAr else plan.titleEn

@Composable
private fun PlanOverview.description(): String = if (isArabicUi()) plan.descriptionAr else plan.descriptionEn

@Composable
private fun formatTime(minutes: Int): String {
    val locale = numberLocale(currentLocale())
    return remember(minutes, locale) {
        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }
}

@Composable
private fun formatDate(date: LocalDate): String {
    val locale = numberLocale(currentLocale())
    return remember(date, locale) { date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)) }
}

/** What a running plan asks of today, in a line. */
@Composable
private fun statusLine(o: PlanOverview): String {
    val khatmah = o.khatmah
    return when {
        o.paused -> stringResource(R.string.plans_paused)
        o.plan.kind == PlanKind.KHATMAH && khatmah != null -> {
            val portion = khatmah.portion
            val from = portion.fromPage
            val to = portion.toPage
            when {
                khatmah.khatmah.startDay > LocalDate.now().toEpochDay() -> stringResource(R.string.plans_starts_on, formatDate(LocalDate.ofEpochDay(khatmah.khatmah.startDay)))
                from != null && to != null -> stringResource(R.string.plans_today_pages, localizedNumber(from), localizedNumber(to))
                else -> stringResource(R.string.plans_portion_done)
            }
        }
        o.doneToday -> stringResource(R.string.plans_done_today)
        o.dueToday -> stringResource(R.string.plans_due_today)
        else -> stringResource(R.string.plans_streak, localizedNumber(o.streak))
    }
}

/**
 * The home screen's "Plans" section. A plan that is not running starts with one tap; a running
 * one shows today's state with Read and Listen.
 */
@Composable
fun PlansHomeSection(
    onOpenPlan: (String) -> Unit,
    onRead: (page: Int) -> Unit,
    onListen: (sleepMode: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlansViewModel = hiltViewModel(),
) {
    val plans by viewModel.overview.collectAsStateWithLifecycle()
    val scope = rememberCoroutineScope()
    if (plans.isEmpty()) return
    Column(modifier.testTag("home_plans")) {
        SectionTitle(stringResource(R.string.plans_title), Modifier.padding(bottom = 8.dp))
        Column(Modifier.padding(horizontal = AppTheme.spacing.gutter), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            plans.forEach { o ->
                AppCard(Modifier.fillMaxWidth().testTag("plan_${o.plan.id}"), onClick = { onOpenPlan(o.plan.id) }) {
                    // The card grows smoothly when a plan is started and its buttons appear.
                    Column(Modifier.animateContentSize().padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(o.title(), style = MaterialTheme.typography.titleMedium)
                                Text(
                                    if (o.enabled) statusLine(o) else o.description(),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = if (o.enabled && o.doneToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                )
                            }
                            when {
                                !o.enabled -> FilledTonalButton(onClick = { viewModel.enable(o.plan.id) }, modifier = Modifier.testTag("plan_enable_${o.plan.id}")) {
                                    Text(stringResource(R.string.plans_enable))
                                }
                                o.doneToday -> Icon(Icons.Filled.CheckCircle, stringResource(R.string.plans_done_today), tint = MaterialTheme.colorScheme.primary)
                                o.streak > 0 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.LocalFireDepartment, null, tint = AppTheme.extra.gold, modifier = Modifier.size(20.dp))
                                    Text(localizedNumber(o.streak), style = MaterialTheme.typography.titleSmall, color = AppTheme.extra.gold)
                                }
                            }
                        }
                        if (o.enabled && !o.paused) {
                            Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { o.readingPage?.let(onRead) },
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.testTag("plan_read_${o.plan.id}"),
                                ) {
                                    Icon(Icons.AutoMirrored.Outlined.MenuBook, null, Modifier.size(18.dp))
                                    Text(stringResource(R.string.plans_read), Modifier.padding(start = 6.dp))
                                }
                                OutlinedButton(
                                    onClick = {
                                        viewModel.listen(o.plan.id)
                                        onListen(o.plan.sleepMode)
                                    },
                                    contentPadding = PaddingValues(horizontal = 14.dp),
                                    modifier = Modifier.testTag("plan_listen_${o.plan.id}"),
                                ) {
                                    Icon(Icons.Outlined.Headphones, null, Modifier.size(18.dp))
                                    Text(stringResource(R.string.plans_listen), Modifier.padding(start = 6.dp))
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
private fun Section(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = 20.dp)) {
        Text(
            title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp).semantics { heading() },
        )
        content()
    }
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

/** One plan: what it is, its choices, its reminders, streak and history. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlanScreen(
    planId: String,
    onBack: () -> Unit,
    onRead: (page: Int) -> Unit,
    onListen: (sleepMode: Boolean) -> Unit,
    viewModel: PlansViewModel = hiltViewModel(),
) {
    val plans by viewModel.overview.collectAsStateWithLifecycle()
    val o = plans.firstOrNull { it.plan.id == planId }
    val scope = rememberCoroutineScope()
    // Index of the reminder being edited; the size of the list means "a new one".
    var editing by rememberSaveable { mutableStateOf(-1) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(o?.title().orEmpty()) },
                navigationIcon = { IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) } },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        if (o == null) return@Scaffold
        val state = o.state
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("plan_screen"), contentPadding = PaddingValues(bottom = 32.dp)) {
            item {
                Column(Modifier.padding(horizontal = AppTheme.spacing.gutter)) {
                    Text(o.description(), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (o.enabled) {
                        // The headline is today's state; on a day with nothing due the streak line below says it all.
                        val headline = if (o.paused || o.khatmah != null || o.doneToday || o.dueToday) statusLine(o) else o.title()
                        Text(headline, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 12.dp).testTag("plan_status"))
                        Text(
                            stringResource(R.string.plans_streak, localizedNumber(o.streak)) + "  ·  " + stringResource(R.string.plans_times_done, localizedNumber(o.history.size)),
                            style = MaterialTheme.typography.bodyMedium, color = AppTheme.extra.gold, modifier = Modifier.testTag("plan_streak"),
                        )
                    }
                    Row(Modifier.padding(top = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (!o.enabled) {
                            Button(onClick = { viewModel.enable(planId) }, modifier = Modifier.testTag("plan_enable")) { Text(stringResource(R.string.plans_enable)) }
                        } else {
                            Button(onClick = { o.readingPage?.let(onRead) }, modifier = Modifier.testTag("plan_read")) {
                                Icon(Icons.AutoMirrored.Outlined.MenuBook, null, Modifier.size(18.dp))
                                Text(stringResource(R.string.plans_read), Modifier.padding(start = 6.dp))
                            }
                            FilledTonalButton(
                                onClick = {
                                    viewModel.listen(planId)
                                    onListen(o.plan.sleepMode)
                                },
                                modifier = Modifier.testTag("plan_listen"),
                            ) {
                                Icon(Icons.Outlined.Headphones, null, Modifier.size(18.dp))
                                Text(stringResource(R.string.plans_listen), Modifier.padding(start = 6.dp))
                            }
                        }
                    }
                }
            }
            if (state != null && o.enabled) {
                if (o.plan.rhythm == PlanRhythm.RAMADAN) {
                    item {
                        Section(stringResource(R.string.plans_pace)) {
                            Chips {
                                listOf(RamadanPace.ONE_KHATMAH to R.string.plans_pace_one, RamadanPace.TWO_KHATMAT to R.string.plans_pace_two, RamadanPace.CUSTOM to R.string.plans_pace_custom).forEach { (pace, label) ->
                                    FilterChip(
                                        selected = state.ramadanPace == pace,
                                        onClick = { viewModel.update(state.copy(ramadanPace = pace)) },
                                        label = { Text(stringResource(label)) },
                                        modifier = Modifier.testTag("pace_${pace.name}"),
                                    )
                                }
                            }
                            if (state.ramadanPace == RamadanPace.CUSTOM) {
                                var days by remember(state.customDays) { mutableStateOf(state.customDays.toFloat()) }
                                Column(Modifier.padding(horizontal = AppTheme.spacing.gutter)) {
                                    Text(stringResource(R.string.plans_pace_days, localizedNumber(days.toInt())), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 8.dp))
                                    Slider(
                                        value = days, onValueChange = { days = it }, valueRange = 3f..30f,
                                        onValueChangeFinished = { viewModel.update(state.copy(customDays = days.toInt())) },
                                    )
                                }
                            }
                        }
                    }
                    item {
                        Section(stringResource(R.string.plans_moon)) {
                            o.ramadan?.let { r ->
                                Text(
                                    stringResource(R.string.plans_ramadan_dates, localizedNumber(r.hijriYear), formatDate(r.firstDay), formatDate(r.lastDay)),
                                    style = MaterialTheme.typography.bodyLarge,
                                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).testTag("ramadan_dates"),
                                )
                            }
                            Text(
                                stringResource(R.string.plans_moon_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
                            )
                            Chips {
                                listOf(-1 to R.string.plans_moon_earlier, 0 to R.string.plans_moon_calendar, 1 to R.string.plans_moon_later).forEach { (shift, label) ->
                                    FilterChip(
                                        selected = state.moonAdjustment == shift,
                                        onClick = { viewModel.update(state.copy(moonAdjustment = shift)) },
                                        label = { Text(stringResource(label)) },
                                        modifier = Modifier.testTag("moon_$shift"),
                                    )
                                }
                            }
                        }
                    }
                }
                if (o.plan.segments.any { it.repeat > 1 }) {
                    item {
                        Section(stringResource(R.string.plans_repeat)) {
                            val current = state.repeatOverride ?: o.plan.segments.maxOf { it.repeat }
                            Chips {
                                listOf(1, 3, 7).forEach { n ->
                                    FilterChip(
                                        selected = current == n,
                                        onClick = { viewModel.update(state.copy(repeatOverride = n)) },
                                        label = { Text(if (n == 1) stringResource(R.string.plans_repeat_once) else stringResource(R.string.plans_repeat_times, localizedNumber(n))) },
                                        modifier = Modifier.testTag("repeat_$n"),
                                    )
                                }
                            }
                        }
                    }
                }
                if (o.plan.loopOption) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter).padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(R.string.plans_loop), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                            Switch(checked = state.loop, onCheckedChange = { viewModel.update(state.copy(loop = it)) })
                        }
                    }
                }
                item {
                    Section(stringResource(R.string.plans_reminders)) {
                        Chips {
                            state.reminderTimes.forEachIndexed { index, minutes ->
                                InputChip(
                                    selected = false,
                                    onClick = { editing = index },
                                    label = { Text(formatTime(minutes)) },
                                    trailingIcon = {
                                        Icon(
                                            Icons.Outlined.Close, stringResource(R.string.plans_remove_reminder),
                                            Modifier.size(18.dp),
                                        )
                                    },
                                    modifier = Modifier.testTag("reminder_$index"),
                                )
                            }
                            TextButton(onClick = { editing = state.reminderTimes.size }, modifier = Modifier.testTag("reminder_add")) {
                                Icon(Icons.Outlined.Add, null, Modifier.size(18.dp))
                                Text(stringResource(R.string.plans_add_reminder), Modifier.padding(start = 4.dp))
                            }
                        }
                    }
                }
                item {
                    Row(Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(onClick = { viewModel.setPaused(planId, !o.paused) }, modifier = Modifier.testTag("plan_pause")) {
                            Text(stringResource(if (o.paused) R.string.plans_resume else R.string.plans_pause))
                        }
                        TextButton(onClick = { viewModel.remove(planId) }, modifier = Modifier.testTag("plan_remove")) { Text(stringResource(R.string.plans_remove)) }
                    }
                    Text(
                        stringResource(R.string.plans_remove_note), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
                    )
                }
            }
            if (o.plan.kind == PlanKind.RECITATION) {
                item { Section(stringResource(R.string.plans_history)) {} }
                if (o.history.isEmpty()) {
                    item {
                        Text(
                            stringResource(R.string.plans_history_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).testTag("plan_history_empty"),
                        )
                    }
                }
                items(o.history.take(60), key = { it.at }) { c ->
                    val date = remember(c.at) { Instant.ofEpochMilli(c.at).atZone(ZoneId.systemDefault()).toLocalDate() }
                    Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp).testTag("plan_history_row")) {
                        Text(formatDate(date), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        Text(
                            stringResource(if (c.source == CompletionSource.READ) R.string.plans_history_read else R.string.plans_history_listened),
                            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
        }
        if (editing >= 0 && o.state != null) {
            val st = o.state!!
            val existing = st.reminderTimes.getOrNull(editing)
            val picker = rememberTimePickerState(initialHour = (existing ?: 20 * 60) / 60, initialMinute = (existing ?: 0) % 60)
            AlertDialog(
                onDismissRequest = { editing = -1 },
                text = { TimePicker(state = picker) },
                confirmButton = {
                    TextButton(onClick = {
                        val minutes = picker.hour * 60 + picker.minute
                        val times = st.reminderTimes.toMutableList().apply { if (existing == null) add(minutes) else set(editing, minutes) }
                        viewModel.update(st.copy(reminderTimes = times.distinct().sorted()))
                        editing = -1
                    }) { Text(stringResource(DesignR.string.common_save)) }
                },
                dismissButton = {
                    Row {
                        if (existing != null) {
                            TextButton(onClick = {
                                viewModel.update(st.copy(reminderTimes = st.reminderTimes - existing))
                                editing = -1
                            }) { Text(stringResource(DesignR.string.common_delete)) }
                        }
                        TextButton(onClick = { editing = -1 }) { Text(stringResource(DesignR.string.common_cancel)) }
                    }
                },
            )
        }
    }
}
