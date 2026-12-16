package com.mfouad.almushaf.feature.khatmah

import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppFilterChip
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.KhatmahStatus
import com.mfouad.almushaf.core.data.epochDayToDate
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.ProgressRing
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.exceptBottom
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.model.KhatmahPlanner
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun KhatmahScreen(
    onBack: () -> Unit,
    onRead: (page: Int) -> Unit,
    onOpenReminders: () -> Unit,
    viewModel: KhatmahViewModel = hiltViewModel(),
) {
    val khatmat by viewModel.khatmat.collectAsStateWithLifecycle()
    val justCompleted by viewModel.justCompleted.collectAsStateWithLifecycle()
    var creating by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.khatmah_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                actions = {
                    IconButton(onClick = onOpenReminders, modifier = Modifier.testTag("khatmah_reminders")) {
                        Icon(AppIcons.Bell, stringResource(R.string.khatmah_reminders))
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = { creating = true },
                // Material hides the text from screen readers, so the icon carries the name.
                icon = { Icon(AppIcons.Add, stringResource(R.string.khatmah_new)) },
                text = { Text(stringResource(R.string.khatmah_new)) },
                modifier = Modifier.testTag("khatmah_new"),
            )
        },
    ) { padding ->
        val list = khatmat
        when {
            list == null -> Box(Modifier.fillMaxSize())
            list.isEmpty() -> Column(
                Modifier.fillMaxSize().padding(padding).padding(40.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(stringResource(R.string.khatmah_empty_title), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
                Text(
                    stringResource(R.string.khatmah_empty_body),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(top = 6.dp),
                )
            }
            else -> LazyColumn(
                Modifier.fillMaxSize().padding(padding.exceptBottom()).testTag("khatmah_list"),
                contentPadding = PaddingValues(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 8.dp, bottom = 96.dp + padding.calculateBottomPadding()),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md),
            ) {
                val active = list.filter { !it.khatmah.finished }
                val done = list.filter { it.khatmah.finished }
                items(active, key = { it.khatmah.id }) { s -> ActiveCard(s, viewModel, onRead) }
                if (done.isNotEmpty()) {
                    item(key = "history") {
                        Text(
                            stringResource(R.string.khatmah_history),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 12.dp).semantics { heading() },
                        )
                    }
                    items(done, key = { it.khatmah.id }) { s -> CompletedCard(s, onDelete = { viewModel.delete(s.khatmah.id) }) }
                }
            }
        }
    }

    if (creating) {
        NewKhatmahDialog(
            onDismiss = { creating = false },
            onCreate = { name, days ->
                viewModel.create(name, days)
                creating = false
            },
        )
    }
    if (justCompleted != null) {
        AlertDialog(
            onDismissRequest = viewModel::dismissCompletion,
            // A quiet celebration: the medallion with a tick in it, and one haptic.
            icon = {
                val haptic = androidx.compose.ui.platform.LocalHapticFeedback.current
                androidx.compose.runtime.LaunchedEffect(Unit) { com.mfouad.almushaf.core.designsystem.Haptics.success(haptic) }
                com.mfouad.almushaf.core.designsystem.Medallion(Modifier.size(96.dp)) {
                    Icon(AppIcons.Check, null, tint = AppTheme.colors.onHero, modifier = Modifier.size(34.dp))
                }
            },
            title = { Text(stringResource(R.string.khatmah_completed_title), textAlign = TextAlign.Center) },
            text = { Text(stringResource(R.string.khatmah_completed_body), textAlign = TextAlign.Center) },
            confirmButton = { TextButton(onClick = viewModel::dismissCompletion) { Text(stringResource(DesignR.string.common_done)) } },
        )
    }
}

@Composable
private fun ActiveCard(status: KhatmahStatus, viewModel: KhatmahViewModel, onRead: (Int) -> Unit) {
    val k = status.khatmah
    val p = status.portion
    var menu by remember { mutableStateOf(false) }
    var reached by rememberSaveable { mutableStateOf(false) }
    AppCard(Modifier.fillMaxWidth().testTag("khatmah_${k.id}")) {
        Column(Modifier.padding(AppTheme.spacing.lg)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(progress = k.fraction, size = 76.dp) {
                    Text(stringResource(R.string.khatmah_percent, localizedNumber((k.fraction * 100).toInt())), style = MaterialTheme.typography.labelLarge)
                }
                Column(Modifier.weight(1f).padding(horizontal = 16.dp)) {
                    Text(k.name.ifBlank { stringResource(R.string.khatmah_default_name) }, style = MaterialTheme.typography.titleLarge, maxLines = 1)
                    Text(
                        stringResource(R.string.khatmah_pages_of, localizedNumber(k.pagesRead), localizedNumber(k.totalPages)) + "  ·  " +
                            pluralStringResource(R.plurals.khatmah_days_left, p.daysLeft, localizedNumber(p.daysLeft)),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    if (status.streak > 0) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                            Icon(AppIcons.Streak, null, tint = AppTheme.extra.gold, modifier = Modifier.size(16.dp))
                            Text(
                                pluralStringResource(R.plurals.khatmah_streak, status.streak, localizedNumber(status.streak)),
                                style = MaterialTheme.typography.labelMedium,
                                modifier = Modifier.padding(start = 4.dp).testTag("khatmah_streak"),
                            )
                        }
                    }
                }
                Box {
                    IconButton(onClick = { menu = true }, modifier = Modifier.testTag("khatmah_menu_${k.id}")) {
                        Icon(AppIcons.More, stringResource(R.string.khatmah_options))
                    }
                    DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                        DropdownMenuItem(text = { Text(stringResource(R.string.khatmah_reached)) }, onClick = {
                            reached = true
                            menu = false
                        })
                        DropdownMenuItem(text = { Text(stringResource(R.string.khatmah_undo)) }, onClick = {
                            viewModel.undo(k.id)
                            menu = false
                        })
                        DropdownMenuItem(text = { Text(stringResource(DesignR.string.common_delete)) }, onClick = {
                            viewModel.delete(k.id)
                            menu = false
                        })
                    }
                }
            }
            Spacer(Modifier.height(AppTheme.spacing.lg))
            if (p.doneToday) {
                Text(stringResource(R.string.khatmah_done_today), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary, modifier = Modifier.testTag("khatmah_done_today"))
            } else {
                Text(
                    stringResource(R.string.khatmah_today, localizedNumber(p.fromPage ?: 0), localizedNumber(p.toPage ?: 0)),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.testTag("khatmah_today"),
                )
                Text(
                    pluralStringResource(R.plurals.khatmah_pages, p.pagesToday, localizedNumber(p.pagesToday)) +
                        if (p.pagesBehind > 0) "  ·  " + stringResource(R.string.khatmah_behind, localizedNumber(p.pagesBehind)) else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = { onRead(p.fromPage ?: k.currentPage) }, modifier = Modifier.testTag("khatmah_read")) {
                        Text(stringResource(R.string.khatmah_read_now))
                    }
                    OutlinedButton(onClick = { viewModel.markPortionDone(k.id) }, modifier = Modifier.testTag("khatmah_mark_done")) {
                        Text(stringResource(R.string.khatmah_mark_done))
                    }
                }
            }
        }
    }
    if (reached) {
        var page by rememberSaveable { mutableStateOf("") }
        val value = page.toIntOrNull()?.takeIf { it in k.currentPage..k.endPage }
        AlertDialog(
            onDismissRequest = { reached = false },
            title = { Text(stringResource(R.string.khatmah_reached)) },
            text = {
                OutlinedTextField(
                    value = page,
                    onValueChange = { input -> page = input.filter { it.isDigit() }.take(3) },
                    label = { Text(stringResource(R.string.khatmah_reached_hint, localizedNumber(k.currentPage), localizedNumber(k.endPage))) },
                    singleLine = true,
                    isError = page.isNotEmpty() && value == null,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                )
            },
            confirmButton = {
                TextButton(enabled = value != null, onClick = {
                    value?.let { viewModel.markReadTo(k.id, it) }
                    reached = false
                }) { Text(stringResource(DesignR.string.common_save)) }
            },
            dismissButton = { TextButton(onClick = { reached = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun CompletedCard(status: KhatmahStatus, onDelete: () -> Unit) {
    val k = status.khatmah
    val locale = numberLocale(currentLocale())
    val date = k.completedDay?.let { epochDayToDate(it).format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale)) }.orEmpty()
    AppCard(Modifier.fillMaxWidth()) {
        Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
            Icon(AppIcons.CheckCircle, null, tint = AppTheme.extra.gold)
            Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                Text(k.name.ifBlank { stringResource(R.string.khatmah_default_name) }, style = MaterialTheme.typography.titleMedium)
                Text(stringResource(R.string.khatmah_completed_on, date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            TextButton(onClick = onDelete) { Text(stringResource(DesignR.string.common_delete)) }
        }
    }
}

@Composable
private fun NewKhatmahDialog(onDismiss: () -> Unit, onCreate: (String, Int) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    // 0 = number of days, 1 = pages a day, 2 = juz a day
    var mode by rememberSaveable { mutableIntStateOf(0) }
    var amount by rememberSaveable { mutableStateOf("30") }
    val n = amount.toIntOrNull()?.takeIf { it > 0 }
    val days = n?.let {
        when (mode) {
            0 -> it
            1 -> KhatmahPlanner.daysFor(604, it)
            else -> KhatmahPlanner.daysFor(30, it)
        }
    }?.coerceIn(1, 3650)
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.khatmah_new)) },
        text = {
            Column {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(40) },
                    label = { Text(stringResource(R.string.khatmah_name)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("khatmah_name"),
                )
                Text(stringResource(R.string.khatmah_goal), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf(R.string.khatmah_goal_days, R.string.khatmah_goal_pages, R.string.khatmah_goal_juz).forEachIndexed { i, label ->
                        AppFilterChip(
                            selected = mode == i,
                            onClick = {
                                mode = i
                                amount = when (i) {
                                    0 -> "30"
                                    1 -> "20"
                                    else -> "1"
                                }
                            },
                            label = { Text(stringResource(label)) },
                            modifier = Modifier.testTag("khatmah_goal_$i"),
                        )
                    }
                }
                Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    OutlinedTextField(
                        value = amount,
                        onValueChange = { input -> amount = input.filter { it.isDigit() }.take(4) },
                        singleLine = true,
                        isError = n == null,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.width(110.dp).testTag("khatmah_amount"),
                    )
                    if (days != null) {
                        Text(
                            stringResource(
                                R.string.khatmah_goal_summary,
                                pluralStringResource(R.plurals.khatmah_days, days, localizedNumber(days)),
                                localizedNumber(kotlin.math.ceil(604.0 / days).toInt()),
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 12.dp),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = days != null, onClick = { days?.let { onCreate(name, it) } }, modifier = Modifier.testTag("khatmah_create")) {
                Text(stringResource(R.string.khatmah_start))
            }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.common_cancel)) } },
    )
}
