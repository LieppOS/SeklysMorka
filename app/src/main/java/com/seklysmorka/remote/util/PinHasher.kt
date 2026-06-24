package com.seklysmorka.remote.util

import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

object PinHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16
    private const val DEFAULT_ITERATIONS = 120_000
    private const val FORMAT_PREFIX = "pbkdf2_sha256"

    fun hash(pin: String): String {
        require(pin.isNotBlank()) { "PIN must not be blank" }
        val salt = ByteArray(SALT_BYTES).also { SecureRandom().nextBytes(it) }
        return hash(pin, salt, DEFAULT_ITERATIONS)
    }

    fun hash(pin: String, salt: ByteArray, iterations: Int = DEFAULT_ITERATIONS): String {
        require(pin.isNotBlank()) { "PIN must not be blank" }
        require(salt.isNotEmpty()) { "Salt must not be empty" }
        require(iterations > 0) { "Iterations must be positive" }

        val derived = derive(pin, salt, iterations)
        val encoder = Base64.getEncoder()
        return listOf(
            FORMAT_PREFIX,
            iterations.toString(),
            encoder.encodeToString(salt),
            encoder.encodeToString(derived)
        ).joinToString("\$")
    }

    fun verify(pin: String, storedHash: String): Boolean {
        if (pin.isBlank() || storedHash.isBlank()) return false
        return try {
            val parts = storedHash.split("\$")
            if (parts.size != 4 || parts[0] != FORMAT_PREFIX) return false
            val iterations = parts[1].toInt()
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[2])
            val expected = decoder.decode(parts[3])
            val actual = derive(pin, salt, iterations)
            MessageDigest.isEqual(expected, actual)
        } catch (_: Exception) {
            false
        }
    }

    private fun derive(pin: String, salt: ByteArray, iterations: Int): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, iterations, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
