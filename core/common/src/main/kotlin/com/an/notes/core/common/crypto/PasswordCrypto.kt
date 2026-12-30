package com.an.notes.core.common.crypto

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.EncryptedEnvelope
import kotlinx.serialization.encodeToString
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

/**
 * Mã hoá file backup bằng mật khẩu người dùng (không phụ thuộc Android Keystore,
 * nên file vẫn mở được trên thiết bị khác).
 *
 * Tham số:
 *  - KDF: PBKDF2-HMAC-SHA256, 210.000 vòng, muối ngẫu nhiên 16 byte cho mỗi lần mã hoá.
 *  - Mã hoá: AES-256-GCM, IV ngẫu nhiên 12 byte cho mỗi lần mã hoá, tag 128 bit.
 *  - AAD: chuỗi định danh định dạng, ràng buộc bản mã với đúng định dạng file.
 *
 * Khi giải mã: mọi tham số trong file đều bị kiểm tra theo allow-list
 * (format, kdf, số vòng lặp trong khoảng cho phép) trước khi dùng, để một file
 * độc hại không thể ép app chạy PBKDF2 với số vòng khổng lồ (DoS) hay đổi KDF.
 *
 * Chỉ dùng API có sẵn trên JVM và Android API 26+ (javax.crypto, java.util.Base64).
 */
object PasswordCrypto {

    const val FORMAT_ID = EncryptedEnvelope.FORMAT_ID
    const val KDF = "PBKDF2WithHmacSHA256"
    const val ITERATIONS = 210_000

    /** Chặn dưới/trên cho số vòng lặp đọc từ file (chống DoS). */
    const val MIN_ITERATIONS = 100_000
    const val MAX_ITERATIONS = 2_000_000

    const val MIN_PHRASE_LENGTH = 8
    const val MAX_PHRASE_LENGTH = 256

    private const val SALT_BYTES = 16
    private const val IV_BYTES = 12
    private const val KEY_BITS = 256
    private const val GCM_TAG_BITS = 128
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private val AAD = FORMAT_ID.toByteArray(Charsets.UTF_8)
    private const val MSG_TOO_SHORT = "phrase too short"
    private const val MSG_TOO_LONG = "phrase too long"

    private val random = SecureRandom()

    /**
     * Mã hoá [plaintext] bằng [phrase], trả về JSON của [EncryptedEnvelope].
     * Ném IllegalArgumentException nếu cụm mật khẩu không đạt yêu cầu về độ dài.
     */
    fun seal(plaintext: ByteArray, phrase: CharArray): String {
        require(phrase.size >= MIN_PHRASE_LENGTH) { MSG_TOO_SHORT }
        require(phrase.size <= MAX_PHRASE_LENGTH) { MSG_TOO_LONG }

        val salt = ByteArray(SALT_BYTES).also(random::nextBytes)
        val iv = ByteArray(IV_BYTES).also(random::nextBytes)
        val key = deriveKey(phrase, salt, ITERATIONS)
        try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.ENCRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(AAD)
            val ciphertext = cipher.doFinal(plaintext)
            val envelope = EncryptedEnvelope(
                format = FORMAT_ID,
                kdf = KDF,
                iterations = ITERATIONS,
                salt = encode(salt),
                iv = encode(iv),
                data = encode(ciphertext),
            )
            return AppJson.json.encodeToString(envelope)
        } finally {
            key.fill(0)
        }
    }

    /**
     * Giải mã envelope. Trả về null cho mọi trường hợp thất bại (sai cụm mật khẩu,
     * file bị sửa, tham số không hợp lệ) — không phân biệt lý do để không tạo
     * oracle cho kẻ tấn công.
     */
    fun open(raw: String, phrase: CharArray): ByteArray? {
        val envelope = runCatching {
            AppJson.json.decodeFromString<EncryptedEnvelope>(raw.trim())
        }.getOrNull() ?: return null

        if (envelope.format != FORMAT_ID) return null
        if (envelope.kdf != KDF) return null
        if (envelope.iterations !in MIN_ITERATIONS..MAX_ITERATIONS) return null
        if (phrase.size < MIN_PHRASE_LENGTH || phrase.size > MAX_PHRASE_LENGTH) return null

        val salt = decode(envelope.salt) ?: return null
        val iv = decode(envelope.iv) ?: return null
        val ciphertext = decode(envelope.data) ?: return null
        if (salt.size != SALT_BYTES || iv.size != IV_BYTES) return null
        // Bản mã của plaintext rỗng chỉ gồm tag GCM (16 byte) nên phải so sánh "<".
        if (ciphertext.size < GCM_TAG_BITS / 8) return null

        val key = deriveKey(phrase, salt, envelope.iterations)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(
                Cipher.DECRYPT_MODE,
                SecretKeySpec(key, "AES"),
                GCMParameterSpec(GCM_TAG_BITS, iv),
            )
            cipher.updateAAD(AAD)
            runCatching { cipher.doFinal(ciphertext) }.getOrNull()
        } finally {
            key.fill(0)
        }
    }

    /** Nhận diện nhanh một file có phải envelope mã hoá của VNotes hay không. */
    fun looksEncrypted(raw: String): Boolean {
        val trimmed = raw.trim()
        if (!trimmed.startsWith("{")) return false
        val envelope = runCatching {
            AppJson.json.decodeFromString<EncryptedEnvelope>(trimmed)
        }.getOrNull() ?: return false
        return envelope.format == FORMAT_ID
    }

    /** Xoá cụm mật khẩu khỏi bộ nhớ sau khi dùng (best-effort). */
    fun wipe(chars: CharArray) {
        chars.fill('\u0000')
    }

    private fun deriveKey(phrase: CharArray, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(phrase, salt, iterations, KEY_BITS)
        try {
            return SecretKeyFactory.getInstance(KDF).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }

    private fun encode(bytes: ByteArray): String = Base64.getEncoder().encodeToString(bytes)

    private fun decode(text: String): ByteArray? =
        runCatching { Base64.getDecoder().decode(text) }.getOrNull()
}
