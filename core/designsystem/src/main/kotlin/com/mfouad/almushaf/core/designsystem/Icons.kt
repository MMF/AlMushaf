package com.mfouad.almushaf.core.designsystem

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp

/**
 * The app's own icon set: one hand, drawn here. Every icon sits on a 24 unit grid and is a
 * 1.75 unit line with round ends and round corners, so they read as one family at any size.
 * Small solid parts (a dot, a wedge) are allowed where a line alone would not read.
 *
 * Icons whose shape has a direction are marked to mirror in right-to-left layouts.
 */
object AppIcons {
    // Navigation.
    /** A house with an arched door. */
    val Home: ImageVector by icon("Home", "M4 10.6 L12 4 l8 6.6 V19 a1.5 1.5 0 0 1 -1.5 1.5 h-13 A1.5 1.5 0 0 1 4 19 Z", "M9.5 20.5 v-5 a2.5 2.5 0 0 1 5 0 v5")

    /** The house, filled, its door left open: the selected state. */
    val HomeFilled: ImageVector by icon(
        "HomeFilled",
        "M4 10.6 L12 4 l8 6.6 V19 a1.5 1.5 0 0 1 -1.5 1.5 h-13 A1.5 1.5 0 0 1 4 19 Z",
        evenOddFills = listOf("M4 10.6 L12 4 l8 6.6 V19 a1.5 1.5 0 0 1 -1.5 1.5 h-13 A1.5 1.5 0 0 1 4 19 Z M9.9 20.5 v-5 a2.1 2.1 0 0 1 4.2 0 v5 z"),
    )

    /** A list whose bullets are diamonds: the index. */
    val Index: ImageVector by icon(
        "Index", "M9.5 6.5 h10.5 M9.5 12 h10.5 M9.5 17.5 h10.5",
        fills = listOf("M5 4.6 l1.9 1.9 -1.9 1.9 -1.9 -1.9 z M5 10.1 l1.9 1.9 -1.9 1.9 -1.9 -1.9 z M5 15.6 l1.9 1.9 -1.9 1.9 -1.9 -1.9 z"),
    )

    /** An open mushaf with a diamond marker on its page. */
    val Mushaf: ImageVector by icon(
        "Mushaf",
        "M12 6.6 C10.2 5.3 7.6 4.7 4 4.9 V18 c3.6 -0.2 6.2 0.4 8 1.7 c1.8 -1.3 4.4 -1.9 8 -1.7 V4.9 c-3.6 -0.2 -6.2 0.4 -8 1.7 Z",
        "M12 6.6 V19.7",
        fills = listOf("M16 9.2 l1.5 1.5 -1.5 1.5 -1.5 -1.5 z"),
    )
    /** The index selected: the same lines, the diamonds grown into solid marks. */
    val IndexFilled: ImageVector by icon(
        "IndexFilled", "M10.5 6.5 h9.5 M10.5 12 h9.5 M10.5 17.5 h9.5",
        fills = listOf("M5.2 3.7 l2.8 2.8 -2.8 2.8 -2.8 -2.8 z M5.2 9.2 l2.8 2.8 -2.8 2.8 -2.8 -2.8 z M5.2 14.7 l2.8 2.8 -2.8 2.8 -2.8 -2.8 z"),
    )
    val SearchFilled: ImageVector by icon(
        "SearchFilled", "M11 4.5 a6.5 6.5 0 1 0 0 13 a6.5 6.5 0 0 0 0 -13 z", "M20 20 l-4.3 -4.3",
        fills = listOf("M11 4.5 a6.5 6.5 0 1 0 0 13 a6.5 6.5 0 0 0 0 -13 z"),
    )

    /** The sliders selected: their knobs solid. */
    val SettingsFilled: ImageVector by icon(
        "SettingsFilled",
        "M5 7 h7.5 M17.5 7 H19 M5 12 h1.5 M11.5 12 H19 M5 17 h8.5 M18.5 17 H19",
        "M15 5 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M9 10 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M16 15 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z",
        fills = listOf("M15 5 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M9 10 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M16 15 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z"),
    )
    val Search: ImageVector by icon("Search", "M11 4.5 a6.5 6.5 0 1 0 0 13 a6.5 6.5 0 0 0 0 -13 z", "M20 20 l-4.3 -4.3")

    /** Three sliders. */
    val Settings: ImageVector by icon(
        "Settings",
        "M5 7 h7.5 M17.5 7 H19 M5 12 h1.5 M11.5 12 H19 M5 17 h8.5 M18.5 17 H19",
        "M15 5 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M9 10 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z M16 15 a2 2 0 1 0 0 4 a2 2 0 0 0 0 -4 z",
    )

    // The Quran's own divisions and tools.
    /** A whole with one part marked: a juz. */
    val Juz: ImageVector by icon("Juz", "M12 4 a8 8 0 1 0 0 16 a8 8 0 0 0 0 -16 z", fills = listOf("M12 12 V4 a8 8 0 0 1 6.93 4 Z"))

    /** Rub al-hizb: the eight-point star of two squares turned on each other, around a circle. */
    val Hizb: ImageVector by icon(
        "Hizb",
        "M12.00 3.70 L14.43 6.13 L17.87 6.13 L17.87 9.57 L20.30 12.00 L17.87 14.43 L17.87 17.87 L14.43 17.87 L12.00 20.30 L9.57 17.87 L6.13 17.87 L6.13 14.43 L3.70 12.00 L6.13 9.57 L6.13 6.13 L9.57 6.13 Z",
        "M12 9.6 a2.4 2.4 0 1 0 0 4.8 a2.4 2.4 0 0 0 0 -4.8 z",
    )

    /** A circle all but closed, and a tick: a reading of the whole Quran being completed. */
    val Khatmah: ImageVector by icon("Khatmah", "M20 12 a8 8 0 1 1 -2.6 -5.9", "M8.6 12.3 l2.4 2.4 4.6 -5")

    /** A lengthened sound over a line of text, with the dots of its letters. */
    val Tajweed: ImageVector by icon(
        "Tajweed",
        "M4.5 9 c1.7 -3 3.4 -3 5.1 0 s3.4 3 5.1 0 s3.4 -3 4.8 -0.6",
        "M4.5 14.5 h15",
        fills = listOf("M8 17.6 a1.1 1.1 0 1 0 0 2.2 a1.1 1.1 0 0 0 0 -2.2 z M12 17.6 a1.1 1.1 0 1 0 0 2.2 a1.1 1.1 0 0 0 0 -2.2 z"),
    )

    /** A page with a margin note. */
    val Tafsir: ImageVector by icon(
        "Tafsir",
        "M7 4 h10 a1.5 1.5 0 0 1 1.5 1.5 v13 A1.5 1.5 0 0 1 17 20 H7 a1.5 1.5 0 0 1 -1.5 -1.5 v-13 A1.5 1.5 0 0 1 7 4 z",
        "M9 8.5 h6 M9 12 h6 M9 15.5 h3",
        fills = listOf("M15 14.3 l1.2 1.2 -1.2 1.2 -1.2 -1.2 z"),
    )
    val Bookmark: ImageVector by icon("Bookmark", "M7.5 4.5 h9 a1.5 1.5 0 0 1 1.5 1.5 V20 l-6 -4.2 L6 20 V6 a1.5 1.5 0 0 1 1.5 -1.5 z")
    val BookmarkFilled: ImageVector by icon("BookmarkFilled", fills = listOf("M7.5 3.7 h9 A2.3 2.3 0 0 1 18.8 6 v14 a0.8 0.8 0 0 1 -1.26 0.66 L12 16.78 l-5.54 3.88 A0.8 0.8 0 0 1 5.2 20 V6 a2.3 2.3 0 0 1 2.3 -2.3 z"))

    /** Cards kept and gone over again: memorisation. */
    val Memorize: ImageVector by icon(
        "Memorize",
        "M7 8 h10 a1.5 1.5 0 0 1 1.5 1.5 v9 A1.5 1.5 0 0 1 17 20 H7 a1.5 1.5 0 0 1 -1.5 -1.5 v-9 A1.5 1.5 0 0 1 7 8 z",
        "M8.5 4.8 h7",
        "M9.3 14.1 l1.9 1.9 3.6 -3.9",
    )

    /** An arrowhead pointing at a place: go to a page or an ayah. */
    val Jump: ImageVector by icon("Jump", "M19.5 4.5 L4.5 10.6 l6.4 2.5 2.5 6.4 z")

    // Listening.
    val Headphones: ImageVector by icon(
        "Headphones",
        "M4.5 14.5 V12 a7.5 7.5 0 0 1 15 0 v2.5",
        "M4.5 14 h1.8 a1.2 1.2 0 0 1 1.2 1.2 v3.1 a1.2 1.2 0 0 1 -1.2 1.2 h-0.6 a1.2 1.2 0 0 1 -1.2 -1.2 z",
        "M19.5 14 h-1.8 a1.2 1.2 0 0 0 -1.2 1.2 v3.1 a1.2 1.2 0 0 0 1.2 1.2 h0.6 a1.2 1.2 0 0 0 1.2 -1.2 z",
    )
    val SkipNext: ImageVector by icon("SkipNext", "M17.5 6 v12", fills = listOf("M6.5 6.9 a0.9 0.9 0 0 1 1.42 -0.73 l6.9 5.1 a0.9 0.9 0 0 1 0 1.46 l-6.9 5.1 A0.9 0.9 0 0 1 6.5 17.1 z"))
    val SkipPrevious: ImageVector by icon("SkipPrevious", "M6.5 6 v12", fills = listOf("M17.5 6.9 a0.9 0.9 0 0 0 -1.42 -0.73 l-6.9 5.1 a0.9 0.9 0 0 0 0 1.46 l6.9 5.1 a0.9 0.9 0 0 0 1.42 -0.73 z"))
    val Repeat: ImageVector by icon("Repeat", "M17 3.5 l3 3 -3 3", "M4 11.5 v-1 a4 4 0 0 1 4 -4 h12", "M7 20.5 l-3 -3 3 -3", "M20 12.5 v1 a4 4 0 0 1 -4 4 H4")

    /** A gauge. */
    val Speed: ImageVector by icon("Speed", "M5.1 17.5 a8 8 0 1 1 13.8 0", "M12 13.5 l3.4 -4.4", fills = listOf("M12 12.2 a1.3 1.3 0 1 0 0 2.6 a1.3 1.3 0 0 0 0 -2.6 z"))

    /** A crescent: the sleep timer. */
    val Sleep: ImageVector by icon("Sleep", "M19.5 14.2 A7.8 7.8 0 1 1 9.8 4.5 a6.2 6.2 0 0 0 9.7 9.7 z")
    val Stop: ImageVector by icon("Stop", "M8 6.5 h8 a1.5 1.5 0 0 1 1.5 1.5 v8 a1.5 1.5 0 0 1 -1.5 1.5 H8 A1.5 1.5 0 0 1 6.5 16 V8 A1.5 1.5 0 0 1 8 6.5 z")

    // General.
    val ArrowForward: ImageVector by icon("ArrowForward", "M5 12 h14", "M13 6 l6 6 -6 6", autoMirror = true)
    val ArrowBack: ImageVector by icon("ArrowBack", "M19 12 H5", "M11 6 l-6 6 6 6", autoMirror = true)
    val ChevronDown: ImageVector by icon("ChevronDown", "M6 9.5 l6 6 6 -6")
    val ChevronForward: ImageVector by icon("ChevronForward", "M9.5 6 l6 6 -6 6", autoMirror = true)
    val Close: ImageVector by icon("Close", "M6.5 6.5 l11 11", "M17.5 6.5 l-11 11")
    val Check: ImageVector by icon("Check", "M5.5 12.5 l4.3 4.3 8.7 -9.3")
    val History: ImageVector by icon("History", "M4.5 12 a7.5 7.5 0 1 0 2.4 -5.5", "M4.6 4.8 v3.9 h3.9", "M12 8 v4.3 l2.8 1.7")
    val Download: ImageVector by icon("Download", "M12 4.5 v10.5", "M7.5 10.5 l4.5 4.5 4.5 -4.5", "M5 19.5 h14")

    /** Three bars: statistics. */
    val Stats: ImageVector by icon("Stats", "M6 19.5 V13", "M12 19.5 V5", "M18 19.5 V9.5")

    /** A flame: days kept in a row. */
    val Streak: ImageVector by icon("Streak", "M12 3.8 c0.4 3.2 4.8 5 4.8 9.6 a4.8 4.8 0 0 1 -9.6 0 c0 -1.9 0.9 -3.2 2 -4.1 c0.2 1.4 0.9 2.2 1.7 2.5 c-0.3 -2.9 0.1 -5.7 1.1 -8 z")

    private fun icon(
        name: String,
        vararg strokes: String,
        fills: List<String> = emptyList(),
        /** Filled with the even-odd rule, so a shape drawn inside another is a hole in it. */
        evenOddFills: List<String> = emptyList(),
        autoMirror: Boolean = false,
    ): Lazy<ImageVector> = lazy {
        ImageVector.Builder(name = name, defaultWidth = 24.dp, defaultHeight = 24.dp, viewportWidth = 24f, viewportHeight = 24f, autoMirror = autoMirror).apply {
            strokes.forEach { data ->
                addPath(
                    pathData = addPathNodes(data),
                    stroke = SolidColor(Color.Black),
                    strokeLineWidth = 1.75f,
                    strokeLineCap = StrokeCap.Round,
                    strokeLineJoin = StrokeJoin.Round,
                )
            }
            fills.forEach { data -> addPath(pathData = addPathNodes(data), fill = SolidColor(Color.Black)) }
            evenOddFills.forEach { data ->
                addPath(pathData = addPathNodes(data), fill = SolidColor(Color.Black), pathFillType = androidx.compose.ui.graphics.PathFillType.EvenOdd)
            }
        }.build()
    }
}

/**
 * Play and pause as one shape that changes: the two bars of pause lean together into the
 * triangle of play. Drawn in playback order whatever the layout direction, as transport
 * controls are.
 */
@Composable
fun PlayPauseIcon(playing: Boolean, tint: Color, modifier: Modifier = Modifier, size: Dp = 28.dp) {
    val t by animateFloatAsState(if (playing) 1f else 0f, Motion.fade(), label = "playPause")
    Canvas(modifier.size(size)) {
        val u = this.size.minDimension / 24f
        // Each half is a quadrilateral: its corners in the play triangle, then in a pause bar.
        fun half(play: FloatArray, pause: FloatArray) {
            val path = Path()
            for (i in 0 until 4) {
                val x = lerp(play[i * 2], pause[i * 2], t) * u
                val y = lerp(play[i * 2 + 1], pause[i * 2 + 1], t) * u
                if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
            }
            path.close()
            drawPath(path, tint)
            drawPath(path, tint, style = androidx.compose.ui.graphics.drawscope.Stroke(1.6f * u, join = StrokeJoin.Round))
        }
        half(floatArrayOf(8.5f, 6f, 13.5f, 9f, 13.5f, 15f, 8.5f, 18f), floatArrayOf(7.5f, 6.5f, 9.5f, 6.5f, 9.5f, 17.5f, 7.5f, 17.5f))
        half(floatArrayOf(13.5f, 9f, 18.5f, 12f, 18.5f, 12f, 13.5f, 15f), floatArrayOf(14.5f, 6.5f, 16.5f, 6.5f, 16.5f, 17.5f, 14.5f, 17.5f))
    }
}
