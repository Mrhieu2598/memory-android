package com.memory.app.reminder

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.memory.app.data.AppDatabase
import com.memory.app.widget.WidgetUpdater
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Chạy mỗi ngày ngay sau 0 giờ: đổi số ngày trên widget và đặt nhắc cho lần kế tiếp. */
class DailyWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        ReminderScheduler.rescheduleAll(applicationContext, AppDatabase.get(applicationContext).dao().events())
        WidgetUpdater.updateAll(applicationContext)
        return Result.success()
    }

    companion object {
        fun enqueue(context: Context) {
            val now = LocalDateTime.now()
            val next = now.toLocalDate().plusDays(1).atTime(0, 1)
            val delay = Duration.between(now, next).toMinutes()
            val req = PeriodicWorkRequestBuilder<DailyWorker>(24, TimeUnit.HOURS)
                .setInitialDelay(delay, TimeUnit.MINUTES)
                .build()
            WorkManager.getInstance(context).enqueueUniquePeriodicWork("daily", ExistingPeriodicWorkPolicy.UPDATE, req)
        }
    }
}
