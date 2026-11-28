package com.mfouad.almushaf.feature.tafsir

import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.CompareArrows
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.TextDecrease
import androidx.compose.material.icons.outlined.TextIncrease
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.VerticalDivider
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.mfouad.almushaf.core.data.TextKind
import com.mfouad.almushaf.core.data.TextPack
import com.mfouad.almushaf.core.data.TextResult
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Hairline
import com.mfouad.almushaf.core.designsystem.displayName
import com.mfouad.almushaf.core.designsystem.isArabicUi
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.model.AyahKey
import com.mfouad.almushaf.core.designsystem.R as DesignR

@Composable
internal fun TextPack.displayName(): String = if (isArabicUi()) nameAr else nameEn

/** Tafsir as a bottom sheet: the phone presentation. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TafsirSheet(
    key: AyahKey,
    onDismiss: () -> Unit,
    onAyahChanged: (AyahKey) -> Unit = {},
    onManageLibrary: () -> Unit = {},
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        TafsirPanel(
            key = key,
            onClose = null,
            onAyahChanged = onAyahChanged,
            onManageLibrary = onManageLibrary,
            modifier = Modifier.fillMaxHeight(0.92f).navigationBarsPadding(),
        )
    }
}

/**
 * Tafsir and translation for one ayah, with previous/next, a choice of work, and an optional
 * second work alongside for comparison. Used inside the sheet on phones and as a side pane on tablets.
 *
 * @param onClose shown as a close button when the panel is a pane; null inside a sheet
 */
@Composable
fun TafsirPanel(
    key: AyahKey,
    onClose: (() -> Unit)?,
    modifier: Modifier = Modifier,
    onAyahChanged: (AyahKey) -> Unit = {},
    onManageLibrary: () -> Unit = {},
    viewModel: TafsirViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(key) { viewModel.show(key) }
    LaunchedEffect(state.key) { state.key?.let { if (it != key) onAyahChanged(it) } }
    val quranFont = remember { FontFamily(viewModel.quranTypeface) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // A long commentary gets the room: reading on (scrolling the text up) folds the ayah away,
    // and scrolling back the other way brings it out again.
    val scroll = rememberScrollState()
    var showAyah by remember { mutableStateOf(true) }
    LaunchedEffect(state.key, state.primary?.pack) {
        scroll.scrollTo(0)
        showAyah = true
    }
    LaunchedEffect(scroll) {
        var anchor = 0
        snapshotFlow { scroll.value }.collect { value ->
            val threshold = 48
            when {
                value <= 0 -> { showAyah = true; anchor = 0 }
                value > anchor + threshold -> { showAyah = false; anchor = value }
                value < anchor - threshold -> { showAyah = true; anchor = value }
                // Keep the anchor at the furthest point reached in the current direction.
                !showAyah && value > anchor -> anchor = value
                showAyah && value < anchor -> anchor = value
            }
        }
    }

    Column(
        modifier
            .testTag("tafsir_panel")
            // Swipe sideways to move between ayat: towards the reading direction for the next one.
            .pointerInput(rtl) {
                var total = 0f
                detectHorizontalDragGestures(
                    onDragStart = { total = 0f },
                    onDragEnd = {
                        val threshold = 80.dp.toPx()
                        // In Arabic (and for the Quran itself) the next ayah is to the left: drag right.
                        if (total > threshold) viewModel.next() else if (total < -threshold) viewModel.previous()
                    },
                ) { _, drag -> total += drag }
            },
    ) {
        Row(Modifier.fillMaxWidth().padding(start = AppTheme.spacing.gutter, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = state.surah?.let { stringResource(DesignR.string.common_surah_ayah, it.displayName(), localizedNumber(state.key?.ayah ?: 0)) }.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).semantics { heading() }.testTag("tafsir_reference"),
            )
            IconButton(onClick = viewModel::previous, modifier = Modifier.testTag("tafsir_previous")) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, stringResource(R.string.tafsir_previous_ayah))
            }
            IconButton(onClick = viewModel::next, modifier = Modifier.testTag("tafsir_next")) {
                Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, stringResource(R.string.tafsir_next_ayah))
            }
            if (onClose != null) {
                IconButton(onClick = onClose) { Icon(Icons.Outlined.Close, stringResource(DesignR.string.common_close)) }
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = showAyah) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = state.ayahText,
                    style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, lineHeight = 42.sp, color = MaterialTheme.colorScheme.onSurface),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.gutter, vertical = 4.dp).testTag("tafsir_ayah"),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.primary?.let { PackPicker(it.pack, viewModel.packs, "tafsir_pick_primary", onPick = { p -> p?.let(viewModel::selectPrimary) }) }
            IconButton(onClick = { viewModel.setFontScale(state.fontScale - 0.1f) }) {
                Icon(Icons.Outlined.TextDecrease, stringResource(R.string.tafsir_smaller_text))
            }
            IconButton(onClick = { viewModel.setFontScale(state.fontScale + 0.1f) }) {
                Icon(Icons.Outlined.TextIncrease, stringResource(R.string.tafsir_larger_text))
            }
            TextButton(onClick = onManageLibrary, modifier = Modifier.testTag("tafsir_manage")) { Text(stringResource(R.string.tafsir_manage)) }
        }
        Hairline()
        val primary = state.primary
        val secondary = state.secondary
        if (primary != null) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (secondary == null) {
                    Pane(primary, state.fontScale, viewModel::retry, Modifier.fillMaxSize(), showTitle = false, scroll = scroll)
                } else if (maxWidth >= 560.dp) {
                    // Wide enough: the two works side by side.
                    Row(Modifier.fillMaxSize()) {
                        Pane(primary, state.fontScale, viewModel::retry, Modifier.weight(1f).fillMaxHeight(), showTitle = true)
                        VerticalDivider()
                        Pane(secondary, state.fontScale, viewModel::retry, Modifier.weight(1f).fillMaxHeight(), showTitle = true)
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Pane(primary, state.fontScale, viewModel::retry, Modifier.weight(1f).fillMaxWidth(), showTitle = true)
                        HorizontalDivider()
                        Pane(secondary, state.fontScale, viewModel::retry, Modifier.weight(1f).fillMaxWidth(), showTitle = true)
                    }
                }
            }
        }
    }
}

@Composable
private fun PackPicker(
    selected: TextPack,
    packs: List<TextPack>,
    tag: String,
    allowNone: Boolean = false,
    onPick: (TextPack?) -> Unit,
) {
    var open by remember { mutableStateOf(false) }
    Box {
        Row(
            Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(role = Role.DropdownList) { open = true }
                .heightIn(min = 48.dp)
                .padding(horizontal = 12.dp)
                .testTag(tag),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(selected.displayName(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.Outlined.ExpandMore, null, tint = MaterialTheme.colorScheme.primary)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            if (allowNone) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.tafsir_stop_comparing)) },
                    onClick = {
                        onPick(null)
                        open = false
                    },
                )
                HorizontalDivider()
            }
            for (kind in TextKind.entries) {
                Text(
                    stringResource(if (kind == TextKind.TAFSIR) R.string.tafsir_kind_tafsir else R.string.tafsir_kind_translation),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                )
                packs.filter { it.kind == kind }.forEach { pack ->
                    DropdownMenuItem(
                        text = { Text(pack.displayName()) },
                        onClick = {
                            onPick(pack)
                            open = false
                        },
                        modifier = Modifier.testTag("pack_${pack.id}"),
                    )
                }
            }
        }
    }
}

@Composable
private fun Pane(pane: PaneState, fontScale: Float, onRetry: () -> Unit, modifier: Modifier, showTitle: Boolean, scroll: androidx.compose.foundation.ScrollState = rememberScrollState()) {
    val direction = if (pane.pack.language == "ar") LayoutDirection.Rtl else LayoutDirection.Ltr
    Column(modifier.verticalScroll(scroll).padding(horizontal = AppTheme.spacing.gutter, vertical = 12.dp)) {
        if (showTitle) {
            Text(pane.pack.displayName(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary, modifier = Modifier.padding(bottom = 8.dp))
        }
        when (val result = pane.result) {
            null -> Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator(Modifier.size(28.dp)) }
            is TextResult.Found -> CompositionLocalProvider(LocalLayoutDirection provides direction) {
                SelectionContainer {
                    Text(
                        text = result.text,
                        style = MaterialTheme.typography.bodyLarge.copy(fontSize = (17 * fontScale).sp, lineHeight = (31 * fontScale).sp),
                        modifier = Modifier.fillMaxWidth().testTag("tafsir_text"),
                    )
                }
            }
            TextResult.Empty -> Text(stringResource(R.string.tafsir_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            TextResult.Offline -> Column {
                Text(stringResource(R.string.tafsir_offline), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                TextButton(onClick = onRetry) { Text(stringResource(R.string.tafsir_retry)) }
            }
        }
    }
}

/** For tablets: the same panel as a fixed-width surface beside the page. */
@Composable
fun TafsirSidePane(key: AyahKey, onClose: () -> Unit, onAyahChanged: (AyahKey) -> Unit, onManageLibrary: () -> Unit, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.width(400.dp).fillMaxHeight()) {
        Row {
            VerticalDivider()
            TafsirPanel(key, onClose, Modifier.fillMaxSize().padding(top = 8.dp), onAyahChanged, onManageLibrary)
        }
    }
}
