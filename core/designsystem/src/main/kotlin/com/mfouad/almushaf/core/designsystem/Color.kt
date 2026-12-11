package com.mfouad.almushaf.core.designsystem

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * The app's colour tokens: "a modern illuminated manuscript". The browns of the surah-name frame
 * (its dark outline, the brown of its shading and the tan of its field), gold leaf and warm
 * paper. The primary colour was emerald until the owner asked for the frame's browns instead.
 *
 * Screens read these through [AppTheme.colors] or the Material colour scheme built from them;
 * no screen states a colour of its own. Wallpaper-based dynamic colour is never used.
 *
 * Gold is an accent: markers, active states, thin lines. [gold] and [goldSoft] are never used
 * for text or for large fills; where a gold word is wanted, [goldInk] is the tone that meets
 * WCAG AA on every surface of its theme (checked in `ColorContrastTest`).
 */
@Immutable
data class AppColors(
    val background: Color,
    /** Cards and sheets. */
    val surface: Color,
    /** Raised or inset areas on a surface: tiles, chips, tracks. */
    val raised: Color,
    val primary: Color,
    /** The frame's dark outline brown: hero gradients, pressed states. */
    val primaryDark: Color,
    val onPrimary: Color,
    /** A pale tan fill behind selected items. */
    val primarySoft: Color,
    /** Gold leaf: ornaments, markers, progress, thin lines. */
    val gold: Color,
    /** Pale gold for small fills. */
    val goldSoft: Color,
    /** Gold dark (or light) enough to be read as text. */
    val goldInk: Color,
    val text: Color,
    val textSecondary: Color,
    val divider: Color,
    /** The hero card: a brown field in every theme. */
    val heroTop: Color,
    val heroBottom: Color,
    val onHero: Color,
    val onHeroSecondary: Color,
    /** Gold on the hero card. */
    val heroGold: Color,
    val isDark: Boolean,
)

val PaperColors = AppColors(
    background = Color(0xFFFBF7EE),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFF4EEDF),
    primary = Color(0xFF664C37),
    primaryDark = Color(0xFF281D18),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFF0E2D1),
    gold = Color(0xFFB8893A),
    goldSoft = Color(0xFFE9D9B0),
    goldInk = Color(0xFF7D5B1E),
    text = Color(0xFF2A221C),
    textSecondary = Color(0xFF6B6157),
    divider = Color(0xFFE6DFCF),
    heroTop = Color(0xFF664C37),
    heroBottom = Color(0xFF33251D),
    onHero = Color(0xFFFBF7EE),
    onHeroSecondary = Color(0xFFE0CDB6),
    heroGold = Color(0xFFE9D9B0),
    isDark = false,
)

val SepiaAppColors = AppColors(
    background = Color(0xFFF4EAD3),
    surface = Color(0xFFFBF4E2),
    raised = Color(0xFFEBDDBE),
    primary = Color(0xFF664C37),
    primaryDark = Color(0xFF281D18),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFE6D3B8),
    gold = Color(0xFFAD7D2E),
    goldSoft = Color(0xFFE2CD9A),
    goldInk = Color(0xFF735214),
    text = Color(0xFF2E2618),
    textSecondary = Color(0xFF62533B),
    divider = Color(0xFFDDCFAD),
    heroTop = Color(0xFF664C37),
    heroBottom = Color(0xFF33251D),
    onHero = Color(0xFFFBF4E2),
    onHeroSecondary = Color(0xFFE0CDB6),
    heroGold = Color(0xFFE9D9B0),
    isDark = false,
)

/** Islamic green: the deep green of mosque tiles and old mushaf covers, with the same gold. */
val GreenColors = AppColors(
    background = Color(0xFFF4F8F2),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFE7F0E5),
    primary = Color(0xFF0F6B4A),
    primaryDark = Color(0xFF07372A),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFD5EADD),
    gold = Color(0xFFB8893A),
    goldSoft = Color(0xFFE9D9B0),
    goldInk = Color(0xFF7D5B1E),
    text = Color(0xFF1C2620),
    textSecondary = Color(0xFF55635A),
    divider = Color(0xFFDAE5D9),
    heroTop = Color(0xFF0F6B4A),
    heroBottom = Color(0xFF073624),
    onHero = Color(0xFFF4F8F2),
    onHeroSecondary = Color(0xFFCFE4D7),
    heroGold = Color(0xFFE9D9B0),
    isDark = false,
)

/** Islamic blue: the deep blue of Iznik tiles, with the same gold. */
val BlueColors = AppColors(
    background = Color(0xFFF3F6FA),
    surface = Color(0xFFFFFFFF),
    raised = Color(0xFFE4EBF3),
    primary = Color(0xFF1D4F7C),
    primaryDark = Color(0xFF0B2540),
    onPrimary = Color(0xFFFFFFFF),
    primarySoft = Color(0xFFD4E2EF),
    gold = Color(0xFFB8893A),
    goldSoft = Color(0xFFE9D9B0),
    goldInk = Color(0xFF7D5B1E),
    text = Color(0xFF1B222B),
    textSecondary = Color(0xFF54606E),
    divider = Color(0xFFD8E0EA),
    heroTop = Color(0xFF1D4F7C),
    heroBottom = Color(0xFF0C2742),
    onHero = Color(0xFFF3F6FA),
    onHeroSecondary = Color(0xFFC2D3E5),
    heroGold = Color(0xFFE9D9B0),
    isDark = false,
)

val NightColors = AppColors(
    background = Color(0xFF14110E),
    surface = Color(0xFF1D1915),
    raised = Color(0xFF28211B),
    primary = Color(0xFFCCA077),
    primaryDark = Color(0xFFA9805A),
    onPrimary = Color(0xFF281D18),
    primarySoft = Color(0xFF3A2C21),
    gold = Color(0xFFD9B56A),
    goldSoft = Color(0xFF453A1F),
    goldInk = Color(0xFFD9B56A),
    text = Color(0xFFEFE8DB),
    textSecondary = Color(0xFFADA398),
    divider = Color(0xFF352C24),
    heroTop = Color(0xFF4A382B),
    heroBottom = Color(0xFF2A1F19),
    onHero = Color(0xFFECE7DA),
    onHeroSecondary = Color(0xFFC4B6A6),
    heroGold = Color(0xFFD9B56A),
    isDark = true,
)

/** The Material scheme of a theme, so stock components follow the same tokens. */
internal fun AppColors.toColorScheme(): ColorScheme {
    val high = lerp(raised, text, if (isDark) 0.06f else 0.015f)
    val highest = lerp(raised, text, if (isDark) 0.12f else 0.03f)
    return if (isDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primarySoft,
            onPrimaryContainer = Color(0xFFF0DCC6),
            secondary = goldInk,
            onSecondary = Color(0xFF2E2205),
            secondaryContainer = goldSoft,
            onSecondaryContainer = Color(0xFFF1DDAA),
            tertiary = primary,
            onTertiary = onPrimary,
            tertiaryContainer = primarySoft,
            onTertiaryContainer = Color(0xFFF0DCC6),
            background = background,
            onBackground = text,
            surface = background,
            onSurface = text,
            surfaceVariant = raised,
            onSurfaceVariant = textSecondary,
            outline = Color(0xFF82776B),
            outlineVariant = divider,
            surfaceContainerLowest = Color(0xFF0E0C0A),
            surfaceContainerLow = surface,
            surfaceContainer = raised,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceTint = Color.Transparent,
            inverseSurface = text,
            inverseOnSurface = Color(0xFF2A221C),
            inversePrimary = Color(0xFF664C37),
            error = Color(0xFFF2B8B5),
            onError = Color(0xFF601410),
            errorContainer = Color(0xFF5A2A27),
            onErrorContainer = Color(0xFFF9DEDC),
            scrim = Color(0xFF000000),
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primarySoft,
            onPrimaryContainer = primaryDark,
            secondary = goldInk,
            onSecondary = Color.White,
            secondaryContainer = goldSoft,
            onSecondaryContainer = Color(0xFF3D2C08),
            tertiary = primary,
            onTertiary = onPrimary,
            tertiaryContainer = primarySoft,
            onTertiaryContainer = primaryDark,
            background = background,
            onBackground = text,
            surface = background,
            onSurface = text,
            surfaceVariant = raised,
            onSurfaceVariant = textSecondary,
            outline = Color(0xFF857B70),
            outlineVariant = divider,
            surfaceContainerLowest = surface,
            surfaceContainerLow = surface,
            surfaceContainer = raised,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest,
            surfaceTint = Color.Transparent,
            inverseSurface = Color(0xFF2E2620),
            inverseOnSurface = Color(0xFFF3EFE4),
            inversePrimary = Color(0xFFCCA077),
            error = Color(0xFFA5362B),
            onError = Color.White,
            errorContainer = Color(0xFFF7DAD5),
            onErrorContainer = Color(0xFF5A1610),
            scrim = Color(0xFF000000),
        )
    }
}

private fun lerp(a: Color, b: Color, t: Float): Color = androidx.compose.ui.graphics.lerp(a, b, t)

/** WCAG 2 contrast ratio between two opaque colours, 1..21. */
fun contrastRatio(a: Color, b: Color): Float {
    fun channel(c: Float): Double = if (c <= 0.03928f) c / 12.92 else Math.pow((c + 0.055) / 1.055, 2.4)
    fun luminance(c: Color): Double = 0.2126 * channel(c.red) + 0.7152 * channel(c.green) + 0.0722 * channel(c.blue)
    val la = luminance(a)
    val lb = luminance(b)
    return ((maxOf(la, lb) + 0.05) / (minOf(la, lb) + 0.05)).toFloat()
}
