package com.aegis.applock.domain.model

/**
 * Represents a user-facing installed application eligible for locking.
 * Notice: No usage statistics or launch timestamps are ever stored.
 */
data class InstalledApp(
    val packageName: String,
    val label: String,
    val isLocked: Boolean,
    val category: AppCategory
)

enum class AppCategory(val displayName: String) {
    COMMUNICATION("Communication"),
    FINANCE("Finance"),
    MEDIA("Media & Photos"),
    PRODUCTIVITY("Productivity"),
    OTHER("Utilities & Apps")
}

enum class AuthMethod {
    PIN,
    PATTERN
}

enum class RelockPolicy(
    val label: String,
    val timeoutMillis: Long
) {
    IMMEDIATELY("Immediately", 0L),
    ONE_MINUTE("After 1 minute", 60_000L),
    FIVE_MINUTES("After 5 minutes", 300_000L),
    SCREEN_OFF("Until screen turns off", Long.MAX_VALUE)
}

data class PermissionState(
    val usageStatsGranted: Boolean = false,
    val overlayGranted: Boolean = false,
    val accessibilityGranted: Boolean = false,
    val batteryOptimizationIgnored: Boolean = false
) {
    val allCoreGranted: Boolean
        get() = usageStatsGranted && overlayGranted && accessibilityGranted && batteryOptimizationIgnored
}

data class SecurityQuestion(
    val questionId: Int,
    val prompt: String
)
