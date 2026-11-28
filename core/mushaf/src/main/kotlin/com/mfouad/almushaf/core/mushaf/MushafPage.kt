package com.mfouad.almushaf.core.mushaf

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.designsystem.PagePalette
import com.mfouad.almushaf.core.model.PageLayout
import com.mfouad.almushaf.core.model.PageWord

/**
 * One mushaf page, drawn line for line as printed. Fits the width; when the viewport is too
 * short for fifteen lines (landscape) the page scrolls vertically instead of shrinking.
 *
 * @param fills background colour per ayah id: highlights, the selected ayah, the ayah playing
 * @param onTap the word under the finger (null on margins and between lines) and how far across the page the tap fell, 0 = left edge
 */
@Composable
fun MushafPage(
    layout: PageLayout,
    fonts: PageFonts,
    palette: PagePalette,
    modifier: Modifier = Modifier,
    fills: Map<Int, Color> = emptyMap(),
    wordFill: WordFill? = null,
    concealment: Concealment? = null,
    horizontalPadding: Dp = 14.dp,
    contentDescription: String? = null,
    onTap: (word: PageWord?, xFraction: Float) -> Unit = { _, _ -> },
    onLongPress: (PageWord) -> Unit = {},
) {
    BoxWithConstraints(modifier) {
        val density = LocalDensity.current
        val widthPx = constraints.maxWidth.toFloat()
        val heightPx = constraints.maxHeight.toFloat()
        val padPx = with(density) { horizontalPadding.toPx() }
        val measured = remember(layout, fonts, widthPx, heightPx, padPx) {
            PageMeasurer.measure(layout, widthPx, heightPx, padPx, fonts)
        }
        val drawer = remember { PageDrawer() }
        val colors = remember(palette) {
            PageColors(palette.ink.toArgb(), palette.accent.toArgb(), palette.selection.toArgb(), dark = palette.isDark)
        }
        val argbFills = remember(fills) { fills.mapValues { it.value.toArgb() } }
        val currentOnTap by rememberUpdatedState(onTap)
        val currentOnLongPress by rememberUpdatedState(onLongPress)
        val scrolls = measured.height > heightPx + 1f

        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .then(if (scrolls) Modifier.verticalScroll(rememberScrollState()) else Modifier)
                .height(with(density) { measured.height.toDp() })
                .semantics { if (contentDescription != null) this.contentDescription = contentDescription }
                .pointerInput(measured) {
                    detectTapGestures(
                        onTap = { offset: Offset ->
                            currentOnTap(measured.wordExactlyAt(offset.x, offset.y)?.word, offset.x / size.width)
                        },
                        onLongPress = { offset: Offset ->
                            measured.wordAt(offset.x, offset.y)?.let { currentOnLongPress(it.word) }
                        },
                    )
                },
        ) {
            drawIntoCanvas { canvas ->
                drawer.draw(canvas.nativeCanvas, measured, fonts, colors, argbFills, wordFill, concealment)
            }
        }
    }
}
