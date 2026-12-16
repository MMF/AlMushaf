package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.NavigationButtonsVeil
import com.mfouad.almushaf.core.designsystem.SystemBarsBehind
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.PlaybackState
import com.mfouad.almushaf.core.audio.RecitationStyle
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.audio.cast.TvMode
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.IconDisc
import com.mfouad.almushaf.core.designsystem.LocalAnimatedVisibilityScope
import com.mfouad.almushaf.core.designsystem.Medallion
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.PlayPauseIcon
import com.mfouad.almushaf.core.designsystem.SharedKeys
import com.mfouad.almushaf.core.designsystem.currentLocale
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.numberLocale
import com.mfouad.almushaf.core.designsystem.pressScale
import com.mfouad.almushaf.core.designsystem.sharedSurface
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.mushaf.MushafTypefaces
import com.mfouad.almushaf.core.designsystem.R as DesignR

/** Opens car mode; supplied by the app, null where car mode is not offered. */
val LocalOpenCarMode = androidx.compose.runtime.staticCompositionLocalOf<(() -> Unit)?> { null }

/**
 * Whether the full player is open. Provided by the app, which draws [PlayerOverlay] over
 * everything else; the mini player sets it. Null where there is no player to open.
 */
val LocalPlayerExpanded = compositionLocalOf<MutableState<Boolean>?> { null }

/**
 * The full player, lying over the whole app. The mini player grows into it and it folds back
 * into the mini player: the two share their bounds.
 */
@Composable
fun PlayerOverlay(viewModel: PlayerViewModel = hiltViewModel()) {
    val expanded = LocalPlayerExpanded.current ?: return
    val state by viewModel.playback.collectAsStateWithLifecycle()
    // Stopped: there is nothing left to show.
    LaunchedEffect(state.active) { if (!state.active) expanded.value = false }
    AnimatedVisibility(
        visible = expanded.value && state.active,
        enter = fadeIn(Motion.fade()),
        exit = fadeOut(Motion.fade()),
    ) {
        CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
            BackHandler { expanded.value = false }
            FullPlayer(viewModel, state, onCollapse = { expanded.value = false })
        }
    }
}

/**
 * What is being recited, where in the surah, the transport, and every listening option:
 * reciter, speed, repetition, sleep timer, follow-along, car mode and casting.
 */
@Composable
private fun FullPlayer(viewModel: PlayerViewModel, state: PlaybackState, onCollapse: () -> Unit) {
    val surahs by viewModel.surahs.collectAsStateWithLifecycle()
    val marks by viewModel.ayahMarks.collectAsStateWithLifecycle()
    val surah = surahs.getOrNull(state.surah - 1)
    val colors = AppTheme.colors
    // Over the mushaf too, whose page may be dark when the app is not.
    val dark = LocalIsDark.current
    SystemBarsBehind(statusDark = dark)
    val nameFont = remember { FontFamily(viewModel.surahNameTypeface) }

    Surface(
        color = colors.background,
        modifier = Modifier.fillMaxSize().sharedSurface(SharedKeys.PLAYER, cornerRadius = 20.dp).testTag("player_sheet"),
    ) {
        Box(contentAlignment = Alignment.BottomCenter) {
        Column(
            Modifier.fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState())
                // Inside the scroll, so the cards pass behind the navigation bar.
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom))
                .padding(bottom = AppTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp).height(56.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = onCollapse, modifier = Modifier.testTag("player_collapse")) {
                    Icon(AppIcons.ChevronDown, stringResource(R.string.audio_collapse))
                }
                Text(
                    stringResource(R.string.audio_now_playing),
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.weight(1f),
                )
                Box(Modifier.size(48.dp)) { CastButton(viewModel = viewModel) }
            }

            // The artwork: a medallion with the surah's name in calligraphy at its calm centre.
            Medallion(Modifier.padding(top = AppTheme.spacing.sm).size(224.dp).clearAndSetSemantics {}) {
                if (surah != null) {
                    BasicText(
                        text = MushafTypefaces.surahNameGlyph(surah.number),
                        style = TextStyle(fontFamily = nameFont, color = colors.onHero, textAlign = TextAlign.Center),
                        maxLines = 1,
                        autoSize = TextAutoSize.StepBased(minFontSize = 18.sp, maxFontSize = 46.sp, stepSize = 2.sp),
                        modifier = Modifier.size(width = 96.dp, height = 64.dp),
                    )
                }
            }

            Text(
                text = surah?.let { stringResource(DesignR.string.common_surah_name, it.displayName()) }.orEmpty(),
                style = MaterialTheme.typography.displaySmall,
                color = colors.text,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = AppTheme.spacing.lg).padding(horizontal = AppTheme.spacing.gutter).semantics { heading() },
            )
            Text(
                text = statusLine(state, surah),
                style = MaterialTheme.typography.bodyMedium,
                color = if (state.error) MaterialTheme.colorScheme.error else colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
            )

            // On a tablet the line keeps to the width of the cards under it.
            Column(Modifier.widthIn(max = 560.dp)) {
                AyahProgress(
                    fraction = if (state.durationMs > 0) (state.positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f) else 0f,
                    marks = marks,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.xl).padding(top = AppTheme.spacing.xl),
                )
                // Like the line above them, the times run with the text: elapsed on the right, where the line starts.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.xl).padding(top = 6.dp)) {
                        Text(clock(state.positionMs), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary, modifier = Modifier.weight(1f))
                        Text(clock(state.durationMs), style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                    }
                }
            }

            Transport(viewModel, state, Modifier.padding(top = AppTheme.spacing.md))

            Column(
                Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(top = AppTheme.spacing.xl).widthIn(max = 560.dp),
                verticalArrangement = Arrangement.spacedBy(AppTheme.spacing.md),
            ) {
                ReciterCard(viewModel, state)
                SpeedCard(viewModel, state)
                RepeatCard(viewModel, state)
                SleepCard(viewModel, state)
                FollowCard(viewModel)
                MoreCard(viewModel, onCollapse)
            }
        }
        NavigationButtonsVeil()
        }
    }
}

@Composable
private fun statusLine(state: PlaybackState, surah: Surah?): String = when {
    state.error -> stringResource(R.string.audio_error)
    state.preparing -> stringResource(R.string.audio_preparing, localizedNumber((state.prepareProgress * 100).toInt()))
    state.waitingForRepeat -> stringResource(R.string.audio_your_turn)
    surah != null && state.ayah > 0 -> stringResource(R.string.audio_ayah_of, localizedNumber(state.ayah), localizedNumber(surah.ayahCount))
    else -> state.reciter?.let { if (isArabicUi()) it.nameAr else it.nameEn }.orEmpty()
}

/** Minutes and seconds (and hours for the long surahs) in the digits of the interface language. */
@Composable
private fun clock(ms: Long): String {
    val locale = numberLocale(currentLocale())
    val total = (ms / 1000).coerceAtLeast(0)
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format(locale, "%d:%02d:%02d", h, m, s) else String.format(locale, "%d:%02d", m, s)
}

/**
 * Progress through the surah, with a tick where each ayah begins (every tenth in the long
 * surahs, so they stay apart). Runs in the direction of the text it follows: right to left.
 */
@Composable
private fun AyahProgress(fraction: Float, marks: List<Float>, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val shown = remember(marks) {
        val step = when {
            marks.size <= 60 -> 1
            marks.size <= 130 -> 5
            else -> 10
        }
        // The first ayah starts at the edge; a tick there says nothing.
        marks.filterIndexed { i, _ -> i > 0 && i % step == 0 }
    }
    Canvas(modifier.fillMaxWidth().height(22.dp).clearAndSetSemantics {}) {
        val track = 4.dp.toPx()
        val y = size.height - track / 2 - 3.dp.toPx()
        fun x(f: Float) = size.width * (1f - f)
        drawRoundRect(colors.raised, Offset(0f, y - track / 2), Size(size.width, track), CornerRadius(track / 2))
        drawRoundRect(colors.gold, Offset(x(fraction), y - track / 2), Size(size.width - x(fraction), track), CornerRadius(track / 2))
        shown.forEach { mark ->
            val passed = mark <= fraction
            drawLine(
                color = if (passed) colors.gold else colors.textSecondary.copy(alpha = 0.45f),
                start = Offset(x(mark), y - track / 2 - 3.dp.toPx()),
                end = Offset(x(mark), y - track / 2 - 8.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
        }
        drawCircle(colors.primary, 6.dp.toPx(), Offset(x(fraction), y))
        drawCircle(colors.background, 2.5.dp.toPx(), Offset(x(fraction), y))
    }
}

/** Previous ayah, play or pause, next ayah. In playback order whatever the layout direction. */
@Composable
private fun Transport(viewModel: PlayerViewModel, state: PlaybackState, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val arabic = isArabicUi()
    val interaction = remember { MutableInteractionSource() }
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.xl)) {
        // Previous sits where reading starts: on the right in Arabic, with its arrow pointing there.
        IconButton(onClick = viewModel::previous, modifier = Modifier.size(56.dp).testTag("player_previous")) {
            Icon(if (arabic) AppIcons.SkipNext else AppIcons.SkipPrevious, stringResource(R.string.audio_previous_ayah), Modifier.size(30.dp), tint = colors.text)
        }
        val label = stringResource(if (state.playing) R.string.audio_pause else R.string.audio_play)
        Box(
            Modifier
                .size(76.dp)
                .pressScale(interaction, 0.94f)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom)))
                .clickable(interactionSource = interaction, indication = androidx.compose.material3.ripple(), role = Role.Button, onClickLabel = label, onClick = viewModel::togglePlayPause)
                .semantics { contentDescription = label }
                .testTag("player_play_pause"),
            contentAlignment = Alignment.Center,
        ) {
            if ((state.buffering || state.preparing) && !state.playing) {
                CircularProgressIndicator(Modifier.size(30.dp), color = colors.heroGold, strokeWidth = 2.5.dp)
            } else {
                // The shape is drawn left to right in both languages: a play triangle always points forward in time.
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                    PlayPauseIcon(playing = state.playing, tint = colors.onHero, size = 34.dp)
                }
            }
        }
        IconButton(onClick = viewModel::next, modifier = Modifier.size(56.dp).testTag("player_next")) {
            Icon(if (arabic) AppIcons.SkipPrevious else AppIcons.SkipNext, stringResource(R.string.audio_next_ayah), Modifier.size(30.dp), tint = colors.text)
        }
    }
}

@Composable
private fun ReciterCard(viewModel: PlayerViewModel, state: PlaybackState) {
    val reciters by viewModel.reciters.collectAsStateWithLifecycle()
    val arabic = isArabicUi()
    var menu by remember { mutableStateOf(false) }
    Box {
        AppCard(Modifier.fillMaxWidth().testTag("player_reciter"), onClick = { menu = true }) {
            Row(Modifier.padding(AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
                IconDisc(AppIcons.Headphones, size = 44.dp)
                Column(Modifier.weight(1f).padding(horizontal = 14.dp)) {
                    Text(stringResource(R.string.audio_reciter), style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.textSecondary)
                    Text(
                        state.reciter?.let { if (arabic) it.nameAr else it.nameEn }.orEmpty(),
                        style = MaterialTheme.typography.titleMedium,
                        color = AppTheme.colors.text,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    state.reciter?.let {
                        Text(stringResource(it.style.labelRes()), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                    }
                }
                Icon(AppIcons.ChevronDown, null, tint = AppTheme.colors.textSecondary)
            }
        }
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = AppTheme.colors.surface) {
            reciters.forEach { r ->
                DropdownMenuItem(
                    text = {
                        Column {
                            Text(if (arabic) r.nameAr else r.nameEn, style = MaterialTheme.typography.bodyLarge)
                            Text(stringResource(r.style.labelRes()), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                        }
                    },
                    trailingIcon = { if (r.id == state.reciter?.id) Icon(AppIcons.Check, null, tint = AppTheme.colors.primary) },
                    onClick = {
                        viewModel.setReciter(r.id)
                        menu = false
                    },
                )
            }
        }
    }
}

@Composable
private fun SpeedCard(viewModel: PlayerViewModel, state: PlaybackState) {
    OptionCard(AppIcons.Speed, stringResource(R.string.audio_speed)) {
        Choices {
            listOf(0.75f, 1f, 1.25f, 1.5f, 2f).forEach { speed ->
                Choice(selected = state.speed == speed, label = speedLabel(speed), tag = "speed_$speed") { viewModel.setSpeed(speed) }
            }
        }
    }
}

@Composable
private fun RepeatCard(viewModel: PlayerViewModel, state: PlaybackState) {
    OptionCard(AppIcons.Repeat, stringResource(R.string.audio_repeat_ayah)) {
        Choices {
            listOf(1, 2, 3, 5, 10, RepeatSettings.FOREVER).forEach { n ->
                Choice(selected = state.repeat.ayahRepeats == n, label = repeatLabel(n), tag = "repeat_$n") {
                    viewModel.setRepeat(state.repeat.copy(ayahRepeats = n))
                }
            }
        }
        Hairline(Modifier.padding(top = AppTheme.spacing.md))
        SwitchRow(
            title = stringResource(R.string.audio_pause_between),
            subtitle = stringResource(R.string.audio_pause_between_hint),
            checked = state.repeat.pauseBetweenAyat,
            tag = "pause_between",
        ) { viewModel.setRepeat(state.repeat.copy(pauseBetweenAyat = it)) }
    }
}

@Composable
private fun SleepCard(viewModel: PlayerViewModel, state: PlaybackState) {
    OptionCard(AppIcons.Sleep, stringResource(R.string.audio_sleep_timer)) {
        Choices {
            Choice(selected = state.sleepAt == null, label = stringResource(R.string.audio_sleep_off), tag = "sleep_off") { viewModel.setSleepTimer(null) }
            listOf(15, 30, 60).forEach { minutes ->
                Choice(selected = false, label = stringResource(R.string.audio_minutes, localizedNumber(minutes)), tag = "sleep_$minutes") {
                    viewModel.setSleepTimer(minutes)
                }
            }
        }
        val remaining = state.sleepAt?.let { ((it - System.currentTimeMillis()) / 60_000L).toInt() + 1 }
        if (remaining != null) {
            Text(
                stringResource(R.string.audio_sleep_remaining, localizedNumber(remaining.coerceAtLeast(1))),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.primary,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.lg).padding(top = AppTheme.spacing.sm),
            )
        }
    }
}

@Composable
private fun FollowCard(viewModel: PlayerViewModel) {
    val follow by viewModel.followAudio.collectAsStateWithLifecycle()
    AppCard(Modifier.fillMaxWidth()) {
        SwitchRow(
            title = stringResource(R.string.audio_follow),
            subtitle = stringResource(R.string.audio_follow_hint),
            checked = follow,
            tag = "follow_audio",
            onChange = { viewModel.setFollowAudio(it) },
        )
    }
}

/** Casting to a TV, car mode, and stopping. */
@Composable
private fun MoreCard(viewModel: PlayerViewModel, onCollapse: () -> Unit) {
    val cast by viewModel.cast.collectAsStateWithLifecycle()
    if (cast.available) {
        AppCard(Modifier.fillMaxWidth()) {
            Row(Modifier.padding(start = AppTheme.spacing.lg, end = AppTheme.spacing.sm, top = AppTheme.spacing.sm, bottom = AppTheme.spacing.sm), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(stringResource(R.string.audio_cast_title), style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.text)
                    Text(
                        cast.deviceName?.let { stringResource(R.string.audio_cast_connected, it) } ?: stringResource(R.string.audio_cast_hint),
                        style = MaterialTheme.typography.bodySmall,
                        color = AppTheme.colors.textSecondary,
                    )
                }
                CastButton(viewModel = viewModel)
            }
            if (cast.connected && cast.customDisplay) {
                // The phone is the remote for what the TV shows.
                Choices {
                    TvMode.entries.forEach { mode ->
                        Choice(
                            selected = cast.mode == mode,
                            label = stringResource(if (mode == TvMode.AYAH) R.string.audio_cast_mode_ayah else R.string.audio_cast_mode_page),
                            tag = "tv_mode_${mode.name}",
                        ) { viewModel.setTvMode(mode) }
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
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.md), verticalAlignment = Alignment.CenterVertically) {
        // For the road: a full-screen player with very large controls.
        LocalOpenCarMode.current?.let { openCarMode ->
            FilledTonalButton(
                onClick = {
                    onCollapse()
                    openCarMode()
                },
                modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("player_car_mode"),
            ) {
                Icon(AppIcons.Car, null, Modifier.size(20.dp))
                Text(stringResource(R.string.audio_car_mode), Modifier.padding(start = 8.dp))
            }
        }
        TextButton(onClick = viewModel::stop, modifier = Modifier.weight(1f).heightIn(min = 48.dp).testTag("player_stop")) {
            Icon(AppIcons.Stop, null, Modifier.size(20.dp))
            Text(stringResource(R.string.audio_stop), Modifier.padding(start = 8.dp))
        }
    }
}

/** A card for one listening option: its symbol, its name, and the choices under them. */
@Composable
private fun OptionCard(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = AppTheme.spacing.lg, end = AppTheme.spacing.lg, top = AppTheme.spacing.lg, bottom = AppTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(icon, null, tint = AppTheme.colors.primary, modifier = Modifier.size(20.dp))
            Text(
                title,
                style = MaterialTheme.typography.titleSmall,
                color = AppTheme.colors.text,
                modifier = Modifier.padding(start = AppTheme.spacing.sm).semantics { heading() },
            )
        }
        content()
        Spacer(Modifier.height(AppTheme.spacing.lg))
    }
}

@Composable
private fun Choices(content: @Composable () -> Unit) {
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
    ) { content() }
}

/** One choice of a set: a pill that fills with the primary colour when it is the one chosen. */
@Composable
private fun Choice(selected: Boolean, label: String, tag: String, onClick: () -> Unit) {
    val colors = AppTheme.colors
    val field by animateColorAsState(if (selected) colors.primary else colors.raised, Motion.fade(), label = "choice")
    val ink by animateColorAsState(if (selected) colors.onPrimary else colors.text, Motion.fade(), label = "choiceInk")
    Box(
        Modifier
            .heightIn(min = 48.dp)
            .selectable(selected = selected, role = Role.RadioButton, interactionSource = null, indication = null, onClick = onClick)
            .testTag(tag),
        contentAlignment = Alignment.Center,
    ) {
        Box(Modifier.heightIn(min = 38.dp).widthIn(min = 52.dp).clip(CircleShape).background(field).padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
            Text(label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 1)
        }
    }
}

@Composable
private fun SwitchRow(title: String, subtitle: String, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .heightIn(min = 64.dp)
            .padding(horizontal = AppTheme.spacing.lg, vertical = AppTheme.spacing.md)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.bodyLarge, color = AppTheme.colors.text)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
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
