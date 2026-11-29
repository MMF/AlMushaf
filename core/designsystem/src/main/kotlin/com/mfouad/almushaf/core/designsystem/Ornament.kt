package com.mfouad.almushaf.core.designsystem

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/*
 * The app's ornament, all drawn here as vectors: nothing is a picture and nothing is taken from
 * elsewhere. The vocabulary is small on purpose: the eight-point star (the khatim, two squares
 * turned on each other), a double hairline, and a star-and-cross lattice.
 *
 * Two rules for whoever uses these: one ornamental accent per screen, and never any pattern or
 * ornament behind Quran text.
 */

/** Inner radius of the eight-point star made by two squares, as a fraction of the outer one. */
private const val KHATIM_INNER = 0.7654f

/** An n-point star outline: points at [outer], valleys at [outer] x [innerRatio]. Starts pointing up. */
fun starPath(center: Offset, outer: Float, points: Int = 8, innerRatio: Float = KHATIM_INNER, into: Path = Path()): Path {
    val step = PI / points
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outer else outer * innerRatio
        val a = -PI / 2 + i * step
        val x = center.x + (r * cos(a)).toFloat()
        val y = center.y + (r * sin(a)).toFloat()
        if (i == 0) into.moveTo(x, y) else into.lineTo(x, y)
    }
    into.close()
    return into
}

/**
 * A number in an eight-point star: surah numbers in the index, ayah and juz numbers in lists.
 * The star is a gold line on a quiet fill; [emphasized] fills it with the primary colour for the current item.
 */
@Composable
fun StarBadge(
    text: String,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    emphasized: Boolean = false,
    textStyle: TextStyle = MaterialTheme.typography.labelLarge,
) {
    val colors = AppTheme.colors
    val fill = if (emphasized) colors.primary else colors.raised
    val line = if (emphasized) colors.heroGold else colors.gold
    Box(
        modifier = modifier.size(size).drawWithCache {
            val star = starPath(Offset(this.size.width / 2, this.size.height / 2), this.size.minDimension / 2 - 1.dp.toPx())
            val stroke = Stroke(1.2.dp.toPx())
            onDrawBehind {
                drawPath(star, fill, style = Fill)
                drawPath(star, line, style = stroke)
            }
        },
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = textStyle,
            color = if (emphasized) colors.onPrimary else colors.text,
            textAlign = TextAlign.Center,
            maxLines = 1,
        )
    }
}

/** A small filled diamond: the bullet in front of section titles and in the middle of dividers. */
fun DrawScope.drawDiamond(center: Offset, radius: Float, color: Color) {
    val path = Path().apply {
        moveTo(center.x, center.y - radius)
        lineTo(center.x + radius, center.y)
        lineTo(center.x, center.y + radius)
        lineTo(center.x - radius, center.y)
        close()
    }
    drawPath(path, color)
}

/** A hairline that parts around a small gold star: closes a section or a sheet header. */
@Composable
fun OrnamentDivider(modifier: Modifier = Modifier, color: Color = AppTheme.colors.gold) {
    val line = AppTheme.colors.divider
    Canvas(modifier.fillMaxWidth().height(12.dp)) {
        val c = Offset(size.width / 2, size.height / 2)
        val gap = 12.dp.toPx()
        drawLine(line, Offset(0f, c.y), Offset(c.x - gap, c.y), 1.dp.toPx())
        drawLine(line, Offset(c.x + gap, c.y), Offset(size.width, c.y), 1.dp.toPx())
        drawPath(starPath(c, 5.dp.toPx()), color, style = Stroke(1.dp.toPx()))
        drawCircle(color, 1.2.dp.toPx(), c)
    }
}

/**
 * The thin illuminated border of headers and special cards: a gold hairline, a fainter one
 * inside it, and a small diamond where the inner line meets the middle of the top and bottom.
 * Drawn over the content's edge, so the content needs its own padding.
 */
fun Modifier.illuminatedBorder(cornerRadius: Dp, color: Color, inset: Dp = 5.dp): Modifier = drawWithContent {
    drawContent()
    val outer = Stroke(1.dp.toPx())
    val r = cornerRadius.toPx()
    val half = outer.width / 2
    drawRoundRect(
        color = color.copy(alpha = 0.75f),
        topLeft = Offset(half, half),
        size = Size(size.width - outer.width, size.height - outer.width),
        cornerRadius = CornerRadius(r - half),
        style = outer,
    )
    val i = inset.toPx()
    val innerRadius = (r - i).coerceAtLeast(0f)
    drawRoundRect(
        color = color.copy(alpha = 0.35f),
        topLeft = Offset(i, i),
        size = Size(size.width - 2 * i, size.height - 2 * i),
        cornerRadius = CornerRadius(innerRadius),
        style = Stroke(0.75.dp.toPx()),
    )
    val d = 3.dp.toPx()
    drawDiamond(Offset(size.width / 2, i), d, color)
    drawDiamond(Offset(size.width / 2, size.height - i), d, color)
}

/**
 * The star-and-cross lattice for hero areas, as thin lines at very low opacity. With [fade] the
 * pattern is masked by that brush, so it can thin out towards where text sits.
 */
fun Modifier.geometricPattern(color: Color, cell: Dp = 30.dp, strokeWidth: Dp = 0.9.dp, fade: Brush? = null): Modifier =
    this
        .then(if (fade != null) Modifier.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen } else Modifier)
        .drawWithCache {
            val s = cell.toPx()
            val lattice = Path()
            val columns = (size.width / s).toInt() + 2
            val rows = (size.height / s).toInt() + 2
            for (row in 0 until rows) {
                for (column in 0 until columns) {
                    starPath(Offset(column * s, row * s), s / 2, into = lattice)
                }
            }
            val stroke = Stroke(strokeWidth.toPx())
            onDrawBehind {
                drawPath(lattice, color, style = stroke)
                if (fade != null) drawRect(fade, blendMode = BlendMode.DstIn)
            }
        }

/**
 * A shamsa, the sunburst medallion of illuminated frontispieces: rings, a sixteen-point
 * rosette and a ring of beads around a calm centre. The centre is left plain for [content]
 * (a surah's name in calligraphy, a symbol). Used as the artwork of the player.
 */
@Composable
fun Medallion(
    modifier: Modifier = Modifier,
    field: Brush = Brush.verticalGradient(listOf(AppTheme.colors.heroTop, AppTheme.colors.heroBottom)),
    line: Color = AppTheme.colors.heroGold,
    content: @Composable BoxScope.() -> Unit = {},
) {
    Box(
        modifier = modifier.drawWithCache {
            val c = Offset(size.width / 2, size.height / 2)
            val radius = size.minDimension / 2
            val thin = Stroke(1.dp.toPx())
            val fine = Stroke(0.75.dp.toPx())
            val rosette = starPath(c, radius * 0.86f, points = 16, innerRatio = 0.86f)
            val starA = starPath(c, radius * 0.74f)
            val lattice = Path().apply {
                // Petals between the rosette and the centre: an eight-point star, and itself turned.
                addPath(starPath(c, radius * 0.66f, innerRatio = 0.62f))
            }
            onDrawBehind {
                drawCircle(field, radius, c)
                drawCircle(line.copy(alpha = 0.9f), radius - thin.width / 2, c, style = thin)
                drawCircle(line.copy(alpha = 0.45f), radius * 0.955f, c, style = fine)
                drawPath(rosette, line.copy(alpha = 0.55f), style = fine)
                // Beads between the rosette's points.
                val beads = 32
                for (i in 0 until beads) {
                    val a = 2 * PI * i / beads
                    drawCircle(
                        line.copy(alpha = if (i % 2 == 0) 0.8f else 0.4f),
                        radius * 0.012f + 0.6.dp.toPx(),
                        Offset(c.x + (radius * 0.905f * cos(a)).toFloat(), c.y + (radius * 0.905f * sin(a)).toFloat()),
                    )
                }
                drawPath(starA, line.copy(alpha = 0.7f), style = thin)
                rotate(22.5f, c) { drawPath(starA, line.copy(alpha = 0.35f), style = fine) }
                rotate(22.5f, c) { drawPath(lattice, line.copy(alpha = 0.22f), style = fine) }
                // The calm centre.
                drawCircle(Color.Black.copy(alpha = 0.16f), radius * 0.5f, c)
                drawCircle(line.copy(alpha = 0.8f), radius * 0.5f, c, style = thin)
                drawCircle(line.copy(alpha = 0.3f), radius * 0.46f, c, style = fine)
            }
        },
        contentAlignment = Alignment.Center,
        content = content,
    )
}
