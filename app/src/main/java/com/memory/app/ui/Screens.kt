package com.memory.app.ui

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings as AndroidSettings
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.memory.app.domain.Dates
import com.memory.app.domain.Lunar
import com.memory.app.domain.Occurrences
import com.memory.app.reminder.ReminderScheduler
import com.memory.app.widget.CountdownReceiver
import com.memory.app.widget.MonthReceiver
import com.memory.app.widget.OnThisDayReceiver
import com.memory.app.widget.Snapshot
import com.memory.app.widget.WThemes
import com.memory.app.widget.WType
import com.memory.app.widget.WidgetRenderer
import com.memory.app.widget.PhotoReceiver
import com.memory.app.widget.RingReceiver
import com.memory.app.widget.TogetherReceiver
import com.memory.app.widget.UpcomingReceiver
import java.time.LocalDate
import java.time.temporal.ChronoUnit

private val pagePad = Modifier.padding(horizontal = 18.dp)

/* ---------------- Mốc ---------------- */

@Composable
fun EventsScreen(st: UiState, a: Actions, modifier: Modifier) {
    val t = LocalDate.now()
    val f = st.featured.firstOrNull() ?: st.upcoming.firstOrNull()
    LazyColumn(modifier.fillMaxSize().then(pagePad)) {
        item { ScreenHeader("Mốc của nhà mình", "${Dates.long(t)} · ${Dates.todayLunarText(t)}") }
        if (f == null) {
            item { EmptyState("Chưa có mốc nào", "Thêm sinh nhật, ngày cưới hay ngày giỗ đầu tiên. Ngày âm lịch được tự đổi sang dương lịch mỗi năm.", "Thêm mốc", a.addEvent) }
            return@LazyColumn
        }
        item {
            Box(Modifier.fillMaxWidth().height(180.dp).clip(RoundedCornerShape(22.dp)).tappable { a.openEvent(f.event.id) }) {
                ArtImage(f.event.art, f.event.photoPath, Modifier.fillMaxSize())
                Box(Modifier.fillMaxSize().background(Brush.verticalGradient(0.3f to Color.Transparent, 1f to Color(0xC0280A14))))
                Column(Modifier.align(Alignment.BottomStart).padding(16.dp)) {
                    if (f.days > 1) Text("Còn", color = Color.White.copy(alpha = .9f), fontSize = 13.sp)
                    Text(Dates.daysText(f.days), color = Color.White, style = MaterialTheme.typography.displayLarge.copy(fontSize = 46.sp, lineHeight = 46.sp))
                    Text(f.event.title, color = Color.White, style = MaterialTheme.typography.titleLarge)
                    Text(Dates.long(f.date) + if (f.countText.isNotEmpty()) " · ${f.countText}" else "", color = Color.White.copy(alpha = .9f), fontSize = 13.sp)
                }
            }
        }
        val daily = st.upcoming.filter { it.event.repeat == "D" && it.event.id != f.event.id }
        val rest = st.featured.filter { it.event.id != f.event.id }
        val soon = rest.filter { it.days <= 60 }
        val later = rest.filter { it.days > 60 }
        if (daily.isNotEmpty()) item { SectionLabel("Hằng ngày") }
        items(daily, key = { "d${it.event.id}" }) { EventRow(it) { a.openEvent(it.event.id) } }
        if (soon.isNotEmpty()) item { SectionLabel("Trong 60 ngày tới") }
        items(soon, key = { it.event.id }) { EventRow(it) { a.openEvent(it.event.id) } }
        if (later.isNotEmpty()) item { SectionLabel("Sau đó") }
        items(later, key = { it.event.id }) { EventRow(it) { a.openEvent(it.event.id) } }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

@Composable
private fun EmptyState(title: String, body: String, cta: String, onClick: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(vertical = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = MaterialTheme.typography.titleLarge)
        Text(body, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(vertical = 8.dp))
        Button(onClick) { Text(cta) }
    }
}

/* ---------------- Kỷ niệm ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MemoriesScreen(st: UiState, a: Actions, modifier: Modifier) {
    var q by rememberSaveable { mutableStateOf("") }
    var tag by rememberSaveable { mutableStateOf("") }
    val tags = st.memories.flatMap { it.tagList }.distinct()
    val list = st.memories.filter { m ->
        (tag.isEmpty() || tag in m.tagList) && (q.isBlank() || (m.title + " " + m.note).contains(q.trim(), ignoreCase = true))
    }
    LazyColumn(modifier.fillMaxSize().then(pagePad)) {
        val since = st.memories.minOfOrNull { it.date.take(4) } ?: LocalDate.now().year.toString()
        item { ScreenHeader("Kỷ niệm", if (st.memories.isEmpty()) "Chưa có kỷ niệm nào" else "${st.memories.size} kỷ niệm, từ năm $since") }
        if (st.memories.isEmpty()) {
            item { EmptyState("Lưu kỷ niệm đầu tiên", "Một tấm ảnh, vài dòng ghi chú, gắn với một mốc nếu muốn. Mỗi năm vào đúng ngày đó, Memory sẽ nhắc lại.", "Thêm kỷ niệm", a.addMemory) }
            return@LazyColumn
        }
        item {
            OutlinedTextField(
                q, { q = it }, Modifier.fillMaxWidth(), placeholder = { Text("Tìm kỷ niệm") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) }, singleLine = true, shape = RoundedCornerShape(14.dp),
            )
            FlowRow(Modifier.padding(vertical = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Tất cả", tag.isEmpty()) { tag = "" }
                tags.forEach { t -> Chip(t, tag == t) { tag = if (tag == t) "" else t } }
            }
        }
        if (list.isEmpty()) item { Text("Không có kỷ niệm nào khớp.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        list.groupBy { it.date.take(4) }.forEach { (year, ms) ->
            item(key = "y$year") { Text(year, style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 14.dp, bottom = 4.dp)) }
            items(ms, key = { it.id }) { m ->
                Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).tappable { a.openMemory(m.id) }.padding(vertical = 8.dp)) {
                    ArtImage(m.art, m.photoPath, Modifier.size(88.dp).clip(RoundedCornerShape(14.dp)))
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(m.title, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(Dates.dmy(Dates.parse(m.date)), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        if (m.note.isNotEmpty()) Text(m.note, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(m.tagList.joinToString("  ") { "#$it" }, color = DeepRose, fontSize = 11.sp)
                    }
                }
            }
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

@Composable
fun Chip(label: String, on: Boolean, onClick: () -> Unit) = FilterChip(
    selected = on, onClick = onClick, label = { Text(label) },
    colors = FilterChipDefaults.filterChipColors(
        selectedContainerColor = MaterialTheme.colorScheme.onBackground, selectedLabelColor = MaterialTheme.colorScheme.background,
    ),
)

/* ---------------- Hôm nay ---------------- */

@Composable
fun TodayScreen(st: UiState, a: Actions, modifier: Modifier) {
    val t = LocalDate.now()
    val otd = Occurrences.onThisDay(st.memories, t)
    val l = Lunar.fromSolar(t)
    LazyColumn(modifier.fillMaxSize().then(pagePad)) {
        item { ScreenHeader("${Dates.dowLong(t)}, ${t.dayOfMonth}/${t.monthValue}", "Âm lịch ${l.day} tháng ${l.month} năm ${Lunar.canChi(l.year)}") }
        item { SectionLabel(if (otd.sameDay || otd.items.isEmpty()) "Ngày này năm xưa" else "Tháng này năm xưa") }
        if (otd.items.isEmpty()) item {
            Text("Chưa có kỷ niệm nào vào ngày này. Kỷ niệm bạn lưu hôm nay sẽ hiện lại ở đây vào năm sau.", color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        items(otd.items.take(3), key = { it.id }) { m ->
            val i = otd.items.indexOf(m)
            Polaroid(
                m, "${t.year - m.date.take(4).toInt()} năm trước · ${Dates.dmy(Dates.parse(m.date))}",
                tilt = if (i % 2 == 0) -2f else 1.5f,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 12.dp).tappable { a.openMemory(m.id) },
            )
        }
        val counters = st.events.filter { !it.lunar && it.kind in listOf("love", "wed", "bday") }
        if (counters.isNotEmpty()) item { SectionLabel("Bộ đếm ngày") }
        items(counters, key = { "c${it.id}" }) { e ->
            val n = ChronoUnit.DAYS.between(Occurrences.origin(e), t)
            val label = when (e.kind) {
                "bday" -> e.title.removePrefix("Sinh nhật ").replaceFirstChar { it.uppercase() } + " đã được"
                "wed" -> "Đã cưới nhau"
                else -> "Đã bên nhau"
            }
            Row(Modifier.fillMaxWidth().padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                Text("${Dates.num(n)} ngày", fontWeight = FontWeight.ExtraBold, fontSize = 20.sp, fontFamily = Vietnam)
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        }
        item { Spacer(Modifier.height(90.dp)) }
    }
}

/* ---------------- Widget ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WidgetScreen(st: UiState, vm: MainViewModel, modifier: Modifier) {
    val ctx = LocalContext.current
    val s = st.settings
    val awm = AppWidgetManager.getInstance(ctx)
    val canPin = awm.isRequestPinAppWidgetSupported
    LazyColumn(modifier.fillMaxSize().then(pagePad)) {
        item { ScreenHeader("Widget", "Chọn giao diện cho widget ngoài màn hình chính") }
        item {
            SectionLabel("Phong cách")
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WThemes.ALL.forEach { th ->
                    val on = th.key == s.theme
                    Row(
                        Modifier.clip(RoundedCornerShape(50)).border(if (on) 2.dp else 1.dp, if (on) Rose else MaterialTheme.colorScheme.outline, RoundedCornerShape(50))
                            .tappable { vm.setTheme(th.key) }.padding(start = 8.dp, end = 14.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            Modifier.size(22.dp).clip(CircleShape)
                                .background(Brush.linearGradient(listOf(Color(th.top), Color(th.bottom))))
                                .border(1.dp, Color(0x22000000), CircleShape),
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(th.name, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            }
        }
        item {
            SectionLabel("Xem trước")
            // Vẽ bằng đúng bộ vẽ của widget thật, nên trông y như ngoài màn hình chính
            val snap = remember(st.events, st.memories, s) { Snapshot(s, st.events, st.memories) }
            val previews = remember(snap) {
                listOf(
                    Triple(WType.COUNTDOWN, "Đếm ngược · 2×2", 160f to 160f), Triple(WType.RING, "Vòng năm · 2×2", 160f to 160f),
                    Triple(WType.PHOTO, "Ảnh nền · 2×2", 160f to 160f), Triple(WType.UPCOMING, "Sắp tới · 4×2", 340f to 160f),
                    Triple(WType.MONTH, "Lịch tháng · 4×2", 340f to 160f), Triple(WType.TOGETHER, "Bên nhau · 4×2", 340f to 160f),
                    Triple(WType.OTD, "Ngày này năm xưa · 4×4", 340f to 340f),
                ).map { (type, label, sz) -> Triple(label, sz, WidgetRenderer.render(ctx, type, snap, sz.first, sz.second).bitmap.asImageBitmap()) }
            }
            FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                previews.forEach { (label, sz, img) ->
                    val big = sz.first > 200f
                    Column(if (big) Modifier.fillMaxWidth() else Modifier) {
                        Image(
                            img, label,
                            if (big) Modifier.widthIn(max = sz.first.dp).fillMaxWidth().aspectRatio(sz.first / sz.second)
                            else Modifier.size(sz.first.dp, sz.second.dp),
                        )
                        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 4.dp))
                    }
                }
            }
        }
        item {
            SectionLabel("Widget nhỏ hiển thị")
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Mốc gần nhất", s.smallEventId == 0L) { vm.setSmall(0) }
                st.events.forEach { e -> Chip(e.title, s.smallEventId == e.id) { vm.setSmall(e.id) } }
            }
            SectionLabel("Widget Bên nhau đếm từ")
            val together = Occurrences.togetherEvent(st.events.filter { !it.lunar }, s.togetherEventId)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                st.events.filter { !it.lunar }.forEach { e -> Chip(e.title, together?.id == e.id) { vm.setTogether(e.id) } }
            }
        }
        item {
            SectionLabel("Thêm widget vào màn hình chính")
            Text(
                if (canPin) "Chạm một widget bên dưới để đặt ngay, hoặc nhấn giữ màn hình chính, chọn Tiện ích rồi tìm Memory."
                else "Nhấn giữ màn hình chính, chọn Tiện ích (Widget), tìm Memory rồi kéo widget ra.",
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (canPin) {
                val list = listOf(
                    "Đếm ngược · 2×2" to CountdownReceiver::class.java, "Vòng năm · 2×2" to RingReceiver::class.java,
                    "Ảnh nền · 2×2" to PhotoReceiver::class.java, "Sắp tới · 4×2" to UpcomingReceiver::class.java,
                    "Lịch tháng · 4×2" to MonthReceiver::class.java, "Bên nhau · 4×2" to TogetherReceiver::class.java,
                    "Ngày này năm xưa · 4×4" to OnThisDayReceiver::class.java,
                )
                FlowRow(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    list.forEach { (n, cls) ->
                        OutlinedButton({ awm.requestPinAppWidget(ComponentName(ctx, cls), null, null) }) { Text(n) }
                    }
                }
            }
        }
        item {
            SectionLabel("Nhắc nhở")
            if (!ReminderScheduler.canExact(ctx) && Build.VERSION.SDK_INT >= 31) {
                Text("Cho phép báo thức chính xác để lời nhắc đến đúng giờ đã đặt.", style = MaterialTheme.typography.bodyMedium)
                OutlinedButton({
                    ctx.startActivity(Intent(AndroidSettings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:" + ctx.packageName)))
                }, Modifier.padding(top = 6.dp)) { Text("Cho phép nhắc đúng giờ") }
            } else {
                Text("Lời nhắc sẽ đến đúng giờ bạn đặt cho từng mốc.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (st.events.any { it.isSample } || st.memories.any { it.isSample }) {
                SectionLabel("Dữ liệu mẫu")
                Text("Các mốc và kỷ niệm mẫu giúp bạn xem thử widget. Xoá đi khi bắt đầu dùng thật.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                OutlinedButton({ vm.clearSamples() }, Modifier.padding(top = 6.dp)) { Text("Xoá dữ liệu mẫu") }
            }
            Spacer(Modifier.height(90.dp))
        }
    }
}
