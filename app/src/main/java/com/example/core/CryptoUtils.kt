package com.example.core

import android.util.Base64
import java.nio.ByteBuffer
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.Mac
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

data class EncryptedPayload(
    val ciphertext: String,
    val iv: String,
    val keyFingerprint: String,
)

object CryptoUtils {
    private const val GCM_TAG_BITS = 128
    private const val GCM_IV_BYTES = 12
    private const val BASE32_ALPHABET = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567"
    private val secureRandom = SecureRandom()

    fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    fun shortFingerprint(seed: String): String {
        val hex = sha256Hex(seed).uppercase()
        return hex.take(16).chunked(4).joinToString("-")
    }

    private fun deriveConversationKey(conversationId: String, memberUids: List<String>): ByteArray {
        val canonical = "pulso-e2ee-v1|$conversationId|${memberUids.sorted().joinToString(":")}"
        return MessageDigest.getInstance("SHA-256").digest(canonical.toByteArray(Charsets.UTF_8))
    }

    fun encryptMessage(
        plaintext: String,
        conversationId: String,
        memberUids: List<String>,
    ): EncryptedPayload {
        val keyBytes = deriveConversationKey(conversationId, memberUids)
        val iv = ByteArray(GCM_IV_BYTES).also { secureRandom.nextBytes(it) }
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
        val encrypted = cipher.doFinal(plaintext.toByteArray(Charsets.UTF_8))
        return EncryptedPayload(
            ciphertext = Base64.encodeToString(encrypted, Base64.NO_WRAP),
            iv = Base64.encodeToString(iv, Base64.NO_WRAP),
            keyFingerprint = shortFingerprint(keyBytes.joinToString("") { "%02x".format(it) }),
        )
    }

    fun decryptMessage(
        ciphertextB64: String,
        ivB64: String,
        conversationId: String,
        memberUids: List<String>,
    ): String {
        return try {
            val keyBytes = deriveConversationKey(conversationId, memberUids)
            val iv = Base64.decode(ivB64, Base64.NO_WRAP)
            val encrypted = Base64.decode(ciphertextB64, Base64.NO_WRAP)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, SecretKeySpec(keyBytes, "AES"), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(encrypted), Charsets.UTF_8)
        } catch (_: Exception) {
            "[No descifrable]"
        }
    }

    fun generateReferralCode(uid: String): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val hash = MessageDigest.getInstance("SHA-256").digest(uid.toByteArray(Charsets.UTF_8))
        val suffix = (0 until 6).map { idx -> chars[(hash[idx].toInt() and 0xFF) % chars.length] }.joinToString("")
        return "PULSO-$suffix"
    }

    fun generateRoomCode(): String {
        val chars = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        return (0 until 6).map { chars[secureRandom.nextInt(chars.length)] }.joinToString("")
    }

    // ---- Real RFC 6238 TOTP (HMAC-SHA1 + Base32) ----

    fun generateTotpSecret(byteCount: Int = 20): String {
        val bytes = ByteArray(byteCount).also { secureRandom.nextBytes(it) }
        return encodeBase32(bytes)
    }

    fun computeTotpCode(secretBase32: String, timeMillis: Long = System.currentTimeMillis()): String {
        val key = decodeBase32(secretBase32)
        if (key.isEmpty()) return "000000"
        val counter = timeMillis / 1000L / 30L
        val data = ByteBuffer.allocate(8).putLong(counter).array()
        val mac = Mac.getInstance("HmacSHA1")
        mac.init(SecretKeySpec(key, "HmacSHA1"))
        val hash = mac.doFinal(data)
        val offset = hash[hash.size - 1].toInt() and 0x0F
        val binary = ((hash[offset].toInt() and 0x7F) shl 24) or
            ((hash[offset + 1].toInt() and 0xFF) shl 16) or
            ((hash[offset + 2].toInt() and 0xFF) shl 8) or
            (hash[offset + 3].toInt() and 0xFF)
        val otp = binary % 1_000_000
        return "%06d".format(otp)
    }

    fun verifyTotpCode(secretBase32: String, inputCode: String): Boolean {
        val clean = inputCode.trim()
        if (clean.length != 6 || clean.any { !it.isDigit() }) return false
        val now = System.currentTimeMillis()
        return (-1..1).any { step ->
            computeTotpCode(secretBase32, now + step * 30_000L) == clean
        }
    }

    private fun encodeBase32(data: ByteArray): String {
        val out = StringBuilder()
        var buffer = 0
        var bitsLeft = 0
        for (b in data) {
            buffer = (buffer shl 8) or (b.toInt() and 0xFF)
            bitsLeft += 8
            while (bitsLeft >= 5) {
                val index = (buffer shr (bitsLeft - 5)) and 0x1F
                bitsLeft -= 5
                out.append(BASE32_ALPHABET[index])
            }
        }
        if (bitsLeft > 0) {
            val index = (buffer shl (5 - bitsLeft)) and 0x1F
            out.append(BASE32_ALPHABET[index])
        }
        return out.toString()
    }

    private fun decodeBase32(input: String): ByteArray {
        val clean = input.uppercase().filter { it in BASE32_ALPHABET }
        val result = ArrayList<Byte>()
        var buffer = 0
        var bitsLeft = 0
        for (c in clean) {
            val value = BASE32_ALPHABET.indexOf(c)
            if (value < 0) continue
            buffer = (buffer shl 5) or value
            bitsLeft += 5
            if (bitsLeft >= 8) {
                result.add(((buffer shr (bitsLeft - 8)) and 0xFF).toByte())
                bitsLeft -= 8
            }
        }
        return result.toByteArray()
    }
}
