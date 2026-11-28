package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Height the mini player occupies, for screens that need to leave room for it. */
val MiniPlayerHeight = 64.dp

/**
 * A slim bar shown wherever recitation is active: what is playing, play/pause and ayah skips.
 * Tapping it opens the full controls. Renders nothing when no recitation is loaded.
 */
@Composable
fun MiniPlayer(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.playback.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    var showSheet by rememberSaveable { mutableStateOf(false) }
    if (!state.active) return

    val surah = surahs.getOrNull(state.surah - 1)
    val arabic = isArabicUi()
    Surface(color = MaterialTheme.colorScheme.surfaceContainerHigh, modifier = modifier.testTag("mini_player")) {
        Column {
            Hairline()
            if (state.durationMs > 0) {
                // Progress through the surah, right to left like the text it follows.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    LinearProgressIndicator(
                        progress = { (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(2.dp),
                        color = AppTheme.extra.gold,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                        drawStopIndicator = {},
                        gapSize = 0.dp,
                    )
                }
            }
            Row(
                Modifier
                    .fillMaxWidth()
                    .height(MiniPlayerHeight - 3.dp)
                    .clickable(role = Role.Button, onClickLabel = stringResource(R.string.audio_open_player)) { showSheet = true }
                    .padding(start = 16.dp, end = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (surah != null && state.ayah > 0) {
                            stringResource(DesignR.string.common_surah_ayah, surah.displayName(), localizedNumber(state.ayah))
                        } else {
                            surah?.displayName().orEmpty()
                        },
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = when {
                            state.error -> stringResource(R.string.audio_error)
                            state.preparing -> stringResource(R.string.audio_preparing, localizedNumber((state.prepareProgress * 100).toInt()))
                            state.waitingForRepeat -> stringResource(R.string.audio_your_turn)
                            else -> state.reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty()
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = if (state.error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                // Transport stays in playback order regardless of UI direction: previous on the right in Arabic.
                IconButton(onClick = viewModel::previous, modifier = Modifier.testTag("mini_previous")) {
                    Icon(if (arabic) Icons.Filled.SkipNext else Icons.Filled.SkipPrevious, stringResource(R.string.audio_previous_ayah))
                }
                IconButton(onClick = viewModel::togglePlayPause, modifier = Modifier.testTag("mini_play_pause")) {
                    when {
                        (state.buffering || state.preparing) && !state.playing -> CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                        state.playing -> Icon(Icons.Filled.Pause, stringResource(R.string.audio_pause), Modifier.size(30.dp))
                        else -> Icon(Icons.Filled.PlayArrow, stringResource(R.string.audio_play), Modifier.size(30.dp))
                    }
                }
                IconButton(onClick = viewModel::next, modifier = Modifier.testTag("mini_next")) {
                    Icon(if (arabic) Icons.Filled.SkipPrevious else Icons.Filled.SkipNext, stringResource(R.string.audio_next_ayah))
                }
                IconButton(onClick = viewModel::stop, modifier = Modifier.testTag("mini_stop")) {
                    Icon(Icons.Outlined.Close, stringResource(R.string.audio_stop))
                }
            }
        }
    }

    if (showSheet) PlayerSheet(viewModel = viewModel, onDismiss = { showSheet = false })
}
