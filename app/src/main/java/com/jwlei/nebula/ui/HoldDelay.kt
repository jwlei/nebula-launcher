package com.jwlei.nebula.ui

import android.view.ViewConfiguration
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.SettingEnumSerializer
import kotlinx.serialization.Serializable

private const val QUICK_FACTOR = 0.6f
private const val SLOW_FACTOR = 1.5f

// How long a finger waits in one place during a drag before something comes
// of it (Settings' Waits while dragging).
@Serializable(with = DragWaits.Names::class)
enum class DragWaits(val factor: Float) {
    QUICK(QUICK_FACTOR),
    NORMAL(1f),
    SLOW(SLOW_FACTOR);

    object Names : SettingEnumSerializer<DragWaits>("DragWaits", entries, NORMAL)
}

// Nebula: how long a hold takes, everywhere on the home screen and in the
// drawer: for what is held to open its menu (or edit mode, on an empty spot),
// for it to come along with the finger, and each wait of a drag under way.
// The activity keeps it to the settings (follow); read as each press begins.
object HoldDelay {

    // Stored for Android's own time, and for a drag that starts with the menu.
    const val DEFAULT = 0
    const val MIN_MS = 150
    const val MAX_MS = 750

    // A padlock's own, which is never Android's: until it is set, and the
    // shortest and longest it can be.
    const val UNLOCK_MS = 600
    const val UNLOCK_MIN_MS = 200
    const val UNLOCK_MAX_MS = 1000

    private var menu = DEFAULT
    private var drag = DEFAULT
    private var waits = DragWaits.NORMAL

    // How long a padlock is held to open (PadlockButton).
    var unlockMs = UNLOCK_MS.toLong()
        private set

    fun follow(prefs: LauncherPrefs) {
        menu = held(prefs.gestures.holdMenuMs)
        drag = held(prefs.gestures.holdDragMs)
        waits = prefs.gestures.dragWaits
        unlockMs = prefs.gestures.holdUnlockMs.coerceIn(UNLOCK_MIN_MS, UNLOCK_MAX_MS).toLong()
    }

    // Whether holds are timed here (HoldPress) and not by Android.
    val own: Boolean get() = menu != DEFAULT

    val menuMs: Long get() = if (own) menu.toLong() else ViewConfiguration.getLongPressTimeout().toLong()

    // From the press, as the menu's is: never before the menu.
    val dragMs: Long get() = maxOf(drag.toLong(), menuMs)

    fun wait(ms: Long): Long = (ms * waits.factor).toLong()

    private fun held(stored: Int): Int = if (stored <= DEFAULT) DEFAULT else stored.coerceIn(MIN_MS, MAX_MS)
}
