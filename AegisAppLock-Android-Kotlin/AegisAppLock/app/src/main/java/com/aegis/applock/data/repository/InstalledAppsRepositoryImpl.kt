package com.aegis.applock.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.os.Build
import com.aegis.applock.domain.model.AppCategory
import com.aegis.applock.domain.model.InstalledApp
import com.aegis.applock.domain.repository.InstalledAppsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Fetches installed launchable applications on Dispatchers.IO.
 * Excludes App Lock itself, active input methods, SystemUI, launchers, and critical OS components.
 */
class InstalledAppsRepositoryImpl(
    private val context: Context
) : InstalledAppsRepository {

    private val criticalSystemExclusions = setOf(
        context.packageName,
        "com.android.systemui",
        "com.android.phone",
        "com.android.dialer",
        "com.google.android.dialer",
        "com.android.emergency",
        "com.android.settings.intelligence"
    )

    override suspend fun loadLaunchableUserApps(): List<InstalledApp> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val mainIntent = Intent(Intent.ACTION_MAIN, null).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }

        val resolvedApps: List<ResolveInfo> = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(mainIntent, PackageManager.MATCH_ALL)
        }

        val defaultLauncherPackage = resolveDefaultLauncherPackage(pm)

        resolvedApps
            .asSequence()
            .mapNotNull { info ->
                val activityInfo = info.activityInfo ?: return@mapNotNull null
                val appInfo = activityInfo.applicationInfo ?: return@mapNotNull null
                val pkg = appInfo.packageName

                if (pkg in criticalSystemExclusions || pkg == defaultLauncherPackage) {
                    return@mapNotNull null
                }

                // Exclude core unlaunchable platform frameworks while preserving user-facing apps
                val isSystemApp = (appInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0
                val isUpdatedSystemApp = (appInfo.flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP) != 0
                if (isSystemApp && !isUpdatedSystemApp && !isUserFacingSystemApp(pkg)) {
                    return@mapNotNull null
                }

                val label = info.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { pkg }
                InstalledApp(
                    packageName = pkg,
                    label = label,
                    isLocked = false,
                    category = mapCategory(appInfo)
                )
            }
            .distinctBy { it.packageName }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    private fun resolveDefaultLauncherPackage(pm: PackageManager): String? {
        val homeIntent = Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_HOME) }
        val resolveInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(homeIntent, PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong()))
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(homeIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }
        return resolveInfo?.activityInfo?.packageName
    }

    private fun isUserFacingSystemApp(packageName: String): Boolean {
        return packageName.contains("gallery") ||
            packageName.contains("photos") ||
            packageName.contains("messaging") ||
            packageName.contains("browser") ||
            packageName.contains("chrome") ||
            packageName.contains("gm") ||
            packageName.contains("youtube")
    }

    private fun mapCategory(appInfo: ApplicationInfo): AppCategory {
        return when (appInfo.category) {
            ApplicationInfo.CATEGORY_SOCIAL -> AppCategory.COMMUNICATION
            ApplicationInfo.CATEGORY_IMAGE, ApplicationInfo.CATEGORY_VIDEO, ApplicationInfo.CATEGORY_AUDIO -> AppCategory.MEDIA
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> AppCategory.PRODUCTIVITY
            else -> AppCategory.OTHER
        }
    }
}
