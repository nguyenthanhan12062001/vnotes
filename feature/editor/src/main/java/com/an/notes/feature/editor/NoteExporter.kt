package com.an.notes.feature.editor

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import androidx.core.content.FileProvider
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.rich.NoteExportFormatter
import com.an.notes.core.common.rich.RichDocument
import java.io.File
import java.io.FileOutputStream

/** Xuất ghi chú thành PDF, PNG card, Markdown hoặc TXT (100% offline qua Android SDK). */
object NoteExporter {

    private const val EXPORT_DIR = "exports"

    private fun exportDir(context: Context): File =
        File(context.applicationContext.cacheDir, EXPORT_DIR).apply { mkdirs() }

    private fun safeBaseName(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(40)
            .trim('_')
        return if (cleaned.isEmpty()) "vnote" else cleaned
    }

    /** Xuất ghi chú thành file PDF (khổ A4 595x842 pt, hỗ trợ Unicode tiếng Việt). */
    fun exportPdf(
        context: Context,
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
    ): File? = runCatching {
        val pageW = 595
        val pageH = 842
        val margin = 44
        val contentW = pageW - margin * 2
        val doc = PdfDocument()

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A14")
            textSize = 20f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2620")
            textSize = 12f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8175")
            textSize = 9f
        }

        val fullText = NoteExportFormatter.toPlainText(
            title = "",
            richDoc = richDoc,
            isChecklist = isChecklist,
            checklist = checklist,
            tables = tables,
        ).ifEmpty { " " }

        val titleLayout = if (title.isNotBlank()) {
            StaticLayout.Builder.obtain(title.trim(), 0, title.trim().length, titlePaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
        } else {
            null
        }
        val bodyLayout = StaticLayout.Builder.obtain(fullText, 0, fullText.length, bodyPaint, contentW)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1.25f)
            .build()

        var pageNum = 1
        var lineIndex = 0
        val totalLines = bodyLayout.lineCount

        while (lineIndex < totalLines || pageNum == 1) {
            val info = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            val page = doc.startPage(info)
            val canvas = page.canvas
            canvas.drawColor(Color.WHITE)

            var y = margin.toFloat()
            if (pageNum == 1 && titleLayout != null) {
                canvas.save()
                canvas.translate(margin.toFloat(), y)
                titleLayout.draw(canvas)
                canvas.restore()
                y += titleLayout.height + 16f
                val rulePaint = Paint().apply {
                    color = Color.parseColor("#E0D7C5")
                    strokeWidth = 1f
                }
                canvas.drawLine(margin.toFloat(), y - 8f, (pageW - margin).toFloat(), y - 8f, rulePaint)
            }

            val availableH = (pageH - margin - 24) - y
            val startYOnLayout = if (lineIndex < totalLines) bodyLayout.getLineTop(lineIndex) else 0
            var endLine = lineIndex
            while (endLine < totalLines && (bodyLayout.getLineBottom(endLine) - startYOnLayout) <= availableH) {
                endLine++
            }
            if (endLine == lineIndex && lineIndex < totalLines) endLine++

            if (lineIndex < totalLines) {
                canvas.save()
                canvas.clipRect(
                    margin.toFloat(),
                    y,
                    (pageW - margin).toFloat(),
                    y + (bodyLayout.getLineBottom(endLine - 1) - startYOnLayout),
                )
                canvas.translate(margin.toFloat(), y - startYOnLayout)
                bodyLayout.draw(canvas)
                canvas.restore()
            }

            canvas.drawText("VNotes  •  $pageNum", margin.toFloat(), (pageH - 22).toFloat(), footerPaint)
            doc.finishPage(page)
            lineIndex = endLine
            pageNum++
            if (lineIndex >= totalLines) break
        }

        val outFile = File(exportDir(context), "${safeBaseName(title)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }.getOrNull()

    /** Xuất ghi chú thành ảnh thẻ PNG sắc nét để chia sẻ. */
    fun exportPngCard(
        context: Context,
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
        backgroundColor: Int,
        textColor: Int,
    ): File? = runCatching {
        val width = 1080
        val pad = 72
        val contentW = width - pad * 2
        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 46f
            typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 30f
            typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 150
            textSize = 24f
        }

        val text = NoteExportFormatter.toPlainText(
            title = "",
            richDoc = richDoc,
            isChecklist = isChecklist,
            checklist = checklist,
            tables = tables,
        ).take(2_400).ifEmpty { " " }

        val titleLayout = if (title.isNotBlank()) {
            StaticLayout.Builder.obtain(title.trim(), 0, title.trim().length, titlePaint, contentW).build()
        } else {
            null
        }
        val bodyLayout = StaticLayout.Builder.obtain(text, 0, text.length, bodyPaint, contentW)
            .setLineSpacing(8f, 1.25f)
            .build()

        val totalH = (pad + (titleLayout?.height?.plus(32) ?: 0) + bodyLayout.height + 110 + pad)
            .coerceIn(520, 2600)
        val bitmap = Bitmap.createBitmap(width, totalH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(backgroundColor)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            color = textColor
            alpha = 40
            strokeWidth = 3f
        }
        canvas.drawRoundRect(RectF(28f, 28f, width - 28f, totalH - 28f), 32f, 32f, borderPaint)

        var y = pad.toFloat()
        if (titleLayout != null) {
            canvas.save()
            canvas.translate(pad.toFloat(), y)
            titleLayout.draw(canvas)
            canvas.restore()
            y += titleLayout.height + 32f
        }
        canvas.save()
        canvas.clipRect(pad.toFloat(), y, (width - pad).toFloat(), (totalH - pad - 56).toFloat())
        canvas.translate(pad.toFloat(), y)
        bodyLayout.draw(canvas)
        canvas.restore()

        canvas.drawText("VNotes", pad.toFloat(), (totalH - pad).toFloat(), footerPaint)

        val outFile = File(exportDir(context), "${safeBaseName(title)}.png")
        FileOutputStream(outFile).use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }
        bitmap.recycle()
        outFile
    }.getOrNull()

    fun exportTextFile(context: Context, title: String, content: String, extension: String): File? = runCatching {
        val outFile = File(exportDir(context), "${safeBaseName(title)}.$extension")
        outFile.writeText(content, Charsets.UTF_8)
        outFile
    }.getOrNull()

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }

    fun sharePlainText(context: Context, text: String, chooserTitle: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle))
    }
}
