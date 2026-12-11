package com.memory.app.domain

import androidx.annotation.DrawableRes
import com.memory.app.R
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Period
import java.time.temporal.ChronoUnit
import java.util.Locale

enum class Kind(val key: String, val label: String, val color: Long, @DrawableRes val icon: Int) {
    BDAY("bday", "Sinh nhật", 0xFFE2475B, R.drawable.ic_k_bday),
    WED("wed", "Ngày cưới", 0xFFC2416B, R.drawable.ic_k_wed),
    LOVE("love", "Yêu nhau", 0xFFEF6F6C, R.drawable.ic_k_love),
    GIO("gio", "Ngày giỗ", 0xFF8A6A5A, R.drawable.ic_k_gio),
    HOL("hol", "Lễ, Tết", 0xFFD9822B, R.drawable.ic_k_hol),
    OTHER("other", "Khác", 0xFF7C5C8C, R.drawable.ic_k_other);

    companion object {
        fun of(key: String) = entries.firstOrNull { it.key == key } ?: OTHER
    }
}

/** Cách hiển thị một loại mốc: loại có sẵn hoặc loại người dùng tự gõ. */
data class KindStyle(val key: String, val label: String, val color: Long, @DrawableRes val icon: Int)

object Kinds {
    private val PALETTE = longArrayOf(0xFF7C5C8C, 0xFF3D8BD9, 0xFF2E9E8F, 0xFFD9822B, 0xFFB5533C, 0xFF5B6CC9, 0xFFC2416B, 0xFF6F8F3A)

    /** Loại có sẵn dùng khoá ngắn (bday, wed...); loại tự gõ lưu nguyên tên. */
    fun style(key: String): KindStyle {
        Kind.entries.firstOrNull { it.key == key }?.let { return KindStyle(it.key, it.label, it.color, it.icon) }
        val label = key.trim().ifEmpty { "Khác" }
        val color = PALETTE[(label.lowercase().hashCode() and 0x7fffffff) % PALETTE.size]
        return KindStyle(key, label, color, R.drawable.ic_k_other)
    }

    fun isBuiltIn(key: String) = Kind.entries.any { it.key == key }
}

/** Lần tới của một mốc, đã tính sẵn những gì giao diện và widget cần. */
data class EventInfo(
    val event: EventEntity,
    val date: LocalDate,
    val days: Int,
    /** Lần thứ mấy (tuổi, số năm), 0 nếu không áp dụng */
    val count: Int,
    val countText: String,
    /** 0..1: đã đi được bao nhiêu phần đường từ lần trước đến lần tới */
    val progress: Float,
) {
    val kind get() = Kinds.style(event.kind)
}

object Dates {
    val REMIND_OPTIONS = listOf(0, 1, 3, 7, 14, 30)
    private val DOW_SHORT = mapOf(
        DayOfWeek.MONDAY to "T2", DayOfWeek.TUESDAY to "T3", DayOfWeek.WEDNESDAY to "T4", DayOfWeek.THURSDAY to "T5",
        DayOfWeek.FRIDAY to "T6", DayOfWeek.SATURDAY to "T7", DayOfWeek.SUNDAY to "CN",
    )
    private val DOW_LONG = mapOf(
        DayOfWeek.MONDAY to "Thứ Hai", DayOfWeek.TUESDAY to "Thứ Ba", DayOfWeek.WEDNESDAY to "Thứ Tư", DayOfWeek.THURSDAY to "Thứ Năm",
        DayOfWeek.FRIDAY to "Thứ Sáu", DayOfWeek.SATURDAY to "Thứ Bảy", DayOfWeek.SUNDAY to "Chủ nhật",
    )

    fun dow(d: LocalDate) = DOW_SHORT.getValue(d.dayOfWeek)
    fun dowLong(d: LocalDate) = DOW_LONG.getValue(d.dayOfWeek)
    fun short(d: LocalDate) = "%s, %02d/%02d".format(dow(d), d.dayOfMonth, d.monthValue)
    fun long(d: LocalDate) = "${dowLong(d)}, ${d.dayOfMonth} tháng ${d.monthValue}, ${d.year}"
    fun dmy(d: LocalDate) = "%02d/%02d/%d".format(d.dayOfMonth, d.monthValue, d.year)
    fun num(n: Long): String = String.format(Locale.forLanguageTag("vi-VN"), "%,d", n)

    fun daysText(n: Int) = when (n) {
        0 -> "Hôm nay"
        1 -> "Ngày mai"
        else -> "$n ngày"
    }

    fun lunarText(e: EventEntity) = when (e.repeat) {
        "M" -> "ngày ${e.day} âm hằng tháng"
        "Q" -> "ngày ${e.day} âm, 3 tháng một lần"
        else -> "${e.day}/${e.month} âm lịch"
    }

    val REPEATS = listOf("D" to "Hằng ngày", "M" to "Hằng tháng", "Q" to "Hằng quý", "Y" to "Hằng năm", "N" to "Không lặp")

    fun repeatText(e: EventEntity) = when (e.repeat) {
        "D" -> "lặp hằng ngày"
        "M" -> "lặp hằng tháng"
        "Q" -> "lặp hằng quý"
        "Y" -> "lặp hằng năm"
        else -> "một lần"
    }

    fun todayLunarText(t: LocalDate = LocalDate.now()): String {
        val l = Lunar.fromSolar(t)
        return "${l.day}/${l.month}${if (l.leap) " nhuận" else ""} năm ${Lunar.canChi(l.year)}"
    }

    /** "10 năm 9 tháng 27 ngày" */
    fun since(from: LocalDate, to: LocalDate = LocalDate.now()): String {
        if (!from.isBefore(to)) return "hôm nay"
        val p = Period.between(from, to)
        return listOfNotNull(
            p.years.takeIf { it > 0 }?.let { "$it năm" },
            p.months.takeIf { it > 0 }?.let { "$it tháng" },
            p.days.takeIf { it > 0 }?.let { "$it ngày" },
        ).joinToString(" ").ifEmpty { "hôm nay" }
    }

    fun parse(s: String): LocalDate = runCatching { LocalDate.parse(s) }.getOrElse { LocalDate.now() }

    /** Ngày dương an toàn: 29/2 về 28/2 ở năm không nhuận, 31 về cuối tháng. */
    fun safe(y: Int, m: Int, d: Int): LocalDate {
        val first = LocalDate.of(y, m, 1)
        return first.withDayOfMonth(d.coerceIn(1, first.lengthOfMonth()))
    }
}

object Occurrences {

    private fun lunarSafe(d: Int, m: Int, y: Int): LocalDate {
        // Tháng thiếu chỉ có 29 ngày: ngày 30 rơi sang tháng sau thì lùi về 29.
        val x = Lunar.toSolar(d, m, y)
        return if (d == 30 && Lunar.fromSolar(x).month != m) Lunar.toSolar(29, m, y) else x
    }

    private data class Occ(val date: LocalDate, val n: Int, val prev: LocalDate?)

    private fun next(e: EventEntity, t: LocalDate): Occ {
        if (e.repeat == "N") {
            val x = if (e.lunar) lunarSafe(e.day, e.month, e.year) else Dates.safe(e.year, e.month, e.day)
            return Occ(x, 0, null)
        }
        if (e.repeat == "D") return Occ(t, 0, t.minusDays(1))
        val step = when (e.repeat) { "M" -> 1; "Q" -> 3; else -> 12 }
        if (e.lunar) {
            val now = Lunar.fromSolar(t)
            if (step < 12) {
                // Duyệt các tháng âm từ tháng trước, lấy tháng cách tháng gốc một bội số của step
                var lm = now.month - 1
                var ly = now.year
                if (lm < 1) { lm = 12; ly-- }
                var prev: LocalDate? = null
                repeat(20) {
                    val diff = (ly * 12 + lm) - (e.year * 12 + e.month)
                    if (diff >= 0 && diff % step == 0) {
                        val x = lunarSafe(e.day, lm, ly)
                        if (!x.isBefore(t)) return Occ(x, 0, prev)
                        prev = x
                    }
                    lm++
                    if (lm > 12) { lm = 1; ly++ }
                }
                return Occ(lunarSafe(e.day, e.month, e.year), 0, null)
            }
            var prev: LocalDate? = null
            for (yy in now.year - 1..now.year + 1) {
                val x = lunarSafe(e.day, e.month, yy)
                if (!x.isBefore(t)) return Occ(x, yy - e.year, prev)
                prev = x
            }
        }
        val origin = Dates.safe(e.year, e.month, e.day)
        if (origin.isAfter(t)) return Occ(origin, 0, null)
        val months = (t.year - e.year) * 12 + (t.monthValue - e.month)
        var k = months / step * step
        fun at(n: Int): LocalDate {
            val m = LocalDate.of(e.year, e.month, 1).plusMonths(n.toLong())
            return Dates.safe(m.year, m.monthValue, e.day)
        }
        var x = at(k)
        if (x.isBefore(t)) { k += step; x = at(k) }
        return Occ(x, if (step == 12) k / 12 else 0, at(k - step))
    }

    fun info(e: EventEntity, t: LocalDate = LocalDate.now()): EventInfo {
        val o = next(e, t)
        val days = ChronoUnit.DAYS.between(t, o.date).toInt()
        val builtIn = Kinds.isBuiltIn(e.kind)
        val kind = Kind.of(e.kind)
        val count = if (o.n > 0 && e.repeat == "Y" && (!builtIn || (kind != Kind.HOL && kind != Kind.OTHER))) o.n else 0
        val text = when {
            count == 0 -> ""
            builtIn && kind == Kind.BDAY -> "tròn $count tuổi"
            builtIn && kind == Kind.GIO -> "giỗ lần thứ $count"
            else -> "$count năm"
        }
        val span = o.prev?.let { ChronoUnit.DAYS.between(it, o.date).toInt() }?.takeIf { it > 0 } ?: 365
        val progress = (1f - days.toFloat() / span).coerceIn(0f, 1f)
        return EventInfo(e, o.date, days, count, text, progress)
    }

    /** Các mốc chưa qua, gần nhất trước. */
    fun upcoming(events: List<EventEntity>, t: LocalDate = LocalDate.now()) =
        events.map { info(it, t) }.filter { it.days >= 0 }.sortedBy { it.days }

    /** Như upcoming nhưng bỏ mốc hằng ngày (luôn là hôm nay) để không chiếm chỗ ở widget và đầu trang. */
    fun featured(events: List<EventEntity>, t: LocalDate = LocalDate.now()) =
        upcoming(events.filter { it.repeat != "D" }, t)

    /** Ngày đầu tiên của mốc, dùng cho bộ đếm "đã bên nhau". */
    fun origin(e: EventEntity): LocalDate =
        if (e.lunar) lunarSafe(e.day, e.month, e.year) else Dates.safe(e.year, e.month, e.day)

    fun togetherEvent(events: List<EventEntity>, id: Long): EventEntity? =
        events.firstOrNull { it.id == id } ?: events.firstOrNull { it.kind == "love" } ?: events.firstOrNull { it.kind == "wed" }

    data class OnThisDay(val items: List<MemoryEntity>, val sameDay: Boolean)

    /** Kỷ niệm cùng ngày các năm trước; nếu không có thì cùng tháng. */
    fun onThisDay(memories: List<MemoryEntity>, t: LocalDate = LocalDate.now()): OnThisDay {
        val md = "%02d-%02d".format(t.monthValue, t.dayOfMonth)
        val today = t.toString()
        val same = memories.filter { it.date.length == 10 && it.date.substring(5) == md && it.date < today }
            .sortedByDescending { it.date }
        if (same.isNotEmpty()) return OnThisDay(same, true)
        val month = memories.filter { it.date.length == 10 && it.date.substring(5, 7) == md.substring(0, 2) && it.date < today }
            .sortedByDescending { it.date }
        return OnThisDay(month, false)
    }

    data class Reminder(val at: LocalDateTime, val daysBefore: Int, val info: EventInfo)

    fun reminders(e: EventEntity, t: LocalDate = LocalDate.now()): List<Reminder> {
        val i = info(e, t)
        return e.reminderDays.sortedDescending().map { r ->
            Reminder(i.date.minusDays(r.toLong()).atTime(e.remindHour, e.remindMinute), r, i)
        }
    }

    fun reminderMessage(r: Int, info: EventInfo): String {
        val head = when (r) {
            0 -> "Hôm nay là "
            1 -> "Ngày mai là "
            else -> "Còn $r ngày nữa là "
        }
        return head + info.event.title + if (info.countText.isNotEmpty()) " · ${info.countText}" else ""
    }
}
