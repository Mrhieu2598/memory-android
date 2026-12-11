package com.memory.app.widget

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.text.TextUtils
import android.text.TextPaint
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.res.ResourcesCompat
import androidx.glance.appwidget.updateAll
import com.memory.app.MemoryApp
import com.memory.app.R
import com.memory.app.art.ArtPainter
import com.memory.app.art.Photos
import com.memory.app.data.EventEntity
import com.memory.app.data.MemoryEntity
import com.memory.app.data.Settings
import com.memory.app.domain.EventInfo
import com.memory.app.domain.Occurrences

/** Bảng màu của ba phong cách widget, giống bản thiết kế. */
data class Pal(val bg: Color, val ink: Color, val muted: Color, val accent: Color, val track: Color, val onAccent: Color)

object Pals {
    val hong = Pal(Color(0xFFE2475B), Color.White, Color(0xCCFFFFFF), Color(0xFFFFD36E), Color(0x38FFFFFF), Color(0xFF8A1F30))
    val dem = Pal(Color(0xFF1F1519), Color(0xFFFBE9E4), Color(0xFFB9A3A8), Color(0xFFFF6B7D), Color(0x1AFFFFFF), Color(0xFF1F1519))
    val giay = Pal(Color(0xFFFFFDFA), Color(0xFF2A1B1F), Color(0xFF8B7378), Color(0xFFE2475B), Color(0xFFF6E4E0), Color.White)
    fun of(key: String) = when (key) { "dem" -> dem; "giay" -> giay; else -> hong }
    val ALL = listOf("hong" to "Hồng phấn", "dem" to "Đêm", "giay" to "Giấy ảnh")
}

/** Ảnh chụp dữ liệu cho một lần vẽ widget. */
class Snapshot(
    val settings: Settings,
    val events: List<EventEntity>,
    val upcoming: List<EventInfo>,
    val memories: List<MemoryEntity>,
) {
    val pal = Pals.of(settings.theme)
    val small: EventInfo? = upcoming.firstOrNull { it.event.id == settings.smallEventId } ?: upcoming.firstOrNull()
    /** Widget vòng năm ưu tiên một mốc âm lịch hằng năm (như Tết), không thì mốc thứ hai. */
    val ring: EventInfo? = upcoming.firstOrNull { it.event.lunar && it.event.repeat == "Y" } ?: upcoming.getOrNull(1) ?: small
    val together: EventEntity? = Occurrences.togetherEvent(events.filter { !it.lunar }, settings.togetherEventId)
    val onThisDay = Occurrences.onThisDay(memories)

    companion object {
        suspend fun load(context: Context): Snapshot {
            val repo = (context.applicationContext as MemoryApp).repo
            val ev = repo.events()
            return Snapshot(repo.settings(), ev, Occurrences.upcoming(ev), repo.memories())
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

/** Vẽ chữ số lớn và các chi tiết widget không làm được bằng Glance (phông riêng, vòng cung, ảnh xoay). */
object Bitmaps {
    private fun density(c: Context) = minOf(c.resources.displayMetrics.density, 2.75f)
    private fun font(c: Context, res: Int): Typeface = ResourcesCompat.getFont(c, res) ?: Typeface.DEFAULT_BOLD

    fun text(c: Context, s: String, sizeSp: Float, color: Color, res: Int = R.font.be_vietnam_pro_extrabold): Bitmap {
        val d = density(c)
        val p = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(c, res); textSize = sizeSp * d; this.color = color.toArgb(); letterSpacing = -0.03f
        }
        val fm = p.fontMetrics
        val w = maxOf(1, p.measureText(s).toInt() + 2)
        val h = maxOf(1, (fm.descent - fm.ascent * 0.92f).toInt())
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        Canvas(b).drawText(s, 1f, -fm.ascent * 0.92f, p)
        return b
    }

    fun ring(c: Context, progress: Float, label: String, sub: String, pal: Pal, sizeDp: Float): Bitmap {
        val d = density(c)
        val px = (sizeDp * d).toInt().coerceAtLeast(10)
        val b = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val sw = px * 0.09f
        val r = RectF(sw / 2 + 1, sw / 2 + 1, px - sw / 2 - 1, px - sw / 2 - 1)
        val st = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = sw; strokeCap = Paint.Cap.ROUND }
        st.color = pal.track.toArgb(); cv.drawArc(r, 0f, 360f, false, st)
        st.color = pal.accent.toArgb(); cv.drawArc(r, -90f, 360f * progress.coerceIn(0.01f, 1f), false, st)
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(c, R.font.be_vietnam_pro_extrabold); color = pal.ink.toArgb(); textAlign = Paint.Align.CENTER
            textSize = px * if (label.length > 2) 0.26f else 0.32f
        }
        cv.drawText(label, px / 2f, px * 0.55f, tp)
        tp.typeface = font(c, R.font.be_vietnam_pro_regular); tp.textSize = px * 0.11f; tp.color = pal.muted.toArgb()
        cv.drawText(sub, px / 2f, px * 0.72f, tp)
        return b
    }

    /** Ảnh của kỷ niệm hoặc mốc: ảnh thật nếu có, không thì tranh minh hoạ. */
    fun photo(path: String?, art: String, wPx: Int, hPx: Int): Bitmap =
        Photos.load(path, maxOf(wPx, hPx)) ?: ArtPainter.bitmap(art, wPx.coerceAtLeast(30), hPx.coerceAtLeast(20))

    private fun cover(src: Bitmap, dst: RectF): BitmapShader {
        val sh = BitmapShader(src, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        val s = maxOf(dst.width() / src.width, dst.height() / src.height)
        sh.setLocalMatrix(Matrix().apply {
            setScale(s, s)
            postTranslate(dst.left + (dst.width() - src.width * s) / 2, dst.top + (dst.height() - src.height * s) / 2)
        })
        return sh
    }

    fun rounded(c: Context, src: Bitmap, wDp: Float, hDp: Float, radiusDp: Float): Bitmap {
        val d = density(c)
        val w = (wDp * d).toInt().coerceAtLeast(10); val h = (hDp * d).toInt().coerceAtLeast(10)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val r = RectF(0f, 0f, w.toFloat(), h.toFloat())
        Canvas(b).drawRoundRect(r, radiusDp * d, radiusDp * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = cover(src, r) })
        return b
    }

    /** Tấm ảnh lấy liền, nghiêng nhẹ, chú thích viết tay. */
    fun polaroid(c: Context, m: MemoryEntity, sub: String, wDp: Float, hDp: Float): Bitmap {
        val d = density(c)
        val w = (wDp * d).toInt().coerceAtLeast(40); val h = (hDp * d).toInt().coerceAtLeast(40)
        val b = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val cv = Canvas(b)
        val pad = w * 0.06f
        val card = RectF(pad, pad * 0.6f, w - pad, h - pad * 0.9f)
        cv.rotate(-2.5f, w / 2f, h / 2f)
        val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0x33501E28; }
        cv.drawRoundRect(RectF(card.left + 3 * d, card.top + 6 * d, card.right + 3 * d, card.bottom + 6 * d), 4 * d, 4 * d, shadow)
        cv.drawRoundRect(card, 3 * d, 3 * d, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
        val inset = card.width() * 0.045f
        val capH = card.height() * 0.24f
        val photoR = RectF(card.left + inset, card.top + inset, card.right - inset, card.bottom - capH)
        val src = photo(m.photoPath, m.art, photoR.width().toInt(), photoR.height().toInt())
        cv.drawRect(photoR, Paint(Paint.ANTI_ALIAS_FLAG).apply { shader = cover(src, photoR) })
        val tp = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            typeface = font(c, R.font.patrick_hand); color = 0xFF2A1B1F.toInt(); textSize = capH * 0.42f
        }
        val title = TextUtils.ellipsize(m.title, tp, photoR.width(), TextUtils.TruncateAt.END).toString()
        cv.drawText(title, photoR.left, photoR.bottom + capH * 0.48f, tp)
        tp.typeface = font(c, R.font.be_vietnam_pro_regular); tp.textSize = capH * 0.2f; tp.color = 0xFF8B7378.toInt()
        val s2 = TextUtils.ellipsize(sub, tp, photoR.width(), TextUtils.TruncateAt.END).toString()
        cv.drawText(s2, photoR.left, photoR.bottom + capH * 0.8f, tp)
        return b
    }
}
