package com.aegis.applock.domain.usecase

import com.aegis.applock.data.session.UnlockSessionManager
import com.aegis.applock.domain.model.InstalledApp
import com.aegis.applock.domain.repository.AppLockRepository
import com.aegis.applock.domain.repository.InstalledAppsRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine

class ObserveInstalledAppsUseCase(
    private val installedAppsRepository: InstalledAppsRepository,
    private val appLockRepository: AppLockRepository
) {
    suspend fun loadMergedApps(): List<InstalledApp> {
        val apps = installedAppsRepository.loadLaunchableUserApps()
        val locked = appLockRepository.getLockedPackages()
        return apps.map { app -> app.copy(isLocked = app.packageName in locked) }
    }

    fun observeLockState(apps: List<InstalledApp>): Flow<List<InstalledApp>> {
        return combine(appLockRepository.lockedPackagesFlow) { lockedArray ->
            val locked = lockedArray.first()
            apps.map { it.copy(isLocked = it.packageName in locked) }
        }
    }
}

class ShouldInterceptPackageUseCase(
    private val appLockRepository: AppLockRepository,
    private val sessionManager: UnlockSessionManager
) {
    operator fun invoke(packageName: String): Boolean {
        if (!appLockRepository.isCredentialConfigured()) return false
        val lockedPackages = appLockRepository.getLockedPackages()
        if (packageName !in lockedPackages) return false
        val policy = appLockRepository.getRelockPolicy()
        return !sessionManager.isPackageTemporarilyUnlocked(packageName, policy)
    }
}

class VerifyCredentialUseCase(
    private val appLockRepository: AppLockRepository,
    private val sessionManager: UnlockSessionManager
) {
    fun verifyPinAndUnlock(pinChars: CharArray, targetPackage: String?): Boolean {
        val matched = appLockRepository.verifyPin(pinChars)
        if (matched && targetPackage != null) {
            sessionManager.markUnlocked(targetPackage)
        }
        return matched
    }

    fun verifyPatternAndUnlock(nodes: List<Int>, targetPackage: String?): Boolean {
        val matched = appLockRepository.verifyPattern(nodes)
        if (matched && targetPackage != null) {
            sessionManager.markUnlocked(targetPackage)
        }
        return matched
    }
}
