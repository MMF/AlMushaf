package com.mfouad.almushaf.core.model

/**
 * The tajweed rules marked in the text. The order is part of the stored data (spans refer to
 * rules by index), so new rules may only be appended.
 */
enum class TajweedRule(val sourceClass: String) {
    HAMZAT_WASL("ham_wasl"),
    SILENT("slnt"),
    LAM_SHAMSIYYAH("laam_shamsiyah"),
    MADD_NORMAL("madda_normal"),
    MADD_PERMISSIBLE("madda_permissible"),
    MADD_OBLIGATORY("madda_obligatory"),
    MADD_NECESSARY("madda_necessary"),
    QALQALAH("qalaqah"),
    GHUNNAH("ghunnah"),
    IKHFA("ikhafa"),
    IKHFA_SHAFAWI("ikhafa_shafawi"),
    IDGHAM_GHUNNAH("idgham_ghunnah"),
    IDGHAM_NO_GHUNNAH("idgham_wo_ghunnah"),
    IDGHAM_SHAFAWI("idgham_shafawi"),
    IDGHAM_MUTAJANISAYN("idgham_mutajanisayn"),
    IDGHAM_MUTAQARIBAYN("idgham_mutaqaribayn"),
    IQLAB("iqlab"),
}

/** A run of characters of an ayah's displayed text that one rule applies to. */
data class TajweedSpan(val start: Int, val end: Int, val rule: TajweedRule) {
    companion object {
        /** Parses "start:end:rule,..." as stored by the content pipeline. */
        fun parse(spans: String): List<TajweedSpan> = spans.split(',').mapNotNull { part ->
            val f = part.split(':')
            if (f.size != 3) return@mapNotNull null
            val start = f[0].toIntOrNull() ?: return@mapNotNull null
            val end = f[1].toIntOrNull() ?: return@mapNotNull null
            val rule = f[2].toIntOrNull()?.let { TajweedRule.entries.getOrNull(it) } ?: return@mapNotNull null
            if (start < 0 || end <= start) null else TajweedSpan(start, end, rule)
        }
    }
}
