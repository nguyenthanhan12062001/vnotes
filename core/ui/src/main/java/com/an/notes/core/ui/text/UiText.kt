package com.an.notes.core.ui.text

import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource

/**
 * Chuỗi hiển thị được ViewModel trả về mà không cần Context: hoặc là một
 * resource id (để Compose dịch theo ngôn ngữ đang chọn), hoặc text thô do
 * hệ thống cung cấp (ví dụ thông báo lỗi của BiometricPrompt).
 */
sealed interface UiText {

    data class Res(val id: Int, val args: List<Any> = emptyList()) : UiText

    data class Raw(val text: String) : UiText

    companion object {
        fun res(id: Int, vararg args: Any): UiText = Res(id, args.toList())
    }
}

@Composable
fun UiText.asString(): String = when (this) {
    is UiText.Raw -> text
    is UiText.Res -> if (args.isEmpty()) {
        stringResource(id)
    } else {
        stringResource(id, *args.toTypedArray())
    }
}
