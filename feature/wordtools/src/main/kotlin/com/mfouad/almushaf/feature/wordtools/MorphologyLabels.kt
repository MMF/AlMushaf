package com.mfouad.almushaf.feature.wordtools

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.mfouad.almushaf.core.data.MorphSegment

/** Turns the tag codes of a word segment into readable grammar terms in the UI language. */
internal object MorphologyLabels {

    private val personGenderNumber = Regex("^([123])?([MF])?([SDP])?$")

    /** Resource of the verb pattern (wazn) for a verb or a noun derived from a verb form. */
    fun verbPattern(segment: MorphSegment): Int? {
        val form = segment.value("VF")?.toIntOrNull() ?: return null
        return MorphologyTerms.verbForms.getOrNull(form - 1)
    }

    @Composable
    fun describe(segment: MorphSegment): List<String> {
        val out = ArrayList<String>()
        val features = segment.features
        val isParticle = segment.tag == "P"

        when {
            segment.isPrefix -> out += stringResource(MorphologyTerms.other.getValue("PREFIX"))
            segment.isSuffix -> out += stringResource(MorphologyTerms.other.getValue("SUFFIX"))
        }
        // What kind of word this part is.
        val type = features.firstNotNullOfOrNull { f ->
            when {
                f == "DET" -> MorphologyTerms.other["DET"]
                isParticle -> MorphologyTerms.particles[f] ?: MorphologyTerms.types[f]
                else -> MorphologyTerms.types[f]
            }
        } ?: MorphologyTerms.types[segment.tag].takeIf { !isParticle }
        type?.let { out += stringResource(it) }

        for (f in features) {
            when {
                f == "PREF" || f == "SUFF" || f == "DET" -> Unit
                f.startsWith("ROOT:") || f.startsWith("LEM:") || f.startsWith("VF:") -> Unit
                f.startsWith("MOOD:") -> MorphologyTerms.verbGrammar[f.substringAfter(':')]?.let { out += stringResource(it) }
                f.startsWith("FAM:") -> family(f.substringAfter(':'))?.let { out += stringResource(it) }
                isParticle -> Unit // particle types were handled above
                segment.tag == "V" && f in MorphologyTerms.verbTenses -> out += stringResource(MorphologyTerms.verbTenses.getValue(f))
                segment.tag == "N" && f in MorphologyTerms.nounForms -> out += stringResource(MorphologyTerms.nounForms.getValue(f))
                segment.tag == "N" && f in MorphologyTerms.nounGrammar -> out += stringResource(MorphologyTerms.nounGrammar.getValue(f))
                f in MorphologyTerms.attrs -> out += stringResource(MorphologyTerms.attrs.getValue(f))
                f in MorphologyTerms.types -> Unit
                else -> personGenderNumber.matchEntire(f)?.let { m ->
                    val parts = m.groupValues.drop(1).filter { it.isNotEmpty() }.mapNotNull { MorphologyTerms.pronounAttrs[it] }
                    if (parts.isNotEmpty()) out += parts.map { stringResource(it) }.joinToString(" ")
                }
            }
        }
        return out.distinct()
    }

    private fun family(value: String): Int? = when {
        value.startsWith("إ") -> R.string.morph_fam_inna
        value.contains("كَان") || value == "كان" -> R.string.morph_fam_kana
        value.contains("كَاد") || value == "كاد" -> R.string.morph_fam_kada
        else -> null
    }
}
