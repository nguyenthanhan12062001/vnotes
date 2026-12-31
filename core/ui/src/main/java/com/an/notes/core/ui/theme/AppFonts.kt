package com.an.notes.core.ui.theme

import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import com.an.notes.core.common.settings.FontCategory
import com.an.notes.core.common.settings.NoteFont
import com.an.notes.core.ui.R

/**
 * Kho phông chữ cục bộ (offline 100%, đã kiểm chứng hỗ trợ đầy đủ dấu tiếng Việt).
 */
object AppFonts {

    val BeVietnamPro = FontFamily(
        Font(R.font.be_vietnam_pro, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.be_vietnam_pro_medium, FontWeight.Medium, FontStyle.Normal),
        Font(R.font.be_vietnam_pro_semibold, FontWeight.SemiBold, FontStyle.Normal),
        Font(R.font.be_vietnam_pro_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.be_vietnam_pro_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.be_vietnam_pro_bold_italic, FontWeight.Bold, FontStyle.Italic),
    )

    val PlusJakartaSans = FontFamily(
        Font(R.font.plus_jakarta_sans, FontWeight.Normal),
        Font(R.font.plus_jakarta_sans, FontWeight.Medium),
        Font(R.font.plus_jakarta_sans, FontWeight.SemiBold),
        Font(R.font.plus_jakarta_sans, FontWeight.Bold),
    )

    val Inter = FontFamily(
        Font(R.font.inter, FontWeight.Normal),
        Font(R.font.inter, FontWeight.Medium),
        Font(R.font.inter, FontWeight.SemiBold),
        Font(R.font.inter, FontWeight.Bold),
    )

    val Lora = FontFamily(
        Font(R.font.lora, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.lora, FontWeight.Medium, FontStyle.Normal),
        Font(R.font.lora, FontWeight.SemiBold, FontStyle.Normal),
        Font(R.font.lora, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.lora_italic, FontWeight.Normal, FontStyle.Italic),
        Font(R.font.lora_italic, FontWeight.Bold, FontStyle.Italic),
    )

    val PlayfairDisplay = FontFamily(
        Font(R.font.playfair_display, FontWeight.Normal),
        Font(R.font.playfair_display, FontWeight.Medium),
        Font(R.font.playfair_display, FontWeight.SemiBold),
        Font(R.font.playfair_display, FontWeight.Bold),
    )

    val PatrickHand = FontFamily(
        Font(R.font.patrick_hand, FontWeight.Normal),
    )

    val Mali = FontFamily(
        Font(R.font.mali, FontWeight.Normal, FontStyle.Normal),
        Font(R.font.mali_bold, FontWeight.Bold, FontStyle.Normal),
        Font(R.font.mali_italic, FontWeight.Normal, FontStyle.Italic),
    )

    val DancingScript = FontFamily(
        Font(R.font.dancing_script, FontWeight.Normal),
        Font(R.font.dancing_script, FontWeight.Bold),
    )

    val Pangolin = FontFamily(
        Font(R.font.pangolin, FontWeight.Normal),
    )

    val Sriracha = FontFamily(
        Font(R.font.sriracha, FontWeight.Normal),
    )

    val JetBrainsMono = FontFamily(
        Font(R.font.jetbrains_mono, FontWeight.Normal),
        Font(R.font.jetbrains_mono, FontWeight.Medium),
        Font(R.font.jetbrains_mono, FontWeight.Bold),
    )

    fun fontFamily(font: NoteFont): FontFamily = when (font) {
        NoteFont.BE_VIETNAM_PRO -> BeVietnamPro
        NoteFont.PLUS_JAKARTA_SANS -> PlusJakartaSans
        NoteFont.INTER -> Inter
        NoteFont.LORA -> Lora
        NoteFont.PLAYFAIR_DISPLAY -> PlayfairDisplay
        NoteFont.PATRICK_HAND -> PatrickHand
        NoteFont.MALI -> Mali
        NoteFont.DANCING_SCRIPT -> DancingScript
        NoteFont.PANGOLIN -> Pangolin
        NoteFont.SRIRACHA -> Sriracha
        NoteFont.JETBRAINS_MONO -> JetBrainsMono
    }

    /** Trả về Android Typeface tương ứng phông chữ cục bộ (dùng cho xuất PDF/PNG). */
    fun androidTypeface(context: android.content.Context, font: NoteFont, bold: Boolean = false): android.graphics.Typeface {
        val resId = when (font) {
            NoteFont.BE_VIETNAM_PRO -> if (bold) R.font.be_vietnam_pro_bold else R.font.be_vietnam_pro
            NoteFont.PLUS_JAKARTA_SANS -> R.font.plus_jakarta_sans
            NoteFont.INTER -> R.font.inter
            NoteFont.LORA -> R.font.lora
            NoteFont.PLAYFAIR_DISPLAY -> R.font.playfair_display
            NoteFont.PATRICK_HAND -> R.font.patrick_hand
            NoteFont.MALI -> if (bold) R.font.mali_bold else R.font.mali
            NoteFont.DANCING_SCRIPT -> R.font.dancing_script
            NoteFont.PANGOLIN -> R.font.pangolin
            NoteFont.SRIRACHA -> R.font.sriracha
            NoteFont.JETBRAINS_MONO -> R.font.jetbrains_mono
        }
        val base = runCatching { androidx.core.content.res.ResourcesCompat.getFont(context, resId) }.getOrNull()
        return when {
            base != null && bold -> android.graphics.Typeface.create(base, android.graphics.Typeface.BOLD)
            base != null -> base
            bold -> android.graphics.Typeface.create(android.graphics.Typeface.SANS_SERIF, android.graphics.Typeface.BOLD)
            else -> android.graphics.Typeface.SANS_SERIF
        }
    }

    /** Cho phép điều chỉnh cỡ chữ nhẹ với các phông viết tay để cân đối thị giác. */
    fun sizeMultiplier(font: NoteFont): Float = when (font) {
        NoteFont.DANCING_SCRIPT -> 1.18f
        NoteFont.PATRICK_HAND -> 1.10f
        NoteFont.SRIRACHA -> 1.06f
        NoteFont.PANGOLIN -> 1.04f
        NoteFont.MALI -> 1.02f
        NoteFont.JETBRAINS_MONO -> 0.94f
        else -> 1f
    }

    fun categoryLabelRes(category: FontCategory): Int = when (category) {
        FontCategory.SANS -> R.string.font_category_sans
        FontCategory.SERIF -> R.string.font_category_serif
        FontCategory.HANDWRITING -> R.string.font_category_handwriting
        FontCategory.MONO -> R.string.font_category_mono
    }
}
