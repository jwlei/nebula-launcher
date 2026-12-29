package com.supernova.launcher

import android.accessibilityservice.AccessibilityService
import android.view.accessibility.AccessibilityEvent

// Optional service: the only way for a third-party launcher to lock the
// screen on API 28+ without Device Admin. Nothing else depends on it, and
// gestures bound to lock fall back to prompting the user to enable it.
class SupernovaAccessibilityService : AccessibilityService() {

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        // Nebula: an action asked for before this was up (ui/ServiceActions).
        onConnected?.invoke()
    }

    override fun onDestroy() {
        if (instance === this) instance = null
        super.onDestroy()
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onInterrupt() = Unit

    companion object {
        @Volatile
        private var instance: SupernovaAccessibilityService? = null

        // Nebula: told once the service is connected, on the main thread.
        var onConnected: (() -> Unit)? = null

        // Switched on in the system's accessibility settings; the service
        // may not be connected yet even so.
        fun isEnabled(context: android.content.Context): Boolean {
            val flat = android.provider.Settings.Secure.getString(
                context.contentResolver,
                android.provider.Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES
            ).orEmpty()
            // Nebula: this class, not any of the package's: Android can still
            // list the service under a name an earlier version had.
            val service = android.content.ComponentName(context, SupernovaAccessibilityService::class.java)
            return flat.split(':').any { android.content.ComponentName.unflattenFromString(it) == service }
        }

        fun lockScreen(): Boolean = perform(GLOBAL_ACTION_LOCK_SCREEN)

        fun showRecents(): Boolean = perform(GLOBAL_ACTION_RECENTS)

        fun showQuickSettings(): Boolean = perform(GLOBAL_ACTION_QUICK_SETTINGS)

        // Nebula: the connected service, for the wallpaper's picture (ui/backdrop).
        fun service(): AccessibilityService? = instance

        private fun perform(action: Int): Boolean {
            val service = instance ?: return false
            return service.performGlobalAction(action)
        }
    }
}
