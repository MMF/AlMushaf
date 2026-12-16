package com.mfouad.almushaf

import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.designsystem.AppIcons
import com.mfouad.almushaf.core.designsystem.AppTheme
import com.mfouad.almushaf.core.designsystem.Haptics
import com.mfouad.almushaf.core.designsystem.Motion
import com.mfouad.almushaf.core.designsystem.localizedNumber
import com.mfouad.almushaf.core.designsystem.pressScale
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

/** A section of the bar; [filled] is its icon when it is the one open. */
internal data class NavItem(val key: String, val label: Int, val icon: ImageVector, val filled: ImageVector, val tag: String)

/** What the centre button's long-press menu offers. */
internal enum class MushafShortcut { LAST_READ, BOOKMARKS, GO_TO }

/** Today's wird as a fraction, for the ring around the bar's centre button. */
@HiltViewModel
class NavBarViewModel @Inject constructor(khatmat: KhatmahRepository) : ViewModel() {
    /** 0..1 of what today's portion asks; null when no khatmah is running. */
    val wirdProgress: StateFlow<Float?> = khatmat.all
        .map { all ->
            val status = all.firstOrNull { !it.khatmah.finished } ?: return@map null
            val asked = status.pagesReadToday + status.portion.pagesToday
            if (status.portion.doneToday || asked == 0) 1f else status.pagesReadToday.toFloat() / asked
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)
}

// The bar's measures. The centre button is 52 across and a third of it stands above the bar's
// edge; the edge rises around it in a bump, leaving a little of the bar's colour all round.
private val BarHeight = 70.dp
private val ButtonSize = 52.dp
private val ButtonAbove = 17.dp
private val RingWidth = 3.dp
private val RingGap = 2.dp
private val BumpClearance = 7.dp
private val RingOuter = ButtonSize / 2 + RingGap + RingWidth
private val BumpRadius = RingOuter + BumpClearance

/** How far the bump reaches above the bar's flat edge. */
private val BumpRise = BumpRadius - (ButtonSize / 2 - ButtonAbove)
private val BumpHalfWidth = 66.dp
private val PillWidth = 60.dp
private val PillHeight = 32.dp

/**
 * The app's main navigation bar; also shown inside the reader with its bars.
 *
 * Four sections with a soft pill that slides under the one open, and in the middle the mushaf:
 * a round button raised a third above the bar, seated in a rise of the bar's own edge, with a
 * thin gold ring that fills with today's wird. A tap on it opens the page last read; a long
 * press offers the other ways in.
 *
 * The bar is laid out at its flat height; the rise is drawn above that, over whatever is there.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun MainNavBar(
    items: List<NavItem>,
    /** Index of the centre (mushaf) item. */
    centre: Int,
    selectedIndex: Int,
    onOpen: (Int) -> Unit,
    onShortcut: (MushafShortcut) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NavBarViewModel = hiltViewModel(),
) {
    val colors = AppTheme.colors
    val wird by viewModel.wirdProgress.collectAsStateWithLifecycle()
    // The bar's colour runs to every edge; its sections stand clear of the system's bar below
    // and, in landscape, of the cutout and the three buttons at the sides.
    val direction = LocalLayoutDirection.current
    val insets = WindowInsets.navigationBars.union(WindowInsets.displayCutout).asPaddingValues()
    val bottomInset = insets.calculateBottomPadding()
    val leftInset = insets.calculateLeftPadding(direction)
    val rightInset = insets.calculateRightPadding(direction)
    val sides = PaddingValues.Absolute(left = leftInset, right = rightInset)

    BoxWithConstraints(
        modifier
            .fillMaxWidth()
            // Laid out without the rise, which is then drawn above the bar's own box.
            .layout { measurable, constraints ->
                val placeable = measurable.measure(constraints)
                val rise = BumpRise.roundToPx()
                layout(placeable.width, placeable.height - rise) { placeable.place(0, -rise) }
            }
            .height(BumpRise + BarHeight + bottomInset)
            .drawBehind {
                val top = BumpRise.toPx()
                val cx = (leftInset.toPx() + size.width - rightInset.toPx()) / 2
                val half = BumpHalfWidth.toPx()
                val peak = 0.5.dp.toPx()
                // The bar's top edge: flat, rising smoothly over the button, flat again.
                fun edge(into: Path) {
                    into.moveTo(0f, top)
                    into.lineTo(cx - half, top)
                    into.cubicTo(cx - half * 0.62f, top, cx - half * 0.52f, peak, cx, peak)
                    into.cubicTo(cx + half * 0.52f, peak, cx + half * 0.62f, top, cx + half, top)
                    into.lineTo(size.width, top)
                }
                val line = Path().apply { edge(this) }
                // A very soft shadow lying just above the edge.
                for (i in 1..5) {
                    translate(0f, -i.dp.toPx()) {
                        drawPath(line, colors.primaryDark.copy(alpha = 0.05f - i * 0.008f), style = Stroke(2.dp.toPx()))
                    }
                }
                val body = Path().apply {
                    edge(this)
                    lineTo(size.width, size.height)
                    lineTo(0f, size.height)
                    close()
                }
                drawPath(body, colors.surface)
                drawPath(line, colors.divider, style = Stroke(1.dp.toPx()))
            }
            .padding(sides)
            .selectableGroup(),
    ) {
        val itemWidth = maxWidth / items.size
        // The pill under the open section slides from one to the next.
        if (selectedIndex >= 0 && selectedIndex != centre) {
            val x by animateDpAsState(itemWidth * selectedIndex + (itemWidth - PillWidth) / 2, Motion.spatial(), label = "navPill")
            Box(
                Modifier.offset(x = x, y = BumpRise + 8.dp).size(PillWidth, PillHeight).clip(CircleShape).background(colors.primarySoft),
            )
        }
        Row(Modifier.padding(top = BumpRise).fillMaxWidth().height(BarHeight)) {
            items.forEachIndexed { index, item ->
                if (index == centre) {
                    MushafButton(
                        item = item,
                        selected = index == selectedIndex,
                        wird = wird,
                        onClick = { onOpen(index) },
                        onShortcut = onShortcut,
                        modifier = Modifier.weight(1f),
                    )
                } else {
                    TabItem(item, selected = index == selectedIndex, onClick = { onOpen(index) }, modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

@Composable
private fun TabItem(item: NavItem, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val colors = AppTheme.colors
    val tint by animateColorAsState(if (selected) colors.primary else colors.textSecondary, Motion.fade(), label = "navTint")
    Column(
        modifier.fillMaxHeight().selectable(selected = selected, role = Role.Tab, onClick = onClick).testTag(item.tag),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(Modifier.padding(top = 8.dp).height(PillHeight), contentAlignment = Alignment.Center) {
            Icon(if (selected) item.filled else item.icon, null, tint = tint, modifier = Modifier.size(24.dp))
        }
        Text(
            stringResource(item.label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            color = if (selected) colors.text else colors.textSecondary,
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 4.dp),
        )
    }
}

/** The raised centre button with its wird ring and its label on the line of the other labels. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun MushafButton(
    item: NavItem,
    selected: Boolean,
    wird: Float?,
    onClick: () -> Unit,
    onShortcut: (MushafShortcut) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = AppTheme.colors
    val haptic = LocalHapticFeedback.current
    val interaction = remember { MutableInteractionSource() }
    var menu by remember { mutableStateOf(false) }
    val progress by animateFloatAsState((wird ?: 0f).coerceIn(0f, 1f), Motion.spatial(), label = "wirdRing")
    val name = stringResource(R.string.nav_mushaf_continue)
    val state = wird?.let { stringResource(R.string.nav_wird_progress, localizedNumber((it * 100).toInt())) }
    val menuLabel = stringResource(R.string.nav_mushaf_menu)
    val touch = RingOuter * 2 + 4.dp

    Box(modifier.fillMaxHeight(), contentAlignment = Alignment.TopCenter) {
        Box(
            Modifier
                // Its centre sits where a third of the button is above the bar's edge.
                .offset(y = ButtonSize / 2 - ButtonAbove - touch / 2)
                .size(touch)
                .pressScale(interaction, 0.93f)
                .clip(CircleShape)
                .combinedClickable(
                    interactionSource = interaction,
                    indication = null,
                    role = Role.Tab,
                    onClickLabel = name,
                    onLongClickLabel = menuLabel,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menu = true
                    },
                    onClick = {
                        Haptics.tick(haptic)
                        onClick()
                    },
                )
                .semantics {
                    contentDescription = name
                    this.selected = selected
                    if (state != null) stateDescription = state
                }
                .testTag(item.tag),
            contentAlignment = Alignment.Center,
        ) {
            // The ring: a pale track, and a darker arc from the top, clockwise, for today's wird.
            Box(
                Modifier.size(RingOuter * 2).drawBehind {
                    val w = RingWidth.toPx()
                    val inset = w / 2
                    val arc = Size(size.width - w, size.height - w)
                    drawArc(colors.goldSoft, -90f, 360f, false, Offset(inset, inset), arc, style = Stroke(w))
                    if (progress > 0f) {
                        drawArc(colors.gold, -90f, 360f * progress, false, Offset(inset, inset), arc, style = Stroke(w, cap = StrokeCap.Round))
                    }
                },
            )
            Box(
                Modifier.size(ButtonSize).clip(CircleShape).background(Brush.verticalGradient(listOf(colors.heroTop, colors.heroBottom))),
                contentAlignment = Alignment.Center,
            ) {
                Icon(item.icon, null, tint = colors.onHero, modifier = Modifier.size(26.dp))
            }
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }, containerColor = colors.surface) {
                listOf(
                    Triple(MushafShortcut.LAST_READ, R.string.nav_menu_last_read, AppIcons.History),
                    Triple(MushafShortcut.BOOKMARKS, R.string.nav_menu_bookmarks, AppIcons.Bookmark),
                    Triple(MushafShortcut.GO_TO, R.string.nav_menu_go_to, AppIcons.Jump),
                ).forEach { (shortcut, label, icon) ->
                    DropdownMenuItem(
                        leadingIcon = { Icon(icon, null, tint = colors.primary) },
                        text = { Text(stringResource(label)) },
                        onClick = {
                            menu = false
                            onShortcut(shortcut)
                        },
                        modifier = Modifier.testTag("nav_mushaf_${shortcut.name.lowercase()}"),
                    )
                }
            }
        }
        // On the line of the other labels, a little bolder. The button above already says it to TalkBack.
        Text(
            stringResource(item.label),
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = colors.text,
            maxLines = 1,
            softWrap = false,
            modifier = Modifier.padding(top = 8.dp + PillHeight + 4.dp).clearAndSetSemantics {},
        )
    }
}
