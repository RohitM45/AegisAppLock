package com.aegis.applock.data.security

import android.content.Context
import android.content.SharedPreferences
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

/**
 * Hardware-backed EncryptedSharedPreferences wrapper using Android Keystore AES256-GCM MasterKey.
 * Keys are encrypted with AES256-SIV; values are encrypted with AES256-GCM.
 */
class EncryptedPrefsStore(context: Context) {

    private val masterKey: MasterKey = MasterKey.Builder(context.applicationContext)
        .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
        .build()

    val prefs: SharedPreferences = EncryptedSharedPreferences.create(
        context.applicationContext,
        PREFS_FILE_NAME,
        masterKey,
        EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
        EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
    )

    companion object {
        private const val PREFS_FILE_NAME = "aegis_vault_keystore_prefs"

        const val KEY_PIN_SALT = "pin_salt"
        const val KEY_PIN_HASH = "pin_hash"
        const val KEY_PATTERN_SALT = "pattern_salt"
        const val KEY_PATTERN_HASH = "pattern_hash"
        const val KEY_RECOVERY_QUESTION = "recovery_question"
        const val KEY_RECOVERY_SALT = "recovery_salt"
        const val KEY_RECOVERY_HASH = "recovery_hash"
        const val KEY_LOCKED_PACKAGES = "locked_packages"
        const val KEY_AUTH_METHOD = "auth_method"
        const val KEY_BIOMETRIC_ENABLED = "biometric_enabled"
        const val KEY_RELOCK_POLICY = "relock_policy"
    }
}
