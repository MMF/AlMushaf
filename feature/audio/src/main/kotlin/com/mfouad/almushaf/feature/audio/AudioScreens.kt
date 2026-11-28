package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.filled.GraphicEq
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Downloading
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.DownloadState
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.NumberBadge
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
internal fun Reciter.displayName(): String = if (isArabicUi()) nameAr else nameEn

@Composable
internal fun megabytes(bytes: Long): String =
    stringResource(R.string.audio_megabytes, localizedNumber((bytes / 1_000_000L).toInt().coerceAtLeast(if (bytes > 0) 1 else 0)))

@Composable
internal fun duration(ms: Long): String {
    val totalMinutes = (ms / 60_000L).toInt()
    return if (totalMinutes >= 60) {
        stringResource(R.string.audio_hours_minutes, localizedNumber(totalMinutes / 60), localizedNumber(totalMinutes % 60))
    } else {
        stringResource(R.string.audio_minutes, localizedNumber(totalMinutes.coerceAtLeast(1)))
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecitersScreen(
    onOpenReciter: (Int) -> Unit,
    onOpenDownloads: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RecitersViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.audio_title)) },
                actions = {
                    IconButton(onClick = onOpenDownloads, modifier = Modifier.testTag("open_downloads")) {
                        Icon(
                            if (state.pending > 0) Icons.Outlined.Downloading else Icons.Outlined.Download,
                            stringResource(R.string.audio_downloads),
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("reciter_list"), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(state.reciters, key = { it.reciter.id }) { row ->
                Column(
                    Modifier.clickable(role = Role.Button) {
                        viewModel.select(row.reciter.id)
                        onOpenReciter(row.reciter.id)
                    }.testTag("reciter_${row.reciter.id}"),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReciterAvatar(row.reciter, Modifier.padding(end = 14.dp), size = 52.dp)
                        Column(Modifier.weight(1f)) {
                            Text(row.reciter.displayName(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            val details = buildList {
                                add(stringResource(row.reciter.style.labelRes()))
                                add(stringResource(R.string.audio_riwayah_hafs))
                                if (row.downloadedSurahs > 0) {
                                    add(stringResource(R.string.audio_downloaded_count, localizedNumber(row.downloadedSurahs)))
                                }
                            }
                            Text(
                                details.joinToString("  ·  "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                        }
                        if (row.selected) {
                            Icon(Icons.Filled.CheckCircle, stringResource(R.string.audio_default_reciter), tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReciterScreen(
    onBack: () -> Unit,
    viewModel: ReciterViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val juzSurahs by viewModel.juzSurahs.collectAsStateWithLifecycle()
    var menu by remember { mutableStateOf(false) }
    var pickJuz by rememberSaveable { mutableStateOf(false) }
    var confirmDeleteAll by rememberSaveable { mutableStateOf(false) }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(state.reciter?.displayName().orEmpty(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        state.reciter?.let {
                            Text(
                                stringResource(it.style.labelRes()) + "  ·  " +
                                    stringResource(R.string.audio_downloaded_of, localizedNumber(state.downloadedCount), localizedNumber(114)),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                actions = {
                    Box {
                        IconButton(onClick = { menu = true }, modifier = Modifier.testTag("reciter_menu")) {
                            Icon(Icons.Outlined.MoreVert, stringResource(R.string.audio_download_options))
                        }
                        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.audio_download_all, megabytes(state.reciter?.totalSize ?: 0))) },
                                onClick = {
                                    viewModel.downloadAll()
                                    menu = false
                                },
                                modifier = Modifier.testTag("download_all"),
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.audio_download_juz)) },
                                onClick = {
                                    pickJuz = true
                                    menu = false
                                },
                            )
                            if (state.downloadedCount > 0) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.audio_delete_all, megabytes(state.storedBytes))) },
                                    onClick = {
                                        confirmDeleteAll = true
                                        menu = false
                                    },
                                )
                            }
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("reciter_surahs"), contentPadding = PaddingValues(bottom = 24.dp)) {
            items(state.rows, key = { it.surah.number }) { row ->
                val nowPlaying = playback.active && playback.reciter?.id == state.reciter?.id && playback.surah == row.surah.number
                Column(
                    Modifier.clickable(role = Role.Button, onClickLabel = stringResource(R.string.audio_play)) { viewModel.play(row.surah.number) }
                        .testTag("audio_surah_${row.surah.number}"),
                ) {
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        if (nowPlaying) {
                            Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                                Icon(Icons.Filled.GraphicEq, stringResource(R.string.audio_now_playing), tint = MaterialTheme.colorScheme.primary)
                            }
                        } else {
                            NumberBadge(localizedNumber(row.surah.number))
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                            Text(row.surah.displayName(), style = MaterialTheme.typography.titleMedium, maxLines = 1)
                            val size = if (row.sizeBytes > 0) "  ·  " + megabytes(row.sizeBytes) else ""
                            Text(
                                duration(row.durationMs) + size,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            val d = row.download
                            if (d != null && d.state == DownloadState.DOWNLOADING) {
                                LinearProgressIndicator(
                                    progress = { d.fraction },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp).clip(CircleShape),
                                    drawStopIndicator = {},
                                    gapSize = 0.dp,
                                )
                            }
                        }
                        DownloadButton(row, onDownload = { viewModel.download(row.surah.number) }, onDelete = { viewModel.delete(row.surah.number) })
                    }
                    Hairline(Modifier.padding(start = 74.dp))
                }
            }
        }
    }

    if (pickJuz) {
        AlertDialog(
            onDismissRequest = { pickJuz = false },
            title = { Text(stringResource(R.string.audio_download_juz)) },
            text = {
                LazyColumn(Modifier.heightIn(max = 360.dp)) {
                    items(juzSurahs.indices.toList()) { i ->
                        Text(
                            stringResource(DesignR.string.common_juz, localizedNumber(i + 1)),
                            style = MaterialTheme.typography.bodyLarge,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable(role = Role.Button) {
                                    viewModel.downloadJuz(i + 1)
                                    pickJuz = false
                                }
                                .padding(vertical = 14.dp)
                                .testTag("download_juz_${i + 1}"),
                        )
                    }
                }
            },
            confirmButton = {},
            dismissButton = { TextButton(onClick = { pickJuz = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
    if (confirmDeleteAll) {
        AlertDialog(
            onDismissRequest = { confirmDeleteAll = false },
            title = { Text(stringResource(R.string.audio_delete_confirm_title)) },
            text = { Text(stringResource(R.string.audio_delete_confirm_body, state.reciter?.displayName().orEmpty())) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.deleteAll()
                    confirmDeleteAll = false
                }) { Text(stringResource(DesignR.string.common_delete)) }
            },
            dismissButton = { TextButton(onClick = { confirmDeleteAll = false }) { Text(stringResource(DesignR.string.common_cancel)) } },
        )
    }
}

@Composable
private fun DownloadButton(row: SurahAudioRow, onDownload: () -> Unit, onDelete: () -> Unit) {
    val tag = Modifier.testTag("download_${row.surah.number}")
    when (row.download?.state) {
        null -> IconButton(onClick = onDownload, modifier = tag) {
            Icon(Icons.Outlined.Download, stringResource(R.string.audio_download), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        DownloadState.DONE -> IconButton(onClick = onDelete, modifier = tag) {
            Icon(Icons.Filled.DownloadDone, stringResource(R.string.audio_delete_download), tint = MaterialTheme.colorScheme.primary)
        }
        DownloadState.FAILED -> IconButton(onClick = onDownload, modifier = tag) {
            Icon(Icons.Outlined.ErrorOutline, stringResource(R.string.audio_retry), tint = MaterialTheme.colorScheme.error)
        }
        DownloadState.DOWNLOADING -> IconButton(onClick = onDelete, modifier = tag) {
            CircularProgressIndicator(progress = { row.download.fraction }, modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
        }
        DownloadState.QUEUED, DownloadState.PAUSED -> IconButton(onClick = onDelete, modifier = tag) {
            Icon(Icons.Outlined.Downloading, stringResource(R.string.audio_cancel_download), tint = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DownloadsScreen(
    onBack: () -> Unit,
    viewModel: DownloadsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.audio_downloads)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("downloads"), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (state.queue.isEmpty() && state.storage.isEmpty()) {
                item {
                    Text(
                        stringResource(R.string.audio_downloads_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(AppTheme.spacing.gutter),
                    )
                }
            }
            if (state.queue.isNotEmpty()) {
                item(key = "queue_header") {
                    Row(
                        Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            stringResource(R.string.audio_queue, localizedNumber(state.queue.size)),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.weight(1f).semantics { heading() },
                        )
                        OutlinedButton(onClick = { if (state.paused) viewModel.resume() else viewModel.pause() }, modifier = Modifier.testTag("queue_pause")) {
                            Text(stringResource(if (state.paused) R.string.audio_resume else R.string.audio_pause_downloads))
                        }
                        TextButton(onClick = viewModel::cancelPending) { Text(stringResource(R.string.audio_cancel_all)) }
                    }
                }
                items(state.queue, key = { "q${it.download.reciterId}/${it.download.surah}" }) { row ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.surah.displayName(), style = MaterialTheme.typography.titleSmall)
                            Text(
                                row.reciter.displayName() + "  ·  " + stringResource(row.download.state.labelRes()),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                            )
                            if (row.download.state == DownloadState.DOWNLOADING || row.download.bytesDownloaded > 0) {
                                LinearProgressIndicator(
                                    progress = { row.download.fraction },
                                    modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp).clip(CircleShape),
                                    drawStopIndicator = {},
                                    gapSize = 0.dp,
                                )
                            }
                        }
                        IconButton(onClick = { viewModel.cancel(row) }) {
                            Icon(Icons.Outlined.Close, stringResource(R.string.audio_cancel_download))
                        }
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
            if (state.storage.isNotEmpty()) {
                item(key = "storage_header") {
                    Text(
                        stringResource(R.string.audio_storage, megabytes(state.totalBytes)),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 20.dp, bottom = 4.dp)
                            .semantics { heading() },
                    )
                }
                items(state.storage, key = { "s${it.reciter.id}" }) { row ->
                    Row(
                        Modifier.fillMaxWidth().heightIn(min = 64.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(row.reciter.displayName(), style = MaterialTheme.typography.titleSmall)
                            Text(
                                stringResource(R.string.audio_downloaded_count, localizedNumber(row.surahs)) + "  ·  " + megabytes(row.bytes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(onClick = { viewModel.deleteReciter(row.reciter.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, stringResource(DesignR.string.common_delete))
                        }
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
        }
    }
}

private fun DownloadState.labelRes(): Int = when (this) {
    DownloadState.QUEUED -> R.string.audio_state_queued
    DownloadState.DOWNLOADING -> R.string.audio_state_downloading
    DownloadState.PAUSED -> R.string.audio_state_paused
    DownloadState.DONE -> R.string.audio_state_done
    DownloadState.FAILED -> R.string.audio_state_failed
}
