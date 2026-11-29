package com.mfouad.almushaf.core.designsystem

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Shared-element transitions: an element on one screen grows into its counterpart on the next
 * (the "continue reading" page into the reader, the mini player into the player).
 *
 * The app wraps its content in one shared-transition layout and provides its scope here, and
 * each destination provides its own visibility scope. A screen then only marks an element with
 * [sharedSurface] and a key; both ends use the same key. Where no scope is provided (a preview,
 * a test of one screen) the modifier does nothing.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
val LocalSharedTransitionScope = staticCompositionLocalOf<SharedTransitionScope?> { null }

/** The visibility scope of the destination (or overlay) being drawn. */
val LocalAnimatedVisibilityScope = compositionLocalOf<AnimatedVisibilityScope?> { null }

/** Keys of the app's shared elements. */
object SharedKeys {
    /** The mushaf page: the miniature on the home screen, and the reader. */
    const val READER_PAGE = "reader_page"

    /** The player: the mini bar, and the full player. */
    const val PLAYER = "player"
}

/**
 * Marks this element as one end of a shared transition. Bounds move on the app's container
 * spring; the two contents cross-fade inside them, clipped to [cornerRadius].
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.sharedSurface(key: String, cornerRadius: Dp = 0.dp): Modifier {
    val shared = LocalSharedTransitionScope.current ?: return this
    val visibility = LocalAnimatedVisibilityScope.current ?: return this
    return with(shared) {
        this@sharedSurface.sharedBounds(
            sharedContentState = rememberSharedContentState(key),
            animatedVisibilityScope = visibility,
            // The two ends show the same thing, so the hand-over between them is brief and the
            // movement is what is seen.
            enter = fadeIn(Motion.quick()),
            exit = fadeOut(Motion.quick()),
            // Growing waits a moment for the larger end to be laid out, so its first frames are
            // not lost to that work; shrinking starts at once.
            boundsTransform = { from, to -> if (to.width > from.width) Motion.containerOpen() else Motion.container() },
            clipInOverlayDuringTransition = OverlayClip(RoundedCornerShape(cornerRadius)),
        )
            // While it moves, the element is one picture being scaled, not text drawn again at
            // every size: a page of the mushaf is some six hundred glyphs.
            .graphicsLayer {
                compositingStrategy = if (isTransitionActive) CompositingStrategy.Offscreen else CompositingStrategy.Auto
            }
    }
}
