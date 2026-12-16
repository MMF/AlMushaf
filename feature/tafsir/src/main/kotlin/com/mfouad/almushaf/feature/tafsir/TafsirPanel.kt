package com.mfouad.almushaf.feature.tafsir

import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import com.mfouad.almushaf.core.designsystem.AppIcons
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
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
import kotlinx.coroutines.launch
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableIntStateOf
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
    val density = androidx.compose.ui.platform.LocalDensity.current
    val windowHeight = androidx.compose.ui.platform.LocalWindowInfo.current.containerSize.height
    val sheetHeight = with(density) { (windowHeight * 0.92f).toDp() }
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        // Hidden only by our own close button, back or a tap outside, never by dragging. The
        // sheet's drag to dismiss shares the gesture with the commentary's scrolling: reading on
        // at the end of the text moved the sheet, and it shook up and down.
        sheetState = sheetState,
        sheetGesturesEnabled = false,
        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = androidx.compose.foundation.shape.RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        // No handle: the sheet is not dragged. The header carries a close button instead.
        dragHandle = null,
    ) {
        TafsirPanel(
            key = key,
            // Slides away like a dismissed sheet, then is gone.
            onClose = { scope.launch { sheetState.hide() }.invokeOnCompletion { onDismiss() } },
            onAyahChanged = onAyahChanged,
            onManageLibrary = onManageLibrary,
            // A fixed height from the window's size, not a share of whatever the sheet is offered:
            // that changes as the status bar comes and goes, and the sheet would jump with it.
            modifier = Modifier.height(sheetHeight).navigationBarsPadding(),
        )
    }
}

/**
 * Tafsir and translation for one ayah, with previous/next, a choice of work, and an optional
 * second work alongside for comparison. Used inside the sheet on phones and as a side pane on tablets.
 *
 * @param onClose shown as a close button; null for none (the panel then shows a drag grip)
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
    // Reading the commentary aloud: one voice for the window, silenced when it closes or the
    // ayah or work changes.
    val context = androidx.compose.ui.platform.LocalContext.current
    val speaker = remember { TafsirSpeaker(context) }
    androidx.compose.runtime.DisposableEffect(speaker) { onDispose { speaker.release() } }
    val speech by speaker.status.collectAsStateWithLifecycle()
    LaunchedEffect(state.key, state.primary?.pack?.id) { speaker.stop() }
    val noVoice = stringResource(R.string.tafsir_no_voice)
    LaunchedEffect(speech) {
        if (speech == TafsirSpeaker.Status.NO_VOICE) {
            android.widget.Toast.makeText(context, noVoice, android.widget.Toast.LENGTH_LONG).show()
            speaker.installVoices(context)
            speaker.acknowledge()
        }
    }
    LaunchedEffect(key) { viewModel.show(key) }
    LaunchedEffect(state.key) { state.key?.let { if (it != key) onAyahChanged(it) } }
    val quranFont = remember { FontFamily(viewModel.quranTypeface) }
    val rtl = LocalLayoutDirection.current == LayoutDirection.Rtl
    // A long commentary gets the room: reading on (scrolling the text up) folds the ayah away,
    // and scrolling back the other way brings it out again.
    val scroll = rememberScrollState()
    var showAyah by remember { mutableStateOf(true) }
    // Height of the ayah when last shown, in px: what folding it gives back to the text.
    var ayahHeight by remember { mutableIntStateOf(0) }
    LaunchedEffect(state.key, state.primary?.pack) {
        scroll.scrollTo(0)
        showAyah = true
    }
    // Driven by the reader's own scrolling only, never by the scroll position: folding the ayah
    // changes the room the text has, which moves the position by itself. Watching the position,
    // a text only a little longer than the room folded the ayah, then fitted, sprang back to the
    // top, unfolded it, overflowed again, and so on: the sheet shook up and down.
    val foldThreshold = with(androidx.compose.ui.platform.LocalDensity.current) { 24.dp.toPx() }
    val fold = remember(scroll, foldThreshold) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            var travel = 0f
            override fun onPreScroll(available: androidx.compose.ui.geometry.Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): androidx.compose.ui.geometry.Offset {
                val dy = available.y
                if (dy < 0) {
                    // Reading on. Fold only if the text would still need scrolling without the
                    // ayah; otherwise there is nothing to make room for.
                    if (travel > 0) travel = 0f
                    travel += dy
                    if (showAyah && travel < -foldThreshold && scroll.maxValue > ayahHeight + foldThreshold) {
                        showAyah = false
                        travel = 0f
                    }
                } else if (dy > 0) {
                    if (travel < 0) travel = 0f
                    travel += dy
                    if (!showAyah && travel > foldThreshold) {
                        showAyah = true
                        travel = 0f
                    }
                }
                return androidx.compose.ui.geometry.Offset.Zero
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
        // The same header as the word sheet: surah, ayah and juz, with only the two steps to
        // the neighbouring ayat on it.
        com.mfouad.almushaf.core.designsystem.SheetHeader(
            title = state.surah?.let { stringResource(DesignR.string.common_surah_name, it.displayName()) }.orEmpty(),
            subtitle = listOf(
                stringResource(DesignR.string.common_ayah, localizedNumber(state.key?.ayah ?: 0)),
                stringResource(DesignR.string.common_juz, localizedNumber(state.juz)),
            ).joinToString("  ·  "),
            grip = onClose == null,
            tag = "tafsir_reference",
            modifier = Modifier.padding(bottom = 6.dp),
        ) {
            com.mfouad.almushaf.core.designsystem.SheetHeaderAction(AppIcons.ChevronBack, stringResource(R.string.tafsir_previous_ayah), "tafsir_previous", onClick = viewModel::previous)
            com.mfouad.almushaf.core.designsystem.SheetHeaderAction(AppIcons.ChevronForward, stringResource(R.string.tafsir_next_ayah), "tafsir_next", onClick = viewModel::next)
            if (onClose != null) {
                com.mfouad.almushaf.core.designsystem.SheetHeaderAction(AppIcons.Close, stringResource(DesignR.string.common_close), "tafsir_close", onClick = onClose)
            }
        }
        androidx.compose.animation.AnimatedVisibility(visible = showAyah) {
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
                Text(
                    text = state.ayahText,
                    style = TextStyle(fontFamily = quranFont, fontSize = 22.sp, lineHeight = 42.sp, color = MaterialTheme.colorScheme.onSurface),
                    maxLines = 4,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.fillMaxWidth()
                        .onSizeChanged { if (it.height > 0) ayahHeight = it.height }
                        .padding(horizontal = AppTheme.spacing.gutter, vertical = 4.dp).testTag("tafsir_ayah"),
                )
            }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            state.primary?.let { PackPicker(it.pack, viewModel.packs, "tafsir_pick_primary", onPick = { p -> p?.let(viewModel::selectPrimary) }) }
            val found = state.primary?.result as? TextResult.Found
            ListenButton(
                status = speech,
                enabled = found != null,
                onClick = {
                    if (speech == TafsirSpeaker.Status.IDLE) {
                        found?.let { speaker.speak(it.text, state.primary?.pack?.language ?: "ar") }
                    } else {
                        speaker.stop()
                    }
                },
            )
            IconButton(onClick = { viewModel.setFontScale(state.fontScale - 0.1f) }) {
                Icon(AppIcons.TextSmaller, stringResource(R.string.tafsir_smaller_text))
            }
            IconButton(onClick = { viewModel.setFontScale(state.fontScale + 0.1f) }) {
                Icon(AppIcons.TextLarger, stringResource(R.string.tafsir_larger_text))
            }
            TextButton(onClick = onManageLibrary, modifier = Modifier.testTag("tafsir_manage")) { Text(stringResource(R.string.tafsir_manage)) }
        }
        Hairline()
        val primary = state.primary
        val secondary = state.secondary
        if (primary != null) {
            BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                if (secondary == null) {
                    Pane(primary, state.fontScale, viewModel::retry, Modifier.fillMaxSize().nestedScroll(fold), showTitle = false, scroll = scroll)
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
            Icon(AppIcons.ChevronDown, null, tint = MaterialTheme.colorScheme.primary)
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
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TafsirSidePane(key: AyahKey, onClose: () -> Unit, onAyahChanged: (AyahKey) -> Unit, onManageLibrary: () -> Unit, modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow, modifier = modifier.width(400.dp).fillMaxHeight()) {
        Row {
            VerticalDivider()
            // Beside the page, at the screen's edge: clear of the bars, also while the reader hides them.
            val insets = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
                .only(WindowInsetsSides.Vertical + WindowInsetsSides.End)
            TafsirPanel(key, onClose, Modifier.fillMaxSize().windowInsetsPadding(insets), onAyahChanged, onManageLibrary)
        }
    }
}

/** Listen, or stop while the commentary is being read (or the voice is starting). */
@Composable
private fun ListenButton(status: TafsirSpeaker.Status, enabled: Boolean, onClick: () -> Unit) {
    val active = status == TafsirSpeaker.Status.SPEAKING || status == TafsirSpeaker.Status.PREPARING
    androidx.compose.material3.FilledTonalButton(
        onClick = onClick,
        enabled = enabled || active,
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 14.dp, vertical = 6.dp),
        colors = if (active) {
            androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                containerColor = AppTheme.colors.primary,
                contentColor = AppTheme.colors.onPrimary,
            )
        } else {
            androidx.compose.material3.ButtonDefaults.filledTonalButtonColors(
                containerColor = AppTheme.colors.primarySoft,
                contentColor = AppTheme.colors.primary,
            )
        },
        modifier = Modifier.padding(horizontal = 4.dp).testTag(if (active) "tafsir_stop_listening" else "tafsir_listen"),
    ) {
        if (status == TafsirSpeaker.Status.PREPARING) {
            CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = AppTheme.colors.onPrimary)
        } else {
            Icon(if (active) AppIcons.Stop else AppIcons.Volume, null, Modifier.size(18.dp))
        }
        androidx.compose.foundation.layout.Spacer(Modifier.size(6.dp))
        Text(stringResource(if (active) R.string.tafsir_stop_listening else R.string.tafsir_listen))
    }
}
