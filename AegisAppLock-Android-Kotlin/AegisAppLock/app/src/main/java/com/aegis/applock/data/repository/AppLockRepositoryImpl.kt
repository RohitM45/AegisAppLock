package com.aegis.applock.data.repository

import com.aegis.applock.data.security.CryptoHasher
import com.aegis.applock.data.security.EncryptedPrefsStore
import com.aegis.applock.domain.model.AuthMethod
import com.aegis.applock.domain.model.RelockPolicy
import com.aegis.applock.domain.repository.AppLockRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class AppLockRepositoryImpl(
    private val store: EncryptedPrefsStore
) : AppLockRepository {

    private val prefs = store.prefs

    private val _lockedPackagesFlow = MutableStateFlow(readLockedPackages())
    override val lockedPackagesFlow: Flow<Set<String>> = _lockedPackagesFlow.asStateFlow()

    private val _authMethodFlow = MutableStateFlow(readAuthMethod())
    override val authMethodFlow: Flow<AuthMethod> = _authMethodFlow.asStateFlow()

    private val _biometricEnabledFlow = MutableStateFlow(readBiometricEnabled())
    override val biometricEnabledFlow: Flow<Boolean> = _biometricEnabledFlow.asStateFlow()

    private val _relockPolicyFlow = MutableStateFlow(readRelockPolicy())
    override val relockPolicyFlow: Flow<RelockPolicy> = _relockPolicyFlow.asStateFlow()

    private val _isCredentialConfiguredFlow = MutableStateFlow(isCredentialConfigured())
    override val isCredentialConfiguredFlow: Flow<Boolean> = _isCredentialConfiguredFlow.asStateFlow()

    override fun getLockedPackages(): Set<String> = _lockedPackagesFlow.value

    override suspend fun setPackageLocked(packageName: String, locked: Boolean) {
        withContext(Dispatchers.IO) {
            val updated = _lockedPackagesFlow.value.toMutableSet()
            if (locked) updated.add(packageName) else updated.remove(packageName)
            prefs.edit().putStringSet(EncryptedPrefsStore.KEY_LOCKED_PACKAGES, updated).apply()
            _lockedPackagesFlow.value = updated.toSet()
        }
    }

    override fun getAuthMethod(): AuthMethod = _authMethodFlow.value

    override suspend fun setAuthMethod(method: AuthMethod) {
        withContext(Dispatchers.IO) {
            prefs.edit().putString(EncryptedPrefsStore.KEY_AUTH_METHOD, method.name).apply()
            _authMethodFlow.value = method
        }
    }

    override fun isBiometricEnabled(): Boolean = _biometricEnabledFlow.value

    override suspend fun setBiometricEnabled(enabled: Boolean) {
        withContext(Dispatchers.IO) {
            prefs.edit().putBoolean(EncryptedPrefsStore.KEY_BIOMETRIC_ENABLED, enabled).apply()
            _biometricEnabledFlow.value = enabled
        }
    }

    override fun getRelockPolicy(): RelockPolicy = _relockPolicyFlow.value

    override suspend fun setRelockPolicy(policy: RelockPolicy) {
        withContext(Dispatchers.IO) {
            prefs.edit().putString(EncryptedPrefsStore.KEY_RELOCK_POLICY, policy.name).apply()
            _relockPolicyFlow.value = policy
        }
    }

    override fun isCredentialConfigured(): Boolean {
        val hasPin = prefs.contains(EncryptedPrefsStore.KEY_PIN_HASH)
        val hasPattern = prefs.contains(EncryptedPrefsStore.KEY_PATTERN_HASH)
        return hasPin || hasPattern
    }

    override suspend fun savePin(pinChars: CharArray) {
        withContext(Dispatchers.IO) {
            val hashed = CryptoHasher.hashSecret(pinChars)
            prefs.edit()
                .putString(EncryptedPrefsStore.KEY_PIN_SALT, hashed.saltBase64)
                .putString(EncryptedPrefsStore.KEY_PIN_HASH, hashed.hashBase64)
                .apply()
            _isCredentialConfiguredFlow.value = isCredentialConfigured()
        }
    }

    override fun verifyPin(pinChars: CharArray): Boolean {
        val salt = prefs.getString(EncryptedPrefsStore.KEY_PIN_SALT, null) ?: return false
        val hash = prefs.getString(EncryptedPrefsStore.KEY_PIN_HASH, null) ?: return false
        return CryptoHasher.verifySecret(pinChars, salt, hash)
    }

    override suspend fun savePattern(nodes: List<Int>) {
        withContext(Dispatchers.IO) {
            val encoded = nodes.joinToString(separator = "-").toCharArray()
            val hashed = CryptoHasher.hashSecret(encoded)
            prefs.edit()
                .putString(EncryptedPrefsStore.KEY_PATTERN_SALT, hashed.saltBase64)
                .putString(EncryptedPrefsStore.KEY_PATTERN_HASH, hashed.hashBase64)
                .apply()
            _isCredentialConfiguredFlow.value = isCredentialConfigured()
        }
    }

    override fun verifyPattern(nodes: List<Int>): Boolean {
        val salt = prefs.getString(EncryptedPrefsStore.KEY_PATTERN_SALT, null) ?: return false
        val hash = prefs.getString(EncryptedPrefsStore.KEY_PATTERN_HASH, null) ?: return false
        val candidate = nodes.joinToString(separator = "-").toCharArray()
        return CryptoHasher.verifySecret(candidate, salt, hash)
    }

    override suspend fun saveSecurityRecovery(questionPrompt: String, answerChars: CharArray) {
        withContext(Dispatchers.IO) {
            val normalized = answerChars.concatToString().trim().lowercase().toCharArray()
            answerChars.fill('\u0000')
            val hashed = CryptoHasher.hashSecret(normalized)
            prefs.edit()
                .putString(EncryptedPrefsStore.KEY_RECOVERY_QUESTION, questionPrompt)
                .putString(EncryptedPrefsStore.KEY_RECOVERY_SALT, hashed.saltBase64)
                .putString(EncryptedPrefsStore.KEY_RECOVERY_HASH, hashed.hashBase64)
                .apply()
        }
    }

    override fun getSecurityQuestionPrompt(): String? {
        return prefs.getString(EncryptedPrefsStore.KEY_RECOVERY_QUESTION, null)
    }

    override fun verifySecurityAnswer(answerChars: CharArray): Boolean {
        val salt = prefs.getString(EncryptedPrefsStore.KEY_RECOVERY_SALT, null) ?: return false
        val hash = prefs.getString(EncryptedPrefsStore.KEY_RECOVERY_HASH, null) ?: return false
        val normalized = answerChars.concatToString().trim().lowercase().toCharArray()
        answerChars.fill('\u0000')
        return CryptoHasher.verifySecret(normalized, salt, hash)
    }

    private fun readLockedPackages(): Set<String> {
        return prefs.getStringSet(EncryptedPrefsStore.KEY_LOCKED_PACKAGES, emptySet())?.toSet() ?: emptySet()
    }

    private fun readAuthMethod(): AuthMethod {
        val raw = prefs.getString(EncryptedPrefsStore.KEY_AUTH_METHOD, AuthMethod.PIN.name)
        return runCatching { AuthMethod.valueOf(raw ?: AuthMethod.PIN.name) }.getOrDefault(AuthMethod.PIN)
    }

    private fun readBiometricEnabled(): Boolean {
        return prefs.getBoolean(EncryptedPrefsStore.KEY_BIOMETRIC_ENABLED, true)
    }

    private fun readRelockPolicy(): RelockPolicy {
        val raw = prefs.getString(EncryptedPrefsStore.KEY_RELOCK_POLICY, RelockPolicy.IMMEDIATELY.name)
        return runCatching { RelockPolicy.valueOf(raw ?: RelockPolicy.IMMEDIATELY.name) }.getOrDefault(RelockPolicy.IMMEDIATELY)
    }
}
