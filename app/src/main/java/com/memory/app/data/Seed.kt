package com.memory.app.data

/** Dữ liệu mẫu cho lần mở đầu tiên; có thể xoá trong thẻ Widget > Dữ liệu mẫu. */
object Seed {
    val events = listOf(
        EventEntity(title = "Sinh nhật Mẹ", kind = "bday", year = 1966, month = 12, day = 15, reminders = "7,1,0", art = "banh", note = "Đặt bánh ở tiệm quen trước 2 ngày.", isSample = true),
        EventEntity(title = "Kỷ niệm ngày cưới", kind = "wed", year = 2019, month = 1, day = 3, reminders = "7,1", remindHour = 9, art = "cuoi", isSample = true),
        EventEntity(title = "Tết Nguyên Đán", kind = "hol", year = 2000, month = 1, day = 1, lunar = true, reminders = "14,1", art = "tet", note = "Về quê ngày 27 tháng Chạp.", isSample = true),
        EventEntity(title = "Ngày yêu nhau", kind = "love", year = 2016, month = 2, day = 14, reminders = "1,0", art = "bien", isSample = true),
        EventEntity(title = "Sinh nhật bé Na", kind = "bday", year = 2021, month = 3, day = 21, reminders = "3,0", remindHour = 7, remindMinute = 30, art = "banh", isSample = true),
        EventEntity(title = "Giỗ ông nội", kind = "gio", year = 2012, month = 2, day = 18, lunar = true, reminders = "7,1", art = "tet", note = "Nhắc cả nhà về sớm một ngày.", isSample = true),
        EventEntity(title = "Rằm hàng tháng", kind = "hol", year = 2000, month = 1, day = 15, lunar = true, repeat = "M", reminders = "1", remindHour = 18, art = "hoian", isSample = true),
    )

    fun memories(ids: Map<String, Long>) = listOf(
        MemoryEntity(title = "Đà Lạt mùa dã quỳ", date = "2023-12-11", art = "dalat", tags = "du lịch,gia đình", note = "Cả nhà dậy từ 5 giờ để săn mây ở đồi chè Cầu Đất. Na ngủ gật trên vai bố suốt đường về.", isSample = true),
        MemoryEntity(title = "Đêm phố cổ Hội An", date = "2022-12-11", art = "hoian", tags = "du lịch", note = "Lần đầu Na thấy đèn lồng, cứ chỉ tay đòi bế lại gần.", isSample = true),
        MemoryEntity(title = "Mẹ tròn 59 tuổi", date = "2025-12-15", art = "banh", tags = "gia đình", eventId = ids["Sinh nhật Mẹ"], note = "Mẹ thổi nến hai lần vì Na đòi thổi cùng.", isSample = true),
        MemoryEntity(title = "Tết đầu tiên của Na", date = "2022-02-01", art = "tet", tags = "Tết,gia đình", eventId = ids["Tết Nguyên Đán"], note = "Mặc áo dài đỏ, nhận lì xì xong là ngủ.", isSample = true),
        MemoryEntity(title = "Ngày cưới", date = "2019-01-03", art = "cuoi", tags = "tình yêu", eventId = ids["Kỷ niệm ngày cưới"], note = "Trời Hà Nội lạnh 12 độ mà không ai thấy lạnh.", isSample = true),
        MemoryEntity(title = "Lần đầu đi biển cùng nhau", date = "2016-07-20", art = "bien", tags = "tình yêu,du lịch", eventId = ids["Ngày yêu nhau"], note = "Quy Nhơn, ăn bánh xèo rồi ngồi ngắm biển đến khuya.", isSample = true),
    )
}
