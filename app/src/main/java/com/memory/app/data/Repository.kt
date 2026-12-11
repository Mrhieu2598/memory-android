package com.memory.app.data

import android.content.Context
import com.memory.app.reminder.ReminderScheduler
import com.memory.app.widget.WidgetUpdater
import java.io.File

class Repository(private val context: Context) {
    private val dao = AppDatabase.get(context).dao()
    val prefs = Prefs(context)

    val eventsFlow = dao.eventsFlow()
    val memoriesFlow = dao.memoriesFlow()
    val settingsFlow = prefs.flow

    suspend fun events() = dao.events()
    suspend fun memories() = dao.memories()
    suspend fun settings() = prefs.get()

    suspend fun seedIfNeeded() {
        if (prefs.get().seeded) return
        if (dao.events().isEmpty()) {
            val ids = Seed.events.associate { it.title to dao.upsertEvent(it) }
            Seed.memories(ids).forEach { dao.upsertMemory(it) }
        }
        prefs.setSeeded()
        changed()
    }

    suspend fun saveEvent(e: EventEntity): Long {
        val id = dao.upsertEvent(e)
        changed()
        return id
    }

    suspend fun deleteEvent(e: EventEntity) {
        ReminderScheduler.cancel(context, e.id)
        dao.deleteEvent(e)
        changed()
    }

    suspend fun saveMemory(m: MemoryEntity) {
        dao.upsertMemory(m)
        changed()
    }

    /** Xoá kỷ niệm; giữ file ảnh để còn hoàn tác, file mồ côi được dọn ở lần dọn sau. */
    suspend fun deleteMemory(m: MemoryEntity) {
        dao.deleteMemory(m)
        changed()
    }

    suspend fun clearSamples() {
        dao.events().filter { it.isSample }.forEach { ReminderScheduler.cancel(context, it.id) }
        dao.deleteSampleMemories()
        dao.deleteSampleEvents()
        changed()
    }

    /** Xoá ảnh không còn kỷ niệm hay mốc nào dùng. */
    suspend fun cleanPhotos() {
        val used = (dao.memories().mapNotNull { it.photoPath } + dao.events().mapNotNull { it.photoPath }).toSet()
        File(context.filesDir, "photos").listFiles()?.forEach { if (it.absolutePath !in used) it.delete() }
    }

    suspend fun setTheme(v: String) { prefs.setTheme(v); WidgetUpdater.updateAll(context) }
    suspend fun setSmall(v: Long) { prefs.setSmall(v); WidgetUpdater.updateAll(context) }
    suspend fun setTogether(v: Long) { prefs.setTogether(v); WidgetUpdater.updateAll(context) }

    suspend fun changed() {
        ReminderScheduler.rescheduleAll(context, dao.events())
        WidgetUpdater.updateAll(context)
    }
}
