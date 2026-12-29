package com.jwlei.nebula

import android.app.Activity
import android.app.admin.DeviceAdminReceiver
import android.app.admin.DevicePolicyManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent

// Minimal device-admin receiver so screen lock can use DevicePolicyManager
// (an alternative to the accessibility service). The policy declares only
// force-lock; no wipe, no password control.
class NebulaDeviceAdmin : DeviceAdminReceiver() {

    companion object {
        fun component(context: Context): ComponentName =
            ComponentName(context, NebulaDeviceAdmin::class.java)

        fun isActive(context: Context): Boolean =
            context.getSystemService(DevicePolicyManager::class.java)
                ?.isAdminActive(component(context)) == true

        // Locks the screen when this launcher is an active device admin.
        fun lock(context: Context): Boolean {
            val dpm = context.getSystemService(DevicePolicyManager::class.java) ?: return false
            if (!dpm.isAdminActive(component(context))) return false
            return runCatching { dpm.lockNow() }.isSuccess
        }

        // Nebula: Android's own question, for the lock gesture and the guide after
        // an update.
        fun ask(activity: Activity) {
            val why = activity.getString(R.string.lock_admin_explanation)
            val intent = Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, component(activity))
                .putExtra(DevicePolicyManager.EXTRA_ADD_EXPLANATION, why)
            runLogged("ask for device admin") { activity.startActivity(intent) }
        }
    }
}
