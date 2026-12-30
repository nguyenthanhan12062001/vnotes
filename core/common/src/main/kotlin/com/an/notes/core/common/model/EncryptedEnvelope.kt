package com.an.notes.core.common.model

import kotlinx.serialization.Serializable

/**
 * Vỏ ngoài của một file backup đã mã hoá bằng mật khẩu.
 *
 * Mọi tham số mật mã đều nằm trong file để có thể nâng cấp thuật toán sau này
 * (đổi số vòng lặp, đổi KDF) mà vẫn đọc được file cũ. Khi đọc, mọi tham số đều
 * được kiểm tra lại (allow-list) trước khi dùng — không tin dữ liệu trong file.
 */
@Serializable
data class EncryptedEnvelope(
    val format: String = "",
    val kdf: String = "",
    val iterations: Int = 0,
    val salt: String = "",
    val iv: String = "",
    val data: String = "",
) {
    companion object {
        /** Định danh định dạng; đổi giá trị này khi thay đổi cấu trúc file. */
        const val FORMAT_ID = "vnotes-enc-1"
    }
}
