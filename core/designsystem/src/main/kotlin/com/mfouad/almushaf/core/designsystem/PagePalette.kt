package com.mfouad.almushaf.core.designsystem

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.mfouad.almushaf.core.model.PageBackground

/** Colours of the mushaf page itself. Independent of the app theme so the page can stay cream in a dark app. */
@Immutable
data class PagePalette(
    val background: Color,
    val ink: Color,
    /** Ayah markers, surah header frames, page furniture. */
    val accent: Color,
    /** Quiet text: page number, juz, surah name in the page margin. */
    val muted: Color,
    /** Fill behind the ayah being acted on or recited. */
    val selection: Color,
    val isDark: Boolean,
) {
    companion object {
        fun of(background: PageBackground, systemDark: Boolean): PagePalette = when (background) {
            PageBackground.SYSTEM -> if (systemDark) Dark else Cream
            PageBackground.WHITE -> White
            PageBackground.CREAM -> Cream
            PageBackground.SEPIA -> Sepia
            PageBackground.GREEN -> Green
            PageBackground.DARK -> Dark
            PageBackground.BLACK -> Black
        }

        val White = PagePalette(
            background = Color(0xFFFFFFFF), ink = Color(0xFF111111), accent = Color(0xFF8A6A2F),
            muted = Color(0xFF6F6B60), selection = Color(0x330F4C3A), isDark = false,
        )
        val Cream = PagePalette(
            background = Color(0xFFFBF6EA), ink = Color(0xFF1B1A16), accent = Color(0xFF8A6A2F),
            muted = Color(0xFF746E5F), selection = Color(0x330F4C3A), isDark = false,
        )
        val Sepia = PagePalette(
            background = Color(0xFFF0E2C4), ink = Color(0xFF3A2C19), accent = Color(0xFF8A5A1F),
            muted = Color(0xFF7A6846), selection = Color(0x408A5A1F), isDark = false,
        )
        val Green = PagePalette(
            background = Color(0xFFE6F1E6), ink = Color(0xFF14281C), accent = Color(0xFF1F6650),
            muted = Color(0xFF56705F), selection = Color(0x401F6650), isDark = false,
        )
        val Dark = PagePalette(
            background = Color(0xFF1A1E1B), ink = Color(0xFFE6E3DA), accent = Color(0xFFD9BC7F),
            muted = Color(0xFF9AA39C), selection = Color(0x408FD3B5), isDark = true,
        )
        val Black = PagePalette(
            background = Color(0xFF000000), ink = Color(0xFFD8D6CE), accent = Color(0xFFC9AC70),
            muted = Color(0xFF858C86), selection = Color(0x4D8FD3B5), isDark = true,
        )
    }
}

/** User-selectable colours for bookmarks and highlights; index is what gets stored. */
object MarkerColors {
    val bookmark: List<Color> = listOf(
        Color(0xFFB8935A), // gold
        Color(0xFF1F6650), // green
        Color(0xFFB3554B), // clay red
        Color(0xFF4A6FA5), // blue
        Color(0xFF7B5EA7), // violet
    )

    /** Translucent so the ink stays readable on every page background. */
    val highlight: List<Color> = listOf(
        Color(0x66F2D46B), // yellow
        Color(0x5590D4A8), // green
        Color(0x55F0A4A0), // rose
        Color(0x5596BCEB), // blue
    )

    fun bookmark(index: Int): Color = bookmark[index.mod(bookmark.size)]
    fun highlight(index: Int): Color = highlight[index.mod(highlight.size)]
}
