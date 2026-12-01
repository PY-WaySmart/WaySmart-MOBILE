package com.example.waysmart_mobile

import android.content.Context
import android.util.Base64
import org.json.JSONObject
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

internal object LocalDevelopmentAccounts {

    enum class RegistrationResult {
        CREATED,
        EMAIL_ALREADY_EXISTS,
        IDENTIFICATION_ALREADY_EXISTS,
        STORAGE_ERROR
    }

    data class UserDetails(
        val fullName: String,
        val phone: String
    )

    private const val PREFERENCES_FILE = "waysmart_local_development_accounts"
    private const val ACCOUNTS_KEY = "accounts"
    private const val ITERATIONS = 120_000
    private const val KEY_LENGTH_BITS = 256
    private const val SALT_LENGTH_BYTES = 16

    @Synchronized
    @Throws(GeneralSecurityException::class)
    fun register(
        context: Context,
        fullName: String,
        email: String,
        phone: String,
        identification: String,
        password: String
    ): RegistrationResult {
        val preferences = context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
        val accounts = JSONObject(preferences.getString(ACCOUNTS_KEY, "{}") ?: "{}")
        val normalizedEmail = email.trim().lowercase()
        val normalizedIdentification = identification.trim().lowercase()

        if (accounts.has(normalizedEmail)) {
            return RegistrationResult.EMAIL_ALREADY_EXISTS
        }

        val hasDuplicateIdentification = accounts.keys().asSequence().any { key ->
            accounts.optJSONObject(key)?.optString("identification")
                ?.equals(normalizedIdentification, ignoreCase = true) == true
        }
        if (hasDuplicateIdentification) {
            return RegistrationResult.IDENTIFICATION_ALREADY_EXISTS
        }

        val salt = ByteArray(SALT_LENGTH_BYTES).also(SecureRandom()::nextBytes)
        val passwordHash = derivePasswordHash(password, salt)
        val account = JSONObject()
            .put("full_name", fullName.trim())
            .put("phone", phone.trim())
            .put("identification", normalizedIdentification)
            .put("salt", Base64.encodeToString(salt, Base64.NO_WRAP))
            .put("password_hash", Base64.encodeToString(passwordHash, Base64.NO_WRAP))

        accounts.put(normalizedEmail, account)
        return if (preferences.edit().putString(ACCOUNTS_KEY, accounts.toString()).commit()) {
            RegistrationResult.CREATED
        } else {
            RegistrationResult.STORAGE_ERROR
        }
    }

    fun getUserDetails(context: Context, email: String): UserDetails? {
        val preferences = context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
        val accounts = JSONObject(preferences.getString(ACCOUNTS_KEY, "{}") ?: "{}")
        val account = accounts.optJSONObject(email.trim().lowercase()) ?: return null
        return UserDetails(
            fullName = account.optString("full_name"),
            phone = account.optString("phone")
        )
    }

    @Synchronized
    fun updateProfile(context: Context, email: String, fullName: String, phone: String): Boolean {
        val preferences = context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
        val accounts = JSONObject(preferences.getString(ACCOUNTS_KEY, "{}") ?: "{}")
        val account = accounts.optJSONObject(email.trim().lowercase()) ?: return false
        account.put("full_name", fullName.trim())
        account.put("phone", phone.trim())
        return preferences.edit().putString(ACCOUNTS_KEY, accounts.toString()).commit()
    }

    @Synchronized
    @Throws(GeneralSecurityException::class)
    fun authenticate(context: Context, email: String, password: String): Boolean {
        val preferences = context.getSharedPreferences(PREFERENCES_FILE, Context.MODE_PRIVATE)
        val accounts = JSONObject(preferences.getString(ACCOUNTS_KEY, "{}") ?: "{}")
        val account = accounts.optJSONObject(email.trim().lowercase()) ?: return false
        val salt = Base64.decode(account.getString("salt"), Base64.NO_WRAP)
        val expectedHash = Base64.decode(account.getString("password_hash"), Base64.NO_WRAP)
        val actualHash = derivePasswordHash(password, salt)
        return MessageDigest.isEqual(expectedHash, actualHash)
    }

    @Throws(GeneralSecurityException::class)
    private fun derivePasswordHash(password: String, salt: ByteArray): ByteArray {
        val keySpec = PBEKeySpec(password.toCharArray(), salt, ITERATIONS, KEY_LENGTH_BITS)
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                .generateSecret(keySpec)
                .encoded
        } finally {
            keySpec.clearPassword()
        }
    }
}
