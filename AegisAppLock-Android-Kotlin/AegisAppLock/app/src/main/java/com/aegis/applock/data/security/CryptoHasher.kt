package com.aegis.applock.data.security

import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Cryptographic credential hasher using PBKDF2WithHmacSHA256 and per-credential random salt.
 * Never persists plain-text PINs, patterns, or security answers.
 * Explicitly zeroes sensitive CharArray/ByteArray buffers after derivation.
 */
object CryptoHasher {
    private const val ALGORITHM = "PBKDF2WithHmacSHA256"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_BYTES = 16

    private val secureRandom = SecureRandom()

    data class HashedSecret(
        val saltBase64: String,
        val hashBase64: String
    )

    fun hashSecret(secretChars: CharArray): HashedSecret {
        val salt = ByteArray(SALT_BYTES)
        secureRandom.nextBytes(salt)
        val derived = deriveKey(secretChars, salt)
        return try {
            HashedSecret(
                saltBase64 = Base64.encodeToString(salt, Base64.NO_WRAP),
                hashBase64 = Base64.encodeToString(derived, Base64.NO_WRAP)
            )
        } finally {
            derived.fill(0)
            salt.fill(0)
            secretChars.fill('\u0000')
        }
    }

    fun verifySecret(candidateChars: CharArray, storedSaltBase64: String, storedHashBase64: String): Boolean {
        val salt = Base64.decode(storedSaltBase64, Base64.NO_WRAP)
        val expectedHash = Base64.decode(storedHashBase64, Base64.NO_WRAP)
        val candidateHash = deriveKey(candidateChars, salt)
        return try {
            // Constant-time comparison prevents timing side-channel leaks
            MessageDigest.isEqual(candidateHash, expectedHash)
        } finally {
            candidateHash.fill(0)
            expectedHash.fill(0)
            salt.fill(0)
            candidateChars.fill('\u0000')
        }
    }

    private fun deriveKey(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance(ALGORITHM).generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
        }
    }
}
