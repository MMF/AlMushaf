package com.mfouad.almushaf

import android.content.Intent
import com.mfouad.almushaf.core.reminders.ReminderLinks
import com.mfouad.almushaf.widget.DESTINATION_AYAH
import com.mfouad.almushaf.widget.DESTINATION_CONTINUE
import com.mfouad.almushaf.widget.EXTRA_AYAH
import com.mfouad.almushaf.widget.EXTRA_SURAH

/** A place inside the app that a reminder notification or a widget opens. */
sealed interface AppLink {
    /** Today's portion; [page] is where it starts, or null to show the khatmah screen. */
    data class Wird(val page: Int?) : AppLink
    data object Kahf : AppLink
    data object Review : AppLink
    data object ContinueReading : AppLink
    data class Ayah(val surah: Int, val ayah: Int) : AppLink
    data object Index : AppLink
    data object Search : AppLink
    data object Recitations : AppLink
    data class Plan(val planId: String) : AppLink
    data object CarMode : AppLink

    companion object {
        fun from(intent: Intent?): AppLink? = when (intent?.getStringExtra(ReminderLinks.EXTRA_DESTINATION)) {
            ReminderLinks.DESTINATION_WIRD -> Wird(intent.getIntExtra(ReminderLinks.EXTRA_PAGE, 0).takeIf { it > 0 })
            ReminderLinks.DESTINATION_KAHF -> Kahf
            ReminderLinks.DESTINATION_REVIEW -> Review
            DESTINATION_CONTINUE -> ContinueReading
            DESTINATION_AYAH -> Ayah(intent.getIntExtra(EXTRA_SURAH, 1), intent.getIntExtra(EXTRA_AYAH, 1))
            com.mfouad.almushaf.widget.DESTINATION_INDEX -> Index
            com.mfouad.almushaf.widget.DESTINATION_SEARCH -> Search
            com.mfouad.almushaf.widget.DESTINATION_AUDIO -> Recitations
            ReminderLinks.DESTINATION_PLAN -> intent.getStringExtra(ReminderLinks.EXTRA_PLAN)?.let { Plan(it) }
            com.mfouad.almushaf.widget.DESTINATION_CAR -> CarMode
            else -> null
        }
    }
}
