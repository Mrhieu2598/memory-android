package com.memory.app.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.ColorFilter
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.appWidgetBackground
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.ContentScale
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextAlign
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.memory.app.MainActivity
import com.memory.app.R
import com.memory.app.domain.Dates
import com.memory.app.domain.Kind
import com.memory.app.domain.Lunar
import com.memory.app.domain.Occurrences
import java.time.LocalDate

/* ---------------- phần dùng chung ---------------- */

val EventKey = ActionParameters.Key<Long>(MainActivity.EXTRA_EVENT)

private fun openApp(eventId: Long = 0) = actionStartActivity<MainActivity>(actionParametersOf(EventKey to eventId))

abstract class MemoryWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val snap = Snapshot.load(context)
        provideContent { Content(snap) }
    }

    @Composable
    abstract fun Content(s: Snapshot)
}

@Composable
private fun Frame(bg: Color, eventId: Long = 0, pad: Dp = 14.dp, content: @Composable () -> Unit) {
    Box(
        GlanceModifier.fillMaxSize().appWidgetBackground().background(bg).cornerRadius(22.dp)
            .padding(pad).clickable(openApp(eventId)),
    ) { content() }
}

@Composable
private fun T(
    s: String, size: TextUnit, color: Color, bold: Boolean = false, lines: Int = 1,
    align: TextAlign = TextAlign.Start, modifier: GlanceModifier = GlanceModifier,
) = Text(
    s, modifier,
    style = TextStyle(ColorProvider(color), size, if (bold) FontWeight.Bold else FontWeight.Normal, textAlign = align),
    maxLines = lines,
)

@Composable
private fun Header(kind: Kind, label: String, color: Color) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Image(ImageProvider(kind.icon), null, GlanceModifier.size(14.dp), colorFilter = ColorFilter.tint(ColorProvider(color)))
        Spacer(GlanceModifier.width(4.dp))
        T(label, 11.sp, color, bold = true)
    }
}

@Composable
private fun BigNumber(s: String, sizeSp: Float, color: Color) {
    val c = LocalContext.current
    Image(ImageProvider(Bitmaps.text(c, s, sizeSp, color)), s, contentScale = ContentScale.Fit)
}

@Composable
private fun Empty(s: Snapshot, text: String) = Frame(s.pal.bg) {
    Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
        T("Memory", 12.sp, s.pal.muted, bold = true)
        Spacer(GlanceModifier.height(4.dp))
        T(text, 13.sp, s.pal.ink, lines = 3)
    }
}

/* ---------------- nhỏ: đếm ngược ---------------- */

class CountdownWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val x = s.small ?: return Empty(s, "Chạm để thêm mốc đầu tiên")
        val p = s.pal
        val h = LocalSize.current.height
        Frame(p.bg, x.event.id) {
            Column(GlanceModifier.fillMaxSize()) {
                Header(x.kind, x.kind.label, p.muted)
                Spacer(GlanceModifier.height(2.dp))
                if (x.days > 0) {
                    BigNumber(x.days.toString(), if (h.value < 140) 44f else 54f, p.ink)
                    T("ngày nữa", 11.sp, p.muted)
                } else {
                    BigNumber("Hôm nay", 26f, p.ink)
                }
                Spacer(GlanceModifier.defaultWeight())
                T(x.event.title, 13.sp, p.ink, bold = true)
                T(Dates.short(x.date) + if (x.countText.isNotEmpty()) " · ${x.countText}" else "", 11.sp, p.muted)
            }
        }
    }
}

/* ---------------- nhỏ: vòng năm ---------------- */

class RingWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val x = s.ring ?: return Empty(s, "Chạm để thêm mốc đầu tiên")
        val p = s.pal
        val c = LocalContext.current
        val size = LocalSize.current
        val ringDp = (minOf(size.width.value, size.height.value) * 0.6f).coerceAtLeast(60f)
        Frame(p.bg, x.event.id, pad = 10.dp) {
            Column(GlanceModifier.fillMaxSize(), horizontalAlignment = Alignment.CenterHorizontally, verticalAlignment = Alignment.CenterVertically) {
                Image(
                    ImageProvider(Bitmaps.ring(c, x.progress, x.days.toString(), if (x.days > 0) "ngày" else "hôm nay", p, ringDp)),
                    "Còn ${x.days} ngày", GlanceModifier.size(ringDp.dp),
                )
                Spacer(GlanceModifier.height(4.dp))
                T(x.event.title, 13.sp, p.ink, bold = true, align = TextAlign.Center)
                T(if (x.event.lunar) Dates.lunarText(x.event) else Dates.short(x.date), 11.sp, p.muted, align = TextAlign.Center)
            }
        }
    }
}

/* ---------------- nhỏ: ảnh nền ---------------- */

class PhotoWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val x = s.small ?: return Empty(s, "Chạm để thêm mốc đầu tiên")
        val c = LocalContext.current
        val size = LocalSize.current
        val d = c.resources.displayMetrics.density
        val bmp = Bitmaps.rounded(c, Bitmaps.photo(x.event.photoPath, x.event.art, (size.width.value * d).toInt(), (size.height.value * d).toInt()), size.width.value, size.height.value, 22f)
        Box(GlanceModifier.fillMaxSize().appWidgetBackground().cornerRadius(22.dp).clickable(openApp(x.event.id))) {
            Image(ImageProvider(bmp), null, GlanceModifier.fillMaxSize(), contentScale = ContentScale.Crop)
            Image(ImageProvider(R.drawable.scrim), null, GlanceModifier.fillMaxSize().cornerRadius(22.dp), contentScale = ContentScale.FillBounds)
            Column(GlanceModifier.fillMaxSize().padding(14.dp), verticalAlignment = Alignment.Bottom) {
                BigNumber(if (x.days > 0) x.days.toString() else "Hôm nay", if (x.days > 0) 38f else 24f, Color.White)
                T((if (x.days > 0) "ngày nữa · " else "") + x.event.title, 12.sp, Color.White, bold = true)
            }
        }
    }
}

/* ---------------- vừa: sắp tới ---------------- */

class UpcomingWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val f = s.upcoming.firstOrNull() ?: return Empty(s, "Chưa có mốc nào. Chạm để thêm sinh nhật hay ngày cưới đầu tiên.")
        val p = s.pal
        val size = LocalSize.current
        val rows = if (size.height.value < 150) 4 else 6
        Frame(p.bg, f.event.id) {
            Row(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.width((size.width.value * 0.38f).dp).fillMaxHeight()) {
                    Header(f.kind, "Sắp tới", p.muted)
                    Spacer(GlanceModifier.defaultWeight())
                    BigNumber(f.date.dayOfMonth.toString(), 40f, p.ink)
                    T("Tháng ${f.date.monthValue} · ${Dates.dow(f.date)}", 11.sp, p.muted)
                    Spacer(GlanceModifier.defaultWeight())
                    T(f.event.title, 13.sp, p.ink, bold = true)
                    Spacer(GlanceModifier.height(3.dp))
                    Box(GlanceModifier.background(p.accent).cornerRadius(10.dp).padding(horizontal = 7.dp, vertical = 1.dp)) {
                        T(if (f.days > 0) "còn ${f.days} ngày" else "hôm nay", 11.sp, p.onAccent, bold = true)
                    }
                }
                Spacer(GlanceModifier.width(10.dp))
                Box(GlanceModifier.width(1.dp).fillMaxHeight().background(p.track)) {}
                Spacer(GlanceModifier.width(10.dp))
                Column(GlanceModifier.defaultWeight().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    val rest = s.upcoming.drop(1).take(rows)
                    if (rest.isEmpty()) T("Không còn mốc nào khác", 12.sp, p.muted)
                    // Glance cho tối đa 10 con trong một Column: mỗi dòng gói khoảng cách của nó vào padding
                    rest.forEachIndexed { i, x ->
                        Row(
                            GlanceModifier.fillMaxWidth().padding(top = if (i > 0) (if (rows > 4) 6.dp else 5.dp) else 0.dp).clickable(openApp(x.event.id)),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(GlanceModifier.size(7.dp).cornerRadius(4.dp).background(Color(x.kind.color))) {}
                            Spacer(GlanceModifier.width(7.dp))
                            T(x.event.title, 12.sp, p.ink, bold = true, modifier = GlanceModifier.defaultWeight())
                            T("${x.days} ng", 12.sp, p.ink, bold = true)
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- vừa: lịch tháng ---------------- */

class MonthWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val p = s.pal
        val t = LocalDate.now()
        val size = LocalSize.current
        val first = t.withDayOfMonth(1)
        val off = first.dayOfWeek.value - 1 // T2 đứng đầu
        val n = t.lengthOfMonth()
        val inMonth = s.upcoming.filter { it.date.year == t.year && it.date.monthValue == t.monthValue }
        val marked = inMonth.map { it.date.dayOfMonth }.toSet()
        val lunar = Lunar.fromSolar(t)
        val weeks = (off + n + 6) / 7
        val cellH = ((size.height.value - 28) / (weeks + 1)).coerceIn(12f, 26f)
        val fs = if (cellH < 16) 9.sp else 11.sp
        Frame(p.bg) {
            Row(GlanceModifier.fillMaxSize()) {
                Column(GlanceModifier.width((size.width.value * 0.34f).dp).fillMaxHeight()) {
                    T("Tháng ${t.monthValue}", 16.sp, p.ink, bold = true)
                    T("Âm lịch ${lunar.day}/${lunar.month}", 11.sp, p.muted)
                    Spacer(GlanceModifier.defaultWeight())
                    if (inMonth.isEmpty()) T("Không có mốc", 11.sp, p.muted)
                    inMonth.take(3).forEach {
                        T("${it.date.dayOfMonth} · ${it.event.title}", 11.sp, p.ink, lines = 1)
                    }
                }
                Spacer(GlanceModifier.width(8.dp))
                Column(GlanceModifier.defaultWeight().fillMaxHeight(), verticalAlignment = Alignment.CenterVertically) {
                    Row(GlanceModifier.fillMaxWidth()) {
                        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEach {
                            Box(GlanceModifier.defaultWeight().height(cellH.dp), contentAlignment = Alignment.Center) { T(it, fs, p.muted) }
                        }
                    }
                    for (w in 0 until weeks) {
                        Row(GlanceModifier.fillMaxWidth()) {
                            for (dIdx in 0 until 7) {
                                val day = w * 7 + dIdx - off + 1
                                val today = day == t.dayOfMonth
                                val mod = GlanceModifier.defaultWeight().height(cellH.dp)
                                Box(mod, contentAlignment = Alignment.Center) {
                                    if (day in 1..n) {
                                        if (today) {
                                            Box(GlanceModifier.size((cellH - 1).dp).cornerRadius(((cellH - 1) / 2).dp).background(p.accent), contentAlignment = Alignment.Center) {
                                                T("$day", fs, p.onAccent, bold = true)
                                            }
                                        } else {
                                            T("$day", fs, if (day in marked) p.accent else p.ink, bold = day in marked)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/* ---------------- vừa: bên nhau ---------------- */

class TogetherWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val e = s.together ?: return Empty(s, "Thêm mốc Yêu nhau hoặc Ngày cưới để bắt đầu đếm")
        val p = s.pal
        val c = LocalContext.current
        val size = LocalSize.current
        val from = Occurrences.origin(e)
        val n = java.time.temporal.ChronoUnit.DAYS.between(from, LocalDate.now()).coerceAtLeast(0)
        val picW = size.width.value * 0.44f
        val picH = size.height.value - 20
        val d = c.resources.displayMetrics.density
        val pic = Bitmaps.rounded(c, Bitmaps.photo(e.photoPath, e.art, (picW * d).toInt(), (picH * d).toInt()), picW, picH, 14f)
        Frame(p.bg, e.id, pad = 10.dp) {
            Row(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
                Image(ImageProvider(pic), null, GlanceModifier.width(picW.dp).fillMaxHeight(), contentScale = ContentScale.Crop)
                Spacer(GlanceModifier.width(12.dp))
                Column(GlanceModifier.defaultWeight().fillMaxHeight().padding(vertical = 4.dp)) {
                    Header(Kind.LOVE, "Bên nhau", p.muted)
                    Spacer(GlanceModifier.defaultWeight())
                    BigNumber(Dates.num(n), 32f, p.ink)
                    T("ngày", 11.sp, p.muted)
                    Spacer(GlanceModifier.defaultWeight())
                    T(Dates.since(from), 12.sp, p.ink, bold = true)
                    T("từ ${Dates.dmy(from)}", 11.sp, p.muted)
                }
            }
        }
    }
}

/* ---------------- lớn: ngày này năm xưa ---------------- */

class OnThisDayWidget : MemoryWidget() {
    @Composable
    override fun Content(s: Snapshot) {
        val paper = Color(0xFFFFFAF6)
        val rose = Color(0xFFB5303F)
        val c = LocalContext.current
        val size = LocalSize.current
        val otd = s.onThisDay
        val m = otd.items.firstOrNull()
        Frame(paper, pad = 12.dp) {
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth()) {
                    T(if (otd.sameDay || m == null) "Ngày này năm xưa" else "Tháng này năm xưa", 12.sp, rose, bold = true, modifier = GlanceModifier.defaultWeight())
                    if (m != null) T("${LocalDate.now().year - m.date.take(4).toInt()} năm trước", 12.sp, rose, bold = true)
                }
                if (m == null) {
                    Spacer(GlanceModifier.defaultWeight())
                    T("Chưa có kỷ niệm nào vào ngày này. Chạm để lưu kỷ niệm đầu tiên.", 14.sp, Color(0xFF2A1B1F), lines = 3)
                    Spacer(GlanceModifier.defaultWeight())
                } else {
                    val sub = Dates.dmy(Dates.parse(m.date)) + if (otd.items.size > 1) " · và ${otd.items.size - 1} kỷ niệm khác" else ""
                    val w = size.width.value - 24
                    val h = size.height.value - 44
                    Image(
                        ImageProvider(Bitmaps.polaroid(c, m, sub, w, h)), m.title,
                        GlanceModifier.fillMaxSize().clickable(openApp()), contentScale = ContentScale.Fit,
                    )
                }
            }
        }
    }
}

/* ---------------- receivers ---------------- */

class CountdownReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = CountdownWidget() }
class RingReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = RingWidget() }
class PhotoReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = PhotoWidget() }
class UpcomingReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = UpcomingWidget() }
class MonthReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = MonthWidget() }
class TogetherReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = TogetherWidget() }
class OnThisDayReceiver : GlanceAppWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = OnThisDayWidget() }
