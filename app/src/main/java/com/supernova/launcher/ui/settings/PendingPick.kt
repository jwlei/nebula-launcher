package com.supernova.launcher.ui.settings

import com.supernova.launcher.gesture.Gesture

// Nebula: what a pick waiting on another app's screen is for (a shortcut
// from an app's shortcut screen, a photo), as a line of text Settings keeps
// over a recreate. A rotation or a dark mode switch while the other screen
// is up drops the callback the pick was made with; this still says where
// the answer goes.
sealed interface PendingPick {

    // The action a gesture runs.
    data class OnGesture(val gesture: Gesture) : PendingPick

    // The Home button's action.
    data object HomeButton : PendingPick

    // A drawer tab's photo, saved at once as its picker saves it.
    data class TabIcon(val groupId: String) : PendingPick

    fun key(): String = when (this) {
        is OnGesture -> GESTURE + gesture.name
        HomeButton -> HOME
        is TabIcon -> TAB + groupId
    }

    companion object {
        private const val GESTURE = "gesture:"
        private const val HOME = "home"
        private const val TAB = "tab:"

        // The pick a key stands for; null for none, or one no longer known.
        fun parse(key: String?): PendingPick? = when {
            key == null -> null
            key == HOME -> HomeButton
            key.startsWith(GESTURE) ->
                Gesture.entries.firstOrNull { it.name == key.removePrefix(GESTURE) }?.let(::OnGesture)
            key.startsWith(TAB) -> TabIcon(key.removePrefix(TAB))
            else -> null
        }
    }
}
