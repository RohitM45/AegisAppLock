package com.aegis.applock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aegis.applock.AppLockApplication

/**
 * Ensures ephemeral session memory is clean after reboot or package upgrade.
 * AccessibilityService is automatically rebound by Android OS when enabled by the user.
 */
class BootCompletedReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        val action = intent?.action ?: return
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val app = context?.applicationContext as? AppLockApplication ?: return
            app.container.sessionManager.clearAllSessions()
        }
    }
}
