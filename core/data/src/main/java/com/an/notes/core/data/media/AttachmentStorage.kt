package com.an.notes.core.data.media

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.data.security.CryptoManager
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Quản lý tệp đính kèm 100% cục bộ trong bộ nhớ riêng của app (`filesDir/attachments/`):
 * - Ảnh từ Android Photo Picker (tự xoay đúng chiều EXIF, không cần quyền đọc bộ nhớ rộng).
 * - Bản vẽ tay (PNG + vector `.strokes.json`).
 * - Ghi âm giọng nói (.m4a AAC).
 * - Mã hoá/giải mã tệp của ghi chú khoá bằng AES-256-GCM (Android Keystore).
 */
object AttachmentStorage {

    private const val DIR_NAME = "attachments"
    private const val MAX_IMAGE_DIM = 1600

    fun dir(context: Context): File =
        File(context.applicationContext.filesDir, DIR_NAME).apply { mkdirs() }

    /** Sao chép, tự xoay đúng hướng EXIF & nén ảnh từ URI Photo Picker về file JPEG nội bộ an toàn. */
    fun importImage(context: Context, uri: Uri): NoteAttachment? = runCatching {
        val resolver = context.applicationContext.contentResolver
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }

        val orientation = runCatching {
            resolver.openInputStream(uri)?.use { stream ->
                ExifInterface(stream).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL,
                )
            } ?: ExifInterface.ORIENTATION_NORMAL
        }.getOrDefault(ExifInterface.ORIENTATION_NORMAL)

        val sample = computeSampleSize(bounds.outWidth, bounds.outHeight, MAX_IMAGE_DIM)
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = resolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, opts)
        } ?: return@runCatching null

        val bitmap = applyExifOrientation(decoded, orientation)
        if (bitmap !== decoded) {
            decoded.recycle()
        }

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

    fun strokesFileFor(context: Context, imagePath: String): File {
        val baseName = File(imagePath).nameWithoutExtension
        return File(dir(context), "$baseName.strokes.json")
    }

    /** Tạo đường dẫn file `.m4a` mới cho bản ghi âm. */
    fun newAudioFile(context: Context): Pair<String, File> {
        val id = UUID.randomUUID().toString()
        val file = File(dir(context), "voice_$id.m4a")
        return id to file
    }

    /** Mã hoá tại chỗ các tệp đính kèm (ảnh/vẽ/ghi âm + file strokes) của ghi chú đang khoá. */
    fun encryptFilesInPlace(context: Context, attachments: List<NoteAttachment>, crypto: CryptoManager) {
        val baseDir = dir(context).canonicalPath
        attachments.forEach { att ->
            encryptSingleFile(File(att.path), baseDir, crypto)
            val strokes = strokesFileFor(context, att.path)
            encryptSingleFile(strokes, baseDir, crypto)
        }
    }

    /** Giải mã tại chỗ các tệp đính kèm khi người dùng mở khoá ghi chú. */
    fun decryptFilesInPlace(context: Context, attachments: List<NoteAttachment>, crypto: CryptoManager) {
        val baseDir = dir(context).canonicalPath
        attachments.forEach { att ->
            decryptSingleFile(File(att.path), baseDir, crypto)
            val strokes = strokesFileFor(context, att.path)
            decryptSingleFile(strokes, baseDir, crypto)
        }
    }

    private fun encryptSingleFile(target: File, baseDir: String, crypto: CryptoManager) {
        runCatching {
            if (!target.exists() || !target.canonicalPath.startsWith(baseDir)) return
            val raw = target.readBytes()
            if (crypto.isEncryptedBytes(raw)) return
            val encrypted = crypto.encryptBytes(raw)
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(encrypted)
            if (!tmp.renameTo(target)) {
                target.writeBytes(encrypted)
                tmp.delete()
            }
        }
    }

    private fun decryptSingleFile(target: File, baseDir: String, crypto: CryptoManager) {
        runCatching {
            if (!target.exists() || !target.canonicalPath.startsWith(baseDir)) return
            val raw = target.readBytes()
            if (!crypto.isEncryptedBytes(raw)) return
            val plain = crypto.decryptBytes(raw) ?: return
            val tmp = File(target.parentFile, "${target.name}.tmp")
            tmp.writeBytes(plain)
            if (!tmp.renameTo(target)) {
                target.writeBytes(plain)
                tmp.delete()
            }
        }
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

    fun deleteFiles(context: Context, paths: Iterable<String>) {
        paths.forEach { deleteFile(context, it) }
    }

    /** Tính tổng dung lượng (byte) của toàn bộ tệp đính kèm trong bộ nhớ riêng app. */
    fun totalSizeBytes(context: Context): Long = runCatching {
        dir(context).listFiles()?.filter { it.isFile }?.sumOf { it.length() } ?: 0L
    }.getOrDefault(0L)

    /** Tìm các file mồ côi không còn được tham chiếu bởi bất kỳ ghi chú nào. */
    fun findOrphanFiles(context: Context, referencedPaths: Set<String>): List<File> = runCatching {
        val root = dir(context)
        val allowedNames = HashSet<String>()
        referencedPaths.forEach { path ->
            val file = File(path)
            allowedNames.add(file.name)
            allowedNames.add("${file.nameWithoutExtension}.strokes.json")
        }
        root.listFiles()
            ?.filter { it.isFile && it.name !in allowedNames }
            .orEmpty()
    }.getOrDefault(emptyList())

    /** Dọn toàn bộ file mồ côi và trả về tổng số byte đã giải phóng. */
    fun deleteOrphanFiles(context: Context, referencedPaths: Set<String>): Long {
        val orphans = findOrphanFiles(context, referencedPaths)
        var freed = 0L
        orphans.forEach { file ->
            val size = file.length()
            if (runCatching { file.delete() }.getOrDefault(false)) {
                freed += size
            }
        }
        return freed
    }

    /** Lưu bytes đính kèm từ file backup ZIP vào `filesDir/attachments/` an toàn (chống path traversal). */
    fun writeImportedAttachment(context: Context, fileName: String, bytes: ByteArray): File? = runCatching {
        val safeName = File(fileName).name
        if (safeName.isBlank() || safeName.contains("..")) return@runCatching null
        val outFile = File(dir(context), safeName)
        if (!outFile.canonicalPath.startsWith(dir(context).canonicalPath)) return@runCatching null
        outFile.writeBytes(bytes)
        outFile
    }.getOrNull()

    private fun applyExifOrientation(src: Bitmap, orientation: Int): Bitmap {
        val matrix = Matrix()
        when (orientation) {
            ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
            ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
            ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                matrix.postRotate(90f)
                matrix.postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                matrix.postRotate(-90f)
                matrix.postScale(-1f, 1f)
            }
            else -> return src
        }
        return runCatching {
            Bitmap.createBitmap(src, 0, 0, src.width, src.height, matrix, true)
        }.getOrDefault(src)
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
