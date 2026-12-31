package com.an.notes.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.NoteAttachment
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Quản lý tệp đính kèm 100% cục bộ trong bộ nhớ riêng của app (`filesDir/attachments/`):
 * - Ảnh từ Android Photo Picker (không cần quyền đọc bộ nhớ rộng).
 * - Bản vẽ tay (PNG).
 * - Ghi âm giọng nói (.m4a AAC).
 */
object AttachmentStorage {

    private const val DIR_NAME = "attachments"
    private const val MAX_IMAGE_DIM = 1600

    private fun dir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    /** Sao chép & nén ảnh từ URI Photo Picker về file JPEG nội bộ an toàn. */
    fun importImage(context: Context, uri: Uri): NoteAttachment? = runCatching {
        val resolver = context.applicationContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val bitmap = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return@runCatching null

        val id = UUID.randomUUID().toString()
        val outFile = File(dir(context), "img_$id.jpg")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 86, stream)
        }
        bitmap.recycle()
        NoteAttachment(
            id = id,
            type = AttachmentType.IMAGE,
            path = outFile.absolutePath,
            createdAt = System.currentTimeMillis(),
        )
    }.getOrNull()

    /** Lưu bản vẽ tay thành file PNG trong thư mục nội bộ (kèm file vector `.strokes.json` để sửa lại). */
    fun saveDrawing(
        context: Context,
        bitmap: Bitmap,
        strokesData: com.an.notes.core.common.model.SavedDrawingData? = null,
        existingId: String? = null,
    ): NoteAttachment? = runCatching {
        val id = existingId?.takeIf { it.isNotBlank() } ?: UUID.randomUUID().toString()
        val outFile = File(dir(context), "draw_$id.png")
        FileOutputStream(outFile).use { stream ->
            bitmap.compress(Bitmap.CompressFormat.PNG, 100, stream)
        }
        if (strokesData != null) {
            val strokesFile = strokesFileFor(context, outFile.absolutePath)
            strokesFile.writeText(com.an.notes.core.common.model.AppJson.encodeDrawing(strokesData))
        }
        NoteAttachment(
            id = id,
            type = AttachmentType.DRAWING,
            path = outFile.absolutePath,
            createdAt = System.currentTimeMillis(),
        )
    }.getOrNull()

    fun loadDrawingStrokes(context: Context, imagePath: String): com.an.notes.core.common.model.SavedDrawingData? = runCatching {
        val baseDir = dir(context).canonicalPath
        val strokesFile = strokesFileFor(context, imagePath)
        if (!strokesFile.exists() || !strokesFile.canonicalPath.startsWith(baseDir)) return@runCatching null
        com.an.notes.core.common.model.AppJson.decodeDrawing(strokesFile.readText())
    }.getOrNull()

    private fun strokesFileFor(context: Context, imagePath: String): File {
        val baseName = File(imagePath).nameWithoutExtension
        return File(dir(context), "$baseName.strokes.json")
    }

    /** Tạo đường dẫn file `.m4a` mới cho bản ghi âm. */
    fun newAudioFile(context: Context): Pair<String, File> {
        val id = UUID.randomUUID().toString()
        val file = File(dir(context), "voice_$id.m4a")
        return id to file
    }

    /** Xoá an toàn file đính kèm (chỉ cho phép xoá bên trong `filesDir/attachments/`). */
    fun deleteFile(context: Context, path: String) {
        val baseDir = dir(context).canonicalPath
        val target = File(path)
        runCatching {
            if (target.exists() && target.canonicalPath.startsWith(baseDir)) {
                target.delete()
            }
            val companion = strokesFileFor(context, path)
            if (companion.exists() && companion.canonicalPath.startsWith(baseDir)) {
                companion.delete()
            }
        }
    }

    private fun computeSampleSize(width: Int, height: Int, maxDim: Int): Int {
        var sample = 1
        val largest = maxOf(width, height)
        while (largest / sample > maxDim * 2) {
            sample *= 2
        }
        return sample
    }
}
