package com.mfouad.almushaf.feature.audio

import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.audio.Reciter
import com.mfouad.almushaf.core.audio.RepeatSettings
import com.mfouad.almushaf.core.designsystem.AppCard
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.AppTopBar
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.NumberBadge
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.model.Surah
import com.mfouad.almushaf.core.designsystem.R as DesignR

/**
 * Listening to a chosen passage: from one ayah to another (in the same surah or across
 * surahs), each ayah as many times as asked, the whole passage as many times as asked, with
 * the reciter last chosen unless another is picked here.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ListenScreen(onBack: () -> Unit, viewModel: ListenViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var pickingSurahFor by remember { mutableStateOf<End?>(null) }
    var pickingReciter by remember { mutableStateOf(false) }
    val expanded = LocalPlayerExpanded.current

    Scaffold(
        // The ayah numbers are typed here: the list and the button move up with the keyboard.
        modifier = Modifier.imePadding(),
        containerColor = MaterialTheme.colorScheme.background,
        topBar = { AppTopBar(stringResource(R.string.listen_title), onBack) },
        bottomBar = {
            Column(Modifier.background(MaterialTheme.colorScheme.background)) {
                MiniPlayer()
                Button(
                    onClick = {
                        viewModel.play()
                        expanded?.value = true
                    },
                    enabled = state.ready,
                    modifier = Modifier.fillMaxWidth().navigationBarsPadding()
                        .padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp).heightIn(min = 52.dp).testTag("listen_play"),
                ) {
                    Icon(AppIcons.Play, null, Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.listen_start), style = MaterialTheme.typography.titleMedium)
                }
            }
        },
    ) { padding ->
        // Nothing to choose from until the surahs and the reciter are known.
        if (state.surahs.isEmpty()) return@Scaffold
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState())
                .padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp).testTag("listen"),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // The reciter: the one last chosen anywhere in the app.
            Section(AppIcons.Mic, stringResource(R.string.listen_reciter)) {
                Row(
                    Modifier.fillMaxWidth().clickable(role = Role.Button) { pickingReciter = true }
                        .padding(horizontal = AppTheme.spacing.lg).heightIn(min = 56.dp).testTag("listen_reciter"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ReciterAvatar(state.reciter, Modifier.padding(end = 12.dp), size = 44.dp)
                    Column(Modifier.weight(1f)) {
                        Text(state.reciter?.displayName().orEmpty(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        state.reciter?.let {
                            Text(stringResource(it.style.labelRes()), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                        }
                    }
                    Icon(AppIcons.ChevronDown, null, tint = AppTheme.colors.textSecondary)
                }
            }
            Section(AppIcons.Jump, stringResource(R.string.listen_from)) {
                Place(state.surah(state.from.surah), state.from.ayah, "listen_from", { pickingSurahFor = End.FROM }) { viewModel.setFromAyah(it) }
            }
            Section(AppIcons.CheckCircle, stringResource(R.string.listen_to)) {
                Place(state.surah(state.to.surah), state.to.ayah, "listen_to", { pickingSurahFor = End.TO }) { viewModel.setToAyah(it) }
            }
            Section(AppIcons.Repeat, stringResource(R.string.audio_repeat_ayah)) {
                Counts(listOf(1, 2, 3, 5, 7, 10), state.ayahRepeats, "listen_ayah_repeat") { viewModel.setAyahRepeats(it) }
            }
            Section(AppIcons.Repeat, stringResource(R.string.listen_repeat_passage)) {
                Counts(listOf(1, 2, 3, 5, 10, RepeatSettings.FOREVER), state.passageRepeats, "listen_passage_repeat") { viewModel.setPassageRepeats(it) }
            }
            Text(
                stringResource(R.string.listen_summary, localizedNumber(state.ayahCount)),
                style = MaterialTheme.typography.bodySmall,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
            )
        }
    }

    pickingSurahFor?.let { end ->
        val current = if (end == End.FROM) state.from.surah else state.to.surah
        ModalBottomSheet(onDismissRequest = { pickingSurahFor = null }, containerColor = MaterialTheme.colorScheme.surface) {
            // Opens on the surah already chosen.
            LazyColumn(state = rememberLazyListState((current - 3).coerceAtLeast(0)), modifier = Modifier.testTag("listen_surahs")) {
                items(state.surahs, key = { it.number }) { surah ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = surah.number == current, role = Role.RadioButton) {
                            if (end == End.FROM) viewModel.setFromSurah(surah.number) else viewModel.setToSurah(surah.number)
                            pickingSurahFor = null
                        }.heightIn(min = 56.dp).padding(horizontal = AppTheme.spacing.gutter).testTag("listen_surah_${surah.number}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        NumberBadge(localizedNumber(surah.number), Modifier.padding(end = 12.dp), size = 36.dp)
                        Text(surah.displayName(), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                        if (surah.number == current) Icon(AppIcons.Check, null, tint = AppTheme.colors.primary)
                    }
                    Hairline(Modifier.padding(start = AppTheme.spacing.gutter))
                }
            }
        }
    }
    if (pickingReciter) {
        ModalBottomSheet(onDismissRequest = { pickingReciter = false }, containerColor = MaterialTheme.colorScheme.surface) {
            LazyColumn(Modifier.testTag("listen_reciters"), contentPadding = PaddingValues(bottom = 16.dp)) {
                items(state.reciters, key = { it.id }) { reciter ->
                    Row(
                        Modifier.fillMaxWidth().selectable(selected = reciter.id == state.reciter?.id, role = Role.RadioButton) {
                            viewModel.setReciter(reciter.id)
                            pickingReciter = false
                        }.heightIn(min = 64.dp).padding(horizontal = AppTheme.spacing.gutter).testTag("listen_reciter_${reciter.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        ReciterAvatar(reciter, Modifier.padding(end = 12.dp), size = 44.dp)
                        Column(Modifier.weight(1f)) {
                            Text(reciter.displayName(), style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(stringResource(reciter.style.labelRes()), style = MaterialTheme.typography.bodySmall, color = AppTheme.colors.textSecondary)
                        }
                        if (reciter.id == state.reciter?.id) Icon(AppIcons.Check, null, tint = AppTheme.colors.primary)
                    }
                }
            }
        }
    }
}

private enum class End { FROM, TO }

@Composable
private fun Section(icon: ImageVector, title: String, content: @Composable () -> Unit) {
    AppCard(Modifier.fillMaxWidth()) {
        Row(
            Modifier.padding(start = AppTheme.spacing.lg, end = AppTheme.spacing.lg, top = AppTheme.spacing.lg, bottom = AppTheme.spacing.sm),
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
        Spacer(Modifier.height(AppTheme.spacing.md))
    }
}

/** One end of the passage: the surah (tap to choose) and the ayah (typed, or stepped one at a time). */
@Composable
private fun Place(surah: Surah?, ayah: Int, tag: String, onPickSurah: () -> Unit, onAyah: (Int) -> Unit) {
    val count = surah?.ayahCount ?: 1
    Row(Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.lg), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).heightIn(min = 52.dp).clip(MaterialTheme.shapes.medium).background(AppTheme.colors.raised)
                .clickable(role = Role.Button, onClick = onPickSurah).padding(horizontal = 12.dp).testTag("${tag}_surah"),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                surah?.displayName().orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Icon(AppIcons.ChevronDown, null, tint = AppTheme.colors.textSecondary)
        }
        IconButton(onClick = { onAyah(ayah - 1) }, enabled = ayah > 1, modifier = Modifier.testTag("${tag}_minus")) {
            Icon(AppIcons.Minus, stringResource(R.string.listen_ayah_before))
        }
        // What is typed is kept as typed while it is being edited; the ayah changes when it is a valid number.
        var text by remember(ayah) { mutableStateOf(ayah.toString()) }
        OutlinedTextField(
            value = text,
            onValueChange = { typed ->
                text = typed.filter { it.isDigit() }.take(3)
                text.toIntOrNull()?.takeIf { it in 1..count }?.let(onAyah)
            },
            label = { Text(stringResource(R.string.listen_ayah_of, localizedNumber(count)), maxLines = 1) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            textStyle = MaterialTheme.typography.titleMedium.copy(textAlign = TextAlign.Center),
            modifier = Modifier.width(96.dp).testTag("${tag}_ayah"),
        )
        IconButton(onClick = { onAyah(ayah + 1) }, enabled = ayah < count, modifier = Modifier.testTag("${tag}_plus")) {
            Icon(AppIcons.Add, stringResource(R.string.listen_ayah_after))
        }
    }
}

@Composable
private fun Counts(options: List<Int>, selected: Int, tag: String, onPick: (Int) -> Unit) {
    val colors = AppTheme.colors
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = AppTheme.spacing.lg),
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
    ) {
        options.forEach { n ->
            val chosen = n == selected
            Box(
                Modifier.heightIn(min = 48.dp)
                    .selectable(selected = chosen, role = Role.RadioButton, interactionSource = null, indication = null) { onPick(n) }
                    .testTag("${tag}_$n"),
                contentAlignment = Alignment.Center,
            ) {
                Box(
                    Modifier.heightIn(min = 38.dp).widthIn(min = 52.dp).clip(CircleShape)
                        .background(if (chosen) colors.primary else colors.raised).padding(horizontal = 14.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(repeatLabel(n), style = MaterialTheme.typography.labelLarge, color = if (chosen) colors.onPrimary else colors.text, maxLines = 1)
                }
            }
        }
    }
}
