package com.mfouad.almushaf.core.model

/**
 * Turns the HTML that tafsir and translation sources deliver into plain text with paragraph
 * breaks. Footnote markers are removed; the wording itself is never changed.
 */
object TextCleaner {
    private val footnote = Regex("<sup[^>]*>.*?</sup>", setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL))
    private val blockEnd = Regex("</(p|div|h[1-6]|li|blockquote)>|<br\\s*/?>", RegexOption.IGNORE_CASE)
    private val tag = Regex("<[^>]+>")
    private val numericEntity = Regex("&#(x?[0-9a-fA-F]+);")
    private val spaces = Regex("[ \\t\\u00A0]+")
    private val blankLines = Regex("\\n\\s*\\n+")

    fun clean(html: String): String {
        var s = footnote.replace(html, "")
        s = blockEnd.replace(s, "\n")
        s = tag.replace(s, "")
        s = s.replace("&nbsp;", " ").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">")
            .replace("&apos;", "'").replace("&amp;", "&")
        s = numericEntity.replace(s) { m ->
            val v = m.groupValues[1]
            val code = if (v.startsWith("x", ignoreCase = true)) v.drop(1).toIntOrNull(16) else v.toIntOrNull()
            code?.let { String(Character.toChars(it)) } ?: m.value
        }
        s = spaces.replace(s, " ")
        s = s.lines().joinToString("\n") { it.trim() }
        return blankLines.replace(s, "\n\n").trim()
    }
}
