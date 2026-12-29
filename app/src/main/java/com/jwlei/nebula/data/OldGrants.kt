package com.jwlei.nebula.data

import android.content.Context
import android.provider.Settings

// Nebula: what Android had allowed Nebula under the class names it had before
// its code was renamed. Up to Android 14 its two lists keep the old names after
// the update, until the phone restarts or Nebula is force-stopped; from
// Android 15 on they go as the update lands. So they are read in the same write
// that notes the update (usageRenamed), and kept for the "Finish updating"
// guide, which can be opened long after.
internal object OldGrants {

    const val ACCESSIBILITY = "accessibility"
    const val NOTIFICATIONS = "notifications"

    // The setting NotificationManagerCompat reads; it has no public name.
    private const val LISTENERS = "enabled_notification_listeners"

    fun read(context: Context): Set<String> {
        fun list(name: String) = runCatching { Settings.Secure.getString(context.contentResolver, name) }.getOrNull()
        return among(list(Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES), list(LISTENERS), context.packageName)
    }

    // The lists are "package/class" with a colon between them.
    fun among(services: String?, listeners: String?, packageName: String): Set<String> = setOfNotNull(
        ACCESSIBILITY.takeIf { hasOldName(services, packageName) },
        NOTIFICATIONS.takeIf { hasOldName(listeners, packageName) }
    )

    private fun hasOldName(list: String?, packageName: String): Boolean = list.orEmpty().split(':').any { entry ->
        val name = entry.substringAfter('/')
        entry.substringBefore('/') == packageName && RenamedClasses.classOf(packageName, name) != name
    }
}
