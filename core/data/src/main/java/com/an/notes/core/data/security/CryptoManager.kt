package com.an.notes.core.data.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Mã hoá nội dung ghi chú bằng AES-256-GCM, khoá nằm trong Android Keystore
 * (không thể export ra khỏi thiết bị).
 *
 * Định dạng ciphertext: `v1:<base64(iv)>:<base64(ciphertext||tag)>`
 * IV luôn sinh ngẫu nhiên cho mỗi lần mã hoá (setRandomizedEncryptionRequired).
 */
open class CryptoManager {

    private val keyStore: KeyStore by lazy {
        KeyStore.getInstance(KEYSTORE).apply { load(null) }
    }

    private fun secretKey(): SecretKey {
        (keyStore.getEntry(KEY_ALIAS, null) as? KeyStore.SecretKeyEntry)?.let { return it.secretKey }

        val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE)
        generator.init(
            KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .setRandomizedEncryptionRequired(true)
                .setUserAuthenticationRequired(false)
                .build()
        )
        return generator.generateKey()
    }

    open fun encrypt(plain: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain.toByteArray(Charsets.UTF_8))
        return buildString {
            append(VERSION)
            append(SEPARATOR)
            append(Base64.encodeToString(iv, Base64.NO_WRAP))
            append(SEPARATOR)
            append(Base64.encodeToString(cipherText, Base64.NO_WRAP))
        }
    }

    /** Trả về null nếu payload hỏng / bị sửa / không giải mã được. */
    open fun decrypt(payload: String): String? = runCatching {
        val parts = payload.split(SEPARATOR)
        require(parts.size == 3 && parts[0] == VERSION) { "bad payload" }
        val iv = Base64.decode(parts[1], Base64.NO_WRAP)
        require(iv.size == GCM_IV_BYTES) { "bad iv" }
        val cipherText = Base64.decode(parts[2], Base64.NO_WRAP)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        String(cipher.doFinal(cipherText), Charsets.UTF_8)
    }.getOrNull()

    /** Mã hoá dữ liệu nhị phân (tệp đính kèm) với định dạng: [magic 4B][iv 12B][ciphertext+tag]. */
    open fun encryptBytes(plain: ByteArray): ByteArray {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey())
        val iv = cipher.iv
        val cipherText = cipher.doFinal(plain)
        val out = ByteArray(BINARY_MAGIC.size + iv.size + cipherText.size)
        System.arraycopy(BINARY_MAGIC, 0, out, 0, BINARY_MAGIC.size)
        System.arraycopy(iv, 0, out, BINARY_MAGIC.size, iv.size)
        System.arraycopy(cipherText, 0, out, BINARY_MAGIC.size + iv.size, cipherText.size)
        return out
    }

    /** Kiểm tra nhanh tệp đã được mã hoá bằng [encryptBytes] hay chưa. */
    open fun isEncryptedBytes(data: ByteArray): Boolean =
        data.size >= BINARY_MAGIC.size + GCM_IV_BYTES + GCM_TAG_BITS / 8 &&
            BINARY_MAGIC.indices.all { data[it] == BINARY_MAGIC[it] }

    /** Giải mã dữ liệu nhị phân do [encryptBytes] tạo ra; trả về null nếu lỗi hoặc bị chỉnh sửa. */
    open fun decryptBytes(payload: ByteArray): ByteArray? = runCatching {
        if (!isEncryptedBytes(payload)) return@runCatching null
        val iv = payload.copyOfRange(BINARY_MAGIC.size, BINARY_MAGIC.size + GCM_IV_BYTES)
        val cipherText = payload.copyOfRange(BINARY_MAGIC.size + GCM_IV_BYTES, payload.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, secretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
        cipher.doFinal(cipherText)
    }.getOrNull()

    companion object {
        private const val KEYSTORE = "AndroidKeyStore"
        private const val KEY_ALIAS = "vnotes.master.v1"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_IV_BYTES = 12
        private const val GCM_TAG_BITS = 128
        private const val VERSION = "v1"
        private const val SEPARATOR = ":"
        private val BINARY_MAGIC = byteArrayOf('V'.code.toByte(), 'N'.code.toByte(), 'E'.code.toByte(), 1)
    }
}
