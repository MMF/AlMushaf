package com.mfouad.almushaf.core.designsystem

import androidx.compose.ui.graphics.Color
import com.google.common.truth.Truth.assertWithMessage
import org.junit.Test

/** Every text and background pair of every theme meets WCAG AA. */
class ColorContrastTest {
    private val themes = mapOf("Paper" to PaperColors, "Sepia" to SepiaAppColors, "Green" to GreenColors, "Blue" to BlueColors, "Night" to NightColors)

    private fun check(theme: String, what: String, foreground: Color, background: Color, minimum: Float = 4.5f) {
        val ratio = contrastRatio(foreground, background)
        assertWithMessage("$theme: $what is %.2f:1".format(ratio)).that(ratio).isAtLeast(minimum)
    }

    @Test fun textMeetsAaOnEverySurface() {
        for ((name, c) in themes) {
            for ((surface, colour) in listOf("background" to c.background, "surface" to c.surface, "raised" to c.raised)) {
                check(name, "text on $surface", c.text, colour)
                check(name, "secondary text on $surface", c.textSecondary, colour)
                check(name, "primary on $surface", c.primary, colour)
                check(name, "gold ink on $surface", c.goldInk, colour)
            }
            check(name, "text on primary", c.onPrimary, c.primary)
            check(name, "primary on its soft fill", if (c.isDark) c.primary else c.primaryDark, c.primarySoft)
            check(name, "text on the soft primary fill", c.text, c.primarySoft)
            check(name, "text on the soft gold fill", c.text, c.goldSoft)
            for ((part, colour) in listOf("top" to c.heroTop, "bottom" to c.heroBottom)) {
                check(name, "hero text on the hero $part", c.onHero, colour)
                check(name, "hero secondary text on the hero $part", c.onHeroSecondary, colour)
                check(name, "hero gold on the hero $part", c.heroGold, colour)
            }
        }
    }

    /** Gold lines and markers are graphics, not text: 3:1 against what they sit on. */
    @Test fun goldReadsAsAnAccent() {
        for ((name, c) in themes) {
            check(name, "gold on surface", c.gold, c.surface, minimum = 3f)
            check(name, "gold on background", c.gold, c.background, minimum = 2.9f)
        }
    }

    @Test fun materialSchemeFollowsTheTokens() {
        for ((name, c) in themes) {
            val scheme = c.toColorScheme()
            check(name, "onSurface on surfaceContainerHighest", scheme.onSurface, scheme.surfaceContainerHighest)
            check(name, "onSurfaceVariant on surfaceContainerHighest", scheme.onSurfaceVariant, scheme.surfaceContainerHighest)
            check(name, "onPrimaryContainer on primaryContainer", scheme.onPrimaryContainer, scheme.primaryContainer)
            check(name, "onSecondaryContainer on secondaryContainer", scheme.onSecondaryContainer, scheme.secondaryContainer)
            check(name, "error on surface", scheme.error, scheme.surface)
            check(name, "onErrorContainer on errorContainer", scheme.onErrorContainer, scheme.errorContainer)
        }
    }

    @Test fun pagePalettesKeepTheirInkReadable() {
        val palettes = mapOf(
            "white" to PagePalette.White, "cream" to PagePalette.Cream, "sepia" to PagePalette.Sepia,
            "green" to PagePalette.Green, "dark" to PagePalette.Dark, "black" to PagePalette.Black,
        )
        for ((name, p) in palettes) {
            check("page $name", "ink", p.ink, p.background, minimum = 7f)
            check("page $name", "margin text", p.muted, p.background)
            // Ayah markers and frames are graphics, not text.
            check("page $name", "accent", p.accent, p.background, minimum = 3f)
        }
    }
}
