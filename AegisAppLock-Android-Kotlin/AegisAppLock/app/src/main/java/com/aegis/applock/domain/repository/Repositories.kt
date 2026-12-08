package com.aegis.applock.domain.repository

import com.aegis.applock.domain.model.AuthMethod
import com.aegis.applock.domain.model.InstalledApp
import com.aegis.applock.domain.model.RelockPolicy
import kotlinx.coroutines.flow.Flow

interface AppLockRepository {
    val lockedPackagesFlow: Flow<Set<String>>
    val authMethodFlow: Flow<AuthMethod>
    val biometricEnabledFlow: Flow<Boolean>
    val relockPolicyFlow: Flow<RelockPolicy>
    val isCredentialConfiguredFlow: Flow<Boolean>

    fun getLockedPackages(): Set<String>
    suspend fun setPackageLocked(packageName: String, locked: Boolean)

    fun getAuthMethod(): AuthMethod
    suspend fun setAuthMethod(method: AuthMethod)

    fun isBiometricEnabled(): Boolean
    suspend fun setBiometricEnabled(enabled: Boolean)

    fun getRelockPolicy(): RelockPolicy
    suspend fun setRelockPolicy(policy: RelockPolicy)

    fun isCredentialConfigured(): Boolean
    suspend fun savePin(pinChars: CharArray)
    fun verifyPin(pinChars: CharArray): Boolean

    suspend fun savePattern(nodes: List<Int>)
    fun verifyPattern(nodes: List<Int>): Boolean

    suspend fun saveSecurityRecovery(questionPrompt: String, answerChars: CharArray)
    fun getSecurityQuestionPrompt(): String?
    fun verifySecurityAnswer(answerChars: CharArray): Boolean
}

interface InstalledAppsRepository {
    suspend fun loadLaunchableUserApps(): List<InstalledApp>
}
