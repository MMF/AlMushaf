package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.material.icons.outlined.DirectionsCar
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.RecitationStyle
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.audio.cast.TvMode
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber

/** Opens car mode; supplied by the app, null where car mode is not offered. */
val LocalOpenCarMode = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/** Full playback controls: reciter, speed, repetition, sleep timer, follow-along. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSheet(viewModel: PlayerViewModel, onDismiss: () -> Unit) {
    val state by viewModel.playback.collectAsStateWithLifecycle()
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    val follow by viewModel.followAudio.collectAsStateWithLifecycle()
    val arabic = isArabicUi()

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(
            Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp).testTag("player_sheet"),
        ) {
            val cast by viewModel.cast.collectAsStateWithLifecycle()
            if (cast.available) {
                Row(Modifier.padding(start = AppTheme.spacing.gutter, end = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(stringResource(R.string.audio_cast_title), style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary)
                        Text(
                            cast.deviceName?.let { stringResource(R.string.audio_cast_connected, it) } ?: stringResource(R.string.audio_cast_hint),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    CastButton(viewModel = viewModel)
                }
                if (cast.connected && cast.customDisplay) {
                    // The phone is the remote for what the TV shows.
                    Chips {
                        TvMode.entries.forEach { mode ->
                            FilterChip(
                                selected = cast.mode == mode,
                                onClick = { viewModel.setTvMode(mode) },
                                label = { Text(stringResource(if (mode == TvMode.AYAH) R.string.audio_cast_mode_ayah else R.string.audio_cast_mode_page)) },
                                modifier = Modifier.testTag("tv_mode_${mode.name}"),
                            )
                        }
                    }
                    SwitchRow(
                        title = stringResource(R.string.audio_cast_translation),
                        subtitle = stringResource(R.string.audio_cast_translation_hint),
                        checked = cast.showTranslation,
                        tag = "tv_translation",
                        onChange = viewModel::setTvTranslation,
                    )
                }
            }
            // For the road: a full-screen player with very large controls.
            LocalOpenCarMode.current?.let { openCarMode ->
                androidx.compose.material3.FilledTonalButton(
                    onClick = {
                        onDismiss()
                        openCarMode()
                    },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp).testTag("player_car_mode"),
                ) {
                    Icon(androidx.compose.material.icons.Icons.Outlined.DirectionsCar, null)
                    Text(stringResource(R.string.audio_car_mode), Modifier.padding(start = 8.dp))
                }
            }
            Label(stringResource(R.string.audio_reciter))
            var menu by remember { mutableStateOf(false) }
            Box(Modifier.padding(horizontal = AppTheme.spacing.gutter)) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clip(MaterialTheme.shapes.medium)
                        .clickable(role = Role.DropdownList) { menu = true }
                        .heightIn(min = 52.dp)
                        .testTag("player_reciter"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReciterAvatar(state.reciter, Modifier.padding(end = 12.dp), size = 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(state.reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(), style = MaterialTheme.typography.titleMedium)
                        state.reciter?.let { Text(stringResource(it.style.labelRes()), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                    }
                    Icon(Icons.Outlined.ExpandMore, null)
                }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    reciters.forEach { r ->
                        DropdownMenuItem(
                            leadingIcon = { ReciterAvatar(r, size = 36.dp) },
                            text = { Text((if (arabic) r.nameAr else r.nameEn) + "  ·  " + stringResource(r.style.labelRes())) },
                            onClick = {
                                viewModel.setReciter(r.id)
                                menu = false
                            },
                        )
                    }
                }
            }

            Label(stringResource(R.string.audio_speed))
            Chips {
                listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                    FilterChip(
                        selected = state.speed == speed,
                        onClick = { viewModel.setSpeed(speed) },
                        label = { Text(speedLabel(speed)) },
                        modifier = Modifier.testTag("speed_$speed"),
                    )
                }
            }

            Label(stringResource(R.string.audio_repeat_ayah))
            Chips {
                listOf(1, 2, 3, 5, 10, RepeatSettings.FOREVER).forEach { n ->
                    FilterChip(
                        selected = state.repeat.ayahRepeats == n,
                        onClick = { viewModel.setRepeat(state.repeat.copy(ayahRepeats = n)) },
                        label = { Text(repeatLabel(n)) },
                        modifier = Modifier.testTag("repeat_$n"),
                    )
                }
            }
            SwitchRow(
                title = stringResource(R.string.audio_pause_between),
                subtitle = stringResource(R.string.audio_pause_between_hint),
                checked = state.repeat.pauseBetweenAyat,
                tag = "pause_between",
            ) { viewModel.setRepeat(state.repeat.copy(pauseBetweenAyat = it)) }

            Label(stringResource(R.string.audio_sleep_timer))
            val remaining = state.sleepAt?.let { ((it - System.currentTimeMillis()) / 60_000L).toInt() + 1 }
            Chips {
                FilterChip(selected = state.sleepAt == null, onClick = { viewModel.setSleepTimer(null) }, label = { Text(stringResource(R.string.audio_sleep_off)) })
                listOf(15, 30, 60).forEach { minutes ->
                    FilterChip(
                        selected = false,
                        onClick = { viewModel.setSleepTimer(minutes) },
                        label = { Text(stringResource(R.string.audio_minutes, localizedNumber(minutes))) },
                        modifier = Modifier.testTag("sleep_$minutes"),
                    )
                }
            }
            if (remaining != null) {
                Text(
                    stringResource(R.string.audio_sleep_remaining, localizedNumber(remaining.coerceAtLeast(1))),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter, vertical = 4.dp),
                )
            }

            SwitchRow(
                title = stringResource(R.string.audio_follow),
                subtitle = stringResource(R.string.audio_follow_hint),
                checked = follow,
                tag = "follow_audio",
                onChange = { viewModel.setFollowAudio(it) },
            )
        }
    }
}

@Composable
private fun Label(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier
            .padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 16.dp, bottom = 6.dp)
            .semantics { heading() },
    )
}

@Composable
private fun Chips(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.gutter),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) { content() }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .heightIn(min = 60.dp)
            .padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Switch(checked = checked, onCheckedChange = null)
    }
}

@Composable
internal fun speedLabel(speed: Float): String {
    val text = if (speed == speed.toInt().toFloat()) speed.toInt().toString() else speed.toString()
    return stringResource(R.string.audio_speed_value, text)
}

@Composable
internal fun repeatLabel(n: Int): String = when (n) {
    RepeatSettings.FOREVER -> stringResource(R.string.audio_repeat_forever)
    1 -> stringResource(R.string.audio_repeat_once)
    else -> stringResource(R.string.audio_repeat_times, localizedNumber(n))
}

internal fun RecitationStyle.labelRes(): Int = when (this) {
    RecitationStyle.MURATTAL -> R.string.audio_style_murattal
    RecitationStyle.MUJAWWAD -> R.string.audio_style_mujawwad
    RecitationStyle.MUALLIM -> R.string.audio_style_muallim
    RecitationStyle.KIDS_REPEAT -> R.string.audio_style_kids
    RecitationStyle.OTHER -> R.string.audio_style_other
}
