package com.mfouad.almushaf.feature.tafsir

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
import androidx.compose.material.icons.filled.DownloadDone
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.PackStatus
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.localizedNumber
import kotlinx.serialization.Serializable
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Tafasir and translations: download for offline reading, or delete. */
@Serializable
data object LibraryRoute

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LibraryScreen(onBack: () -> Unit, viewModel: LibraryViewModel = hiltViewModel()) {
    val status by viewModel.status.collectAsStateWithLifecycle()
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.library_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(DesignR.string.common_back)) }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
            )
        },
    ) { padding ->
        LazyColumn(Modifier.fillMaxSize().padding(padding).testTag("library"), contentPadding = PaddingValues(bottom = 24.dp)) {
            item {
                Text(
                    stringResource(R.string.library_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp),
                )
            }
            for (kind in TextKind.entries) {
                item(key = "h$kind") {
                    Text(
                        stringResource(if (kind == TextKind.TAFSIR) R.string.tafsir_kind_tafsir else R.string.tafsir_kind_translation),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier
                            .padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 16.dp, bottom = 4.dp)
                            .semantics { heading() },
                    )
                }
                items(status.filter { it.pack.kind == kind }, key = { it.pack.id }) { s ->
                    PackRow(s, onDownload = { viewModel.download(s.pack.id) }, onCancel = { viewModel.cancel(s.pack.id) }, onDelete = { viewModel.delete(s.pack.id) })
                }
            }
        }
    }
}

@Composable
private fun PackRow(status: PackStatus, onDownload: () -> Unit, onCancel: () -> Unit, onDelete: () -> Unit) {
    Column(Modifier.testTag("library_${status.pack.id}")) {
        Row(
            Modifier.fillMaxWidth().heightIn(min = 68.dp).padding(start = AppTheme.spacing.gutter, end = 4.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(status.pack.displayName(), style = MaterialTheme.typography.titleMedium)
                Text(
                    text = when {
                        status.complete -> stringResource(R.string.library_downloaded, megabytes(status.bytes))
                        status.downloading -> stringResource(R.string.library_downloading, localizedNumber(status.surahsStored), localizedNumber(114))
                        status.surahsStored > 0 -> stringResource(R.string.library_partial, localizedNumber(status.surahsStored), localizedNumber(114))
                        else -> status.pack.authorEn.takeIf { it != status.pack.nameEn } ?: stringResource(R.string.library_online)
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                if (status.downloading) {
                    LinearProgressIndicator(
                        progress = { status.fraction },
                        modifier = Modifier.fillMaxWidth().padding(top = 6.dp).height(3.dp).clip(CircleShape),
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                    )
                }
            }
            when {
                status.downloading -> IconButton(onClick = onCancel) { Icon(Icons.Outlined.Close, stringResource(R.string.library_cancel)) }
                status.complete -> {
                    Icon(Icons.Filled.DownloadDone, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                    IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, stringResource(DesignR.string.common_delete)) }
                }
                else -> {
                    if (status.surahsStored > 0) {
                        IconButton(onClick = onDelete) { Icon(Icons.Outlined.DeleteOutline, stringResource(DesignR.string.common_delete)) }
                    }
                    IconButton(onClick = onDownload, modifier = Modifier.testTag("library_download_${status.pack.id}")) {
                        Icon(Icons.Outlined.Download, stringResource(R.string.library_download))
                    }
                }
            }
        }
        Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
    }
}

@Composable
private fun megabytes(bytes: Long): String {
    val tenths = (bytes / 100_000L).toInt().coerceAtLeast(1)
    return stringResource(R.string.library_megabytes, localizedNumber(tenths / 10), localizedNumber(tenths % 10))
}
