package com.mfouad.almushaf.feature.reader

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.BookmarkBorder
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.LocalIsDark
import com.mfouad.almushaf.core.designsystem.MarkerColors
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.PageBackground
import com.mfouad.almushaf.core.model.ReaderMode
import kotlinx.coroutines.launch
import com.mfouad.almushaf.core.designsystem.R as DesignR

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AyahActionsSheet(
    selected: SelectedAyah,
    viewModel: ReaderViewModel,
    palette: PagePalette,
    onTafsir: () -> Unit,
    onWord: (position: Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val surahName = selected.surahName?.displayName().orEmpty()
    val reference = stringResource(DesignR.string.common_surah_ayah, surahName, localizedNumber(selected.key.ayah))
    val text by produceState<String?>(null, selected.key) { value = viewModel.displayText(selected.key) }
    val copied = stringResource(R.string.reader_copied)
    val shareTitle = stringResource(R.string.reader_share)
    val appName = stringResource(R.string.reader_share_credit)
    var showRepeat by rememberSaveable { mutableStateOf(false) }

    if (showRepeat) {
        RepeatDialog(
            startAyah = selected.key.ayah,
            lastAyah = selected.surahName?.ayahCount ?: selected.key.ayah,
            onDismiss = { showRepeat = false },
            onStart = { end, ayahRepeats, rangeRepeats, pause ->
                showRepeat = false
                viewModel.playRepeating(selected.key, end, ayahRepeats, rangeRepeats, pause)
            },
        )
        return
    }

    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 12.dp).testTag("ayah_actions")) {
            Text(
                text = reference,
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
            )
            // The ayah, word by word: tap a word for its meaning and grammar.
            if (selected.words.isNotEmpty()) {
                val quranFont = remember { FontFamily(viewModel.listTypeface) }
                Text(
                    stringResource(R.string.reader_tap_word),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
                )
                CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                    Row(
                        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        selected.words.forEach { word ->
                            Text(
                                text = word.text,
                                style = TextStyle(fontFamily = quranFont, fontSize = 24.sp, lineHeight = 44.sp, color = MaterialTheme.colorScheme.onSurface),
                                modifier = Modifier
                                    .clip(MaterialTheme.shapes.small)
                                    .clickable(role = Role.Button) { onWord(word.position) }
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                    .testTag("ayah_word_${word.position}"),
                            )
                        }
                    }
                }
            }
            selected.note?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).padding(bottom = 8.dp),
                )
            }
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                ActionButton(Icons.Outlined.PlayArrow, stringResource(R.string.reader_action_play), tag = "action_play") {
                    viewModel.playFrom(selected.key)
                }
                ActionButton(Icons.Outlined.Repeat, stringResource(R.string.reader_action_repeat), tag = "action_repeat") {
                    showRepeat = true
                }
                ActionButton(Icons.AutoMirrored.Outlined.MenuBook, stringResource(R.string.reader_action_tafsir), tag = "action_tafsir", onClick = onTafsir)
                ActionButton(
                    icon = if (selected.bookmarked) Icons.Filled.Bookmark else Icons.Outlined.BookmarkBorder,
                    label = stringResource(if (selected.bookmarked) R.string.reader_action_bookmarked else R.string.reader_action_bookmark),
                    tint = if (selected.bookmarked) AppTheme.extra.gold else MaterialTheme.colorScheme.onSurface,
                    tag = "action_bookmark",
                    onClick = viewModel::toggleAyahBookmark,
                )
                ActionButton(Icons.Outlined.EditNote, stringResource(R.string.reader_action_note), tag = "action_note") {
                    viewModel.editNote(true)
                }
                ActionButton(Icons.Outlined.ContentCopy, stringResource(R.string.reader_action_copy), tag = "action_copy") {
                    scope.launch {
                        viewModel.shareText(selected.key)?.let { ayah ->
                            ShareUtils.copy(context, ShareUtils.format(ayah, selected.surahName?.nameArabic.orEmpty(), selected.key.ayah))
                            Toast.makeText(context, copied, Toast.LENGTH_SHORT).show()
                        }
                        onDismiss()
                    }
                }
                ActionButton(Icons.Outlined.Share, stringResource(R.string.reader_action_share), tag = "action_share") {
                    scope.launch {
                        viewModel.shareText(selected.key)?.let { ayah ->
                            ShareUtils.shareText(context, ShareUtils.format(ayah, selected.surahName?.nameArabic.orEmpty(), selected.key.ayah), shareTitle)
                        }
                        onDismiss()
                    }
                }
                ActionButton(Icons.Outlined.Image, stringResource(R.string.reader_action_share_image), tag = "action_share_image") {
                    scope.launch {
                        val display = viewModel.displayText(selected.key)
                        if (display != null) {
                            ShareUtils.shareImage(
                                context = context,
                                ayahText = display,
                                reference = "${selected.surahName?.nameArabic.orEmpty()} · ${selected.key.ayah}",
                                credit = appName,
                                typeface = viewModel.listTypeface,
                                chooserTitle = shareTitle,
                            )
                        }
                        onDismiss()
                    }
                }
            }
            Text(
                text = stringResource(R.string.reader_highlight),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 16.dp, bottom = 4.dp),
            )
            Row(Modifier.padding(horizontal = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                MarkerColors.highlight.forEachIndexed { index, color ->
                    val label = stringResource(R.string.reader_highlight_color, localizedNumber(index + 1))
                    Swatch(
                        color = color.copy(alpha = 1f),
                        selected = selected.highlight == index,
                        label = label,
                        onClick = { viewModel.setHighlight(if (selected.highlight == index) null else index) },
                        modifier = Modifier.testTag("highlight_$index"),
                    )
                }
                if (selected.highlight != null) {
                    TextButton(onClick = { viewModel.setHighlight(null) }) {
                        Icon(Icons.Outlined.Close, null, Modifier.size(18.dp))
                        Text(stringResource(R.string.reader_highlight_clear), Modifier.padding(start = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun ActionButton(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    tag: String = "",
    onClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .widthIn(min = 72.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 10.dp)
            .testTag(tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(26.dp))
        Spacer(Modifier.height(6.dp))
        Text(label, style = MaterialTheme.typography.labelMedium, maxLines = 1)
    }
}

@Composable
private fun Swatch(
    color: Color,
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    borderColor: Color = AppTheme.extra.hairline,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics {
                contentDescription = label
                this.selected = selected
            },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier
                .size(34.dp)
                .clip(CircleShape)
                .background(color)
                .border(
                    width = if (selected) 2.5.dp else 1.dp,
                    color = if (selected) MaterialTheme.colorScheme.primary else borderColor,
                    shape = CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (selected) {
                Icon(
                    Icons.Filled.Check, null,
                    tint = if (color.luminanceApprox() > 0.5f) Color(0xFF1C1B17) else Color.White,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

private fun Color.luminanceApprox(): Float = 0.299f * red + 0.587f * green + 0.114f * blue

@Composable
internal fun NoteDialog(initial: String, onDismiss: () -> Unit, onSave: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf(initial) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reader_note_title)) },
        text = {
            OutlinedTextField(
                value = text,
                onValueChange = { text = it },
                placeholder = { Text(stringResource(R.string.reader_note_hint)) },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth().testTag("note_field"),
            )
        },
        confirmButton = {
            TextButton(onClick = { onSave(text) }, modifier = Modifier.testTag("note_save")) {
                Text(stringResource(DesignR.string.common_save))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.common_cancel)) }
        },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun AppearanceSheet(
    background: PageBackground,
    readerMode: ReaderMode,
    listFontScale: Float,
    translationInList: Boolean,
    secondaryFontScale: Float,
    onBackground: (PageBackground) -> Unit,
    onListFontScale: (Float) -> Unit,
    tajweedColors: Boolean,
    onTajweedColors: (Boolean) -> Unit,
    hideText: Boolean,
    firstWordHint: Boolean,
    onHideText: (Boolean) -> Unit,
    onFirstWordHint: (Boolean) -> Unit,
    onTranslationInList: (Boolean) -> Unit,
    onSecondaryFontScale: (Float) -> Unit,
    onDismiss: () -> Unit,
) {
    val systemDark = LocalIsDark.current
    ModalBottomSheet(onDismissRequest = onDismiss, containerColor = MaterialTheme.colorScheme.surfaceContainerLow) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp).testTag("appearance_sheet")) {
            Text(
                stringResource(R.string.reader_page_background),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
            )
            Row(
                Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                PageBackground.entries.forEach { bg ->
                    val p = PagePalette.of(bg, systemDark)
                    val label = stringResource(bg.labelRes())
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .clip(MaterialTheme.shapes.medium)
                            .clickable(role = Role.RadioButton) { onBackground(bg) }
                            .semantics { selected = bg == background }
                            .padding(horizontal = 6.dp, vertical = 8.dp)
                            .testTag("background_${bg.name}"),
                    ) {
                        Surface(
                            color = p.background,
                            shape = MaterialTheme.shapes.small,
                            border = BorderStroke(
                                if (bg == background) 2.5.dp else 1.dp,
                                if (bg == background) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier.size(width = 52.dp, height = 68.dp),
                        ) {
                            Column(Modifier.padding(horizontal = 9.dp, vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                repeat(4) { Box(Modifier.fillMaxWidth().height(3.dp).background(p.ink.copy(alpha = 0.55f), CircleShape)) }
                            }
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(label, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            if (readerMode == ReaderMode.PAGE) {
                SheetSwitch(stringResource(R.string.reader_hide_text), stringResource(R.string.reader_hide_text_hint), hideText, "hide_text", onHideText)
                if (hideText) {
                    SheetSwitch(stringResource(R.string.reader_first_word_hint), null, firstWordHint, "first_word_hint", onFirstWordHint)
                }
            }
            if (readerMode == ReaderMode.LIST) {
                SheetSwitch(stringResource(R.string.reader_tajweed), stringResource(R.string.reader_tajweed_hint), tajweedColors, "tajweed_colors", onTajweedColors)
                Text(
                    stringResource(R.string.reader_font_size),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.gutter, top = 12.dp),
                )
                Slider(
                    value = listFontScale,
                    onValueChange = onListFontScale,
                    valueRange = 0.7f..2f,
                    modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter).testTag("font_size_slider"),
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .clickable(role = Role.Switch) { onTranslationInList(!translationInList) }
                        .padding(horizontal = AppTheme.spacing.gutter, vertical = 8.dp)
                        .testTag("translation_in_list"),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.reader_show_translation), style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = translationInList, onCheckedChange = null)
                }
                if (translationInList) {
                    Text(
                        stringResource(R.string.reader_translation_size),
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
                    )
                    Slider(
                        value = secondaryFontScale,
                        onValueChange = onSecondaryFontScale,
                        valueRange = 0.7f..2f,
                        modifier = Modifier.padding(horizontal = AppTheme.spacing.gutter),
                    )
                }
            }
        }
    }
}

internal fun PageBackground.labelRes(): Int = when (this) {
    PageBackground.SYSTEM -> R.string.reader_bg_system
    PageBackground.WHITE -> R.string.reader_bg_white
    PageBackground.CREAM -> R.string.reader_bg_cream
    PageBackground.SEPIA -> R.string.reader_bg_sepia
    PageBackground.GREEN -> R.string.reader_bg_green
    PageBackground.DARK -> R.string.reader_bg_dark
    PageBackground.BLACK -> R.string.reader_bg_black
}

/** Memorisation-style repetition: a passage, each ayah N times, the passage M times. */
@Composable
internal fun RepeatDialog(
    startAyah: Int,
    lastAyah: Int,
    onDismiss: () -> Unit,
    onStart: (endAyah: Int, ayahRepeats: Int, rangeRepeats: Int, pause: Boolean) -> Unit,
) {
    var end by rememberSaveable { mutableStateOf(startAyah.toString()) }
    var ayahRepeats by rememberSaveable { mutableStateOf(3) }
    var rangeRepeats by rememberSaveable { mutableStateOf(1) }
    var pause by rememberSaveable { mutableStateOf(false) }
    val endAyah = end.toIntOrNull()?.takeIf { it in startAyah..lastAyah }
    val counts = listOf(1, 2, 3, 5, 10)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.reader_repeat_title)) },
        text = {
            Column(Modifier.testTag("repeat_dialog")) {
                OutlinedTextField(
                    value = end,
                    onValueChange = { input -> end = input.filter { it.isDigit() }.take(3) },
                    label = {
                        Text(stringResource(R.string.reader_repeat_until, localizedNumber(startAyah), localizedNumber(lastAyah)))
                    },
                    singleLine = true,
                    isError = endAyah == null,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("repeat_end"),
                )
                Text(stringResource(R.string.reader_repeat_each), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    counts.forEach { n ->
                        androidx.compose.material3.FilterChip(
                            selected = ayahRepeats == n,
                            onClick = { ayahRepeats = n },
                            label = { Text(localizedNumber(n)) },
                            modifier = Modifier.testTag("repeat_each_$n"),
                        )
                    }
                }
                Text(stringResource(R.string.reader_repeat_passage), style = MaterialTheme.typography.labelLarge, modifier = Modifier.padding(top = 16.dp, bottom = 4.dp))
                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    counts.forEach { n ->
                        androidx.compose.material3.FilterChip(
                            selected = rangeRepeats == n,
                            onClick = { rangeRepeats = n },
                            label = { Text(localizedNumber(n)) },
                        )
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(top = 12.dp).clickable(role = Role.Switch) { pause = !pause },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(stringResource(R.string.reader_repeat_pause), style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    androidx.compose.material3.Switch(checked = pause, onCheckedChange = null)
                }
            }
        },
        confirmButton = {
            TextButton(
                enabled = endAyah != null,
                onClick = { endAyah?.let { onStart(it, ayahRepeats, rangeRepeats, pause) } },
                modifier = Modifier.testTag("repeat_start"),
            ) { Text(stringResource(R.string.reader_repeat_start)) }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(DesignR.string.common_cancel)) } },
    )
}

@Composable
private fun SheetSwitch(title: String, subtitle: String?, checked: Boolean, tag: String, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(role = Role.Switch) { onChange(!checked) }
            .padding(horizontal = AppTheme.spacing.gutter, vertical = 10.dp)
            .testTag(tag),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        androidx.compose.material3.Switch(checked = checked, onCheckedChange = null)
    }
}
