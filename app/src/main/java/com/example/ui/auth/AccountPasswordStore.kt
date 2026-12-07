package com.example.ui.auth

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * Local per-email password confirmation store (no email verification OTP needed)
 * paired with Google Sign-In account selection on the device.
 */
object AccountPasswordStore {
    private const val PREFS_NAME = "orvion_quick_auth"
    private const val KEY_KNOWN_EMAILS = "known_google_emails"
    private const val KEY_PREFIX_PW = "pw_v1_"
    private const val PBKDF2_ITERATIONS = 100_000
    private const val KEY_LENGTH_BITS = 256

    private val random = SecureRandom()

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private fun emailDigest(email: String): String {
        val clean = email.trim().lowercase()
        val digest = MessageDigest.getInstance("SHA-256").digest(clean.toByteArray(Charsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }.take(32)
    }

    fun recordSignedInEmail(context: Context, email: String) {
        val clean = email.trim().lowercase()
        if (!clean.contains("@")) return
        val existing = getKnownEmails(context).toMutableList()
        existing.removeAll { it.equals(clean, ignoreCase = true) }
        existing.add(0, clean)
        prefs(context).edit()
            .putString(KEY_KNOWN_EMAILS, existing.take(10).joinToString("\n"))
            .apply()
    }

    fun getKnownEmails(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_KNOWN_EMAILS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.lineSequence()
            .map { it.trim().lowercase() }
            .filter { it.contains("@") }
            .distinct()
            .toList()
    }

    fun hasPasswordForEmail(context: Context, email: String): Boolean {
        val clean = email.trim().lowercase()
        if (!clean.contains("@")) return false
        return !prefs(context).getString("$KEY_PREFIX_PW${emailDigest(clean)}", null).isNullOrBlank()
    }

    fun setPasswordForEmail(context: Context, email: String, password: String) {
        val clean = email.trim().lowercase()
        require(clean.contains("@")) { "Sign in with Google first" }
        require(password.length >= 4) { "Password must be at least 4 characters" }
        val salt = ByteArray(16).also { random.nextBytes(it) }
        val hash = deriveKey(password, salt)
        val encoded = "${Base64.encodeToString(salt, Base64.NO_WRAP)}:${Base64.encodeToString(hash, Base64.NO_WRAP)}"
        prefs(context).edit()
            .putString("$KEY_PREFIX_PW${emailDigest(clean)}", encoded)
            .apply()
    }

    fun verifyPasswordForEmail(context: Context, email: String, password: String): Boolean {
        val clean = email.trim().lowercase()
        if (!clean.contains("@") || password.isEmpty()) return false
        val stored = prefs(context).getString("$KEY_PREFIX_PW${emailDigest(clean)}", null) ?: return false
        val parts = stored.split(":")
        if (parts.size != 2) return false
        return try {
            val salt = Base64.decode(parts[0], Base64.NO_WRAP)
            val expectedHash = Base64.decode(parts[1], Base64.NO_WRAP)
            val actualHash = deriveKey(password, salt)
            MessageDigest.isEqual(actualHash, expectedHash)
        } catch (_: Exception) {
            false
        }
    }

    fun clearPasswordForEmail(context: Context, email: String) {
        val clean = email.trim().lowercase()
        if (!clean.contains("@")) return
        prefs(context).edit()
            .remove("$KEY_PREFIX_PW${emailDigest(clean)}")
            .apply()
    }

    private fun deriveKey(password: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, KEY_LENGTH_BITS)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }
}
