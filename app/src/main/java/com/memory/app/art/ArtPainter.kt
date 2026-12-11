package com.memory.app.art

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.util.LruCache
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Ảnh minh hoạ vẽ bằng mã cho các mốc và kỷ niệm chưa có ảnh thật.
 * Dùng chung cho app (Compose) và widget (bitmap), khung gốc 300 x 200.
 */
object ArtPainter {
    val KEYS = listOf("banh", "cuoi", "bien", "dalat", "tet", "hoian")
    val LABELS = mapOf(
        "banh" to "Bánh sinh nhật", "cuoi" to "Ngày cưới", "bien" to "Biển",
        "dalat" to "Đồi thông", "tet" to "Hoa đào", "hoian" to "Phố đèn lồng",
    )

    private val cache = LruCache<String, Bitmap>(24)

    fun bitmap(key: String, w: Int, h: Int): Bitmap {
        val ck = "$key-$w-$h"
        cache.get(ck)?.let { return it }
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        // phủ kín khung như object-fit: cover
        val s = maxOf(w / 300f, h / 200f)
        c.translate((w - 300 * s) / 2f, (h - 200 * s) / 2f)
        c.scale(s, s)
        draw(c, key)
        cache.put(ck, bmp)
        return bmp
    }

    private class Rnd(seed: Int) {
        private var s = seed.toLong()
        fun next(): Float { s = s * 16807 % 2147483647; return s / 2147483647f }
    }

    private fun fill(color: Long, alpha: Float = 1f) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toInt(); this.alpha = (alpha * 255).toInt(); style = Paint.Style.FILL
    }

    private fun stroke(color: Long, w: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color.toInt(); style = Paint.Style.STROKE; strokeWidth = w; strokeCap = Paint.Cap.ROUND
    }

    private fun sky(c: Canvas, top: Long, bottom: Long) {
        val p = Paint().apply { shader = LinearGradient(0f, 0f, 0f, 200f, top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP) }
        c.drawRect(-200f, -200f, 500f, 400f, p)
    }

    private fun hill(c: Canvas, y0: Float, cy: Float, y1: Float, mid: Float, y2: Float, color: Long) {
        val p = Path().apply {
            moveTo(-200f, y0); lineTo(0f, y0)
            quadTo(70f, cy, 150f, mid)
            quadTo(230f, mid + (mid - cy) * 0.6f, 300f, y2)
            lineTo(500f, y2); lineTo(500f, 400f); lineTo(-200f, 400f); close()
        }
        c.drawPath(p, fill(color))
    }

    fun draw(c: Canvas, key: String) {
        val r = Rnd(key.length * 977 + 31)
        when (key) {
            "dalat" -> {
                sky(c, 0xFFFFE6B0, 0xFFF9B99A)
                c.drawCircle(220f, 58f, 24f, fill(0xFFFFF6DC))
                hill(c, 112f, 76f, 0f, 104f, 88f, 0xFFA9C095)
                for (i in 0 until 9) {
                    val px = 20 + i * 34 + r.next() * 10
                    val h = 34 + r.next() * 26
                    val b = 118 + r.next() * 14
                    c.drawPath(Path().apply { moveTo(px, b - h); lineTo(px + 11, b); lineTo(px - 11, b); close() }, fill(0xFF44704A))
                }
                hill(c, 150f, 118f, 0f, 140f, 128f, 0xFF5F8A5C)
                repeat(40) {
                    c.drawCircle(r.next() * 300, 150 + r.next() * 50, 3 + r.next() * 4, fill(if (r.next() > .4f) 0xFFFFC93C else 0xFFFFE27A))
                }
            }
            "bien" -> {
                sky(c, 0xFFFFB38A, 0xFFFF7A7A)
                c.drawCircle(150f, 122f, 34f, fill(0xFFFFF0C9))
                c.drawRect(-200f, 120f, 500f, 400f, fill(0xFF2F5F8C))
                c.drawRect(-200f, 120f, 500f, 132f, fill(0xFF4B7FAE))
                for (i in 0 until 7) {
                    val x = 128 + r.next() * 30 - i * 2
                    c.drawRoundRect(RectF(x, 132f + i * 9, x + 20 + i * 6, 134.5f + i * 9), 1f, 1f, fill(0xFFFFD9A8, .8f))
                }
                c.drawPath(Path().apply { moveTo(220f, 150f); lineTo(260f, 150f); lineTo(253f, 158f); lineTo(227f, 158f); close() }, fill(0xFF1D2B3F))
                c.drawPath(Path().apply { moveTo(238f, 150f); lineTo(238f, 126f); lineTo(254f, 148f); close() }, fill(0xFFFFF4E6))
            }
            "banh" -> {
                sky(c, 0xFFFFE0DA, 0xFFFFC6C4)
                c.drawRect(-200f, 160f, 500f, 400f, fill(0xFFE9A5A0))
                c.drawOval(RectF(72f, 150f, 228f, 170f), fill(0xFFD48A8A))
                c.drawRoundRect(RectF(88f, 100f, 212f, 158f), 10f, 10f, fill(0xFFFFFFFF))
                c.drawRoundRect(RectF(88f, 100f, 212f, 116f), 8f, 8f, fill(0xFFF48AA0))
                for (i in 0 until 4) c.drawCircle(103.5f + i * 31, 116f, 7.5f, fill(0xFFF48AA0))
                c.drawRoundRect(RectF(104f, 70f, 196f, 104f), 8f, 8f, fill(0xFFFFF6EF))
                c.drawRoundRect(RectF(104f, 70f, 196f, 82f), 7f, 7f, fill(0xFFF7B6C2))
                for (i in 0 until 4) c.drawCircle(115.5f + i * 23, 82f, 5.5f, fill(0xFFF7B6C2))
                for (i in 0 until 4) {
                    val cx = 124f + i * 17
                    c.drawRoundRect(RectF(cx - 2, 50f, cx + 2, 70f), 2f, 2f, fill(0xFFFFD36E))
                    c.drawPath(Path().apply { moveTo(cx, 38f); cubicTo(cx - 4, 43f, cx - 4, 47f, cx, 48f); cubicTo(cx + 4, 47f, cx + 4, 43f, cx, 38f) }, fill(0xFFFF8A3D))
                }
                val conf = longArrayOf(0xFFE2475B, 0xFFFFD36E, 0xFF7CC6C2, 0xFFFFFFFF)
                for (i in 0 until 26) {
                    val x = r.next() * 300; val y = r.next() * 90; val a = r.next() * 180
                    c.save(); c.rotate(a, x, y)
                    c.drawRoundRect(RectF(x, y, x + 5, y + 3), 1f, 1f, fill(conf[i % 4]))
                    c.restore()
                }
            }
            "cuoi" -> {
                sky(c, 0xFFFFF0EC, 0xFFF6C1C0)
                c.drawArc(RectF(70f, 30f, 230f, 190f), 180f, 180f, false, stroke(0xFFFFFFFF, 14f))
                c.drawLine(70f, 110f, 70f, 210f, stroke(0xFFFFFFFF, 14f))
                c.drawLine(230f, 110f, 230f, 210f, stroke(0xFFFFFFFF, 14f))
                val fl = longArrayOf(0xFFF48AA0, 0xFFFFFFFF, 0xFFE2475B, 0xFFFFD1D6)
                for (i in 0 until 34) {
                    val a = PI * (i / 33.0)
                    c.drawCircle((150 - cos(a) * 80).toFloat() + r.next() * 8 - 4, (110 - sin(a) * 80).toFloat() + r.next() * 8 - 4, 6 + r.next() * 6, fill(fl[i % 4]))
                }
                c.drawCircle(134f, 150f, 20f, stroke(0xFFE7B34C, 6f))
                c.drawCircle(164f, 150f, 20f, stroke(0xFFF2C76A, 6f))
                c.drawPath(Path().apply { moveTo(160f, 126f); lineTo(166f, 118f); lineTo(172f, 126f); lineTo(166f, 130f); close() }, fill(0xFFFFFFFF))
            }
            "tet" -> {
                sky(c, 0xFFD62A37, 0xFF9E1320)
                val br = stroke(0xFF5A2A1A, 6f)
                c.drawPath(Path().apply { moveTo(-10f, 40f); cubicTo(60f, 50f, 110f, 30f, 170f, 70f); cubicTo(230f, 110f, 260f, 90f, 310f, 60f) }, br)
                val br2 = stroke(0xFF5A2A1A, 3.5f)
                c.drawPath(Path().apply { moveTo(120f, 52f); cubicTo(130f, 72f, 150f, 82f, 170f, 82f) }, br2)
                c.drawPath(Path().apply { moveTo(200f, 85f); cubicTo(200f, 105f, 210f, 119f, 230f, 125f) }, br2)
                repeat(16) {
                    val cx = r.next() * 300; val cy = 35 + r.next() * 70
                    val col = if (r.next() > .5f) 0xFFFFB3C4 else 0xFFFF8FAB
                    for (p in 0 until 5) {
                        val a = p * 1.2566
                        c.drawCircle(cx + (cos(a) * 5).toFloat(), cy + (sin(a) * 5).toFloat(), 4.6f, fill(col))
                    }
                    c.drawCircle(cx, cy, 2.2f, fill(0xFFFFD36E))
                }
                c.drawLine(246f, -10f, 246f, 96f, stroke(0xFFFFD36E, 2f))
                c.drawOval(RectF(220f, 94f, 272f, 162f), fill(0xFFFF3B3B))
                val ln = stroke(0xFFC4121F, 2f)
                c.drawLine(220f, 128f, 272f, 128f, ln); c.drawLine(226f, 108f, 266f, 108f, ln); c.drawLine(226f, 148f, 266f, 148f, ln)
                c.drawRect(236f, 90f, 256f, 96f, fill(0xFFFFD36E))
                c.drawRect(236f, 160f, 256f, 166f, fill(0xFFFFD36E))
                c.drawLine(242f, 166f, 242f, 188f, stroke(0xFFFFD36E, 2f)); c.drawLine(250f, 166f, 250f, 188f, stroke(0xFFFFD36E, 2f))
            }
            else -> { // hoian
                sky(c, 0xFF1D2340, 0xFF4A2B46)
                c.drawRect(-200f, 140f, 500f, 400f, fill(0xFF22284A))
                val houses = listOf(Triple(0f, 90f, 60f), Triple(55f, 70f, 70f), Triple(120f, 96f, 50f), Triple(166f, 64f, 72f), Triple(234f, 84f, 66f))
                houses.forEach { (hx, hy, w) ->
                    c.drawPath(Path().apply { moveTo(hx, 140f); lineTo(hx, hy); lineTo(hx + w / 2, hy - 18); lineTo(hx + w, hy); lineTo(hx + w, 140f); close() }, fill(0xFF2C1F2E))
                    c.drawRect(hx + w * .3f, hy + 16, hx + w * .7f, hy + 38, fill(0xFFFFB35C, .85f))
                }
                val lc = longArrayOf(0xFFFFCF5C, 0xFFFF7A59, 0xFFFF4F6D)
                for (i in 0 until 12) {
                    val cx = 14f + i * 25 + r.next() * 8; val cy = 72 + r.next() * 40
                    c.drawCircle(cx, cy, 14f, fill(lc[i % 3], .25f))
                    c.drawOval(RectF(cx - 7, cy - 9, cx + 7, cy + 9), fill(lc[i % 3]))
                    c.drawOval(RectF(cx - 6, 290 - cy - 2.5f, cx + 6, 290 - cy + 2.5f), fill(lc[i % 3], .5f))
                }
            }
        }
    }
}
