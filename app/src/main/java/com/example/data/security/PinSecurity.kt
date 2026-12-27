package com.example.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom

object PinSecurity {
    private const val SALT_BYTES = 16
    private const val ITERATIONS = 10_000

    fun generateSalt(): String {
        val bytes = ByteArray(SALT_BYTES)
        SecureRandom().nextBytes(bytes)
        return Base64.encodeToString(bytes, Base64.NO_WRAP)
    }

    fun hashPin(pin: String, saltBase64: String): String {
        val salt = Base64.decode(saltBase64, Base64.NO_WRAP)
        val digest = MessageDigest.getInstance("SHA-256")
        var current = salt + pin.toByteArray(Charsets.UTF_8)
        repeat(ITERATIONS) {
            digest.reset()
            digest.update(current)
            current = digest.digest(salt)
        }
        return Base64.encodeToString(current, Base64.NO_WRAP)
    }

    fun verifyPin(candidatePin: String, saltBase64: String?, expectedHashBase64: String?): Boolean {
        if (saltBase64.isNullOrBlank() || expectedHashBase64.isNullOrBlank()) return false
        return try {
            val actual = Base64.decode(hashPin(candidatePin, saltBase64), Base64.NO_WRAP)
            val expected = Base64.decode(expectedHashBase64, Base64.NO_WRAP)
            MessageDigest.isEqual(actual, expected)
        } catch (_: Exception) {
            false
        }
    }
}
