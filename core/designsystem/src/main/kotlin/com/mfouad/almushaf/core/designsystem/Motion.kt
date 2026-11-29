package com.mfouad.almushaf.core.designsystem

import android.provider.Settings
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

/**
 * How the app moves. Three durations, one easing curve and two springs, so everything shares a
 * rhythm. Springs carry things that have a place (sheets, cards, the player, shared elements)
 * and are damped enough never to overshoot visibly; tweens carry fades and colour.
 *
 * Nothing in the reader itself springs. Everything stays between 150 and 350 ms.
 */
object Motion {
    const val QUICK = 150
    const val STANDARD = 240
    const val EMPHASIZED = 320

    /** Delay between one list item entering and the next. */
    const val STAGGER = 35

    /** Starts at once and settles slowly. */
    val Easing = CubicBezierEasing(0.2f, 0f, 0f, 1f)

    /** Gathers speed and loses it again: for a move that should be seen from start to end. */
    val EaseInOut = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

    /** Position and size: sheets, cards, the player, shared elements. Settles in about 300 ms. */
    fun <T> spatial(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.9f, stiffness = 420f)

    /** One thing growing into another across the screen (shared elements). Settles in about 350 ms. */
    fun <T> container(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.92f, stiffness = 260f)

    /** The same, growing: a short wait while the destination is laid out, then the move. */
    fun <T> containerOpen(): FiniteAnimationSpec<T> = tween(300, delayMillis = 90, easing = EaseInOut)

    /** Small things that follow a finger or a selection: indicators, press feedback. */
    fun <T> quickSpring(): FiniteAnimationSpec<T> = spring(dampingRatio = 0.85f, stiffness = 900f)

    fun <T> fade(): FiniteAnimationSpec<T> = tween(STANDARD, easing = Easing)
    fun <T> quick(): FiniteAnimationSpec<T> = tween(QUICK, easing = Easing)
    fun <T> emphasized(): FiniteAnimationSpec<T> = tween(EMPHASIZED, easing = Easing)
}

/**
 * True when the system's "remove animations" setting is on. Compose already ends its
 * animations at once in that case; this lets decorative motion (staggers, celebrations) be
 * skipped altogether.
 */
@Composable
fun reducedMotion(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) {
        Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
    }
}

/** A light sink under the finger for cards and tiles. */
fun Modifier.pressScale(interactionSource: InteractionSource, pressedScale: Float = 0.97f): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(if (pressed) pressedScale else 1f, Motion.quickSpring(), label = "press")
    graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

/** Whether a screen's first items have already made their entrance. */
@Stable
class EnterStagger internal constructor(done: Boolean) {
    var done by mutableStateOf(done)
        internal set
}

/**
 * The items on screen when a list first appears rise into place one after another; anything
 * scrolled into view later simply appears. Survives rotation and coming back to the screen.
 */
@Composable
fun rememberEnterStagger(): EnterStagger {
    var played by rememberSaveable { mutableStateOf(false) }
    val reduced = reducedMotion()
    val state = remember { EnterStagger(done = played || reduced) }
    LaunchedEffect(state) {
        if (!state.done) {
            delay(Motion.STAGGER * MAX_STAGGERED + Motion.STANDARD + 100L)
            state.done = true
            played = true
        }
    }
    return state
}

private const val MAX_STAGGERED = 8

fun Modifier.staggeredEnter(state: EnterStagger, index: Int): Modifier = composed {
    if (state.done) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(Motion.STAGGER.toLong() * index.coerceIn(0, MAX_STAGGERED))
        progress.animateTo(1f, Motion.fade())
    }
    graphicsLayer {
        alpha = progress.value
        translationY = (1f - progress.value) * 14.dp.toPx()
    }
}

/** The app's three haptics: all light, none repeated. */
object Haptics {
    /** Long-press on an ayah or a word. */
    fun longPress(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)

    /** A bookmark set or removed, a toggle confirmed. */
    fun tick(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)

    /** A wird, a review or a khatmah completed. */
    fun success(haptic: HapticFeedback) = haptic.performHapticFeedback(HapticFeedbackType.LongPress)
}
