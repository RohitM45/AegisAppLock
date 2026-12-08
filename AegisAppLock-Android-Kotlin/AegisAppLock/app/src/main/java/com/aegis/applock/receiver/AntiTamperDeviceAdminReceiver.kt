package com.aegis.applock.receiver

import android.app.admin.DeviceAdminReceiver
import android.content.Context
import android.content.Intent
import com.aegis.applock.R

/**
 * Optional Anti-Tamper Device Admin Receiver.
 * When enabled by the user, Android blocks Settings / Play Store uninstallation
 * until the user disables Device Admin inside Aegis AppLock (after authenticating).
 */
class AntiTamperDeviceAdminReceiver : DeviceAdminReceiver() {

    override fun onDisableRequested(context: Context, intent: Intent): CharSequence {
        return context.getString(R.string.device_admin_description)
    }
}
