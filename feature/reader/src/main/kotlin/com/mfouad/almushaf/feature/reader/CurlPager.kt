package com.mfouad.almushaf.feature.reader

import androidx.compose.animation.core.Animatable
import kotlinx.coroutines.CoroutineStart
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.unit.dp
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.zIndex
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Holds which screen of the mushaf is showing and the state of a page turn in progress.
 * A "screen" is one page, or two facing pages in the tablet layout.
 */
@Stable
class PageTurnState(initial: Int, val count: Int) {
    var current by mutableIntStateOf(initial.coerceIn(0, (count - 1).coerceAtLeast(0)))
        private set

    /** +1 while turning towards the next screen, -1 towards the previous one, 0 at rest. */
    var direction by mutableIntStateOf(0)
        internal set

    /**
     * How far the turning leaf has travelled, 0 (flat) to 1 (turned over). Turning back is
     * the forward turn of the previous screen played in reverse, so it runs from 1 down to 0.
     */
    internal val progress = Animatable(0f)

    /** Where the finger is, as a fraction of the height; bends the fold line towards it. */
    internal var touchY by mutableFloatStateOf(0.5f)

    val isTurning: Boolean get() = direction != 0

    fun canTurn(dir: Int): Boolean = if (dir > 0) current < count - 1 else current > 0

    // The turn whose animation is still running: whether it completes, and which one it is, so a
    // turn finished early is never applied a second time when its animation ends or is cut off.
    private var settleComplete: Boolean? = null
    private var settleToken = 0

    /**
     * Ends at once a turn that is still animating, as if its animation had finished. A new drag
     * or tap calls it first: without it, turning again within the animation cut that animation off
     * before the page counter moved, and quick successive turns stayed on the same page.
     */
    fun finishSettling() {
        val complete = settleComplete ?: return
        if (complete) current += direction
        direction = 0
        settleComplete = null
    }

    /** Goes straight to a screen without animation. */
    suspend fun jumpTo(screen: Int) {
        settleComplete = null
        settleToken++
        progress.snapTo(0f)
        direction = 0
        current = screen.coerceIn(0, count - 1)
    }

    internal suspend fun begin(dir: Int) {
        direction = dir
        progress.snapTo(if (dir > 0) 0f else 1f)
    }

    /** Finishes or cancels the turn in progress. @return true when the screen changed */
    internal suspend fun settle(complete: Boolean, animate: Boolean): Boolean {
        val dir = direction
        if (dir == 0) return false
        val target = if ((dir > 0) == complete) 1f else 0f
        val token = ++settleToken
        settleComplete = complete
        try {
            if (animate) progress.animateTo(target, tween(durationMillis = TURN_MS, easing = TurnEasing)) else progress.snapTo(target)
        } finally {
            // Also when the animation is cut off by the next turn: the turn still counts.
            if (token == settleToken) finishSettling()
        }
        if (token == settleToken) progress.snapTo(0f)
        return complete
    }

    /** Turns one screen with the full animation, as a tap on the page edge does. */
    suspend fun animateTurn(dir: Int, animate: Boolean = true): Boolean {
        finishSettling()
        if (isTurning || !canTurn(dir)) return false
        touchY = 0.5f
        begin(dir)
        return settle(complete = true, animate = animate)
    }

    private companion object {
        const val TURN_MS = 420
        val TurnEasing = CubicBezierEasing(0.3f, 0f, 0.2f, 1f)
    }
}

/**
 * Pages that turn like paper. The leaf follows the finger, bends along a fold line, shows its
 * slightly darker back and throws a soft shadow on the page beneath. A mushaf reads right to
 * left, so the free edge of a page is on the left: dragging it to the right turns to the next
 * page, dragging right to left brings the previous page back.
 *
 * @param spread two facing pages per screen: the left-hand leaf turns over the spine, like a book
 * @param curl false draws no fold, so a completed drag simply swaps the page ("None" style)
 * @param onTurned called after a completed turn made by hand or by [PageTurnState.animateTurn]
 */
@Composable
fun CurlPager(
    state: PageTurnState,
    spread: Boolean,
    curl: Boolean,
    paper: Color,
    darkPage: Boolean,
    onTurned: (screen: Int) -> Unit,
    modifier: Modifier = Modifier,
    screen: @Composable (index: Int) -> Unit,
) {
    val scope = rememberCoroutineScope()
    val under = rememberGraphicsLayer()
    val direction = state.direction

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(state, curl) {
                val tracker = VelocityTracker()
                var dragged = 0f
                var firstMs = -1L
                var lastMs = 0L
                detectHorizontalDragGestures(
                    onDragStart = { start ->
                        state.finishSettling()
                        tracker.resetTracking()
                        dragged = 0f
                        firstMs = -1L
                        state.touchY = (start.y / size.height).coerceIn(0f, 1f)
                    },
                    onDragEnd = {
                        val velocity = tracker.calculateVelocity().x
                        val dir = state.direction
                        if (dir != 0) {
                            // From the finger, not the drawn leaf: that follows a frame or more behind,
                            // and a quick flick ends before it has moved at all.
                            val travelled = if (dragged * dir < 0) 0f else (abs(dragged) / (size.width * DRAG_SPAN)).coerceIn(0f, 1f)
                            // A fast fling completes the turn; a slow drag completes only past halfway.
                            // The tracker needs several samples; a quick flick may give it too few and
                            // read as standing still, so its average speed counts too.
                            val elapsed = lastMs - firstMs
                            val average = if (firstMs >= 0 && elapsed > 0) dragged * 1000f / elapsed else 0f
                            val fling = velocity * dir > FLING_PX_PER_S || (velocity * dir >= 0 && average * dir > FLING_PX_PER_S)
                            val against = velocity * dir < -FLING_PX_PER_S
                            val complete = !against && (fling || travelled > 0.5f)
                            // Undispatched: the turn must be on record before the next drag can start, which a
                            // quick reader's next flick may do within the same frame.
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { if (state.settle(complete, animate = curl)) onTurned(state.current) }
                        }
                    },
                    onDragCancel = { scope.launch(start = CoroutineStart.UNDISPATCHED) { state.settle(complete = false, animate = curl) } },
                ) { change, dx ->
                    tracker.addPosition(change.uptimeMillis, change.position)
                    if (firstMs < 0) firstMs = change.previousUptimeMillis
                    lastMs = change.uptimeMillis
                    dragged += dx
                    state.touchY = (change.position.y / size.height).coerceIn(0f, 1f)
                    if (state.direction == 0 && abs(dragged) > 0f) {
                        val dir = if (dragged > 0) 1 else -1
                        if (state.canTurn(dir)) {
                            // Set now, not in the launched coroutine: a quick flick can end before
                            // that runs, and would then turn nothing.
                            state.direction = dir
                            scope.launch(start = CoroutineStart.UNDISPATCHED) { state.begin(dir) }
                        }
                    }
                    val dir = state.direction
                    if (dir != 0) {
                        val travel = (abs(dragged) / (size.width * DRAG_SPAN)).coerceIn(0f, 1f)
                        // Dragging back past the start cancels rather than turning the other way.
                        val signed = if (dragged * dir < 0) 0f else travel
                        scope.launch { state.progress.snapTo(if (dir > 0) signed else 1f - signed) }
                    }
                }
            },
    ) {
        // Neighbours stay composed (but undrawn) so a turn never waits for a page to load.
        // The key must be the loop's only content: anything else there (a `continue`, say) gives each
        // round a group of its own, and every turn then rebuilds all three pages, blank at first.
        val first = (state.current - 1).coerceAtLeast(0)
        val last = (state.current + 1).coerceAtMost(state.count - 1)
        for (index in first..last) {
            key(index) {
                val leaf = if (direction > 0) state.current else state.current - 1
                val beneath = if (direction > 0) state.current + 1 else state.current
                val role = when {
                    direction == 0 -> if (index == state.current) Role.FLAT else Role.HIDDEN
                    index == leaf -> Role.LEAF
                    index == beneath -> Role.BENEATH
                    else -> Role.HIDDEN
                }
                Box(
                    Modifier
                        .fillMaxSize()
                        // The page in view is on top so it, not an undrawn neighbour, receives touches.
                        .zIndex(if (role == Role.LEAF || role == Role.FLAT) 1f else 0f)
                        // Undrawn neighbours are not announced by screen readers either.
                        .then(if (role == Role.HIDDEN) Modifier.clearAndSetSemantics { } else Modifier)
                        .drawWithContent {
                            when (role) {
                                Role.FLAT -> drawContent()
                                Role.HIDDEN -> Unit
                                Role.BENEATH -> {
                                    // Recorded so the turning leaf can show this screen on its back (book layout).
                                    under.record { this@drawWithContent.drawContent() }
                                    drawLayer(under)
                                }
                                Role.LEAF -> if (curl) {
                                    drawLeaf(state.progress.value, state.touchY, spread, paper, darkPage, under)
                                } else {
                                    drawContent()
                                }
                            }
                        },
                ) { screen(index) }
            }
        }
    }
}

private enum class Role { FLAT, HIDDEN, LEAF, BENEATH }

/** Fraction of the width a finger travels for a full turn. */
private const val DRAG_SPAN = 0.8f
private const val FLING_PX_PER_S = 900f

/**
 * Draws the leaf being turned at [t] (0 flat, 1 turned over).
 *
 * The fold line starts at the free (left) edge and travels to the spine. What lies on the
 * spine side of it stays flat; what lies on the free side is lifted and shown mirrored over
 * the fold, as the back of the paper.
 */
private fun ContentDrawScope.drawLeaf(t: Float, touchY: Float, spread: Boolean, paper: Color, darkPage: Boolean, under: GraphicsLayer) {
    val w = size.width
    val h = size.height
    val spine = if (spread) w / 2f else w
    val foldX = t * spine
    if (foldX <= 0.5f) {
        drawContent()
        return
    }
    val shade = if (darkPage) 0.55f else 0.22f

    if (spread) {
        // Book layout: a straight fold, and the back of the leaf is the right-hand page of the next screen.
        clipRect(left = foldX, top = 0f, right = w, bottom = h) { this@drawLeaf.drawContent() }
        val flapRight = minOf(2f * foldX, w)
        clipRect(left = foldX, top = 0f, right = flapRight, bottom = h) {
            translate(left = 2f * (foldX - spine)) { drawLayer(under) }
            // The back catches less light until it lies flat.
            drawRect(Color.Black.copy(alpha = 0.10f * (1f - t)))
            drawRect(
                Brush.horizontalGradient(
                    listOf(Color.Black.copy(alpha = shade * 0.9f), Color.Transparent),
                    startX = foldX, endX = foldX + (flapRight - foldX) * 0.45f,
                ),
            )
        }
        drawEdgeShadows(foldX, flapRight, w, h, shade, 1f - t)
        return
    }

    // Single page: the fold leans towards the finger and straightens as the turn completes.
    val angle = (touchY - 0.5f) * 0.5f * (1f - t)
    val dir = Offset(sin(angle), cos(angle))
    val normal = Offset(cos(angle), -sin(angle)) // points to the spine side
    val f = Offset(foldX, touchY * h)
    val far = (w + h) * 2f
    fun halfPlane(sign: Float) = Path().apply {
        val a = f + dir * far
        val b = f - dir * far
        moveTo(a.x, a.y)
        lineTo(b.x, b.y)
        lineTo(b.x + normal.x * far * sign, b.y + normal.y * far * sign)
        lineTo(a.x + normal.x * far * sign, a.y + normal.y * far * sign)
        close()
    }
    val flatSide = halfPlane(1f)
    val liftedSide = halfPlane(-1f)

    clipPath(flatSide) { this@drawLeaf.drawContent() }

    // Shadow the fold throws on the page beneath, on the lifted side.
    clipPath(liftedSide) {
        drawRect(
            Brush.linearGradient(
                listOf(Color.Black.copy(alpha = shade * 0.8f), Color.Transparent),
                start = f, end = f - normal * 22.dp.toPx(),
            ),
        )
    }

    // The back of the paper: the lifted part mirrored across the fold, kept inside the page.
    val reflect = Matrix().apply {
        // Reflection across the line through f with unit normal n: p' = p - 2((p - f)·n)n
        val nx = normal.x
        val ny = normal.y
        values[Matrix.ScaleX] = 1f - 2f * nx * nx
        values[Matrix.SkewX] = -2f * nx * ny
        values[Matrix.SkewY] = -2f * nx * ny
        values[Matrix.ScaleY] = 1f - 2f * ny * ny
        val d = 2f * (f.x * nx + f.y * ny)
        values[Matrix.TranslateX] = d * nx
        values[Matrix.TranslateY] = d * ny
    }
    val backColor = if (darkPage) lerpColor(paper, Color.White, 0.06f) else lerpColor(paper, Color.Black, 0.07f)
    val flapWidth = foldX
    clipRect(0f, 0f, w, h) {
        clipPath(flatSide) {
            withTransform({ transform(reflect) }) {
                clipRect(0f, 0f, w, h) {
                    clipPath(liftedSide) {
                        drawRect(backColor)
                        // Darker in the crease, lighter towards the free edge.
                        drawRect(
                            Brush.linearGradient(
                                listOf(Color.Black.copy(alpha = shade), Color.Transparent, Color.White.copy(alpha = if (darkPage) 0.03f else 0.10f)),
                                start = f, end = f - normal * (flapWidth * 0.9f).coerceAtLeast(1f),
                            ),
                        )
                    }
                }
            }
            // Soft shadow cast on the flat page just beyond the free edge of the flap.
            val edge = f + normal * flapWidth
            drawRect(
                Brush.linearGradient(
                    listOf(Color.Transparent, Color.Black.copy(alpha = shade * 0.9f * (1f - t * 0.5f)), Color.Transparent),
                    start = edge - normal * 3.dp.toPx(), end = edge + normal * 26.dp.toPx(),
                ),
                topLeft = Offset(edge.x - 6.dp.toPx() - abs(dir.x) * h, 0f),
                size = androidx.compose.ui.geometry.Size(40.dp.toPx() + 2f * abs(dir.x) * h, h),
            )
        }
    }
}

private fun ContentDrawScope.drawEdgeShadows(foldX: Float, flapRight: Float, w: Float, h: Float, shade: Float, lift: Float) {
    // On the page beneath, beside the fold.
    val reach = 22.dp.toPx()
    drawRect(
        Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = shade * 0.8f)), startX = foldX - reach, endX = foldX),
        topLeft = Offset(foldX - reach, 0f), size = androidx.compose.ui.geometry.Size(reach, h),
    )
    // On the flat page, beyond the free edge of the leaf.
    if (flapRight < w) {
        val cast = 26.dp.toPx()
        drawRect(
            Brush.horizontalGradient(listOf(Color.Black.copy(alpha = shade * 0.9f * (0.4f + 0.6f * lift)), Color.Transparent), startX = flapRight, endX = flapRight + cast),
            topLeft = Offset(flapRight, 0f), size = androidx.compose.ui.geometry.Size(cast, h),
        )
    }
}

private fun lerpColor(a: Color, b: Color, f: Float): Color = androidx.compose.ui.graphics.lerp(a, b, f)
