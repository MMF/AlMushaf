package com.mfouad.almushaf.core.audio

import com.mfouad.almushaf.core.model.AyahKey

/**
 * How recitation repeats.
 *
 * @param ayahRepeats times each ayah is played before moving on (1 = no repetition)
 * @param rangeEnd last ayah of the passage; playback stops (or loops) after it. Null = keep going.
 * @param rangeRepeats times the whole passage from [rangeStart] to [rangeEnd] is played
 * @param pauseBetweenAyat leave a silence as long as the ayah after it, to recite it back
 */
data class RepeatSettings(
    val ayahRepeats: Int = 1,
    val rangeStart: AyahKey? = null,
    val rangeEnd: AyahKey? = null,
    val rangeRepeats: Int = 1,
    val pauseBetweenAyat: Boolean = false,
) {
    val isDefault: Boolean get() = this == RepeatSettings()

    companion object {
        /** Stands for "until stopped". */
        const val FOREVER = Int.MAX_VALUE
    }
}

data class PlaybackState(
    /** Something is loaded: the mini player should be visible. */
    val active: Boolean = false,
    val playing: Boolean = false,
    val buffering: Boolean = false,
    val reciter: Reciter? = null,
    val surah: Int = 0,
    /** Ayah being recited; 0 while timings are unknown. */
    val ayah: Int = 0,
    /** Word being recited within [ayah]; 0 when unknown. */
    val word: Int = 0,
    val positionMs: Long = 0,
    val durationMs: Long = 0,
    val speed: Float = 1f,
    val repeat: RepeatSettings = RepeatSettings(),
    /** Wall-clock time at which the sleep timer stops playback, or null. */
    val sleepAt: Long? = null,
    /** The silence left for the listener to repeat an ayah is in progress. */
    val waitingForRepeat: Boolean = false,
    val error: Boolean = false,
) {
    val ayahKey: AyahKey? get() = if (active && surah > 0 && ayah > 0) AyahKey(surah, ayah) else null
}
