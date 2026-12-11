package com.mfouad.almushaf.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.mfouad.almushaf.core.model.ThemeMode

/** 4dp grid. */
@Immutable
data class Spacing(
    val xxs: Dp = 2.dp,
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp,
    val xxxl: Dp = 48.dp,
    /** Side gutter of every screen. */
    val gutter: Dp = 20.dp,
)

/** Colours Material has no slot for. */
@Immutable
data class ExtraColors(
    /** Gold used for ornaments, active markers and progress. */
    val gold: Color,
    /** Hairline separators (the divider token); replaces elevation shadows throughout the app. */
    val hairline: Color,
)

val LocalSpacing = staticCompositionLocalOf { Spacing() }
val LocalExtraColors = staticCompositionLocalOf { ExtraColors(PaperColors.gold, PaperColors.divider) }
val LocalAppColors = staticCompositionLocalOf { PaperColors }
val LocalIsDark = staticCompositionLocalOf { false }

internal val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(6.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

@Composable
fun isDarkTheme(mode: ThemeMode): Boolean = when (mode) {
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
    ThemeMode.LIGHT, ThemeMode.SEPIA, ThemeMode.GREEN, ThemeMode.BLUE -> false
    ThemeMode.DARK -> true
}

@Composable
fun AlMushafTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit,
) {
    val dark = isDarkTheme(themeMode)
    val colors = when {
        dark -> NightColors
        themeMode == ThemeMode.SEPIA -> SepiaAppColors
        themeMode == ThemeMode.GREEN -> GreenColors
        themeMode == ThemeMode.BLUE -> BlueColors
        else -> PaperColors
    }
    val scheme = remember(colors) { colors.toColorScheme() }
    CompositionLocalProvider(
        LocalSpacing provides Spacing(),
        LocalAppColors provides colors,
        LocalExtraColors provides ExtraColors(gold = colors.gold, hairline = colors.divider),
        LocalIsDark provides dark,
    ) {
        MaterialTheme(colorScheme = scheme, typography = AppTypography, shapes = AppShapes, content = content)
    }
}

object AppTheme {
    val colors: AppColors
        @Composable get() = LocalAppColors.current
    val spacing: Spacing
        @Composable get() = LocalSpacing.current
    val extra: ExtraColors
        @Composable get() = LocalExtraColors.current
}
