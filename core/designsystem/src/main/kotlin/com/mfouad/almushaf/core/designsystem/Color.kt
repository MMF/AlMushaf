package com.mfouad.almushaf.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color

/**
 * Raw palette, inspired by the Madinah Mushaf: the deep green of its cover, the gold of its
 * ornaments and the warm tone of its paper. Screens never use these directly; they go through
 * the Material colour scheme or [PagePalette].
 */
internal object Palette {
    val Green10 = Color(0xFF002117)
    val Green20 = Color(0xFF003827)
    val Green30 = Color(0xFF0F4C3A)
    val Green40 = Color(0xFF1F6650)
    val Green80 = Color(0xFF8FD3B5)
    val Green90 = Color(0xFFCFE9DC)
    val Green95 = Color(0xFFE6F4EC)

    val Gold20 = Color(0xFF3F2E04)
    val Gold30 = Color(0xFF58441A)
    val Gold40 = Color(0xFF8A6A2F)
    val Gold60 = Color(0xFFB8935A)
    val Gold80 = Color(0xFFE0C38A)
    val Gold90 = Color(0xFFF5E3BF)

    val Paper = Color(0xFFFBF8F1)
    val PaperLow = Color(0xFFF6F2E8)
    val PaperMid = Color(0xFFF1ECE0)
    val PaperHigh = Color(0xFFEBE6D9)
    val PaperHighest = Color(0xFFE5E0D2)
    val Ink = Color(0xFF1C1B17)
    val InkSoft = Color(0xFF4B473C)

    val Sepia = Color(0xFFF3E7CF)
    val SepiaLow = Color(0xFFEFE1C6)
    val SepiaMid = Color(0xFFEADABB)
    val SepiaHigh = Color(0xFFE4D2B0)
    val SepiaHighest = Color(0xFFDDCAA5)
    val SepiaInk = Color(0xFF3B2F1E)
    val SepiaInkSoft = Color(0xFF5E4E37)

    val Night = Color(0xFF101411)
    val NightLow = Color(0xFF181D19)
    val NightMid = Color(0xFF1C211D)
    val NightHigh = Color(0xFF262B27)
    val NightHighest = Color(0xFF313632)
    val NightInk = Color(0xFFE2E3DD)
    val NightInkSoft = Color(0xFFBFC9C1)
}

internal val LightColors: ColorScheme = lightColorScheme(
    primary = Palette.Green30,
    onPrimary = Color.White,
    primaryContainer = Palette.Green90,
    onPrimaryContainer = Palette.Green10,
    secondary = Palette.Gold40,
    onSecondary = Color.White,
    secondaryContainer = Palette.Gold90,
    onSecondaryContainer = Color(0xFF2B1E00),
    tertiary = Palette.Green40,
    onTertiary = Color.White,
    tertiaryContainer = Palette.Green95,
    onTertiaryContainer = Palette.Green10,
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Palette.Paper,
    onSurface = Palette.Ink,
    surfaceVariant = Color(0xFFE8E2D3),
    onSurfaceVariant = Palette.InkSoft,
    outline = Color(0xFF7C776A),
    outlineVariant = Color(0xFFD9D3C3),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Palette.PaperLow,
    surfaceContainer = Palette.PaperMid,
    surfaceContainerHigh = Palette.PaperHigh,
    surfaceContainerHighest = Palette.PaperHighest,
    surfaceTint = Palette.Green30,
    inverseSurface = Color(0xFF31302B),
    inverseOnSurface = Color(0xFFF4F0E6),
    inversePrimary = Palette.Green80,
)

internal val SepiaColors: ColorScheme = LightColors.copy(
    background = Palette.Sepia,
    onBackground = Palette.SepiaInk,
    surface = Palette.Sepia,
    onSurface = Palette.SepiaInk,
    surfaceVariant = Palette.SepiaHigh,
    onSurfaceVariant = Palette.SepiaInkSoft,
    outline = Color(0xFF857457),
    outlineVariant = Color(0xFFD2BF99),
    surfaceContainerLowest = Color(0xFFF8EEDA),
    surfaceContainerLow = Palette.SepiaLow,
    surfaceContainer = Palette.SepiaMid,
    surfaceContainerHigh = Palette.SepiaHigh,
    surfaceContainerHighest = Palette.SepiaHighest,
    secondaryContainer = Color(0xFFE9D2A0),
)

internal val DarkColors: ColorScheme = darkColorScheme(
    primary = Palette.Green80,
    onPrimary = Palette.Green20,
    primaryContainer = Palette.Green30,
    onPrimaryContainer = Color(0xFFABF0D0),
    secondary = Palette.Gold80,
    onSecondary = Palette.Gold20,
    secondaryContainer = Palette.Gold30,
    onSecondaryContainer = Color(0xFFFDDFA4),
    tertiary = Palette.Green80,
    onTertiary = Palette.Green20,
    tertiaryContainer = Color(0xFF1A3A2E),
    onTertiaryContainer = Palette.Green90,
    background = Palette.Night,
    onBackground = Palette.NightInk,
    surface = Palette.Night,
    onSurface = Palette.NightInk,
    surfaceVariant = Color(0xFF404943),
    onSurfaceVariant = Palette.NightInkSoft,
    outline = Color(0xFF89938C),
    outlineVariant = Color(0xFF353C37),
    surfaceContainerLowest = Color(0xFF0B0F0C),
    surfaceContainerLow = Palette.NightLow,
    surfaceContainer = Palette.NightMid,
    surfaceContainerHigh = Palette.NightHigh,
    surfaceContainerHighest = Palette.NightHighest,
    surfaceTint = Palette.Green80,
    inverseSurface = Palette.NightInk,
    inverseOnSurface = Color(0xFF2D322E),
    inversePrimary = Palette.Green30,
)
