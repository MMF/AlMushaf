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
            PageBackground.BLUE -> Blue
            PageBackground.DARK -> Dark
            PageBackground.BLACK -> Black
        }

        // Retuned with the app themes: the page is Paper by day and Night by night, and
        // sepia and true black keep the same ink and gold relationships.
        val White = PagePalette(
            background = Color(0xFFFFFFFF), ink = Color(0xFF1C1612), accent = Color(0xFF94701F),
            muted = Color(0xFF6B6157), selection = Color(0x33664C37), isDark = false,
        )
        val Cream = PagePalette(
            background = Color(0xFFFBF7EE), ink = Color(0xFF1C1612), accent = Color(0xFF94701F),
            muted = Color(0xFF6B6157), selection = Color(0x33664C37), isDark = false,
        )
        val Sepia = PagePalette(
            background = Color(0xFFF2E6CC), ink = Color(0xFF2E2618), accent = Color(0xFF8A5F1C),
            muted = Color(0xFF6E5E44), selection = Color(0x408A5F1C), isDark = false,
        )
        val Green = PagePalette(
            background = Color(0xFFE7F1EA), ink = Color(0xFF12261F), accent = Color(0xFF0F5C4A),
            muted = Color(0xFF4F6A5E), selection = Color(0x400F5C4A), isDark = false,
        )
        /** A pale sky blue, with the ink and accent of the blue app theme. */
        val Blue = PagePalette(
            background = Color(0xFFE8F0F8), ink = Color(0xFF14202C), accent = Color(0xFF1D4F7C),
            muted = Color(0xFF4F5F70), selection = Color(0x401D4F7C), isDark = false,
        )
        val Dark = PagePalette(
            background = Color(0xFF14110E), ink = Color(0xFFEFE8DB), accent = Color(0xFFD9B56A),
            muted = Color(0xFFADA398), selection = Color(0x40CCA077), isDark = true,
        )
        val Black = PagePalette(
            background = Color(0xFF000000), ink = Color(0xFFDAD6CA), accent = Color(0xFFC9A85F),
            muted = Color(0xFF948B81), selection = Color(0x4DCCA077), isDark = true,
        )
    }
}

/** User-selectable colours for bookmarks and highlights; index is what gets stored. */
object MarkerColors {
    val bookmark: List<Color> = listOf(
        Color(0xFFB8893A), // gold
        Color(0xFF0F5C4A), // emerald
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
