package dev.velkipo.bezeltv.helper.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import dev.velkipo.bezeltv.helper.data.system.AdbSelfRepairManager

/**
 * Optional boot/update receiver that self-repairs the AccessibilityService registration
 * when the user has explicitly granted `WRITE_SECURE_SETTINGS` via ADB.
 */
class BootRepairReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context?, intent: Intent?) {
        if (context == null || intent == null) return
        when (intent.action) {
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED -> {
                AdbSelfRepairManager.repairAccessibilityService(context.applicationContext)
            }
        }
    }
}
