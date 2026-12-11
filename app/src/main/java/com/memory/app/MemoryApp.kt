package com.memory.app

import android.app.Application
import com.memory.app.data.Repository
import com.memory.app.reminder.DailyWorker
import com.memory.app.reminder.ReminderReceiver

class MemoryApp : Application() {
    lateinit var repo: Repository
        private set

    override fun onCreate() {
        super.onCreate()
        repo = Repository(this)
        ReminderReceiver.createChannel(this)
        DailyWorker.enqueue(this)
    }
}
