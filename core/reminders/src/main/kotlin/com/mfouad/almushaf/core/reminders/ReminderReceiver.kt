package com.mfouad.almushaf.core.reminders

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.mfouad.almushaf.core.data.KhatmahRepository
import com.mfouad.almushaf.core.data.MemorisationRepository
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderType
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

@EntryPoint
@InstallIn(SingletonComponent::class)
internal interface ReminderEntryPoint {
    fun reminders(): ReminderRepository
    fun khatmat(): KhatmahRepository
    fun memorisation(): MemorisationRepository
    fun plans(): com.mfouad.almushaf.core.data.PlanRepository
}

private fun entryPoint(context: Context) =
    EntryPointAccessors.fromApplication(context.applicationContext, ReminderEntryPoint::class.java)

/** An alarm fired: show the reminder, then set the alarm for its next occurrence. */
class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(EXTRA_ID, 0)
        if (id == 0L) return
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                val ep = entryPoint(context)
                val reminder = ep.reminders().get(id)
                if (reminder != null && reminder.enabled) {
                    ReminderNotifier.show(context, reminder, ep)
                    ep.reminders().scheduleNext(id)
                }
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val ACTION = "com.mfouad.almushaf.REMINDER"
        const val EXTRA_ID = "reminder_id"
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            try {
                entryPoint(context).reminders().rescheduleAll()
            } finally {
                pending.finish()
            }
        }
    }
}

/** Where a tapped reminder should take the reader; read by the activity from the launch intent. */
object ReminderLinks {
    const val EXTRA_DESTINATION = "almushaf.destination"
    const val EXTRA_PAGE = "almushaf.page"
    const val DESTINATION_WIRD = "wird"
    const val DESTINATION_KAHF = "kahf"
    const val DESTINATION_REVIEW = "review"
    const val DESTINATION_PLAN = "plan"
    const val EXTRA_PLAN = "almushaf.plan"
}

internal object ReminderNotifier {
    private const val CHANNEL = "reminders"

    suspend fun show(context: Context, reminder: Reminder, ep: ReminderEntryPoint) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            manager.createNotificationChannel(
                NotificationChannel(CHANNEL, context.getString(R.string.reminder_channel), NotificationManager.IMPORTANCE_DEFAULT),
            )
        }
        if (Build.VERSION.SDK_INT >= 33 &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
        ) {
            return // the user declined notifications; the screen that sets reminders explains this
        }
        val launch = context.packageManager.getLaunchIntentForPackage(context.packageName) ?: return
        launch.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val title: String
        val text: String
        when (reminder.type) {
            ReminderType.WIRD -> {
                val status = reminder.khatmahId?.let { ep.khatmat().status(it) } ?: ep.khatmat().current()
                val portion = status?.portion
                title = context.getString(R.string.reminder_wird_title)
                text = when {
                    portion?.fromPage != null && portion.toPage != null ->
                        context.getString(R.string.reminder_wird_pages, portion.fromPage, portion.toPage)
                    status != null && portion?.doneToday == true -> context.getString(R.string.reminder_wird_done)
                    else -> context.getString(R.string.reminder_wird_generic)
                }
                launch.putExtra(ReminderLinks.EXTRA_DESTINATION, ReminderLinks.DESTINATION_WIRD)
                portion?.fromPage?.let { launch.putExtra(ReminderLinks.EXTRA_PAGE, it) }
            }
            ReminderType.KAHF -> {
                title = context.getString(R.string.reminder_kahf_title)
                text = context.getString(R.string.reminder_kahf_text)
                launch.putExtra(ReminderLinks.EXTRA_DESTINATION, ReminderLinks.DESTINATION_KAHF)
            }
            ReminderType.REVIEW -> {
                val due = ep.memorisation().due().size
                title = context.getString(R.string.reminder_review_title)
                text = if (due > 0) {
                    context.resources.getQuantityString(R.plurals.reminder_review_due, due, due)
                } else {
                    context.getString(R.string.reminder_review_none)
                }
                launch.putExtra(ReminderLinks.EXTRA_DESTINATION, ReminderLinks.DESTINATION_REVIEW)
            }
            ReminderType.PLAN -> {
                val planId = reminder.planId ?: return
                val plan = ep.plans().definition(planId) ?: return
                // A paused or removed plan stays quiet, and so does one already done today.
                if (ep.plans().state(planId)?.active != true || ep.plans().doneToday(planId)) return
                val arabic = context.resources.configuration.locales[0].language == "ar"
                title = if (arabic) plan.titleAr else plan.titleEn
                text = context.getString(R.string.reminder_plan_text)
                launch.putExtra(ReminderLinks.EXTRA_DESTINATION, ReminderLinks.DESTINATION_PLAN)
                launch.putExtra(ReminderLinks.EXTRA_PLAN, planId)
                // Distinct data so reminders of different plans do not share one pending intent.
                launch.data = android.net.Uri.parse("almushaf://plan/$planId")
            }
        }
        val content = PendingIntent.getActivity(
            context, reminder.id.toInt(), launch, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_reminder)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setContentIntent(content)
            .setAutoCancel(true)
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .build()
        manager.notify(reminder.id.toInt() + 5000, notification)
    }
}
