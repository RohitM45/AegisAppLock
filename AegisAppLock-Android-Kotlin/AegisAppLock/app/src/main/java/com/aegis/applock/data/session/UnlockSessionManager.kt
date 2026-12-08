package com.aegis.applock.data.session

import android.os.SystemClock
import com.aegis.applock.domain.model.RelockPolicy
import java.util.concurrent.ConcurrentHashMap

/**
 * In-memory ephemeral unlock session registry.
 * Uses monotonic elapsedRealtime() so wall-clock time changes cannot bypass relock timeouts.
 * Cleared completely when ACTION_SCREEN_OFF is received.
 */
class UnlockSessionManager {

    private val unlockedAtElapsedMs = ConcurrentHashMap<String, Long>()

    @Volatile
    var lastAuthorizedPackage: String? = null
        private set

    fun markUnlocked(packageName: String) {
        unlockedAtElapsedMs[packageName] = SystemClock.elapsedRealtime()
        lastAuthorizedPackage = packageName
    }

    fun isPackageTemporarilyUnlocked(packageName: String, policy: RelockPolicy): Boolean {
        val unlockedTime = unlockedAtElapsedMs[packageName] ?: return false
        return when (policy) {
            RelockPolicy.IMMEDIATELY -> {
                // Only valid while the user remains inside the exact same foreground session
                lastAuthorizedPackage == packageName
            }
            RelockPolicy.SCREEN_OFF -> true
            RelockPolicy.ONE_MINUTE, RelockPolicy.FIVE_MINUTES -> {
                val elapsed = SystemClock.elapsedRealtime() - unlockedTime
                if (elapsed <= policy.timeoutMillis) {
                    true
                } else {
                    unlockedAtElapsedMs.remove(packageName)
                    false
                }
            }
        }
    }

    /**
     * Invoked when foreground switches to another non-protected or different app
     * so IMMEDIATELY policy relocks upon leaving the app.
     */
    fun onForegroundPackageChanged(foregroundPackage: String) {
        if (lastAuthorizedPackage != null && lastAuthorizedPackage != foregroundPackage) {
            val previous = lastAuthorizedPackage
            lastAuthorizedPackage = null
            if (previous != null) {
                // Keep entry only for timed/screen-off policies; IMMEDIATELY checks lastAuthorizedPackage
            }
        }
    }

    fun clearAllSessions() {
        unlockedAtElapsedMs.clear()
        lastAuthorizedPackage = null
    }
}
