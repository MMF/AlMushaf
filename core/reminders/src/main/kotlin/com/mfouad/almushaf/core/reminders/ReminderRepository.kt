package com.mfouad.almushaf.core.reminders

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.mfouad.almushaf.core.data.TimeSource
import com.mfouad.almushaf.core.database.user.ReminderDao
import com.mfouad.almushaf.core.database.user.ReminderEntity
import com.mfouad.almushaf.core.model.Reminder
import com.mfouad.almushaf.core.model.ReminderSchedule
import com.mfouad.almushaf.core.model.ReminderType
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.DayOfWeek
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton

/** Sets and cancels the system alarms behind reminders. */
interface AlarmScheduler {
    /** True when the system lets the app ring at the exact minute. */
    fun canScheduleExact(): Boolean
    fun schedule(reminderId: Long, triggerAtMillis: Long)
    fun cancel(reminderId: Long)
}

class SystemAlarmScheduler @Inject constructor(
    @ApplicationContext private val context: Context,
) : AlarmScheduler {
    private val alarms get() = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    override fun canScheduleExact(): Boolean = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarms.canScheduleExactAlarms()

    override fun schedule(reminderId: Long, triggerAtMillis: Long) {
        val intent = pendingIntent(reminderId)
        // "AllowWhileIdle" delivers the alarm in Doze. Without the exact-alarm permission the
        // system may shift it by a few minutes, but the reminder still arrives.
        if (canScheduleExact()) {
            alarms.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
        } else {
            alarms.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, intent)
        }
    }

    override fun cancel(reminderId: Long) {
        alarms.cancel(pendingIntent(reminderId))
    }

    private fun pendingIntent(reminderId: Long): PendingIntent = PendingIntent.getBroadcast(
        context,
        reminderId.toInt(),
        Intent(context, ReminderReceiver::class.java).setAction(ReminderReceiver.ACTION).putExtra(ReminderReceiver.EXTRA_ID, reminderId),
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
}

/** Reminders: daily wird, Friday al-Kahf, memorisation review. Saving one schedules its alarm. */
@Singleton
class ReminderRepository @Inject constructor(
    private val dao: ReminderDao,
    private val scheduler: AlarmScheduler,
    private val time: TimeSource,
) {
    val reminders: Flow<List<Reminder>> = dao.observeAll().map { list -> list.map { it.toModel() } }

    val exactAlarmsAllowed: Boolean get() = scheduler.canScheduleExact()

    suspend fun get(id: Long): Reminder? = dao.get(id)?.toModel()

    /** Creates (id 0) or updates a reminder and sets its alarm. Returns its id. */
    suspend fun save(reminder: Reminder): Long {
        val entity = ReminderEntity(
            id = reminder.id,
            type = reminder.type.ordinal,
            hour = reminder.hour.coerceIn(0, 23),
            minute = reminder.minute.coerceIn(0, 59),
            // Al-Kahf is read on Friday whatever was passed in.
            daysMask = ReminderSchedule.toMask(if (reminder.type == ReminderType.KAHF) setOf(DayOfWeek.FRIDAY) else reminder.days),
            enabled = reminder.enabled,
            khatmahId = reminder.khatmahId,
            planId = reminder.planId,
        )
        val rowId = dao.upsert(entity)
        val id = if (reminder.id == 0L) rowId else reminder.id
        scheduleNext(id)
        return id
    }

    suspend fun setEnabled(id: Long, enabled: Boolean) {
        val r = get(id) ?: return
        save(r.copy(enabled = enabled))
    }

    suspend fun delete(id: Long) {
        scheduler.cancel(id)
        dao.delete(id)
    }

    /** Sets the alarm for the reminder's next occurrence, or cancels it when it is off. */
    suspend fun scheduleNext(id: Long) {
        val reminder = get(id)
        val next = reminder?.let { ReminderSchedule.next(it, time.now()) }
        if (next == null) {
            scheduler.cancel(id)
        } else {
            scheduler.schedule(id, next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli())
        }
    }

    /** After a reboot, update or clock change. */
    suspend fun rescheduleAll() {
        dao.all().forEach { scheduleNext(it.id) }
    }

    private fun ReminderEntity.toModel() = Reminder(
        id = id,
        type = ReminderType.entries.getOrElse(type) { ReminderType.WIRD },
        hour = hour,
        minute = minute,
        days = ReminderSchedule.fromMask(daysMask),
        enabled = enabled,
        khatmahId = khatmahId,
        planId = planId,
    )
}
