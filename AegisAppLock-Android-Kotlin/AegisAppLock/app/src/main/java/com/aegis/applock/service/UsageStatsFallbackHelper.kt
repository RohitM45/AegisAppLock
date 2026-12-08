package com.aegis.applock.service

import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context

/**
 * Event-driven fallback helper using UsageStatsManager.queryEvents() over a narrow 2-second window.
 * Never polls in a loop; invoked only when an AccessibilityEvent reports an ambiguous or multi-window state.
 * Note: Zero timestamps or usage history are persisted or logged.
 */
object UsageStatsFallbackHelper {

    fun queryRecentForegroundPackage(context: Context): String? {
        val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
            ?: return null
        val endMs = System.currentTimeMillis()
        val startMs = endMs - 2_000L

        val events = runCatching { usm.queryEvents(startMs, endMs) }.getOrNull() ?: return null
        val event = UsageEvents.Event()
        var latestPackage: String? = null

        while (events.hasNextEvent()) {
            events.getNextEvent(event)
            if (event.eventType == UsageEvents.Event.ACTIVITY_RESUMED) {
                latestPackage = event.packageName
            }
        }
        return latestPackage
    }
}
