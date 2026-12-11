package com.memory.app.widget

import android.content.Context
import androidx.glance.appwidget.updateAll
import com.memory.app.MemoryApp
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import com.memory.app.data.Settings
import com.memory.app.domain.EventInfo
import com.memory.app.domain.Occurrences

/** Ảnh chụp dữ liệu cho một lần vẽ widget. */
class Snapshot(
    val settings: Settings,
    val events: List<EventEntity>,
    val memories: List<MemoryEntity>,
) {
    /** Mốc sắp tới, không gồm mốc hằng ngày. */
    val featured: List<EventInfo> = Occurrences.featured(events)
    private val all = Occurrences.upcoming(events)
    val small: EventInfo? = all.firstOrNull { it.event.id == settings.smallEventId } ?: featured.firstOrNull()
    /** Widget vòng năm ưu tiên một mốc âm lịch hằng năm (như Tết), không thì mốc thứ hai. */
    val ring: EventInfo? = featured.firstOrNull { it.event.lunar && it.event.repeat == "Y" } ?: featured.getOrNull(1) ?: small
    val together: EventEntity? = Occurrences.togetherEvent(events.filter { !it.lunar }, settings.togetherEventId)
    val onThisDay = Occurrences.onThisDay(memories)

    companion object {
        suspend fun load(context: Context): Snapshot {
            val repo = (context.applicationContext as MemoryApp).repo
            return Snapshot(repo.settings(), repo.events(), repo.memories())
        }
    }
}

object WidgetUpdater {
    suspend fun updateAll(context: Context) {
        runCatching {
            CountdownWidget().updateAll(context)
            RingWidget().updateAll(context)
            PhotoWidget().updateAll(context)
            UpcomingWidget().updateAll(context)
            MonthWidget().updateAll(context)
            TogetherWidget().updateAll(context)
            OnThisDayWidget().updateAll(context)
        }
    }
}
