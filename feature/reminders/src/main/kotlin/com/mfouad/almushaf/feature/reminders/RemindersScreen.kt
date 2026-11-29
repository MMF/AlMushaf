package com.mfouad.almushaf.feature.reminders

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.AssistChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderSchedule
import com.mfouad.almushaf.core.model.ReminderType
import com.mfouad.almushaf.core.reminders.ReminderRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import java.time.DayOfWeek
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import javax.inject.Inject
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Serializable
data object RemindersRoute

@HiltViewModel
class RemindersViewModel @Inject constructor(
    private val repository: ReminderRepository,
) : ViewModel() {
    val reminders: StateFlow<List<Reminder>> =
        repository.reminders.map { list -> list.filter { it.type != ReminderType.PLAN } }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _exactAllowed = MutableStateFlow(repository.exactAlarmsAllowed)
    val exactAllowed: StateFlow<Boolean> = _exactAllowed.asStateFlow()

    /** Re-check after the user returns from system settings, and re-set alarms with the new precision. */
    fun refreshPermissions() {
        val allowed = repository.exactAlarmsAllowed
        if (allowed != _exactAllowed.value) {
            _exactAllowed.value = allowed
            viewModelScope.launch { repository.rescheduleAll() }
        }
    }

    fun add(type: ReminderType) = viewModelScope.launch {
        val (hour, days) = when (type) {
            ReminderType.WIRD -> 20 to ReminderSchedule.EVERY_DAY
            ReminderType.KAHF -> 9 to setOf(DayOfWeek.FRIDAY)
            ReminderType.REVIEW -> 18 to ReminderSchedule.EVERY_DAY
            // Plan reminders are set from the plan itself and are not listed here.
            ReminderType.PLAN -> 18 to ReminderSchedule.EVERY_DAY
        }
        repository.save(Reminder(0, type, hour, 0, days, enabled = true))
    }

    fun setEnabled(id: Long, enabled: Boolean) = viewModelScope.launch { repository.setEnabled(id, enabled) }
    fun setTime(reminder: Reminder, hour: Int, minute: Int) = viewModelScope.launch { repository.save(reminder.copy(hour = hour, minute = minute)) }
    fun delete(id: Long) = viewModelScope.launch { repository.delete(id) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RemindersScreen(onBack: () -> Unit, viewModel: RemindersViewModel = hiltViewModel()) {
    val reminders by viewModel.reminders.collectAsStateWithLifecycle()
    val exactAllowed by viewModel.exactAllowed.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var editing by remember { mutableStateOf<Reminder?>(null) }
    var notificationsDenied by remember { mutableStateOf(false) }

    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        notificationsDenied = !granted
    }
    // A reminder is useless without the notification permission: ask the first time one is added.
    val ensureNotifications = {
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.refreshPermissions()
                if (Build.VERSION.SDK_INT >= 33) {
                    notificationsDenied = reminders.isNotEmpty() &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.reminders_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("reminders"), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (notificationsDenied) {
                item(key = "notif") {
                    Notice(stringResource(R.string.reminders_notifications_off), stringResource(R.string.reminders_open_settings)) {
                        context.startActivity(
                            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName),
                        )
                    }
                }
            }
            if (!exactAllowed && reminders.isNotEmpty()) {
                item(key = "exact") {
                    Notice(stringResource(R.string.reminders_inexact), stringResource(R.string.reminders_allow_exact)) {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            context.startActivity(
                                Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}")),
                            )
                        }
                    }
                }
            }
            items(reminders, key = { it.id }) { reminder ->
                Column(Modifier.testTag("reminder_${reminder.type.name}")) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 76.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            Modifier.weight(1f).clickable(role = Role.Button, onClickLabel = stringResource(R.string.reminders_change_time)) { editing = reminder },
                        ) {
                            Text(formatTime(reminder.hour, reminder.minute), style = MaterialTheme.typography.headlineSmall, modifier = Modifier.testTag("reminder_time_${reminder.type.name}"))
                            Text(stringResource(reminder.type.labelRes()), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(
                            checked = reminder.enabled,
                            onCheckedChange = { on ->
                                if (on) ensureNotifications()
                                viewModel.setEnabled(reminder.id, on)
                            },
                            modifier = Modifier.testTag("reminder_switch_${reminder.type.name}"),
                        )
                        IconButton(onClick = { viewModel.delete(reminder.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, stringResource(DesignR.string.common_delete))
                        }
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
            item(key = "add") {
                Column(Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 16.dp)) {
                    Text(stringResource(R.string.reminders_add), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                    // The kinds do not all fit on a narrow screen: the row scrolls rather than squeezing the last one.
                    Row(
                        Modifier.padding(top = 8.dp).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        // A plan's reminders are set on the plan's own screen, not added bare from here.
                        ReminderType.entries.filter { it != ReminderType.PLAN }.forEach { type ->
                            AssistChip(
                                onClick = {
                                    ensureNotifications()
                                    viewModel.add(type)
                                },
                                label = { Text(stringResource(type.shortLabelRes()), maxLines = 1, softWrap = false) },
                                modifier = Modifier.testTag("add_${type.name}"),
                            )
                        }
                    }
                    Text(
                        stringResource(R.string.reminders_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 12.dp),
                    )
                }
            }
        }
    }

    editing?.let { reminder ->
        val picker = rememberTimePickerState(initialHour = reminder.hour, initialMinute = reminder.minute)
        AlertDialog(
            onDismissRequest = { editing = null },
            title = { Text(stringResource(reminder.type.labelRes())) },
            text = { TimePicker(state = picker) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.setTime(reminder, picker.hour, picker.minute)
                    editing = null
                }) { Text(stringResource(DesignR.string.common_save)) }
            },
            dismissButton = { TextButton(onClick = { editing = null }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun Notice(text: String, action: String, onAction: () -> Unit) {
    AppCard(
        Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
    ) {
        Column(Modifier.padding(AppTheme.spacing.lg)) {
            Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
            TextButton(onClick = onAction, contentPadding = PaddingValues(0.dp)) { Text(action) }
        }
    }
}

@Composable
private fun formatTime(hour: Int, minute: Int): String {
    val locale = numberLocale(currentLocale())
    return remember(hour, minute, locale) {
        LocalTime.of(hour, minute).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }
}

private fun ReminderType.labelRes(): Int = when (this) {
    ReminderType.WIRD -> R.string.reminders_wird
    ReminderType.KAHF -> R.string.reminders_kahf
    ReminderType.REVIEW -> R.string.reminders_review
    // Plan reminders are set from the plan itself and are not listed here.
    ReminderType.PLAN -> R.string.reminders_review
}

private fun ReminderType.shortLabelRes(): Int = when (this) {
    ReminderType.WIRD -> R.string.reminders_wird_short
    ReminderType.KAHF -> R.string.reminders_kahf_short
    ReminderType.REVIEW -> R.string.reminders_review_short
    // Plan reminders are set from the plan itself and are not listed here.
    ReminderType.PLAN -> R.string.reminders_review_short
}
