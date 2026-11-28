package com.mfouad.almushaf.core.model

/**
 * The ayat the daily widget cycles through. This is an editorial selection of references only
 * (short, self-contained ayat of remembrance, mercy and patience); the text always comes from
 * the Quran database. The project owner can change the list freely.
 */
object DailyAyah {
    val keys: List<AyahKey> = listOf(
        AyahKey(2, 152), AyahKey(2, 153), AyahKey(2, 186), AyahKey(2, 201), AyahKey(2, 255), AyahKey(2, 286),
        AyahKey(3, 8), AyahKey(3, 139), AyahKey(3, 173), AyahKey(3, 200), AyahKey(7, 56), AyahKey(8, 2),
        AyahKey(9, 51), AyahKey(11, 88), AyahKey(13, 28), AyahKey(14, 7), AyahKey(16, 97), AyahKey(16, 128),
        AyahKey(17, 9), AyahKey(17, 82), AyahKey(18, 10), AyahKey(20, 114), AyahKey(21, 87), AyahKey(24, 35),
        AyahKey(25, 74), AyahKey(29, 69), AyahKey(33, 41), AyahKey(39, 53), AyahKey(40, 60), AyahKey(49, 13),
        AyahKey(55, 60), AyahKey(57, 4), AyahKey(59, 22), AyahKey(65, 3), AyahKey(67, 2), AyahKey(93, 5),
        AyahKey(94, 5), AyahKey(94, 6), AyahKey(103, 3), AyahKey(112, 1),
    )

    fun forDay(epochDay: Long): AyahKey = keys[(epochDay % keys.size).toInt().let { if (it < 0) it + keys.size else it }]
}
