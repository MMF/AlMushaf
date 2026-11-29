package com.mfouad.almushaf.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Text: IBM Plex Sans Arabic. It covers Arabic and Latin, so both languages share one voice.
 * SIL Open Font License 1.1.
 */
val UiFontFamily = FontFamily(
    Font(R.font.ibm_plex_sans_arabic_regular, FontWeight.Normal),
    Font(R.font.ibm_plex_sans_arabic_medium, FontWeight.Medium),
    Font(R.font.ibm_plex_sans_arabic_semibold, FontWeight.SemiBold),
)

/**
 * Titles: Reem Kufi, a Kufic display face in the manner of early Quran headings, with a
 * matching geometric Latin. One variable file carries every weight. SIL Open Font License 1.1.
 * (Before Android 8 the file's default weight is used for all of them.)
 */
@OptIn(ExperimentalTextApi::class)
val DisplayFontFamily = FontFamily(
    listOf(FontWeight.Normal, FontWeight.Medium, FontWeight.SemiBold, FontWeight.Bold).map { weight ->
        Font(
            R.font.reem_kufi,
            weight = weight,
            variationSettings = FontVariation.Settings(FontVariation.weight(weight.weight)),
        )
    },
)

/**
 * Type scale. Display and headline styles, and the title of a screen, are set in the display
 * face; everything that is read at length is in the text face. Line heights are looser than
 * Material's defaults because Arabic needs room above and below the baseline for its marks; the
 * same values read comfortably in Latin.
 */
internal val AppTypography = Typography(
    displayLarge = display(44, 60, FontWeight.SemiBold),
    displayMedium = display(38, 52, FontWeight.SemiBold),
    displaySmall = display(32, 46, FontWeight.SemiBold),
    headlineLarge = display(28, 42, FontWeight.SemiBold),
    headlineMedium = display(24, 36, FontWeight.SemiBold),
    headlineSmall = display(21, 32, FontWeight.Medium),
    titleLarge = display(19, 30, FontWeight.Medium),
    titleMedium = text(16, 26, FontWeight.SemiBold),
    titleSmall = text(14, 22, FontWeight.SemiBold),
    bodyLarge = text(16, 26, FontWeight.Normal),
    bodyMedium = text(14, 22, FontWeight.Normal),
    bodySmall = text(12, 18, FontWeight.Normal),
    labelLarge = text(14, 20, FontWeight.Medium),
    labelMedium = text(12, 18, FontWeight.Medium),
    labelSmall = text(11, 16, FontWeight.Medium),
)

private fun text(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = UiFontFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)

private fun display(size: Int, lineHeight: Int, weight: FontWeight) = TextStyle(
    fontFamily = DisplayFontFamily,
    fontSize = size.sp,
    lineHeight = lineHeight.sp,
    fontWeight = weight,
)
