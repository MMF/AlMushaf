package com.mfouad.almushaf.core.designsystem

import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * The app's card: a white (or night) surface on the paper, a hairline instead of a shadow, and
 * a light sink when pressed.
 */
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    color: Color = AppTheme.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.large
    val border = Modifier.border(1.dp, AppTheme.colors.divider, shape)
    if (onClick != null) {
        val interaction = remember { MutableInteractionSource() }
        Surface(
            onClick = onClick,
            modifier = modifier.pressScale(interaction).then(border),
            shape = shape,
            color = color,
            interactionSource = interaction,
        ) {
            Column(content = content)
        }
    } else {
        Surface(modifier = modifier.then(border), shape = shape, color = color) {
            Column(content = content)
        }
    }
}

/**
 * The large title at the top of a section of the app, with an optional quiet line under it and
 * actions at the end. Leaves room for the status bar.
 */
@Composable
fun ScreenHeader(
    title: String,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    actions: @Composable RowScope.() -> Unit = {},
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.statusBars.union(WindowInsets.displayCutout).only(WindowInsetsSides.Top))
            .padding(start = AppTheme.spacing.gutter, end = AppTheme.spacing.sm, top = AppTheme.spacing.lg, bottom = AppTheme.spacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MaterialTheme.typography.headlineLarge,
                color = AppTheme.colors.text,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.semantics { heading() },
            )
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary, maxLines = 1)
            }
        }
        actions()
    }
}

/** A section's title: a gold diamond, the title, and room for one action at the end. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier, trailing: @Composable (() -> Unit)? = null) {
    val gold = AppTheme.colors.gold
    Row(
        modifier = modifier.fillMaxWidth().heightIn(min = 32.dp).padding(horizontal = AppTheme.spacing.gutter),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(AppTheme.spacing.sm),
    ) {
        Canvas(Modifier.size(8.dp)) { drawDiamond(Offset(size.width / 2, size.height / 2), size.width / 2, gold) }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.text,
            modifier = Modifier.weight(1f).semantics { heading() },
        )
        trailing?.invoke()
    }
}

/** Number in an eight-point star; see [StarBadge]. Kept under its old name for existing lists. */
@Composable
fun NumberBadge(text: String, modifier: Modifier = Modifier, size: Dp = 44.dp) = StarBadge(text, modifier, size)

/** An icon on a soft round field: the leading mark of cards and tiles. */
@Composable
fun IconDisc(
    icon: ImageVector,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    field: Color = AppTheme.colors.primarySoft,
    tint: Color = AppTheme.colors.primary,
) {
    Box(modifier.size(size).clip(CircleShape).background(field), contentAlignment = Alignment.Center) {
        androidx.compose.material3.Icon(icon, null, tint = tint, modifier = Modifier.size(size * 0.5f))
    }
}

/**
 * Progress as a gold arc on a quiet ring. The arc moves to a new value on a spring, so the ring
 * visibly fills when progress changes.
 */
@Composable
fun ProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 72.dp,
    stroke: Dp = 6.dp,
    color: Color = AppTheme.colors.gold,
    track: Color = AppTheme.colors.raised,
    content: @Composable BoxScope.() -> Unit = {},
) {
    val animated by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = Motion.spatial(),
        label = "ring",
    )
    Box(modifier = modifier.size(size), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(size)) {
            val w = stroke.toPx()
            val inset = w / 2
            val arcSize = Size(this.size.width - w, this.size.height - w)
            drawArc(track, -90f, 360f, false, Offset(inset, inset), arcSize, style = Stroke(w))
            if (animated > 0f) {
                drawArc(
                    color, -90f, 360f * animated, false, Offset(inset, inset), arcSize,
                    style = Stroke(w, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

/** Progress as a thin gold line; fills on the same spring as [ProgressRing]. */
@Composable
fun ProgressLine(
    progress: Float,
    modifier: Modifier = Modifier,
    color: Color = AppTheme.colors.gold,
    track: Color = AppTheme.colors.raised,
    height: Dp = 4.dp,
) {
    val animated by animateFloatAsState(progress.coerceIn(0f, 1f), Motion.spatial(), label = "line")
    Box(modifier.fillMaxWidth().height(height).clip(CircleShape).background(track)) {
        Box(Modifier.fillMaxWidth(animated).height(height).clip(CircleShape).background(color))
    }
}

@Composable
fun Hairline(modifier: Modifier = Modifier) {
    Box(modifier.fillMaxWidth().height(1.dp).background(AppTheme.colors.divider))
}

/** A grey block standing in for content that is still loading. */
@Composable
fun Skeleton(modifier: Modifier = Modifier) {
    Box(modifier.clip(MaterialTheme.shapes.small).background(AppTheme.colors.raised))
}

/**
 * The top bar of a screen opened from another: a back arrow, the title in the display face,
 * and room for actions. Sits on the page's own background.
 */
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun AppTopBar(
    title: String,
    onBack: (() -> Unit)?,
    modifier: Modifier = Modifier,
    actions: @Composable RowScope.() -> Unit = {},
) {
    androidx.compose.material3.TopAppBar(
        title = { Text(title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        modifier = modifier,
        navigationIcon = {
            if (onBack != null) {
                androidx.compose.material3.IconButton(onClick = onBack) {
                    androidx.compose.material3.Icon(AppIcons.ArrowBack, androidx.compose.ui.res.stringResource(R.string.common_back))
                }
            }
        },
        actions = actions,
        colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(
            containerColor = AppTheme.colors.background,
            scrolledContainerColor = AppTheme.colors.background,
            titleContentColor = AppTheme.colors.text,
            navigationIconContentColor = AppTheme.colors.text,
            actionIconContentColor = AppTheme.colors.text,
        ),
    )
}

/**
 * One of a set of choices, as a pill: the app's brown when it is the one chosen, a quiet fill
 * otherwise. Takes what Material's filter chip takes, so it can stand in for one.
 */
@Composable
fun AppFilterChip(
    selected: Boolean,
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    androidx.compose.material3.FilterChip(
        selected = selected,
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = CircleShape,
        border = null,
        colors = androidx.compose.material3.FilterChipDefaults.filterChipColors(
            containerColor = colors.raised,
            labelColor = colors.text,
            iconColor = colors.textSecondary,
            selectedContainerColor = colors.primary,
            selectedLabelColor = colors.onPrimary,
            selectedLeadingIconColor = colors.onPrimary,
            selectedTrailingIconColor = colors.onPrimary,
        ),
    )
}

/** An action offered as a pill, in the same family as [AppFilterChip]. */
@Composable
fun AppAssistChip(
    onClick: () -> Unit,
    label: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
) {
    val colors = AppTheme.colors
    androidx.compose.material3.AssistChip(
        onClick = onClick,
        label = label,
        modifier = modifier,
        enabled = enabled,
        leadingIcon = leadingIcon,
        trailingIcon = trailingIcon,
        shape = CircleShape,
        border = null,
        colors = androidx.compose.material3.AssistChipDefaults.assistChipColors(
            containerColor = colors.raised,
            labelColor = colors.text,
            leadingIconContentColor = colors.primary,
            trailingIconContentColor = colors.textSecondary,
        ),
    )
}

/**
 * What a screen shows when it has nothing yet: a symbol on a soft field, a line saying so, a
 * quieter line saying what would put something here, and optionally the action that does.
 */
@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    modifier: Modifier = Modifier,
    body: String? = null,
    action: @Composable (() -> Unit)? = null,
) {
    Column(
        modifier.fillMaxWidth().padding(horizontal = AppTheme.spacing.xl, vertical = AppTheme.spacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        IconDisc(icon, size = 72.dp)
        Text(
            title,
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.text,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center,
            modifier = Modifier.padding(top = AppTheme.spacing.lg),
        )
        if (body != null) {
            Text(
                body,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                modifier = Modifier.padding(top = AppTheme.spacing.xs),
            )
        }
        if (action != null) {
            Box(Modifier.padding(top = AppTheme.spacing.lg)) { action() }
        }
    }
}

