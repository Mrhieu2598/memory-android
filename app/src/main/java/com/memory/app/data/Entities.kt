package com.memory.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey

/** Một mốc lặp lại: sinh nhật, ngày cưới, ngày giỗ... */
@Entity(tableName = "events")
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** bday, wed, love, gio, hol, other */
    val kind: String,
    /** Ngày gốc. Nếu lunar = true thì đây là ngày/tháng/năm âm lịch. */
    val year: Int,
    val month: Int,
    val day: Int,
    val lunar: Boolean = false,
    /** Y = hằng năm, M = hằng tháng, N = không lặp */
    val repeat: String = "Y",
    /** Số ngày nhắc trước, cách nhau bằng dấu phẩy, ví dụ "7,1,0" */
    val reminders: String = "7,1,0",
    val remindHour: Int = 8,
    val remindMinute: Int = 0,
    val art: String = "banh",
    val photoPath: String? = null,
    val note: String = "",
    val isSample: Boolean = false,
) {
    val reminderDays: List<Int> get() = reminders.split(',').mapNotNull { it.trim().toIntOrNull() }
}

@Entity(tableName = "memories")
data class MemoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    /** yyyy-MM-dd */
    val date: String,
    val note: String = "",
    /** Thẻ cách nhau bằng dấu phẩy */
    val tags: String = "",
    val art: String = "bien",
    val photoPath: String? = null,
    val eventId: Long? = null,
    val isSample: Boolean = false,
) {
    val tagList: List<String> get() = tags.split(',').map { it.trim() }.filter { it.isNotEmpty() }
}
