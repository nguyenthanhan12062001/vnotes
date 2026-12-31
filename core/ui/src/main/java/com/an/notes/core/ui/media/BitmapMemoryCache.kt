package com.an.notes.core.ui.media

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * Bộ nhớ đệm LRU cho ảnh thu nhỏ & ảnh xem toàn màn hình (downsample an toàn theo `inSampleSize`).
 * Giới hạn dung lượng tối đa ~1/8 heap (trong khoảng 4 MB – 32 MB) để tránh OOM và GC giật khung hình.
 */
object BitmapMemoryCache {

    private class CachedEntry(val bitmap: Bitmap, val imageBitmap: ImageBitmap)

    private val cacheSizeKb: Int = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).toInt()
        (maxKb / 8).coerceIn(4 * 1024, 32 * 1024)
    }

    private val cache = object : LruCache<String, CachedEntry>(cacheSizeKb) {
        override fun sizeOf(key: String, value: CachedEntry): Int =
            (value.bitmap.byteCount / 1024).coerceAtLeast(1)
    }

    /** Đọc từ cache hoặc decode downsample theo [targetMaxDim], tự động key theo filemtime + size. */
    fun getOrDecode(path: String, targetMaxDim: Int): ImageBitmap? = runCatching {
        if (path.isBlank()) return@runCatching null
        val file = File(path)
        if (!file.exists() || !file.isFile) return@runCatching null
        val key = "$path|${file.lastModified()}|${file.length()}|$targetMaxDim"

        cache.get(key)?.let { return@runCatching it.imageBitmap }

        val decoded = decodeSampledBitmap(file, targetMaxDim) ?: return@runCatching null
        val img = decoded.asImageBitmap()
        // Không cache bitmap quá lớn (> 1/3 ngân sách cache) để tránh đẩy sạch thumbnail.
        if (decoded.byteCount / 1024 <= cacheSizeKb / 3) {
            cache.put(key, CachedEntry(decoded, img))
        }
        img
    }.getOrNull()

    fun decodeSampledBitmap(file: File, targetMaxDim: Int): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

        val largest = maxOf(bounds.outWidth, bounds.outHeight)
        var sample = 1
        while (largest / sample > targetMaxDim * 2) {
            sample *= 2
        }
        val opts = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = if (targetMaxDim <= 640) Bitmap.Config.RGB_565 else Bitmap.Config.ARGB_8888
        }
        return BitmapFactory.decodeFile(file.absolutePath, opts)
    }

    fun evictAll() {
        cache.evictAll()
    }
}
