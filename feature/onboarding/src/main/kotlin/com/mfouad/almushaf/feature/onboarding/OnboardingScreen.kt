package com.mfouad.almushaf.feature.onboarding

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Circle
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.MushafId
import com.mfouad.almushaf.core.designsystem.R as DesignR

private const val STEPS = 3

/** First run: language, mushaf, optional reminder. Defaults are sensible, so three taps reach the Quran. */
@Composable
fun OnboardingScreen(
    onDone: () -> Unit,
    viewModel: OnboardingViewModel = hiltViewModel(),
) {
    var step by rememberSaveable { mutableIntStateOf(0) }
    var offline by rememberSaveable { mutableStateOf(false) }
    val sizeMb by viewModel.downloadSizeMb.collectAsStateWithLifecycle()
    // Hour of the daily reminder; 0 = no reminder.
    var reminderHour by rememberSaveable { mutableIntStateOf(0) }
    val askNotifications = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}

    Column(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = AppTheme.spacing.xl)
            .testTag("onboarding"),
    ) {
        Row(Modifier.fillMaxWidth().padding(top = AppTheme.spacing.xl), horizontalArrangement = Arrangement.Center) {
            repeat(STEPS) { i ->
                Box(
                    Modifier
                        .padding(horizontal = 4.dp)
                        .size(width = if (i == step) 24.dp else 8.dp, height = 8.dp)
                        .clip(CircleShape)
                        .background(if (i == step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant),
                )
            }
        }
        AnimatedContent(targetState = step, modifier = Modifier.weight(1f), label = "onboarding") { current ->
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = AppTheme.spacing.xxxl)) {
                if (current == 0) {
                    Title(stringResource(R.string.onboarding_language_title), stringResource(R.string.onboarding_language_body))
                    val arabic = isArabicUi()
                    Choice("العربية", null, arabic, "onboarding_lang_ar") { viewModel.setLanguage(AppLanguage.ARABIC) }
                    Choice("English", null, !arabic, "onboarding_lang_en") { viewModel.setLanguage(AppLanguage.ENGLISH) }
                } else if (current == 2) {
                    Title(stringResource(R.string.onboarding_reminder_title), stringResource(R.string.onboarding_reminder_body))
                    listOf(
                        0 to R.string.onboarding_reminder_none,
                        6 to R.string.onboarding_reminder_morning,
                        20 to R.string.onboarding_reminder_evening,
                        22 to R.string.onboarding_reminder_night,
                    ).forEach { (hour, label) ->
                        Choice(stringResource(label), null, reminderHour == hour, "onboarding_reminder_$hour") {
                            reminderHour = hour
                            if (hour != 0 && Build.VERSION.SDK_INT >= 33) askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                    }
                } else {
                    Title(stringResource(R.string.onboarding_mushaf_title), stringResource(R.string.onboarding_mushaf_body))
                    Choice(
                        stringResource(R.string.onboarding_mushaf_madinah_hafs),
                        stringResource(R.string.onboarding_mushaf_madinah_hafs_detail),
                        true, "onboarding_mushaf_hafs",
                    ) {}
                    Spacer(Modifier.height(AppTheme.spacing.lg))
                    Row(
                        Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.large)
                            .clickable(role = Role.Switch) { offline = !offline }
                            .padding(vertical = 12.dp, horizontal = 4.dp)
                            .testTag("onboarding_offline"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(stringResource(R.string.onboarding_offline_title), style = MaterialTheme.typography.titleMedium)
                            Text(
                                stringResource(R.string.onboarding_offline_body, localizedNumber(sizeMb)),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Switch(checked = offline, onCheckedChange = null)
                    }
                }
            }
        }
        Row(Modifier.fillMaxWidth().padding(vertical = AppTheme.spacing.xl), verticalAlignment = Alignment.CenterVertically) {
            if (step > 0) {
                TextButton(onClick = { step-- }) { Text(stringResource(DesignR.string.common_back)) }
            }
            Spacer(Modifier.weight(1f))
            Button(
                onClick = {
                    if (step < STEPS - 1) {
                        step++
                    } else {
                        viewModel.finish(MushafId.HAFS_MADINAH_1422, offline, reminderHour.takeIf { it > 0 }, onDone)
                    }
                },
                modifier = Modifier.heightIn(min = 52.dp).testTag("onboarding_next"),
            ) {
                Text(stringResource(if (step < STEPS - 1) R.string.onboarding_next else R.string.onboarding_start))
            }
        }
    }
}

@Composable
private fun Title(title: String, body: String) {
    Text(title, style = MaterialTheme.typography.headlineMedium, modifier = Modifier.semantics { heading() })
    Text(
        body,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(top = 8.dp, bottom = AppTheme.spacing.xl),
    )
}

@Composable
private fun Choice(title: String, detail: String?, selected: Boolean, tag: String, onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.large
    Row(
        Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clip(shape)
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, if (selected) MaterialTheme.colorScheme.primary else AppTheme.extra.hairline, shape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.selected = selected }
            .heightIn(min = 64.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (detail != null) {
                Text(detail, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(
            if (selected) Icons.Filled.CheckCircle else Icons.Outlined.Circle,
            null,
            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
        )
    }
}
