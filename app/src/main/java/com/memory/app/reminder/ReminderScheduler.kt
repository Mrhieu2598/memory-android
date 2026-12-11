package com.memory.app.reminder

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.memory.app.data.EventEntity
import com.memory.app.domain.Dates
import com.memory.app.domain.Occurrences
import java.time.LocalDateTime
import java.time.ZoneId

/** Đặt báo thức cho từng lời nhắc của từng mốc. Mỗi mốc có tối đa 6 lời nhắc (theo REMIND_OPTIONS). */
object ReminderScheduler {
    const val EXTRA_EVENT = "event"
    const val EXTRA_DAYS = "days"

    private fun code(eventId: Long, slot: Int) = (eventId * 8 + slot).toInt()

    private fun intent(context: Context, eventId: Long, days: Int, slot: Int, create: Boolean): PendingIntent? {
        val i = Intent(context, ReminderReceiver::class.java)
            .setAction("com.memory.app.REMIND.$eventId.$slot")
            .putExtra(EXTRA_EVENT, eventId)
            .putExtra(EXTRA_DAYS, days)
        val flags = PendingIntent.FLAG_IMMUTABLE or if (create) PendingIntent.FLAG_UPDATE_CURRENT else PendingIntent.FLAG_NO_CREATE
        return PendingIntent.getBroadcast(context, code(eventId, slot), i, flags)
    }

    fun cancel(context: Context, eventId: Long) {
        val am = context.getSystemService(AlarmManager::class.java)
        Dates.REMIND_OPTIONS.indices.forEach { slot ->
            intent(context, eventId, 0, slot, false)?.let { am.cancel(it); it.cancel() }
        }
    }

    fun schedule(context: Context, e: EventEntity) {
        cancel(context, e.id)
        val am = context.getSystemService(AlarmManager::class.java)
        val now = LocalDateTime.now()
        Occurrences.reminders(e).forEach { r ->
            if (!r.at.isAfter(now)) return@forEach
            val slot = Dates.REMIND_OPTIONS.indexOf(r.daysBefore).takeIf { it >= 0 } ?: return@forEach
            val pi = intent(context, e.id, r.daysBefore, slot, true) ?: return@forEach
            val ms = r.at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
            val exact = Build.VERSION.SDK_INT < 31 || am.canScheduleExactAlarms()
            if (exact) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
            else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, ms, pi)
        }
    }

    fun rescheduleAll(context: Context, events: List<EventEntity>) = events.forEach { schedule(context, it) }

    fun canExact(context: Context): Boolean =
        Build.VERSION.SDK_INT < 31 || context.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()
}
