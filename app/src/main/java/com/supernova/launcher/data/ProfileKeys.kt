package com.supernova.launcher.data

import android.content.Context
import com.supernova.launcher.gesture.ActionShortcut
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureDefaults

// Nebula: a profile's number is the phone's own, so what a backup from
// another phone keeps by it names nothing here. This gives each such piece
// of stored text with the profile here in its place, and any other as it is.
internal class ProfileKeys(private val profileOf: (Long) -> Long) {

    // The system is asked once for each: a backup names the same few
    // profiles on every item.
    private val known = HashMap<Long, Long>()

    fun serial(from: Long): Long = known.getOrPut(from) { profileOf(from) }

    // "serial/package/...": an app's key, or a shortcut's. A folder's has
    // no number there.
    fun key(stored: String): String {
        val from = stored.substringBefore('/', "").toLongOrNull() ?: return stored
        return "${serial(from)}/${stored.substringAfter('/')}"
    }

    // What an icon's gesture, a shortcut or a feed card opens: an app or a
    // shortcut (LaunchTarget), or a launcher action that opens one.
    fun target(stored: String): String {
        val action = ActionShortcut.decode(stored) ?: return launched(stored)
        val payload = action.payload?.takeIf { action.action in LAUNCHES }
        return if (payload == null) stored else ActionShortcut.encode(action.action, launched(payload))
    }

    // A gesture's action as GestureDefaults.encodeBinding stores it.
    fun binding(stored: String): String {
        val binding = GestureDefaults.decodeBinding(stored)
        val payload = binding.payload?.takeIf { binding.action in LAUNCHES } ?: return stored
        val here = launched(payload)
        return if (here == payload) stored else GestureDefaults.encodeBinding(binding.copy(payload = here))
    }

    // The app another app's icon was picked from (AppIconSource); a pack's
    // drawable is no app's.
    fun icon(pack: String?, name: String?): String? = if (AppIconSource.isAppIcon(pack)) name?.let(::key) else name

    private fun launched(stored: String): String {
        val (body, from) = LaunchTarget.parse(stored)
        return if (from == null) stored else "$body@${serial(from)}"
    }

    companion object {
        private val LAUNCHES = setOf(GestureAction.LAUNCH_APP, GestureAction.LAUNCH_SHORTCUT)

        // A backup's work profile is the other phone's: it is the one work
        // profile this phone has, so the work apps come over instead of all
        // counting as missing, or as those of whoever has that number here.
        // [named]: the work profiles the backup had (PhoneProfiles).
        fun here(context: Context, named: Set<Long>? = null): ProfileKeys {
            val phone = PhoneProfiles.of(context)
            return ProfileKeys { serial -> phone?.serialFor(serial, named) ?: serial }
        }
    }
}
