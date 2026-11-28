package com.mfouad.almushaf.core.designsystem

import androidx.compose.ui.graphics.Color
import com.mfouad.almushaf.core.model.TajweedRule

/**
 * Colour of each tajweed rule, following the convention readers know from printed tajweed
 * masahif: greys for letters that are not pronounced, blues for the madd family (deeper = longer),
 * red for qalqalah, orange for ghunnah, greens for idgham, violet for ikhfa.
 * A lighter set keeps the same hues readable on dark pages.
 */
object TajweedPalette {
    fun color(rule: TajweedRule, dark: Boolean): Color = if (dark) darkColors.getValue(rule) else lightColors.getValue(rule)

    private val lightColors: Map<TajweedRule, Color> = mapOf(
        TajweedRule.HAMZAT_WASL to Color(0xFF8E8E8E),
        TajweedRule.SILENT to Color(0xFF8E8E8E),
        TajweedRule.LAM_SHAMSIYYAH to Color(0xFF8E8E8E),
        TajweedRule.MADD_NORMAL to Color(0xFF3F6FE0),
        TajweedRule.MADD_PERMISSIBLE to Color(0xFF3046D9),
        TajweedRule.MADD_OBLIGATORY to Color(0xFF1C3BB0),
        TajweedRule.MADD_NECESSARY to Color(0xFF000EA8),
        TajweedRule.QALQALAH to Color(0xFFD0161F),
        TajweedRule.GHUNNAH to Color(0xFFE06A0A),
        TajweedRule.IKHFA to Color(0xFF8E0AA3),
        TajweedRule.IKHFA_SHAFAWI to Color(0xFFC400A8),
        TajweedRule.IDGHAM_GHUNNAH to Color(0xFF0F8A6B),
        TajweedRule.IDGHAM_NO_GHUNNAH to Color(0xFF128A00),
        TajweedRule.IDGHAM_SHAFAWI to Color(0xFF4E9E00),
        TajweedRule.IDGHAM_MUTAJANISAYN to Color(0xFF7A8B00),
        TajweedRule.IDGHAM_MUTAQARIBAYN to Color(0xFF7A8B00),
        TajweedRule.IQLAB to Color(0xFF0E97CF),
    )

    private val darkColors: Map<TajweedRule, Color> = mapOf(
        TajweedRule.HAMZAT_WASL to Color(0xFF9A9A9A),
        TajweedRule.SILENT to Color(0xFF9A9A9A),
        TajweedRule.LAM_SHAMSIYYAH to Color(0xFF9A9A9A),
        TajweedRule.MADD_NORMAL to Color(0xFF8FB0FF),
        TajweedRule.MADD_PERMISSIBLE to Color(0xFF7F95FF),
        TajweedRule.MADD_OBLIGATORY to Color(0xFF6F87F5),
        TajweedRule.MADD_NECESSARY to Color(0xFF8A90FF),
        TajweedRule.QALQALAH to Color(0xFFFF6B70),
        TajweedRule.GHUNNAH to Color(0xFFFFA24D),
        TajweedRule.IKHFA to Color(0xFFD67CE6),
        TajweedRule.IKHFA_SHAFAWI to Color(0xFFF07CDD),
        TajweedRule.IDGHAM_GHUNNAH to Color(0xFF4FCFAA),
        TajweedRule.IDGHAM_NO_GHUNNAH to Color(0xFF63D455),
        TajweedRule.IDGHAM_SHAFAWI to Color(0xFF9BD957),
        TajweedRule.IDGHAM_MUTAJANISAYN to Color(0xFFC3CF55),
        TajweedRule.IDGHAM_MUTAQARIBAYN to Color(0xFFC3CF55),
        TajweedRule.IQLAB to Color(0xFF5CC8F2),
    )
}
