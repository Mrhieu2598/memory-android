package com.memory.app.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.memory.app.MainActivity
import com.memory.app.R
import com.memory.app.domain.Dates
import com.memory.app.domain.Occurrences
import com.memory.app.widget.WidgetUpdater
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_EVENT, -1)
        val days = intent.getIntExtra(ReminderScheduler.EXTRA_DAYS, 0)
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val dao = com.memory.app.data.AppDatabase.get(context).dao()
                val e = dao.event(id) ?: return@launch
                val info = Occurrences.info(e)
                notify(context, e.id, e.title, Occurrences.reminderMessage(days, info), Dates.long(info.date))
                ReminderScheduler.schedule(context, e)
                WidgetUpdater.updateAll(context)
            } finally {
                pending.finish()
            }
        }
    }

    companion object {
        const val CHANNEL = "reminders"

        fun createChannel(context: Context) {
            val ch = NotificationChannel(CHANNEL, "Nhắc mốc", NotificationManager.IMPORTANCE_HIGH)
            ch.description = "Nhắc trước các ngày sinh nhật, ngày cưới, ngày giỗ"
            context.getSystemService(NotificationManager::class.java).createNotificationChannel(ch)
        }

        fun notify(context: Context, eventId: Long, title: String, text: String, sub: String) {
            if (android.os.Build.VERSION.SDK_INT >= 33 &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
            ) return
            val open = PendingIntent.getActivity(
                context, eventId.toInt(),
                Intent(context, MainActivity::class.java).putExtra(MainActivity.EXTRA_EVENT, eventId)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
                PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
            )
            val n = NotificationCompat.Builder(context, CHANNEL)
                .setSmallIcon(R.drawable.ic_notif)
                .setColor(0xFFE2475B.toInt())
                .setContentTitle(text)
                .setContentText(sub)
                .setSubText(title)
                .setContentIntent(open)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .build()
            NotificationManagerCompat.from(context).notify(eventId.toInt(), n)
        }
    }
}
