package com.memory.app.art

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

object Photos {
    /** Sao chép ảnh người dùng chọn vào bộ nhớ của app, thu nhỏ cạnh dài về 1440 px. */
    suspend fun importPhoto(context: Context, uri: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val src: Bitmap = if (Build.VERSION.SDK_INT >= 28) {
                ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { d, info, _ ->
                    val s = info.size
                    val scale = minOf(1f, 1440f / maxOf(s.width, s.height))
                    d.setTargetSize((s.width * scale).toInt(), (s.height * scale).toInt())
                    d.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                }
            } else {
                context.contentResolver.openInputStream(uri).use { BitmapFactory.decodeStream(it) }
            }
            val dir = File(context.filesDir, "photos").apply { mkdirs() }
            val f = File(dir, UUID.randomUUID().toString() + ".jpg")
            f.outputStream().use { src.compress(Bitmap.CompressFormat.JPEG, 86, it) }
            f.absolutePath
        }.getOrNull()
    }

    /** Đọc ảnh đã thu nhỏ, cạnh dài tối đa maxSide (widget cần ảnh nhỏ). */
    fun load(path: String?, maxSide: Int): Bitmap? {
        if (path == null || !File(path).exists()) return null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var sample = 1
        while (maxOf(o.outWidth, o.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val b = BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        val scale = minOf(1f, maxSide.toFloat() / maxOf(b.width, b.height))
        return if (scale < 1f) Bitmap.createScaledBitmap(b, (b.width * scale).toInt(), (b.height * scale).toInt(), true) else b
    }
}
