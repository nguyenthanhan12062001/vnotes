package com.an.notes.core.common.crypto

import com.an.notes.core.common.model.AppJson
import com.an.notes.core.common.model.EncryptedEnvelope
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64

class PasswordCryptoTest {

    private val passphrase: CharArray = "mat-khau-rat-manh-2024".toCharArray()
    private val wrongPassphrase: CharArray = "mat-khau-sai-hoan-toan".toCharArray()

    private fun envelopeOf(json: String): EncryptedEnvelope =
        AppJson.json.decodeFromString<EncryptedEnvelope>(json)

    private fun openWith(json: String, phrase: CharArray = passphrase): ByteArray? =
        PasswordCrypto.open(json, phrase)

    @Test
    fun sealThenOpen_returnsOriginalBytes() {
        val plaintext = "Ghi chú tiếng Việt: nội dung bí mật".toByteArray(Charsets.UTF_8)
        val sealed = PasswordCrypto.seal(plaintext, passphrase)
        assertArrayEquals(plaintext, openWith(sealed))
    }

    @Test
    fun sealThenOpen_handlesEmptyPlaintext() {
        val sealed = PasswordCrypto.seal(ByteArray(0), passphrase)
        assertArrayEquals(ByteArray(0), openWith(sealed))
    }

    @Test
    fun open_withWrongPassphrase_returnsNull() {
        val sealed = PasswordCrypto.seal("secret".toByteArray(), passphrase)
        assertNull(openWith(sealed, wrongPassphrase))
    }

    @Test
    fun open_withTamperedCiphertext_returnsNull() {
        val sealed = PasswordCrypto.seal("secret".toByteArray(), passphrase)
        val envelope = envelopeOf(sealed)
        val original = Base64.getDecoder().decode(envelope.data)
        val tampered = original.copyOf()
        tampered[0] = (tampered[0].toInt() xor 0xFF).toByte()
        val forged = envelope.copy(data = Base64.getEncoder().encodeToString(tampered))
        assertNull(openWith(AppJson.json.encodeToString(forged)))
    }

    @Test
    fun open_withTamperedIv_returnsNull() {
        val sealed = PasswordCrypto.seal("secret".toByteArray(), passphrase)
        val envelope = envelopeOf(sealed)
        val iv = Base64.getDecoder().decode(envelope.iv)
        iv[0] = (iv[0].toInt() xor 0x01).toByte()
        val forged = envelope.copy(iv = Base64.getEncoder().encodeToString(iv))
        assertNull(openWith(AppJson.json.encodeToString(forged)))
    }

    @Test
    fun open_rejectsOutOfRangeIterations() {
        val sealed = PasswordCrypto.seal("secret".toByteArray(), passphrase)
        val envelope = envelopeOf(sealed)
        assertNull(openWith(AppJson.json.encodeToString(envelope.copy(iterations = 5))))
        assertNull(openWith(AppJson.json.encodeToString(envelope.copy(iterations = 100_000_000))))
    }

    @Test
    fun open_rejectsUnknownFormatOrKdf() {
        val sealed = PasswordCrypto.seal("secret".toByteArray(), passphrase)
        val envelope = envelopeOf(sealed)
        assertNull(openWith(AppJson.json.encodeToString(envelope.copy(format = "other"))))
        assertNull(openWith(AppJson.json.encodeToString(envelope.copy(kdf = "PBKDF2WithHmacSHA1"))))
    }

    @Test
    fun open_rejectsGarbageInput() {
        assertNull(openWith("not json at all"))
        assertNull(openWith("{}"))
        assertNull(openWith(""))
    }

    @Test
    fun seal_usesRandomSaltAndIv_perCall() {
        val first = envelopeOf(PasswordCrypto.seal("a".toByteArray(), passphrase))
        val second = envelopeOf(PasswordCrypto.seal("a".toByteArray(), passphrase))
        assertNotEquals(first.salt, second.salt)
        assertNotEquals(first.iv, second.iv)
        assertNotEquals(first.data, second.data)
    }

    @Test
    fun seal_rejectsShortPassphrase() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordCrypto.seal("a".toByteArray(), "short".toCharArray())
        }
    }

    @Test
    fun envelope_carriesFormatAndKdfMetadata() {
        val envelope = envelopeOf(PasswordCrypto.seal("a".toByteArray(), passphrase))
        assertEquals(PasswordCrypto.FORMAT_ID, envelope.format)
        assertEquals(PasswordCrypto.KDF, envelope.kdf)
        assertEquals(PasswordCrypto.ITERATIONS, envelope.iterations)
        assertEquals(16, Base64.getDecoder().decode(envelope.salt).size)
        assertEquals(12, Base64.getDecoder().decode(envelope.iv).size)
    }

    @Test
    fun looksEncrypted_distinguishesEnvelopeFromPlainJson() {
        assertTrue(PasswordCrypto.looksEncrypted(PasswordCrypto.seal("a".toByteArray(), passphrase)))
        assertFalse(PasswordCrypto.looksEncrypted("{\"app\":\"com.an.notes\",\"notes\":[]}"))
        assertFalse(PasswordCrypto.looksEncrypted("not json"))
        assertFalse(PasswordCrypto.looksEncrypted(""))
    }
}
