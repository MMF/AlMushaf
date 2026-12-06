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
private const val TOOLS_TILES =
    "M5.5 4.5 h4 a1 1 0 0 1 1 1 v4 a1 1 0 0 1 -1 1 h-4 a1 1 0 0 1 -1 -1 v-4 a1 1 0 0 1 1 -1 z " +
        "M14.5 4.5 h4 a1 1 0 0 1 1 1 v4 a1 1 0 0 1 -1 1 h-4 a1 1 0 0 1 -1 -1 v-4 a1 1 0 0 1 1 -1 z " +
        "M5.5 13.5 h4 a1 1 0 0 1 1 1 v4 a1 1 0 0 1 -1 1 h-4 a1 1 0 0 1 -1 -1 v-4 a1 1 0 0 1 1 -1 z"
private const val TOOLS_DIAMOND = "M16.5 12.9 l3.6 3.6 -3.6 3.6 -3.6 -3.6 z"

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

    /** Four tiles, the last one turned into a diamond: the tools. */
    val Tools: ImageVector by icon("Tools", TOOLS_TILES, TOOLS_DIAMOND)

    val ToolsFilled: ImageVector by icon("ToolsFilled", TOOLS_TILES, TOOLS_DIAMOND, fills = listOf(TOOLS_TILES, TOOLS_DIAMOND))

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

    // Actions.
    val Add: ImageVector by icon("Add", "M12 5.5 v13 M5.5 12 h13")
    val Minus: ImageVector by icon("Minus", "M5.5 12 h13")
    val Delete: ImageVector by icon(
        "Delete", "M5 7 h14", "M9.5 7 V5.5 a1 1 0 0 1 1 -1 h3 a1 1 0 0 1 1 1 V7",
        "M7 7 l0.8 11.1 a1.5 1.5 0 0 0 1.5 1.4 h5.4 a1.5 1.5 0 0 0 1.5 -1.4 L17 7", "M10.5 11 v5 M13.5 11 v5",
    )
    val More: ImageVector by icon(
        "More",
        fills = listOf("M12 4.6 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z M12 10.5 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z M12 16.4 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z"),
    )
    val MoreHorizontal: ImageVector by icon(
        "MoreHorizontal",
        fills = listOf("M6 10.5 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z M12 10.5 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z M18 10.5 a1.5 1.5 0 1 0 0 3 a1.5 1.5 0 0 0 0 -3 z"),
    )
    val ChevronBack: ImageVector by icon("ChevronBack", "M14.5 6 l-6 6 6 6", autoMirror = true)
    val Share: ImageVector by icon("Share", "M12 15 V4.5 M8 8.5 l4 -4 4 4", "M6 12 v6 a1.5 1.5 0 0 0 1.5 1.5 h9 A1.5 1.5 0 0 0 18 18 v-6")
    val Copy: ImageVector by icon(
        "Copy",
        "M9 9 h9.5 a1.5 1.5 0 0 1 1.5 1.5 V19 a1.5 1.5 0 0 1 -1.5 1.5 H9 A1.5 1.5 0 0 1 7.5 19 v-8.5 A1.5 1.5 0 0 1 9 9 z",
        "M5 15 V5.5 A1.5 1.5 0 0 1 6.5 4 H15",
    )

    /** Lines of writing and a pen: a note on an ayah. */
    val Note: ImageVector by icon("Note", "M5 6 h14 M5 10.5 h14 M5 15 h7", "M15 19.5 l0.6 -2.4 4 -4 1.8 1.8 -4 4 z")

    /** A marker laid on its side over a line. */
    val Highlight: ImageVector by icon("Highlight", "M6 15.5 l8.5 -8.5 3.5 3.5 -8.5 8.5 H6 z", "M4.5 20.5 h15")
    val Circle: ImageVector by icon("Circle", "M12 4 a8 8 0 1 0 0 16 a8 8 0 0 0 0 -16 z")
    val CheckCircle: ImageVector by icon(
        "CheckCircle",
        evenOddFills = listOf("M12 3.5 a8.5 8.5 0 1 0 0 17 a8.5 8.5 0 0 0 0 -17 z M7.5 12.4 l1.25 -1.25 2.3 2.3 4.9 -5.2 1.3 1.2 -6.15 6.5 z"),
    )
    val Info: ImageVector by icon("Info", "M12 4 a8 8 0 1 0 0 16 a8 8 0 0 0 0 -16 z", "M12 11 v5.5", fills = listOf("M12 6.7 a1.1 1.1 0 1 0 0 2.2 a1.1 1.1 0 0 0 0 -2.2 z"))
    val Error: ImageVector by icon("Error", "M12 4 a8 8 0 1 0 0 16 a8 8 0 0 0 0 -16 z", "M12 7.5 v5.5", fills = listOf("M12 15.1 a1.1 1.1 0 1 0 0 2.2 a1.1 1.1 0 0 0 0 -2.2 z"))

    // Settings and screens.
    val Palette: ImageVector by icon(
        "Palette",
        "M12 4 a8 8 0 1 0 0 16 c1.3 0 2 -0.9 2 -1.9 c0 -1.4 -1.2 -1.6 -1.2 -2.8 c0 -1 0.8 -1.8 1.9 -1.8 H17 a3 3 0 0 0 3 -3 C20 6.9 16.4 4 12 4 z",
        fills = listOf("M8 10.2 a1 1 0 1 0 0 2 a1 1 0 0 0 0 -2 z M10.6 6.9 a1 1 0 1 0 0 2 a1 1 0 0 0 0 -2 z M14.6 6.9 a1 1 0 1 0 0 2 a1 1 0 0 0 0 -2 z"),
    )
    val Globe: ImageVector by icon("Globe", "M12 4 a8 8 0 1 0 0 16 a8 8 0 0 0 0 -16 z", "M4 12 h16", "M12 4 c-2.8 2.4 -2.8 13.6 0 16 c2.8 -2.4 2.8 -13.6 0 -16")
    val Bell: ImageVector by icon("Bell", "M6.5 16.5 v-5 a5.5 5.5 0 0 1 11 0 v5 l1.5 1.5 h-14 z", "M10 20 a2 2 0 0 0 4 0")
    val Person: ImageVector by icon("Person", "M12 4.5 a3.5 3.5 0 1 0 0 7 a3.5 3.5 0 0 0 0 -7 z", "M5 19.5 c0.6 -3.4 3.4 -5.3 7 -5.3 s6.4 1.9 7 5.3")
    val Mic: ImageVector by icon(
        "Mic", "M12 4 a2.5 2.5 0 0 0 -2.5 2.5 v5 a2.5 2.5 0 0 0 5 0 v-5 A2.5 2.5 0 0 0 12 4 z", "M6.5 11.5 a5.5 5.5 0 0 0 11 0", "M12 17 v3",
    )

    /** Books standing on a shelf: the library of tafsir and translations. */
    val Library: ImageVector by icon("Library", "M5 5 h3 v14 H5 z", "M10.5 5 h3 v14 h-3 z", "M15.6 7 l2.9 -0.8 3 12 -2.9 0.8 z")

    /** A scholar's cap: lessons. */
    val Lessons: ImageVector by icon(
        "Lessons", "M3 9.5 l9 -4.5 9 4.5 -9 4.5 z", "M7 11.7 v4.2 c1.4 1.5 3 2.1 5 2.1 s3.6 -0.6 5 -2.1 v-4.2", "M21 9.5 v5",
    )

    /** A cloud with an arrow rising into it. */
    val Backup: ImageVector by icon(
        "Backup", "M7.5 18.5 a4 4 0 0 1 -0.6 -7.95 a5.5 5.5 0 0 1 10.6 1.2 a3.4 3.4 0 0 1 -0.5 6.75", "M12 19.5 v-7", "M9.3 15 l2.7 -2.7 2.7 2.7",
    )
    val Car: ImageVector by icon(
        "Car",
        "M4.5 16.5 v-3.2 l1.8 -4.6 a1.5 1.5 0 0 1 1.4 -1 h8.6 a1.5 1.5 0 0 1 1.4 1 l1.8 4.6 v3.2 z",
        "M4.5 13.3 h15", "M6.5 16.5 v1.8 M17.5 16.5 v1.8",
    )

    // Reading.
    /** One page with its lines: the mushaf page view. */
    val PageView: ImageVector by icon(
        "PageView",
        "M6.5 4 h11 a1.5 1.5 0 0 1 1.5 1.5 v13 a1.5 1.5 0 0 1 -1.5 1.5 h-11 A1.5 1.5 0 0 1 5 18.5 v-13 A1.5 1.5 0 0 1 6.5 4 z",
        "M8.5 8.5 h7 M8.5 12 h7 M8.5 15.5 h7",
    )

    /** Lines one under another: the ayah list view. */
    val ListView: ImageVector by icon("ListView", "M5 6.5 h14 M5 12 h14 M5 17.5 h14")
    val TextLarger: ImageVector by icon("TextLarger", "M4.5 18 l4.5 -11.5 4.5 11.5", "M6.2 14 h5.6", "M17.5 8 v6 M14.5 11 h6")
    val TextSmaller: ImageVector by icon("TextSmaller", "M4.5 18 l4.5 -11.5 4.5 11.5", "M6.2 14 h5.6", "M14.5 11 h6")

    /** An arrow rising from a line: the list moving up by itself. */
    val AutoScroll: ImageVector by icon("AutoScroll", "M12 17.5 V5 M7 10 l5 -5 5 5", "M6 20.5 h12")

    // More of listening.
    val Play: ImageVector by icon(
        "Play", fills = listOf("M8 5.9 a0.9 0.9 0 0 1 1.38 -0.76 l9.3 6.1 a0.9 0.9 0 0 1 0 1.52 l-9.3 6.1 A0.9 0.9 0 0 1 8 18.1 z"),
    )
    val Pause: ImageVector by icon(
        "Pause",
        fills = listOf("M7 5.5 h2.6 a0.8 0.8 0 0 1 0.8 0.8 v11.4 a0.8 0.8 0 0 1 -0.8 0.8 H7 a0.8 0.8 0 0 1 -0.8 -0.8 V6.3 a0.8 0.8 0 0 1 0.8 -0.8 z M14.4 5.5 H17 a0.8 0.8 0 0 1 0.8 0.8 v11.4 a0.8 0.8 0 0 1 -0.8 0.8 h-2.6 a0.8 0.8 0 0 1 -0.8 -0.8 V6.3 a0.8 0.8 0 0 1 0.8 -0.8 z"),
    )
    val Volume: ImageVector by icon("Volume", "M4.5 10 h3 l4.5 -4 v12 l-4.5 -4 h-3 z", "M15.5 9 a4 4 0 0 1 0 6", "M18 6.5 a7.5 7.5 0 0 1 0 11", autoMirror = true)

    /** Bars of sound: this is what is playing. */
    val Playing: ImageVector by icon("Playing", "M6 10 v4 M10 6.5 v11 M14 9 v6 M18 7.5 v9")

    /** On the device: a tick resting on a line. */
    val Downloaded: ImageVector by icon("Downloaded", "M6.5 11.5 l3.8 3.8 7.2 -7.8", "M5 19.5 h14")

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
