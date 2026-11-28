package com.mfouad.almushaf.feature.settings

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalContext
import com.mfouad.almushaf.core.data.RestoreResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AppLanguage
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onOpenAbout: () -> Unit,
    onOpenLibrary: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenTajweed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val offline by viewModel.offline.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val saved = stringResource(R.string.settings_backup_saved)
    val failed = stringResource(R.string.settings_backup_failed)
    val restored = stringResource(R.string.settings_backup_restored)
    val notBackup = stringResource(R.string.settings_backup_invalid)
    val tooNew = stringResource(R.string.settings_backup_too_new)
    // Uri of a backup the user picked, awaiting confirmation before it replaces current data.
    var pendingRestore by remember { mutableStateOf<Uri?>(null) }
    val createBackup = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = runCatching {
                    val text = viewModel.exportBackup()
                    withContext(Dispatchers.IO) { context.contentResolver.openOutputStream(uri)?.use { it.write(text.toByteArray()) } }
                }.isSuccess
                Toast.makeText(context, if (ok) saved else failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    val pickBackup = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri -> pendingRestore = uri }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).testTag("settings")) {
            Group(stringResource(R.string.settings_language)) {
                val arabic = isArabicUi()
                ChipRow {
                    FilterChip(
                        selected = arabic,
                        onClick = { viewModel.setLanguage(AppLanguage.ARABIC) },
                        label = { Text(stringResource(R.string.settings_language_ar)) },
                        modifier = Modifier.testTag("lang_ar"),
                    )
                    FilterChip(
                        selected = !arabic,
                        onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.settings_language_en)) },
                        modifier = Modifier.testTag("lang_en"),
                    )
                }
            }
            Group(stringResource(R.string.settings_theme)) {
                ChipRow {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setTheme(mode) },
                            label = { Text(stringResource(mode.labelRes())) },
                            modifier = Modifier.testTag("theme_${mode.name}"),
                        )
                    }
                }
            }
            Group(stringResource(R.string.settings_page_background)) {
                ChipRow {
                    PageBackground.entries.forEach { bg ->
                        FilterChip(
                            selected = prefs.pageBackground == bg,
                            onClick = { viewModel.setPageBackground(bg) },
                            label = { Text(stringResource(bg.labelRes())) },
                            modifier = Modifier.testTag("page_bg_${bg.name}"),
                        )
                    }
                }
            }
            Group(stringResource(R.string.settings_reading)) {
                SwitchRow(
                    title = stringResource(R.string.settings_keep_screen_on),
                    checked = prefs.keepScreenOn,
                    onChange = viewModel::setKeepScreenOn,
                    tag = "keep_screen_on",
                )
                Column(Modifier.padding(horizontal = AppTheme.spacing.gutter)) {
                    Text(stringResource(R.string.settings_list_font_size), style = MaterialTheme.typography.bodyLarge)
                    Slider(
                        value = prefs.listFontScale,
                        onValueChange = viewModel::setListFontScale,
                        valueRange = 0.7f..2f,
                        modifier = Modifier.testTag("settings_font_slider"),
                    )
                }
            }
            Group(stringResource(R.string.settings_offline)) {
                Column(Modifier.padding(horizontal = AppTheme.spacing.gutter)) {
                    Text(
                        stringResource(
                            R.string.settings_offline_status,
                            localizedNumber(offline.download.availablePages),
                            localizedNumber(offline.download.totalPages),
                            localizedNumber((offline.download.downloadedBytes / 1_000_000L).toInt()),
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    LinearProgressIndicator(
                        progress = { offline.download.fraction },
                        modifier = Modifier.fillMaxWidth().padding(vertical = 10.dp).height(4.dp).clip(CircleShape),
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (offline.downloading) {
                            OutlinedButton(onClick = { viewModel.cancelDownload() }) { Text(stringResource(R.string.settings_offline_pause)) }
                        } else if (!offline.download.complete) {
                            OutlinedButton(onClick = { viewModel.startDownload() }, modifier = Modifier.testTag("settings_download")) {
                                Text(stringResource(R.string.settings_offline_download))
                            }
                        }
                        if (offline.download.downloadedBytes > 0) {
                            TextButton(onClick = { confirmDelete = true }) { Text(stringResource(R.string.settings_offline_delete)) }
                        }
                    }
                }
                SwitchRow(
                    title = stringResource(R.string.settings_wifi_only),
                    checked = prefs.downloadOverWifiOnly,
                    onChange = viewModel::setWifiOnly,
                    tag = "wifi_only",
                )
            }
            Group(stringResource(R.string.settings_library)) {
                LinkRow(stringResource(R.string.settings_library_manage), tag = "settings_library", onClick = onOpenLibrary)
            }
            Group(stringResource(R.string.settings_learn)) {
                LinkRow(stringResource(R.string.settings_tajweed), tag = "settings_tajweed", onClick = onOpenTajweed)
            }
            Group(stringResource(R.string.settings_reminders)) {
                LinkRow(stringResource(R.string.settings_reminders_manage), tag = "settings_reminders", onClick = onOpenReminders)
            }
            Group(stringResource(R.string.settings_backup)) {
                Text(
                    stringResource(R.string.settings_backup_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp),
                )
                Row(Modifier.padding(horizontal = AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { createBackup.launch("almushaf-backup.json") }, modifier = Modifier.testTag("backup_export")) {
                        Text(stringResource(R.string.settings_backup_export))
                    }
                    OutlinedButton(onClick = { pickBackup.launch(arrayOf("application/json", "text/plain", "*/*")) }, modifier = Modifier.testTag("backup_restore")) {
                        Text(stringResource(R.string.settings_backup_restore))
                    }
                }
            }
            Group(stringResource(R.string.settings_more)) {
                LinkRow(stringResource(R.string.settings_clear_history)) { viewModel.clearHistory() }
                LinkRow(stringResource(R.string.settings_about), tag = "settings_about", onClick = onOpenAbout)
            }
        }
    }

    pendingRestore?.let { uri ->
        AlertDialog(
            onDismissRequest = { pendingRestore = null },
            title = { Text(stringResource(R.string.settings_backup_restore)) },
            text = { Text(stringResource(R.string.settings_backup_restore_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestore = null
                    scope.launch {
                        val text = runCatching {
                            withContext(Dispatchers.IO) { context.contentResolver.openInputStream(uri)?.use { it.readBytes().decodeToString() } }
                        }.getOrNull()
                        val message = when (text?.let { viewModel.restoreBackup(it) }) {
                            is RestoreResult.Restored -> restored
                            RestoreResult.TooNew -> tooNew
                            else -> notBackup
                        }
                        Toast.makeText(context, message, Toast.LENGTH_LONG).show()
                    }
                }) { Text(stringResource(R.string.settings_backup_restore)) }
            },
            dismissButton = { TextButton(onClick = { pendingRestore = null }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }

    if (confirmDelete) {
        AlertDialog(
            onDismissRequest = { confirmDelete = false },
            title = { Text(stringResource(R.string.settings_offline_delete)) },
            text = { Text(stringResource(R.string.settings_offline_delete_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteDownloads()
                    confirmDelete = false
                }) { Text(stringResource(DesignR.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDelete = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun Group(title: String, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = AppTheme.spacing.lg)) {
        Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp).semantics { heading() },
        )
        content()
        Hairline(Modifier.padding(top = AppTheme.spacing.lg))
    }
}

@Composable
private fun ChipRow(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun SwitchRow(title: String, checked: Boolean, onChange: (Boolean) -> Unit, tag: String) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .heightIn(min = 56.dp)
            .padding(horizontal = AppTheme.spacing.gutter)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
private fun LinkRow(title: String, tag: String = "", onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 56.dp)
            .padding(horizontal = AppTheme.spacing.gutter)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

internal fun ThemeMode.labelRes(): Int = when (this) {
    ThemeMode.SYSTEM -> R.string.settings_theme_system
    ThemeMode.LIGHT -> R.string.settings_theme_light
    ThemeMode.SEPIA -> R.string.settings_theme_sepia
    ThemeMode.DARK -> R.string.settings_theme_dark
}

internal fun PageBackground.labelRes(): Int = when (this) {
    PageBackground.SYSTEM -> R.string.settings_bg_system
    PageBackground.WHITE -> R.string.settings_bg_white
    PageBackground.CREAM -> R.string.settings_bg_cream
    PageBackground.SEPIA -> R.string.settings_bg_sepia
    PageBackground.GREEN -> R.string.settings_bg_green
    PageBackground.DARK -> R.string.settings_bg_dark
    PageBackground.BLACK -> R.string.settings_bg_black
}
