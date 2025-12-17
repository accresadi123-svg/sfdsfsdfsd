package com.whutsapp

import android.util.Base64
import org.json.JSONObject
import java.nio.charset.StandardCharsets
import javax.crypto.Cipher
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.SecretKeySpec

object CryptoHelper {
    // MUST match the Python key exactly!
    private const val SECRET_KEY_STR = "12345678901234567890123456789012"
    private const val AES_MODE = "AES/GCM/NoPadding"
    private const val TAG_LENGTH_BIT = 128
    private const val IV_LENGTH_BYTE = 12

    fun encrypt(json: JSONObject): String {
        return try {
            val keySpec = SecretKeySpec(SECRET_KEY_STR.toByteArray(StandardCharsets.UTF_8), "AES")
            val cipher = Cipher.getInstance(AES_MODE)

            // Generate Random IV (Nonce)
            val iv = ByteArray(IV_LENGTH_BYTE)
            java.security.SecureRandom().nextBytes(iv)

            val spec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
            cipher.init(Cipher.ENCRYPT_MODE, keySpec, spec)

            val ciphertext = cipher.doFinal(json.toString().toByteArray(StandardCharsets.UTF_8))

            // Combine IV + Ciphertext and Base64 encode
            val combined = ByteArray(iv.size + ciphertext.size)
            System.arraycopy(iv, 0, combined, 0, iv.size)
            System.arraycopy(ciphertext, 0, combined, iv.size, ciphertext.size)

            Base64.encodeToString(combined, Base64.NO_WRAP)
        } catch (e: Exception) {
            e.printStackTrace()
            ""
        }
    }

    // --- NEW DECRYPT METHOD ---
    fun decrypt(encryptedBase64: String): String {
        return try {
            // 1. Decode Base64 to raw bytes
            val combined = Base64.decode(encryptedBase64, Base64.NO_WRAP)

            // 2. Separate IV and Ciphertext
            // The first 12 bytes are the IV
            if (combined.size < IV_LENGTH_BYTE) return "{}"

            val iv = ByteArray(IV_LENGTH_BYTE)
            val ciphertext = ByteArray(combined.size - IV_LENGTH_BYTE)

            System.arraycopy(combined, 0, iv, 0, IV_LENGTH_BYTE)
            System.arraycopy(combined, IV_LENGTH_BYTE, ciphertext, 0, ciphertext.size)

            // 3. Initialize Decryption
            val keySpec = SecretKeySpec(SECRET_KEY_STR.toByteArray(StandardCharsets.UTF_8), "AES")
            val spec = GCMParameterSpec(TAG_LENGTH_BIT, iv)
            val cipher = Cipher.getInstance(AES_MODE)
            cipher.init(Cipher.DECRYPT_MODE, keySpec, spec)

            // 4. Decrypt
            val plainBytes = cipher.doFinal(ciphertext)

            // 5. Return as String
            String(plainBytes, StandardCharsets.UTF_8)
        } catch (e: Exception) {
            e.printStackTrace()
            "{}" // Return empty JSON on failure so the app doesn't crash
        }
    }
}