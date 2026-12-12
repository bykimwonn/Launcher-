package com.btsoftware.launcher.system

import android.content.Context
import android.util.Base64
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/** Local PIN gate for the launcher vault; it is not a replacement for Android's device credential. */
object VaultSecurity {
    private const val PREFS = "bt_hidden_vault"
    private const val ITERATIONS = 120_000
    private const val KEY_BITS = 256

    fun hasPin(context: Context): Boolean = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).contains("hash")

    fun setPin(context: Context, pin: String): Boolean {
        if (pin.length !in 4..12 || pin.any { !it.isDigit() }) return false
        val salt = ByteArray(16).also(SecureRandom()::nextBytes)
        val hash = derive(pin, salt)
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
            .putString("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .putString("hash", Base64.encodeToString(hash, Base64.NO_WRAP)).apply()
        return true
    }

    fun verify(context: Context, pin: String): Boolean {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val salt = prefs.getString("salt", null)?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() } ?: return false
        val expected = prefs.getString("hash", null)?.let { runCatching { Base64.decode(it, Base64.NO_WRAP) }.getOrNull() } ?: return false
        return runCatching { MessageDigest.isEqual(expected, derive(pin, salt)) }.getOrDefault(false)
    }

    private fun derive(pin: String, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(pin.toCharArray(), salt, ITERATIONS, KEY_BITS)
        return try { SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded } finally { spec.clearPassword() }
    }
}
