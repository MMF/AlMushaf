package com.mfouad.almushaf.feature.settings

import android.content.Intent
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppFilterChip
import android.net.Uri
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import com.mfouad.almushaf.core.audio.RecitationStyle
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.model.MushafId
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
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
import androidx.compose.foundation.layout.Box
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
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.size
import com.mfouad.almushaf.core.designsystem.AppCard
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
import com.mfouad.almushaf.core.model.PageTurnStyle
import com.mfouad.almushaf.core.model.ThemeMode
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    /** Draws a reciter's photograph in the reciter picker; supplied by the app. */
    reciterAvatar: @Composable (com.mfouad.almushaf.core.audio.Reciter) -> Unit = {},
    /** Car settings (the Bluetooth device that opens car mode), supplied by the app. */
    carSettings: @Composable () -> Unit = {},
    onOpenAbout: () -> Unit,
    onOpenPrivacy: () -> Unit = {},
    onOpenTour: () -> Unit = {},
    onOpenLibrary: () -> Unit,
    onOpenReminders: () -> Unit,
    onOpenTajweed: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SettingsViewModel = hiltViewModel(),
) {
    val prefs by viewModel.preferences.collectAsStateWithLifecycle()
    val offline by viewModel.offline.collectAsStateWithLifecycle()
    var confirmDelete by rememberSaveable { mutableStateOf(false) }
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    // Which default is being chosen: 1 mushaf, 2 reciter, 3 tafsir, 4 translation; 0 = none.
    var picker by rememberSaveable { mutableStateOf(0) }
    // Which end of the night period is being set: 1 start, 2 end; 0 = none.
    var timeFor by rememberSaveable { mutableStateOf(0) }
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
    // Where a backup goes to or comes from is asked first: 1 saving, 2 restoring; 0 = not asking.
    var backupChoice by rememberSaveable { mutableStateOf(0) }
    val noDrive = stringResource(R.string.settings_backup_no_drive)
    val pickFromDrive = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        result.data?.data?.let { pendingRestore = it }
    }
    // Google Drive is reached through its own app, which uploads under the account signed in
    // there: this app has no account, no sign-in and no access to the Drive beyond the one file.
    fun backUpToDrive() {
        scope.launch {
            val sent = runCatching {
                val text = viewModel.exportBackup()
                val file = withContext(Dispatchers.IO) {
                    java.io.File(context.cacheDir, "shared").apply { mkdirs() }.resolve(BACKUP_FILE).also { it.writeText(text) }
                }
                val uri = androidx.core.content.FileProvider.getUriForFile(context, "${context.packageName}.files", file)
                context.startActivity(
                    Intent(Intent.ACTION_SEND).setType("application/json").putExtra(Intent.EXTRA_STREAM, uri)
                        .setPackage(DRIVE_APP).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
                )
            }
            // The Drive app is not on this device: the system's own chooser, which lists every place a file can go.
            if (sent.exceptionOrNull() is android.content.ActivityNotFoundException) {
                Toast.makeText(context, noDrive, Toast.LENGTH_LONG).show()
                createBackup.launch(BACKUP_FILE)
            } else if (sent.isFailure) {
                Toast.makeText(context, failed, Toast.LENGTH_SHORT).show()
            }
        }
    }
    fun restoreFromDrive() {
        val pick = Intent(Intent.ACTION_GET_CONTENT).setType("*/*").addCategory(Intent.CATEGORY_OPENABLE).setPackage(DRIVE_APP)
        try {
            pickFromDrive.launch(pick)
        } catch (_: android.content.ActivityNotFoundException) {
            Toast.makeText(context, noDrive, Toast.LENGTH_LONG).show()
            pickBackup.launch(BACKUP_TYPES)
        }
    }

    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            com.mfouad.almushaf.core.designsystem.ScreenHeader(title = stringResource(R.string.settings_title))
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()).padding(bottom = 24.dp).testTag("settings")) {
            val version = remember { runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty() }
            // Who you are talking to: the app's name and version, on its own card in the app's primary colour.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter).padding(top = 4.dp)
                    .clip(MaterialTheme.shapes.large)
                    .background(Brush.verticalGradient(listOf(AppTheme.colors.heroTop, AppTheme.colors.heroBottom)))
                    .padding(20.dp).testTag("settings_header"),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(Modifier.size(52.dp).clip(CircleShape).background(AppTheme.colors.onHero.copy(alpha = 0.15f)), contentAlignment = Alignment.Center) {
                    Icon(com.mfouad.almushaf.core.designsystem.AppIcons.Mushaf, null, tint = AppTheme.colors.heroGold, modifier = Modifier.size(28.dp))
                }
                Column(Modifier.padding(start = 16.dp)) {
                    Text(stringResource(R.string.settings_app_name), style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.onHero)
                    Text(stringResource(R.string.settings_version, version), style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.onHeroSecondary)
                }
            }
            Group(stringResource(R.string.settings_language), AppIcons.Globe) {
                val arabic = isArabicUi()
                ChipRow {
                    AppFilterChip(
                        selected = arabic,
                        onClick = { viewModel.setLanguage(AppLanguage.ARABIC) },
                        label = { Text(stringResource(R.string.settings_language_ar)) },
                        modifier = Modifier.testTag("lang_ar"),
                    )
                    AppFilterChip(
                        selected = !arabic,
                        onClick = { viewModel.setLanguage(AppLanguage.ENGLISH) },
                        label = { Text(stringResource(R.string.settings_language_en)) },
                        modifier = Modifier.testTag("lang_en"),
                    )
                }
            }
            Group(stringResource(R.string.settings_theme), AppIcons.Palette) {
                ChipRow {
                    ThemeMode.entries.forEach { mode ->
                        AppFilterChip(
                            selected = prefs.themeMode == mode,
                            onClick = { viewModel.setTheme(mode) },
                            label = { Text(stringResource(mode.labelRes())) },
                            modifier = Modifier.testTag("theme_${mode.name}"),
                        )
                    }
                }
            }
            Group(stringResource(R.string.settings_night), AppIcons.Sleep) {
                SwitchRow(
                    title = stringResource(R.string.settings_night_schedule),
                    checked = prefs.nightSchedule,
                    onChange = viewModel::setNightSchedule,
                    tag = "night_schedule",
                )
                if (prefs.nightSchedule) {
                    ValueRow(stringResource(R.string.settings_night_from), formatMinutes(prefs.nightStartMinutes), "night_start") { timeFor = 1 }
                    ValueRow(stringResource(R.string.settings_night_until), formatMinutes(prefs.nightEndMinutes), "night_end") { timeFor = 2 }
                }
            }
            Group(stringResource(R.string.settings_defaults), AppIcons.Settings) {
                val arabic = isArabicUi()
                ValueRow(
                    stringResource(R.string.settings_default_mushaf),
                    stringResource(mushafName(prefs.mushaf)),
                    "default_mushaf",
                ) { picker = 1 }
                ValueRow(
                    stringResource(R.string.settings_default_reciter),
                    reciters.firstOrNull { it.id == prefs.reciterId }?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(),
                    "default_reciter",
                ) { picker = 2 }
                ValueRow(
                    stringResource(R.string.settings_default_tafsir),
                    viewModel.tafasir.firstOrNull { it.id == prefs.tafsirId }?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(),
                    "default_tafsir",
                ) { picker = 3 }
                ValueRow(
                    stringResource(R.string.settings_default_translation),
                    viewModel.translations.firstOrNull { it.id == prefs.translationId }?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(),
                    "default_translation",
                ) { picker = 4 }
            }
            Group(stringResource(R.string.settings_page_background), AppIcons.Highlight) {
                ChipRow {
                    PageBackground.entries.forEach { bg ->
                        AppFilterChip(
                            selected = prefs.pageBackground == bg,
                            onClick = { viewModel.setPageBackground(bg) },
                            label = { Text(stringResource(bg.labelRes())) },
                            modifier = Modifier.testTag("page_bg_${bg.name}"),
                        )
                    }
                }
            }
            Group(stringResource(R.string.settings_page_turn), AppIcons.Mushaf) {
                ChipRow {
                    PageTurnStyle.entries.forEach { style ->
                        AppFilterChip(
                            selected = prefs.pageTurnStyle == style,
                            onClick = { viewModel.setPageTurnStyle(style) },
                            label = {
                                Text(
                                    stringResource(
                                        when (style) {
                                            PageTurnStyle.CURL -> R.string.settings_page_turn_curl
                                            PageTurnStyle.SLIDE -> R.string.settings_page_turn_slide
                                            PageTurnStyle.NONE -> R.string.settings_page_turn_none
                                        },
                                    ),
                                )
                            },
                            modifier = Modifier.testTag("page_turn_${style.name}"),
                        )
                    }
                }
            }
            Group(stringResource(R.string.settings_reading), AppIcons.PageView) {
                SwitchRow(
                    title = stringResource(R.string.settings_keep_screen_on),
                    checked = prefs.keepScreenOn,
                    onChange = viewModel::setKeepScreenOn,
                    tag = "keep_screen_on",
                )
                SwitchRow(
                    title = stringResource(R.string.settings_tajweed_colors),
                    checked = prefs.tajweedColors,
                    onChange = viewModel::setTajweedColors,
                    tag = "settings_tajweed_colors",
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
            Group(stringResource(R.string.settings_offline), AppIcons.Download) {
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
            Group(stringResource(R.string.settings_car), AppIcons.Car) { carSettings() }
            Group(stringResource(R.string.settings_library), AppIcons.Library) {
                LinkRow(stringResource(R.string.settings_library_manage), tag = "settings_library", onClick = onOpenLibrary)
            }
            Group(stringResource(R.string.settings_learn), AppIcons.Lessons) {
                LinkRow(stringResource(R.string.settings_tajweed), tag = "settings_tajweed", onClick = onOpenTajweed)
            }
            Group(stringResource(R.string.settings_reminders), AppIcons.Bell) {
                LinkRow(stringResource(R.string.settings_reminders_manage), tag = "settings_reminders", onClick = onOpenReminders)
            }
            Group(stringResource(R.string.settings_backup), AppIcons.Backup) {
                Text(
                    stringResource(R.string.settings_backup_hint),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp),
                )
                Row(Modifier.padding(horizontal = AppTheme.spacing.gutter), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(onClick = { backupChoice = 1 }, modifier = Modifier.testTag("backup_export")) {
                        Text(stringResource(R.string.settings_backup_export))
                    }
                    OutlinedButton(onClick = { backupChoice = 2 }, modifier = Modifier.testTag("backup_restore")) {
                        Text(stringResource(R.string.settings_backup_restore))
                    }
                }
            }
            Group(stringResource(R.string.settings_more), AppIcons.MoreHorizontal) {
                LinkRow(stringResource(R.string.settings_clear_history)) { viewModel.clearHistory() }
            }
            Group(stringResource(R.string.settings_about_group), AppIcons.Info) {
                // The welcome journey again, for whoever skipped it or wants a reminder of what is here.
                LinkRow(stringResource(R.string.settings_tour), tag = "settings_tour", onClick = onOpenTour)
                LinkRow(stringResource(R.string.settings_privacy), tag = "settings_privacy", onClick = onOpenPrivacy)
                RowDivider()
                LinkRow(stringResource(R.string.settings_about), tag = "settings_about", onClick = onOpenAbout)
                RowDivider()
                Row(
                    Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(horizontal = AppTheme.spacing.gutter).testTag("settings_version"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.settings_app_version), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    Text(version, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }

    if (picker != 0) {
        val arabic = isArabicUi()
        val options: List<Pair<String, String>> = when (picker) {
            1 -> viewModel.masahif.map { it.id.value to stringResource(mushafName(it.id)) }
            2 -> reciters.map { it.id.toString() to (if (arabic) it.nameAr else it.nameEn) + "  ·  " + stringResource(styleName(it.style)) }
            3 -> viewModel.tafasir.map { it.id to if (arabic) it.nameAr else it.nameEn }
            else -> viewModel.translations.map { it.id to if (arabic) it.nameAr else it.nameEn }
        }
        val current = when (picker) {
            1 -> prefs.mushaf.value
            2 -> prefs.reciterId.toString()
            3 -> prefs.tafsirId
            else -> prefs.translationId
        }
        AlertDialog(
            onDismissRequest = { picker = 0 },
            title = {
                Text(
                    stringResource(
                        when (picker) {
                            1 -> R.string.settings_default_mushaf
                            2 -> R.string.settings_default_reciter
                            3 -> R.string.settings_default_tafsir
                            else -> R.string.settings_default_translation
                        },
                    ),
                )
            },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()).testTag("default_picker")) {
                    options.forEach { (id, label) ->
                        Row(
                            Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.RadioButton) {
                                    when (picker) {
                                        1 -> viewModel.setMushaf(MushafId(id))
                                        2 -> viewModel.setReciter(id.toInt())
                                        3 -> viewModel.setTafsir(id)
                                        else -> viewModel.setTranslation(id)
                                    }
                                    picker = 0
                                }
                                .heightIn(min = 52.dp)
                                .testTag("pick_$id"),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            RadioButton(selected = id == current, onClick = null)
                            if (picker == 2) {
                                reciters.firstOrNull { it.id.toString() == id }?.let { r ->
                                    Box(Modifier.padding(start = 10.dp)) { reciterAvatar(r) }
                                }
                            }
                            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(start = 12.dp))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { picker = 0 }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
    if (timeFor != 0) {
        val initial = if (timeFor == 1) prefs.nightStartMinutes else prefs.nightEndMinutes
        val state = rememberTimePickerState(initialHour = initial / 60, initialMinute = initial % 60)
        AlertDialog(
            onDismissRequest = { timeFor = 0 },
            title = { Text(stringResource(if (timeFor == 1) R.string.settings_night_from else R.string.settings_night_until)) },
            text = { TimePicker(state = state) },
            confirmButton = {
                TextButton(onClick = {
                    val minutes = state.hour * 60 + state.minute
                    if (timeFor == 1) viewModel.setNightStart(minutes) else viewModel.setNightEnd(minutes)
                    timeFor = 0
                }) { Text(stringResource(DesignR.string.common_save)) }
            },
            dismissButton = { TextButton(onClick = { timeFor = 0 }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }

    if (backupChoice != 0) {
        val saving = backupChoice == 1
        AlertDialog(
            onDismissRequest = { backupChoice = 0 },
            title = { Text(stringResource(if (saving) R.string.settings_backup_where_to else R.string.settings_backup_where_from)) },
            text = {
                Column {
                    BackupPlace(stringResource(R.string.settings_backup_place_file), stringResource(R.string.settings_backup_place_file_hint), "backup_place_file") {
                        backupChoice = 0
                        if (saving) createBackup.launch(BACKUP_FILE) else pickBackup.launch(BACKUP_TYPES)
                    }
                    BackupPlace(stringResource(R.string.settings_backup_place_drive), stringResource(R.string.settings_backup_place_drive_hint), "backup_place_drive") {
                        backupChoice = 0
                        if (saving) backUpToDrive() else restoreFromDrive()
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { backupChoice = 0 }, modifier = Modifier.testTag("backup_place_cancel")) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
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

/** A titled card: an icon and a heading above, the settings of that topic inside. */
@Composable
private fun Group(title: String, icon: ImageVector, content: @Composable () -> Unit) {
    Column(Modifier.padding(top = AppTheme.spacing.lg)) {
        Row(
            Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(start = 10.dp).semantics { heading() },
            )
        }
        AppCard(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter)) {
            // Rows keep their own gutters; the card supplies the top and bottom room.
            Column(Modifier.padding(vertical = 8.dp)) { content() }
        }
    }
}

@Composable
private fun RowDivider() = Hairline(Modifier.padding(horizontal = AppTheme.spacing.gutter))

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

/** A setting shown as its name with the current choice beneath; tapping opens the choices. */
@Composable
private fun ValueRow(title: String, value: String, tag: String, onClick: () -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .heightIn(min = 60.dp)
            .padding(horizontal = AppTheme.spacing.gutter, vertical = 6.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.primary)
        }
        Icon(AppIcons.ChevronForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
private fun formatMinutes(minutes: Int): String {
    val locale = numberLocale(currentLocale())
    return remember(minutes, locale) {
        LocalTime.of(minutes / 60, minutes % 60).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }
}

private fun mushafName(id: MushafId): Int = when (id) {
    else -> R.string.settings_mushaf_madinah_hafs
}

private fun styleName(style: RecitationStyle): Int = when (style) {
    RecitationStyle.MURATTAL -> R.string.settings_style_murattal
    RecitationStyle.MUJAWWAD -> R.string.settings_style_mujawwad
    RecitationStyle.MUALLIM -> R.string.settings_style_muallim
    RecitationStyle.KIDS_REPEAT -> R.string.settings_style_kids
    RecitationStyle.OTHER -> R.string.settings_style_murattal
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
        Icon(AppIcons.ChevronForward, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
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

private const val BACKUP_FILE = "almushaf-backup.json"
private val BACKUP_TYPES = arrayOf("application/json", "text/plain", "*/*")

/** The Google Drive app: it takes a file to upload, and offers its files for picking. */
private const val DRIVE_APP = "com.google.android.apps.docs"

/** One place a backup can go to or come from. */
@Composable
private fun BackupPlace(title: String, hint: String, tag: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onClick)
            .padding(vertical = 12.dp).testTag(tag),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
