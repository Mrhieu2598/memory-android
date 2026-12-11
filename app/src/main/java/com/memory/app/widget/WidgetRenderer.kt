package com.memory.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import android.graphics.Typeface
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import androidx.core.content.ContextCompat
import androidx.core.content.res.ResourcesCompat
import com.memory.app.R
import com.memory.app.art.ArtPainter
import com.memory.app.art.Photos
import com.memory.app.domain.Dates
import com.memory.app.domain.EventInfo
import com.memory.app.domain.Lunar
import com.memory.app.domain.Occurrences
import java.time.LocalDate
import java.time.Period
import java.time.temporal.ChronoUnit

/** Bảng màu của một phong cách widget. Màu dạng ARGB. */
data class WTheme(
    val key: String, val name: String,
    val top: Int, val bottom: Int, val ink: Int, val muted: Int,
    val accent: Int, val accent2: Int, val onAccent: Int,
    val track: Int, val card: Int, val glow: Int, val border: Int = 0,
)

object WThemes {
    val hong = WTheme(
        "hong", "Hồng phấn", 0xFFF7707F.toInt(), 0xFFD33350.toInt(), 0xFFFFFFFF.toInt(), 0xD9FFFFFF.toInt(),
        0xFFFFD36E.toInt(), 0xFFFFF1C9.toInt(), 0xFF8A1F30.toInt(), 0x3DFFFFFF, 0x29FFFFFF, 0x40FFFFFF,
    )
    val dem = WTheme(
        "dem", "Đêm", 0xFF2E1D26.toInt(), 0xFF130C0F.toInt(), 0xFFFBE9E4.toInt(), 0xFFB9A3A8.toInt(),
        0xFFFF6B7D.toInt(), 0xFFFFB199.toInt(), 0xFF1F1519.toInt(), 0x1FFFFFFF, 0x14FFFFFF, 0x40FF6B7D,
    )
    val giay = WTheme(
        "giay", "Giấy ảnh", 0xFFFFFFFF.toInt(), 0xFFFFF1EC.toInt(), 0xFF2A1B1F.toInt(), 0xFF8B7378.toInt(),
        0xFFE2475B.toInt(), 0xFFF2B544.toInt(), 0xFFFFFFFF.toInt(), 0xFFF3E1DC.toInt(), 0xFFFBEAE5.toInt(), 0x1AE2475B, 0xFFF1DDD8.toInt(),
    )
    val ALL = listOf(hong, dem, giay)
    fun of(key: String) = ALL.firstOrNull { it.key == key } ?: hong
}

enum class WType { COUNTDOWN, RING, PHOTO, UPCOMING, MONTH, TOGETHER, OTD }

/** Kết quả vẽ: ảnh, mô tả cho trình đọc màn hình, mốc mở khi chạm (0 = mở app). */
class Rendered(val bitmap: Bitmap, val description: String, val eventId: Long)

/**
 * Vẽ trọn mỗi widget thành một ảnh, để widget có đúng phông, chuyển màu, bóng và ảnh xoay như bản thiết kế
 * (Glance chỉ có bố cục hộp và phông hệ thống).
 */
object WidgetRenderer {

    fun render(ctx: Context, type: WType, s: Snapshot, wDp: Float, hDp: Float, theme: WTheme = WThemes.of(s.settings.theme)): Rendered {
        val p = P(ctx, wDp.coerceAtLeast(60f), hDp.coerceAtLeast(60f), theme)
        val (desc, id) = when (type) {
            WType.COUNTDOWN -> countdown(p, s.small)
            WType.RING -> ring(p, s.ring)
            WType.PHOTO -> photo(p, s.small)
            WType.UPCOMING -> upcoming(p, s.featured)
            WType.MONTH -> month(p, s.featured)
            WType.TOGETHER -> together(p, s)
            WType.OTD -> onThisDay(p, s)
        }
        return Rendered(p.bmp, desc, id)
    }

    /* ---------------- công cụ vẽ ---------------- */

    class P(val ctx: Context, val w: Float, val h: Float, val t: WTheme) {
        val d = minOf(ctx.resources.displayMetrics.density, 2.5f)
        val bmp: Bitmap = Bitmap.createBitmap((w * d).toInt(), (h * d).toInt(), Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp).apply { scale(d, d) } // vẽ theo đơn vị dp
        val radius: Float = if (Build.VERSION.SDK_INT >= 31)
            runCatching { ctx.resources.getDimension(android.R.dimen.system_app_widget_background_radius) / ctx.resources.displayMetrics.density }.getOrDefault(22f)
        else 22f
        val bold: Typeface = font(R.font.be_vietnam_pro_extrabold)
        val semi: Typeface = font(R.font.be_vietnam_pro_semibold)
        val reg: Typeface = font(R.font.be_vietnam_pro_regular)
        val hand: Typeface = font(R.font.patrick_hand)
        val pad = if (minOf(w, h) < 130) 12f else 15f

        private fun font(id: Int) = ResourcesCompat.getFont(ctx, id) ?: Typeface.DEFAULT

        fun paint(color: Int) = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }

        fun tp(size: Float, face: Typeface, color: Int) = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            textSize = size; typeface = face; this.color = color
            if (face == bold) letterSpacing = -0.03f
        }

        /** Viết chữ; y là đường chân chữ. Trả về bề rộng đã viết. */
        fun text(s: String, x: Float, y: Float, size: Float, face: Typeface, color: Int, maxW: Float = 9999f, align: Paint.Align = Paint.Align.LEFT): Float {
            val p = tp(size, face, color).apply { textAlign = align }
            val str = TextUtils.ellipsize(s, p, maxW, TextUtils.TruncateAt.END).toString()
            c.drawText(str, x, y, p)
            return p.measureText(str)
        }

        /** Cỡ chữ lớn nhất (không quá size) để chuỗi vừa maxW. */
        fun fit(s: String, size: Float, face: Typeface, maxW: Float): Float {
            val m = tp(size, face, 0).measureText(s)
            return if (m <= maxW) size else size * maxW / m
        }

        fun width(s: String, size: Float, face: Typeface) = tp(size, face, 0).measureText(s)

        fun rr(l: Float, t: Float, r: Float, b: Float, rad: Float, p: Paint) = c.drawRoundRect(RectF(l, t, r, b), rad, rad, p)

        fun icon(res: Int, x: Float, y: Float, size: Float, color: Int, alpha: Int = 255) {
            val dr = ContextCompat.getDrawable(ctx, res)?.mutate() ?: return
            dr.setTint(color); dr.alpha = alpha
            // vector vẽ theo pixel nên tạm bỏ tỉ lệ dp để icon không bị nhoè
            c.save(); c.scale(1f / d, 1f / d)
            dr.setBounds((x * d).toInt(), (y * d).toInt(), ((x + size) * d).toInt(), ((y + size) * d).toInt())
            dr.draw(c); c.restore()
        }

        /** Nền bo góc, chuyển màu, có quầng sáng ở góc trên. */
        fun background() {
            val r = RectF(0f, 0f, w, h)
            c.drawRoundRect(r, radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, 0f, w * 0.35f, h, t.top, t.bottom, Shader.TileMode.CLAMP)
            })
            c.save()
            c.clipPath(Path().apply { addRoundRect(r, radius, radius, Path.Direction.CW) })
            val gr = maxOf(w, h) * 0.75f
            c.drawCircle(w * 0.95f, -h * 0.05f, gr, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(w * 0.95f, -h * 0.05f, gr, t.glow, 0, Shader.TileMode.CLAMP)
            })
            c.restore()
            if (t.border != 0) c.drawRoundRect(RectF(0.5f, 0.5f, w - 0.5f, h - 0.5f), radius, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE; strokeWidth = 1f; color = t.border
            })
        }

        fun clipCard() = c.clipPath(Path().apply { addRoundRect(RectF(0f, 0f, w, h), radius, radius, Path.Direction.CW) })

        /** Vẽ ảnh phủ kín khung, bo góc. */
        fun image(src: Bitmap, r: RectF, rad: Float) {
            val sh = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val sc = maxOf(r.width() / src.width, r.height() / src.height)
            sh.setLocalMatrix(Matrix().apply {
                setScale(sc, sc); postTranslate(r.left + (r.width() - src.width * sc) / 2, r.top + (r.height() - src.height * sc) / 2)
            })
            c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = sh; isFilterBitmap = true })
        }

        /**
         * Ảnh nhuộm theo phong cách: giảm bão hoà, phủ một lớp màu chủ đạo của nền,
         * rồi tối dần xuống đáy để chữ trắng đọc rõ.
         */
        fun toned(src: Bitmap, r: RectF, rad: Float) {
            val sh = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
            val sc = maxOf(r.width() / src.width, r.height() / src.height)
            sh.setLocalMatrix(Matrix().apply {
                setScale(sc, sc); postTranslate(r.left + (r.width() - src.width * sc) / 2, r.top + (r.height() - src.height * sc) / 2)
            })
            val cm = ColorMatrix().apply { setSaturation(0.7f) }
            c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = sh; isFilterBitmap = true; colorFilter = ColorMatrixColorFilter(cm) })
            val wash = (t.bottom and 0x00FFFFFF) or 0x38000000
            c.drawRoundRect(r, rad, rad, paint(wash))
            val deep = when (t.key) { "dem" -> 0xE6120B0E.toInt(); "giay" -> 0xD9461824.toInt(); else -> 0xD95A1426.toInt() }
            c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = LinearGradient(0f, r.top, 0f, r.bottom, intArrayOf(0x14000000, 0x00000000, deep), floatArrayOf(0f, 0.35f, 1f), Shader.TileMode.CLAMP)
            })
            if (t.key == "giay") c.drawRoundRect(r, rad, rad, Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 1f; color = 0x66FFFFFF })
        }

        fun photo(path: String?, art: String, r: RectF): Bitmap {
            val px = (maxOf(r.width(), r.height()) * d).toInt()
            return Photos.load(path, px) ?: ArtPainter.bitmap(art, (r.width() * d).toInt().coerceAtLeast(30), (r.height() * d).toInt().coerceAtLeast(20))
        }

        /** Viên thuốc chứa chữ; trả về bề rộng. */
        fun pill(s: String, x: Float, y: Float, size: Float, bg: Int, fg: Int, iconRes: Int = 0): Float {
            val padH = size * 0.75f
            val ic = if (iconRes != 0) size * 1.15f + size * 0.35f else 0f
            val tw = width(s, size, semi)
            val ph = size * 1.9f
            rr(x, y, x + padH * 2 + ic + tw, y + ph, ph / 2, paint(bg))
            if (iconRes != 0) icon(iconRes, x + padH, y + (ph - size * 1.15f) / 2, size * 1.15f, fg)
            text(s, x + padH + ic, y + ph * 0.68f, size, semi, fg)
            return padH * 2 + ic + tw
        }

        fun empty(msg: String) {
            background()
            icon(R.drawable.ic_k_love, w / 2 - 14, h / 2 - 34, 28f, t.accent)
            val size = if (w < 200) 12f else 14f
            val lines = wrap(msg, size, semi, w - pad * 2)
            lines.forEachIndexed { i, l -> text(l, w / 2, h / 2 + 10 + i * size * 1.35f, size, semi, t.ink, align = Paint.Align.CENTER) }
        }

        fun wrap(s: String, size: Float, face: Typeface, maxW: Float): List<String> {
            val out = mutableListOf<String>()
            var line = ""
            s.split(" ").forEach { word ->
                val cand = if (line.isEmpty()) word else "$line $word"
                if (width(cand, size, face) > maxW && line.isNotEmpty()) { out += line; line = word } else line = cand
            }
            if (line.isNotEmpty()) out += line
            return out.take(3)
        }
    }

    private fun dateLine(x: EventInfo) = Dates.short(x.date) + if (x.countText.isNotEmpty()) " · ${x.countText}" else ""

    /* ---------------- nhỏ: đếm ngược ---------------- */

    private fun countdown(p: P, x: EventInfo?): Pair<String, Long> {
        if (x == null) { p.empty("Chạm để thêm mốc đầu tiên"); return "Memory" to 0 }
        val t = p.t
        p.background()
        p.c.save(); p.clipCard()
        // biểu tượng loại mốc mờ, nghiêng, ở góc dưới
        val wm = minOf(p.w, p.h) * 0.62f
        p.c.save(); p.c.rotate(-14f, p.w - wm * 0.35f, p.h - wm * 0.4f)
        p.icon(x.kind.icon, p.w - wm * 0.78f, p.h - wm * 0.86f, wm, t.ink, 30)
        p.c.restore(); p.c.restore()

        p.pill(x.kind.label, p.pad - 2, p.pad - 2, 10.5f, t.card, t.ink, x.kind.icon)
        val avail = p.w - p.pad * 2
        val title = x.event.title
        val bottom = p.h - p.pad
        p.text(dateLine(x), p.pad, bottom, 11f, p.reg, t.muted, avail)
        p.text(title, p.pad, bottom - 16f, 14.5f, p.semi, t.ink, avail)
        val numTop = p.pad + 22f
        val numBottom = bottom - 34f
        if (x.days > 0) {
            val n = x.days.toString()
            val size = p.fit(n, minOf(72f, (numBottom - numTop) * 0.95f), p.bold, avail * 0.8f)
            val base = numTop + (numBottom - numTop) * 0.5f + size * 0.36f
            val nw = p.text(n, p.pad - 2, base, size, p.bold, t.ink)
            p.text("ngày", p.pad + nw + 2, base - size * 0.42f, 12f, p.semi, t.ink)
            p.text("nữa", p.pad + nw + 2, base - size * 0.42f + 14f, 12f, p.reg, t.muted)
        } else {
            val size = p.fit("Hôm nay", 30f, p.bold, avail)
            p.text("Hôm nay", p.pad, numTop + (numBottom - numTop) * 0.5f + size * 0.36f, size, p.bold, t.accent2.takeIf { t.key != "giay" } ?: t.accent)
        }
        return "${x.event.title}: còn ${x.days} ngày, ${Dates.long(x.date)}" to x.event.id
    }

    /* ---------------- nhỏ: vòng năm ---------------- */

    private fun ring(p: P, x: EventInfo?): Pair<String, Long> {
        if (x == null) { p.empty("Chạm để thêm mốc đầu tiên"); return "Memory" to 0 }
        val t = p.t
        p.background()
        val textH = 32f
        val dia = minOf(p.w - p.pad * 2, p.h - p.pad * 2 - textH) * 0.98f
        val cx = p.w / 2
        val cy = p.pad + dia / 2
        val sw = dia * 0.1f
        val r = RectF(cx - dia / 2 + sw / 2, cy - dia / 2 + sw / 2, cx + dia / 2 - sw / 2, cy + dia / 2 - sw / 2)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        st.color = t.track; p.c.drawArc(r, 0f, 360f, false, st)
        st.shader = SweepGradient(cx, cy, intArrayOf(t.accent2, t.accent, t.accent2), floatArrayOf(0f, 0.6f, 1f)).apply {
            setLocalMatrix(Matrix().apply { setRotate(-90f, cx, cy) })
        }
        val sweep = 360f * x.progress.coerceIn(0.02f, 1f)
        p.c.drawArc(r, -90f, sweep, false, st)
        // chấm sáng ở đầu cung
        val a = Math.toRadians((-90f + sweep).toDouble())
        val rr = (r.width() / 2)
        p.c.drawCircle(cx + (rr * Math.cos(a)).toFloat(), cy + (rr * Math.sin(a)).toFloat(), sw * 0.32f, p.paint(t.onAccent.takeIf { t.key == "giay" } ?: 0xFFFFFFFF.toInt()))
        val label = if (x.days > 0) x.days.toString() else "Nay"
        val ns = p.fit(label, dia * 0.34f, p.bold, dia * 0.6f)
        p.text(label, cx, cy + ns * 0.3f, ns, p.bold, t.ink, align = Paint.Align.CENTER)
        p.text(if (x.days > 0) "ngày nữa" else "hôm nay", cx, cy + ns * 0.3f + 13f, 10.5f, p.reg, t.muted, align = Paint.Align.CENTER)
        p.text(x.event.title, cx, p.h - p.pad - 13f, 13.5f, p.semi, t.ink, p.w - p.pad * 2, Paint.Align.CENTER)
        p.text(if (x.event.lunar) Dates.lunarText(x.event) else Dates.short(x.date), cx, p.h - p.pad, 10.5f, p.reg, t.muted, p.w - p.pad * 2, Paint.Align.CENTER)
        return "${x.event.title}: còn ${x.days} ngày" to x.event.id
    }

    /* ---------------- nhỏ: ảnh nền ---------------- */

    private fun photo(p: P, x: EventInfo?): Pair<String, Long> {
        if (x == null) { p.empty("Chạm để thêm mốc đầu tiên"); return "Memory" to 0 }
        val full = RectF(0f, 0f, p.w, p.h)
        p.image(p.photo(x.event.photoPath, x.event.art, full), full, p.radius)
        p.c.drawRoundRect(full, p.radius, p.radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(0f, p.h * 0.3f, 0f, p.h, 0x00000000, 0xC71A0810.toInt(), Shader.TileMode.CLAMP)
        })
        p.pill(x.kind.label, p.pad - 2, p.pad - 2, 10.5f, 0x40000000, 0xFFFFFFFF.toInt(), x.kind.icon)
        val avail = p.w - p.pad * 2
        p.text(x.event.title, p.pad, p.h - p.pad, 13.5f, p.semi, 0xFFFFFFFF.toInt(), avail)
        if (x.days > 0) {
            val n = x.days.toString()
            val size = p.fit(n, minOf(52f, p.h * 0.32f), p.bold, avail * 0.7f)
            val nw = p.text(n, p.pad - 1, p.h - p.pad - 20f, size, p.bold, 0xFFFFFFFF.toInt())
            p.text("ngày nữa", p.pad + nw + 4, p.h - p.pad - 22f, 12f, p.semi, 0xE6FFFFFF.toInt())
        } else p.text("Hôm nay", p.pad, p.h - p.pad - 20f, 26f, p.bold, 0xFFFFFFFF.toInt())
        return "${x.event.title}: còn ${x.days} ngày" to x.event.id
    }

    /* ---------------- vừa: sắp tới ---------------- */

    private fun upcoming(p: P, list: List<EventInfo>): Pair<String, Long> {
        val f = list.firstOrNull()
        if (f == null) { p.empty("Chưa có mốc nào. Chạm để thêm sinh nhật hay ngày cưới đầu tiên."); return "Memory" to 0 }
        val t = p.t
        p.background()
        val leftW = p.w * 0.4f
        val L = p.pad
        val avail = leftW - L - 10
        val photoBmp = f.event.photoPath?.let { Photos.load(it, (leftW * p.d * 1.2f).toInt()) }
        if (photoBmp != null) {
            // Thẻ ảnh của mốc gần nhất, nhuộm cùng tông với nền để không bị lạc màu
            val card = RectF(p.pad - 5, p.pad - 5, leftW - 4, p.h - p.pad + 5)
            val rad = (p.radius - 6).coerceAtLeast(10f)
            p.toned(photoBmp, card, rad)
            val ix = card.left + 10
            val iw = card.width() - 20
            p.pill("Sắp tới", ix - 2, card.top + 8, 10f, 0x33FFFFFF, 0xFFFFFFFF.toInt())
            val bottom = card.bottom - 10
            p.pill(if (f.days > 0) "còn ${f.days} ngày" else "hôm nay", ix - 1, bottom - 19f, 10f, t.accent.takeIf { t.key != "hong" } ?: 0xFFFFFFFF.toInt(), t.onAccent.takeIf { t.key != "hong" } ?: 0xFFD33350.toInt())
            p.text(f.event.title, ix, bottom - 26f, 14f, p.semi, 0xFFFFFFFF.toInt(), iw)
            val dn = f.date.dayOfMonth.toString()
            val ds = p.fit(dn, minOf(44f, card.height() * 0.3f), p.bold, iw * 0.55f)
            val base = bottom - 46f
            val nw = p.text(dn, ix - 1, base, ds, p.bold, 0xFFFFFFFF.toInt())
            p.text("Th${f.date.monthValue}", ix + nw + 4, base - ds * 0.42f, 11.5f, p.semi, 0xFFFFFFFF.toInt(), iw - nw - 4)
            p.text(Dates.dow(f.date), ix + nw + 4, base - ds * 0.42f + 13f, 10.5f, p.reg, 0xD9FFFFFF.toInt(), iw - nw - 4)
        } else {
        p.text("Sắp tới", L, p.pad + 9f, 11f, p.semi, t.muted)
        val dn = f.date.dayOfMonth.toString()
        val ds = p.fit(dn, minOf(56f, p.h * 0.36f), p.bold, avail * 0.6f)
        val base = p.pad + 14f + ds * 0.92f
        val nw = p.text(dn, L - 2, base, ds, p.bold, t.ink)
        p.text("Th${f.date.monthValue}", L + nw + 4, base - ds * 0.45f, 12f, p.semi, t.ink, avail - nw - 4)
        p.text(Dates.dow(f.date), L + nw + 4, base - ds * 0.45f + 14f, 11f, p.reg, t.muted, avail - nw - 4)
        val bottom = p.h - p.pad
        p.pill(if (f.days > 0) "còn ${f.days} ngày" else "hôm nay", L - 1, bottom - 20f, 10.5f, t.accent, t.onAccent)
        p.text(f.event.title, L, bottom - 27f, 14.5f, p.semi, t.ink, avail)
        // đường chia
        p.c.drawRect(leftW, p.pad + 2, leftW + 1, p.h - p.pad - 2, p.paint(t.track))
        }
        val rest = list.drop(1)
        val x0 = leftW + 12
        val x1 = p.w - p.pad
        if (rest.isEmpty()) {
            p.text("Không còn mốc nào khác", x0, p.h / 2 + 4, 12f, p.reg, t.muted, x1 - x0)
        } else {
            val rowH = 34f
            val n = ((p.h - p.pad * 2 + 4) / rowH).toInt().coerceIn(1, 6)
            val shown = rest.take(n)
            val gap = (p.h - p.pad * 2 - shown.size * 28f) / maxOf(1, shown.size - 1).toFloat()
            shown.forEachIndexed { i, x ->
                val y = p.pad + i * (28f + if (shown.size > 1) gap else 0f) + if (shown.size == 1) (p.h - p.pad * 2 - 28f) / 2 else 0f
                p.c.drawCircle(x0 + 12, y + 14, 12f, p.paint(x.kind.color.toInt()))
                p.icon(x.kind.icon, x0 + 5.5f, y + 7.5f, 13f, 0xFFFFFFFF.toInt())
                val numS = x.days.toString()
                val numW = p.width(numS, 16f, p.bold)
                val unitW = p.width("ngày", 10f, p.reg)
                p.text(numS, x1 - unitW - 3, y + 17f, 16f, p.bold, t.ink, align = Paint.Align.RIGHT)
                p.text("ngày", x1, y + 17f, 10f, p.reg, t.muted, align = Paint.Align.RIGHT)
                val tw = x1 - (x0 + 30) - numW - unitW - 10
                p.text(x.event.title, x0 + 30, y + 12.5f, 12.5f, p.semi, t.ink, tw)
                p.text(Dates.short(x.date), x0 + 30, y + 25f, 10f, p.reg, t.muted, tw)
            }
        }
        return "Sắp tới: ${f.event.title} còn ${f.days} ngày" to f.event.id
    }

    /* ---------------- vừa: lịch tháng ---------------- */

    private fun month(p: P, list: List<EventInfo>): Pair<String, Long> {
        val t = p.t
        p.background()
        val today = LocalDate.now()
        val lunar = Lunar.fromSolar(today)
        val inMonth = list.filter { it.date.year == today.year && it.date.monthValue == today.monthValue }
        val marks = inMonth.associateBy { it.date.dayOfMonth }
        val leftW = p.w * 0.36f
        val L = p.pad
        p.text("Tháng ${today.monthValue}", L, p.pad + 17f, p.fit("Tháng ${today.monthValue}", 20f, p.bold, leftW - L - 8), p.bold, t.ink)
        p.text("${today.year} · âm ${lunar.day}/${lunar.month}", L, p.pad + 32f, 10.5f, p.reg, t.muted, leftW - L - 8)
        val shown = inMonth.filter { it.days >= 0 }.take(if (p.h > 150) 3 else 2)
        var y = p.h - p.pad - (shown.size - 1) * 26f - 12f
        if (shown.isEmpty()) p.text("Tháng này không có mốc", L, p.h - p.pad - 4, 10.5f, p.reg, t.muted, leftW - L - 8)
        shown.forEach { x ->
            p.c.drawCircle(L + 4, y - 4, 4f, p.paint(x.kind.color.toInt()))
            p.text("${x.date.dayOfMonth}/${x.date.monthValue}", L + 13, y, 11f, p.bold, t.ink)
            p.text(x.event.title, L + 13, y + 12f, 10.5f, p.reg, t.muted, leftW - L - 21)
            y += 26f
        }
        // lưới lịch, tuần bắt đầu từ thứ Hai
        val gx = leftW + 4
        val gw = p.w - p.pad - gx
        val first = today.withDayOfMonth(1)
        val off = first.dayOfWeek.value - 1
        val n = today.lengthOfMonth()
        val weeks = (off + n + 6) / 7
        val cw = gw / 7
        val ch = (p.h - p.pad * 2) / (weeks + 1)
        val fs = minOf(11.5f, ch * 0.5f, cw * 0.48f)
        listOf("T2", "T3", "T4", "T5", "T6", "T7", "CN").forEachIndexed { i, s ->
            p.text(s, gx + cw * i + cw / 2, p.pad + ch * 0.62f, fs * 0.85f, p.semi, t.muted, align = Paint.Align.CENTER)
        }
        for (day in 1..n) {
            val idx = off + day - 1
            val cx = gx + cw * (idx % 7) + cw / 2
            val cy = p.pad + ch * (idx / 7 + 1) + ch / 2
            val isToday = day == today.dayOfMonth
            if (isToday) p.c.drawCircle(cx, cy, minOf(cw, ch) * 0.46f, p.paint(t.accent))
            val col = when {
                isToday -> t.onAccent
                day < today.dayOfMonth -> (t.ink and 0x00FFFFFF) or 0x73000000
                else -> t.ink
            }
            p.text("$day", cx, cy + fs * 0.36f, fs, if (isToday || marks.containsKey(day)) p.bold else p.reg, col, align = Paint.Align.CENTER)
            marks[day]?.let { if (!isToday) p.c.drawCircle(cx, cy + fs * 0.36f + 3.5f, 1.8f, p.paint(it.kind.color.toInt().takeIf { t.key == "giay" } ?: t.accent)) }
        }
        return "Lịch tháng ${today.monthValue}" to 0
    }

    /* ---------------- vừa: bên nhau ---------------- */

    private fun together(p: P, s: Snapshot): Pair<String, Long> {
        val e = s.together ?: run { p.empty("Thêm mốc Yêu nhau hoặc Ngày cưới để bắt đầu đếm"); return "Memory" to 0 }
        val t = p.t
        p.background()
        val from = Occurrences.origin(e)
        val now = LocalDate.now()
        val n = ChronoUnit.DAYS.between(from, now).coerceAtLeast(0)
        val pic = RectF(p.pad - 5, p.pad - 5, p.w * 0.42f, p.h - p.pad + 5)
        p.image(p.photo(e.photoPath, e.art, pic), pic, p.radius - 8)
        // huy hiệu trái tim
        val bx = pic.left + 20; val by = pic.bottom - 20
        p.c.drawCircle(bx, by, 13f, p.paint(0xFFFFFFFF.toInt()))
        p.icon(R.drawable.ic_k_love, bx - 7.5f, by - 7.5f, 15f, 0xFFE2475B.toInt())
        val x0 = pic.right + 14
        val avail = p.w - p.pad - x0
        p.text("Bên nhau", x0, p.pad + 9f, 11f, p.semi, t.muted, avail)
        val num = Dates.num(n)
        val ns = p.fit(num, minOf(42f, p.h * 0.28f), p.bold, avail * 0.8f)
        val base = p.pad + 14f + ns * 0.92f
        val nw = p.text(num, x0 - 1, base, ns, p.bold, t.ink)
        p.text("ngày", x0 + nw + 4, base, 12f, p.semi, t.muted)
        if (from.isBefore(now)) {
            val per = Period.between(from, now)
            val parts = listOf(per.years to "năm", per.months to "tháng", per.days to "ngày").filter { it.first > 0 }
            var x = x0
            val py = p.h - p.pad - 34f
            parts.forEach { (v, u) ->
                val label = "$v $u"
                val wdt = p.width(label, 10.5f, p.semi) + 14
                if (x + wdt <= p.w - p.pad) { p.rr(x, py, x + wdt, py + 20f, 10f, p.paint(t.card)); p.text(label, x + 7, py + 14f, 10.5f, p.semi, t.ink); x += wdt + 5 }
            }
        }
        p.text("từ ${Dates.dmy(from)}", x0, p.h - p.pad, 10.5f, p.reg, t.muted, avail)
        return "Bên nhau $num ngày" to e.id
    }

    /* ---------------- lớn: ngày này năm xưa ---------------- */

    private fun onThisDay(p: P, s: Snapshot): Pair<String, Long> {
        val otd = s.onThisDay
        val m = otd.items.firstOrNull()
        if (m == null) { p.empty("Chưa có kỷ niệm nào vào ngày này. Chạm để lưu kỷ niệm đầu tiên."); return "Ngày này năm xưa" to 0 }
        val t = p.t
        p.background()
        val years = LocalDate.now().year - m.date.take(4).toInt()
        p.text(if (otd.sameDay) "Ngày này năm xưa" else "Tháng này năm xưa", p.pad, p.pad + 12f, 14f, p.bold, t.ink, p.w * 0.6f)
        val pillText = "$years năm trước"
        val pw = p.width(pillText, 10.5f, p.semi) + 16
        p.pill(pillText, p.w - p.pad - pw, p.pad - 1, 10.5f, t.accent, t.onAccent)

        val area = RectF(p.pad + 6, p.pad + 30, p.w - p.pad - 6, p.h - p.pad - 4)
        val cardW = minOf(area.width(), area.height() * 0.84f)
        val cardH = cardW / 0.84f
        val card = RectF(area.centerX() - cardW / 2, area.centerY() - cardH / 2, area.centerX() + cardW / 2, area.centerY() + cardH / 2)
        val white = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xFFFFFFFF.toInt(); setShadowLayer(10f, 0f, 5f, 0x55300A14) }
        // tấm thứ hai lấp ló phía sau khi có nhiều kỷ niệm
        if (otd.items.size > 1) {
            p.c.save(); p.c.rotate(5f, card.centerX(), card.centerY())
            p.c.drawRoundRect(card, 3f, 3f, white)
            p.c.restore()
        }
        p.c.save(); p.c.rotate(-3f, card.centerX(), card.centerY())
        p.c.drawRoundRect(card, 3f, 3f, white)
        val inset = cardW * 0.05f
        val photo = RectF(card.left + inset, card.top + inset, card.right - inset, card.top + inset + (cardW - inset * 2) * 0.8f)
        p.image(p.photo(m.photoPath, m.art, photo), photo, 1.5f)
        val capY = photo.bottom + (card.bottom - photo.bottom) * 0.48f
        val cs = p.fit(m.title, minOf(24f, (card.bottom - photo.bottom) * 0.42f), p.hand, photo.width())
        p.text(m.title, photo.left, capY, cs, p.hand, 0xFF2A1B1F.toInt(), photo.width())
        val sub = Dates.dmy(Dates.parse(m.date)) + if (otd.items.size > 1) " · và ${otd.items.size - 1} kỷ niệm khác" else ""
        p.text(sub, photo.left, capY + cs * 0.75f + 4, minOf(11f, cs * 0.5f), p.reg, 0xFF8B7378.toInt(), photo.width())
        // băng dính
        p.c.save(); p.c.rotate(-6f, card.centerX(), card.top)
        p.rr(card.centerX() - cardW * 0.14f, card.top - 9, card.centerX() + cardW * 0.14f, card.top + 9, 2f, p.paint(0xB3FFE7A3.toInt()))
        p.c.restore()
        p.c.restore()
        return "Ngày này $years năm trước: ${m.title}" to 0
    }
}
