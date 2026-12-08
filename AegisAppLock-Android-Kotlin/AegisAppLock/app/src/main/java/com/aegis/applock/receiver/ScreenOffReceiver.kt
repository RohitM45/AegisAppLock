package com.aegis.applock.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.aegis.applock.data.session.UnlockSessionManager

/**
 * Clears all temporary unlock tokens the instant the device screen turns off.
 */
class ScreenOffReceiver(
    private val sessionManager: UnlockSessionManager
) : BroadcastReceiver() {

    override fun onReceive(context: Context?, intent: Intent?) {
        if (intent?.action == Intent.ACTION_SCREEN_OFF) {
            sessionManager.clearAllSessions()
        }
    }
}
