package com.mfouad.almushaf.feature.audio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.LocalAnimatedVisibilityScope
import com.mfouad.almushaf.core.designsystem.Medallion
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.PlayPauseIcon
import com.mfouad.almushaf.core.designsystem.SharedKeys
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.sharedSurface
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Height the mini player occupies, for screens that need to leave room for it. */
val MiniPlayerHeight = 76.dp

private val MiniShape = RoundedCornerShape(20.dp)

/**
 * A floating bar shown wherever recitation is active: what is playing, play/pause and ayah
 * skips. Tapping it opens the full player, which grows out of it. Renders nothing when no
 * recitation is loaded.
 */
@Composable
fun MiniPlayer(
    modifier: Modifier = Modifier,
    viewModel: PlayerViewModel = hiltViewModel(),
) {
    val state by viewModel.playback.collectAsStateWithLifecycle()
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val expanded = LocalPlayerExpanded.current
    if (!state.active) return

    val surah = surahs.getOrNull(state.surah - 1)
    val arabic = isArabicUi()
    val colors = AppTheme.colors
    // The bar keeps its place while the full player is open, so nothing under it moves.
    Box(
        modifier.fillMaxWidth().height(MiniPlayerHeight).padding(horizontal = 12.dp, vertical = 6.dp),
        contentAlignment = Alignment.Center,
    ) {
        // On a tablet the bar keeps to a comfortable width in the middle instead of spanning the screen.
        AnimatedVisibility(
            visible = expanded?.value != true,
            modifier = Modifier.widthIn(max = 640.dp),
            enter = fadeIn(Motion.fade()),
            exit = fadeOut(Motion.fade()),
        ) {
            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                Surface(
                    color = colors.surface,
                    shape = MiniShape,
                    modifier = Modifier
                        .fillMaxSize()
                        .sharedSurface(SharedKeys.PLAYER, cornerRadius = 20.dp)
                        .shadow(6.dp, MiniShape, ambientColor = colors.primaryDark.copy(alpha = 0.35f), spotColor = colors.primaryDark.copy(alpha = 0.35f))
                        .border(1.dp, colors.divider, MiniShape)
                        .testTag("mini_player"),
                ) {
                    BoxWithConstraints {
                        // On a narrow phone the words need the room more than the mark does.
                        val showMark = maxWidth >= 360.dp
                        Row(
                            Modifier
                                .fillMaxSize()
                                .clickable(role = Role.Button, onClickLabel = stringResource(R.string.audio_open_player)) { expanded?.value = true }
                                .padding(start = 12.dp, end = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (showMark) Medallion(Modifier.padding(end = 10.dp).size(38.dp).clearAndSetSemantics {})
                            Column(Modifier.weight(1f)) {
                                Text(
                                    text = if (surah != null && state.ayah > 0) {
                                        stringResource(DesignR.string.common_surah_ayah, surah.displayName(), localizedNumber(state.ayah))
                                    } else {
                                        surah?.displayName().orEmpty()
                                    },
                                    style = MaterialTheme.typography.titleSmall,
                                    color = colors.text,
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
                                    color = if (state.error) MaterialTheme.colorScheme.error else colors.textSecondary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            // Transport stays in playback order regardless of UI direction: previous on the right in Arabic.
                            IconButton(onClick = viewModel::previous, modifier = Modifier.size(48.dp).testTag("mini_previous")) {
                                Icon(if (arabic) AppIcons.SkipNext else AppIcons.SkipPrevious, stringResource(R.string.audio_previous_ayah), tint = colors.text)
                            }
                            val playLabel = stringResource(if (state.playing) R.string.audio_pause else R.string.audio_play)
                            IconButton(
                                onClick = viewModel::togglePlayPause,
                                modifier = Modifier.size(48.dp).semantics { contentDescription = playLabel }.testTag("mini_play_pause"),
                            ) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(colors.primarySoft), contentAlignment = Alignment.Center) {
                                    if ((state.buffering || state.preparing) && !state.playing) {
                                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                                    } else {
                                        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                                            PlayPauseIcon(playing = state.playing, tint = colors.primary, size = 24.dp)
                                        }
                                    }
                                }
                            }
                            IconButton(onClick = viewModel::next, modifier = Modifier.size(48.dp).testTag("mini_next")) {
                                Icon(if (arabic) AppIcons.SkipPrevious else AppIcons.SkipNext, stringResource(R.string.audio_next_ayah), tint = colors.text)
                            }
                            IconButton(onClick = viewModel::stop, modifier = Modifier.size(48.dp).testTag("mini_stop")) {
                                Icon(AppIcons.Close, stringResource(R.string.audio_stop), tint = colors.textSecondary)
                            }
                        }
                        if (state.durationMs > 0) {
                            // Progress through the surah, right to left like the text it follows.
                            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                                Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(2.dp)) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth((state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .background(colors.gold),
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
