package com.memory.app.reminder

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.memory.app.data.AppDatabase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** Báo thức mất khi khởi động lại máy hoặc đổi giờ: đặt lại tất cả. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                ReminderScheduler.rescheduleAll(context, AppDatabase.get(context).dao().events())
                DailyWorker.enqueue(context)
            } finally {
                pending.finish()
            }
        }
    }
}
