package com.an.notes.feature.editor

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.SpannableStringBuilder
import android.text.Spanned
import android.text.StaticLayout
import android.text.TextPaint
import android.text.style.BackgroundColorSpan
import android.text.style.ForegroundColorSpan
import android.text.style.RelativeSizeSpan
import android.text.style.StrikethroughSpan
import android.text.style.StyleSpan
import android.text.style.TypefaceSpan
import android.text.style.UnderlineSpan
import androidx.core.content.FileProvider
import com.an.notes.core.common.model.AttachmentType
import com.an.notes.core.common.model.ChecklistItem
import com.an.notes.core.common.model.NoteAttachment
import com.an.notes.core.common.model.NoteTable
import com.an.notes.core.common.rich.NoteExportFormatter
import com.an.notes.core.common.rich.RichBlockType
import com.an.notes.core.common.rich.RichDocument
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.ui.theme.AppFonts
import java.io.File
import java.io.FileOutputStream

/** Xuất ghi chú thành PDF định dạng phong phú (kèm bảng/ảnh/phông chữ), PNG card, Markdown hoặc TXT (100% offline). */
object NoteExporter {

    private const val EXPORT_DIR = "exports"

    private val PDF_TEXT_COLORS = intArrayOf(
        0,
        Color.parseColor("#DC2626"),
        Color.parseColor("#EA580C"),
        Color.parseColor("#CA8A04"),
        Color.parseColor("#16A34A"),
        Color.parseColor("#0F766E"),
        Color.parseColor("#0284C7"),
        Color.parseColor("#1D4ED8"),
        Color.parseColor("#7C3AED"),
        Color.parseColor("#DB2777"),
        Color.parseColor("#78350F"),
        Color.parseColor("#4B5563"),
    )

    private val PDF_HIGHLIGHT_COLORS = intArrayOf(
        0,
        Color.parseColor("#FEF08A"),
        Color.parseColor("#BBF7D0"),
        Color.parseColor("#BAE6FD"),
        Color.parseColor("#FBCFE8"),
        Color.parseColor("#FED7AA"),
        Color.parseColor("#DDD6FE"),
        Color.parseColor("#FECACA"),
        Color.parseColor("#E5E7EB"),
    )

    private fun exportDir(context: Context): File =
        File(context.applicationContext.cacheDir, EXPORT_DIR).apply { mkdirs() }

    private fun safeBaseName(title: String): String {
        val cleaned = title.trim()
            .replace(Regex("[\\\\/:*?\"<>|\\s]+"), "_")
            .take(40)
            .trim('_')
        return if (cleaned.isEmpty()) "vnote" else cleaned
    }

    /** Xuất ghi chú thành file PDF A4 (595x842 pt) giữ nguyên định dạng, phông chữ, bảng kẻ ô và ảnh/vẽ đính kèm. */
    fun exportPdf(
        context: Context,
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
        attachments: List<NoteAttachment> = emptyList(),
        noteFont: NoteFont = NoteFont.BE_VIETNAM_PRO,
    ): File? = runCatching {
        val pageW = 595
        val pageH = 842
        val margin = 44
        val contentW = pageW - margin * 2
        val doc = PdfDocument()

        val bodyTypeface = AppFonts.androidTypeface(context, noteFont, bold = false)
        val titleTypeface = AppFonts.androidTypeface(context, noteFont, bold = true)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1F1A14")
            textSize = 21f
            typeface = titleTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2620")
            textSize = 11.5f
            typeface = bodyTypeface
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#8A8175")
            textSize = 9f
        }

        val styledBody = buildSpannableBody(richDoc, isChecklist, checklist)
        val titleLayout = if (title.isNotBlank()) {
            StaticLayout.Builder.obtain(title.trim(), 0, title.trim().length, titlePaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .build()
        } else {
            null
        }
        val bodyLayout = if (styledBody.isNotEmpty()) {
            StaticLayout.Builder.obtain(styledBody, 0, styledBody.length, bodyPaint, contentW)
                .setAlignment(Layout.Alignment.ALIGN_NORMAL)
                .setLineSpacing(3.5f, 1.28f)
                .build()
        } else {
            null
        }

        var pageNum = 1
        var lineIndex = 0
        val totalLines = bodyLayout?.lineCount ?: 0

        var pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
        var page = doc.startPage(pageInfo)
        var canvas = page.canvas
        canvas.drawColor(Color.WHITE)
        var y = margin.toFloat()

        fun finishCurrentPage() {
            canvas.drawText("VNotes  •  $pageNum", margin.toFloat(), (pageH - 22).toFloat(), footerPaint)
            doc.finishPage(page)
        }

        fun startNewPage() {
            finishCurrentPage()
            pageNum++
            pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, pageNum).create()
            page = doc.startPage(pageInfo)
            canvas = page.canvas
            canvas.drawColor(Color.WHITE)
            y = margin.toFloat()
        }

        if (titleLayout != null) {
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

        if (bodyLayout != null) {
            while (lineIndex < totalLines) {
                val availableH = (pageH - margin - 26) - y
                if (availableH < 24f) {
                    startNewPage()
                }
                val startYOnLayout = bodyLayout.getLineTop(lineIndex)
                val avail = (pageH - margin - 26) - y
                var endLine = lineIndex
                while (endLine < totalLines && (bodyLayout.getLineBottom(endLine) - startYOnLayout) <= avail) {
                    endLine++
                }
                if (endLine == lineIndex) endLine++
                val sliceH = (bodyLayout.getLineBottom(endLine - 1) - startYOnLayout).toFloat()

                canvas.save()
                canvas.clipRect(margin.toFloat(), y, (pageW - margin).toFloat(), y + sliceH)
                canvas.translate(margin.toFloat(), y - startYOnLayout)
                bodyLayout.draw(canvas)
                canvas.restore()

                y += sliceH + 8f
                lineIndex = endLine
                if (lineIndex < totalLines) startNewPage()
            }
        }

        // Vẽ bảng kẻ ô thật
        val cellTextPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#2B2620")
            textSize = 9.5f
            typeface = bodyTypeface
        }
        val headerBgPaint = Paint().apply { color = Color.parseColor("#F1EDE5") }
        val tableBorderPaint = Paint().apply {
            color = Color.parseColor("#CFC7B8")
            style = Paint.Style.STROKE
            strokeWidth = 0.8f
        }
        for (table in tables) {
            if (table.rows.isEmpty()) continue
            val colCount = table.columnCount.coerceAtLeast(1)
            val colW = contentW.toFloat() / colCount
            val rowMinH = 22f
            y += 10f
            table.rows.forEachIndexed { rIdx, row ->
                val maxH = maxOf(
                    rowMinH,
                    row.maxOfOrNull { cellText ->
                        val layout = StaticLayout.Builder.obtain(cellText, 0, cellText.length, cellTextPaint, (colW - 8f).toInt().coerceAtLeast(10)).build()
                        layout.height + 10f
                    } ?: rowMinH,
                )
                if (y + maxH > pageH - margin - 26) startNewPage()
                if (rIdx == 0 && table.hasHeader) {
                    canvas.drawRect(margin.toFloat(), y, margin + contentW.toFloat(), y + maxH, headerBgPaint)
                }
                row.forEachIndexed { cIdx, cellText ->
                    val left = margin + cIdx * colW
                    canvas.drawRect(left, y, left + colW, y + maxH, tableBorderPaint)
                    val layout = StaticLayout.Builder.obtain(
                        cellText,
                        0,
                        cellText.length,
                        TextPaint(cellTextPaint).apply {
                            if (rIdx == 0 && table.hasHeader) typeface = titleTypeface
                        },
                        (colW - 8f).toInt().coerceAtLeast(10),
                    ).build()
                    canvas.save()
                    canvas.translate(left + 4f, y + 5f)
                    layout.draw(canvas)
                    canvas.restore()
                }
                y += maxH
            }
            y += 10f
        }

        // Nhúng ảnh và bản vẽ đính kèm vào PDF
        val visualAttachments = attachments.filter {
            it.type == AttachmentType.IMAGE || it.type == AttachmentType.DRAWING
        }
        for (att in visualAttachments) {
            val file = File(att.path)
            if (!file.exists()) continue
            val bmp = decodeSampledBitmap(file, contentW * 2) ?: continue
            val ratio = bmp.height.toFloat() / bmp.width.coerceAtLeast(1)
            val drawW = contentW.toFloat()
            val drawH = (drawW * ratio).coerceAtMost(380f)
            val finalW = if (drawW * ratio > 380f) drawH / ratio else drawW
            if (y + drawH > pageH - margin - 26) startNewPage()
            val left = margin + (contentW - finalW) / 2f
            canvas.drawBitmap(bmp, null, RectF(left, y, left + finalW, y + drawH), null)
            bmp.recycle()
            y += drawH + 14f
        }

        finishCurrentPage()
        val outFile = File(exportDir(context), "${safeBaseName(title)}.pdf")
        FileOutputStream(outFile).use { doc.writeTo(it) }
        doc.close()
        outFile
    }.getOrNull()

    /** Xuất ghi chú thành ảnh thẻ PNG sắc nét sử dụng đúng phông chữ & định dạng. */
    fun exportPngCard(
        context: Context,
        title: String,
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
        tables: List<NoteTable>,
        backgroundColor: Int,
        textColor: Int,
        attachments: List<NoteAttachment> = emptyList(),
        noteFont: NoteFont = NoteFont.BE_VIETNAM_PRO,
    ): File? = runCatching {
        val width = 1080
        val pad = 72
        val contentW = width - pad * 2
        val bodyTypeface = AppFonts.androidTypeface(context, noteFont, bold = false)
        val titleTypeface = AppFonts.androidTypeface(context, noteFont, bold = true)

        val titlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 46f
            typeface = titleTypeface
        }
        val bodyPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            textSize = 30f
            typeface = bodyTypeface
        }
        val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = textColor
            alpha = 150
            textSize = 24f
            typeface = bodyTypeface
        }

        val styledBody = buildSpannableBody(richDoc, isChecklist, checklist)
        val bodyText = if (styledBody.isEmpty()) {
            SpannableStringBuilder(
                NoteExportFormatter.toPlainText("", richDoc, isChecklist, checklist, tables).take(2_400).ifEmpty { " " },
            )
        } else {
            if (styledBody.length > 2_400) SpannableStringBuilder(styledBody.subSequence(0, 2_400)) else styledBody
        }

        val coverFile = attachments
            .firstOrNull { it.type == AttachmentType.IMAGE || it.type == AttachmentType.DRAWING }
            ?.let { File(it.path) }
            ?.takeIf { it.exists() }
        val coverBmp = coverFile?.let { decodeSampledBitmap(it, contentW) }
        val coverH = if (coverBmp != null) {
            ((coverBmp.height.toFloat() / coverBmp.width.coerceAtLeast(1)) * contentW).toInt().coerceIn(220, 620)
        } else {
            0
        }

        val titleLayout = if (title.isNotBlank()) {
            StaticLayout.Builder.obtain(title.trim(), 0, title.trim().length, titlePaint, contentW).build()
        } else {
            null
        }
        val bodyLayout = StaticLayout.Builder.obtain(bodyText, 0, bodyText.length, bodyPaint, contentW)
            .setLineSpacing(8f, 1.25f)
            .build()

        val totalH = (pad + (if (coverH > 0) coverH + 36 else 0) + (titleLayout?.height?.plus(32) ?: 0) + bodyLayout.height + 110 + pad)
            .coerceIn(520, 3200)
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
        if (coverBmp != null && coverH > 0) {
            val dest = RectF(pad.toFloat(), y, (width - pad).toFloat(), y + coverH)
            canvas.drawBitmap(coverBmp, null, dest, null)
            coverBmp.recycle()
            y += coverH + 36f
        }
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

    private fun buildSpannableBody(
        richDoc: RichDocument,
        isChecklist: Boolean,
        checklist: List<ChecklistItem>,
    ): SpannableStringBuilder {
        val sb = SpannableStringBuilder()
        if (isChecklist) {
            checklist.forEachIndexed { idx, item ->
                val prefix = if (item.done) "☑  " else "☐  "
                val start = sb.length
                sb.append(prefix).append(item.text)
                if (item.done) {
                    sb.setSpan(StrikethroughSpan(), start + prefix.length, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(Color.parseColor("#8A8175")), start, sb.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                if (idx < checklist.lastIndex) sb.append('\n')
            }
            return sb
        }

        if (richDoc.text.isEmpty()) return sb
        val lines = richDoc.text.split("\n")
        val offsetMap = IntArray(richDoc.text.length + 1)
        var docIdx = 0

        lines.forEachIndexed { pIdx, line ->
            val pStyle = richDoc.paragraphStyleAt(pIdx)
            val indent = "    ".repeat(pStyle.indent.coerceIn(0, 4))
            val prefix = when (pStyle.blockType) {
                RichBlockType.QUOTE -> "│ "
                RichBlockType.BULLET -> "• "
                RichBlockType.NUMBERED -> "${pIdx + 1}. "
                RichBlockType.CHECK_OFF -> "☐ "
                RichBlockType.CHECK_ON -> "☑ "
                RichBlockType.CALLOUT_NOTE -> "ℹ "
                RichBlockType.CALLOUT_TIP -> "💡 "
                RichBlockType.CALLOUT_WARN -> "⚠ "
                RichBlockType.DIVIDER -> "────────────────────"
                else -> ""
            }
            val lineStartOut = sb.length
            sb.append(indent).append(prefix)
            val contentStartOut = sb.length
            for (c in line) {
                offsetMap[docIdx] = sb.length
                sb.append(c)
                docIdx++
            }
            offsetMap[docIdx] = sb.length
            val lineEndOut = sb.length

            when (pStyle.blockType) {
                RichBlockType.H1 -> {
                    sb.setSpan(RelativeSizeSpan(1.48f), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(Typeface.BOLD), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.H2 -> {
                    sb.setSpan(RelativeSizeSpan(1.28f), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(Typeface.BOLD), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.H3 -> {
                    sb.setSpan(RelativeSizeSpan(1.12f), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(StyleSpan(Typeface.BOLD), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.QUOTE -> {
                    sb.setSpan(StyleSpan(Typeface.ITALIC), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(Color.parseColor("#5C5852")), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.CHECK_ON -> {
                    sb.setSpan(StrikethroughSpan(), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(ForegroundColorSpan(Color.parseColor("#8A8175")), contentStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.CODE_BLOCK -> {
                    sb.setSpan(TypefaceSpan("monospace"), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                    sb.setSpan(BackgroundColorSpan(Color.parseColor("#EFECE6")), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.CALLOUT_NOTE -> {
                    sb.setSpan(BackgroundColorSpan(Color.parseColor("#EFF6FF")), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.CALLOUT_TIP -> {
                    sb.setSpan(BackgroundColorSpan(Color.parseColor("#ECFDF5")), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                RichBlockType.CALLOUT_WARN -> {
                    sb.setSpan(BackgroundColorSpan(Color.parseColor("#FFFBEB")), lineStartOut, lineEndOut, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                }
                else -> Unit
            }

            if (pIdx < lines.lastIndex) {
                sb.append('\n')
                docIdx++
            }
        }

        // Áp dụng style trong dòng (đậm, nghiêng, gạch chân, gạch ngang, màu, tô sáng, code, cỡ chữ)
        richDoc.spans.forEach { span ->
            val s = offsetMap[span.start.coerceIn(0, richDoc.text.length)]
            val e = offsetMap[span.end.coerceIn(0, richDoc.text.length)]
            if (e <= s || e > sb.length) return@forEach
            val styleBits = (if (span.bold) Typeface.BOLD else 0) or (if (span.italic) Typeface.ITALIC else 0)
            if (styleBits != 0) sb.setSpan(StyleSpan(styleBits), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (span.underline) sb.setSpan(UnderlineSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (span.strikethrough) sb.setSpan(StrikethroughSpan(), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            if (span.code) {
                sb.setSpan(TypefaceSpan("monospace"), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
                sb.setSpan(BackgroundColorSpan(Color.parseColor("#EFECE6")), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (span.textColor in 1 until PDF_TEXT_COLORS.size) {
                sb.setSpan(ForegroundColorSpan(PDF_TEXT_COLORS[span.textColor]), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (span.highlightColor in 1 until PDF_HIGHLIGHT_COLORS.size) {
                sb.setSpan(BackgroundColorSpan(PDF_HIGHLIGHT_COLORS[span.highlightColor]), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
            if (kotlin.math.abs(span.sizeScale - 1f) >= 0.05f) {
                sb.setSpan(RelativeSizeSpan(span.sizeScale), s, e, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }

        return sb
    }

    private fun decodeSampledBitmap(file: File, maxW: Int): Bitmap? = runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(file.absolutePath, bounds)
        var sample = 1
        while (bounds.outWidth / sample > maxW * 2) sample *= 2
        BitmapFactory.decodeFile(file.absolutePath, BitmapFactory.Options().apply { inSampleSize = sample })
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
