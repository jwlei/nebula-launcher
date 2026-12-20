package com.supernova.launcher.ui

import android.os.Build
import android.view.HapticFeedbackConstants
import android.view.View

// Nebula: the launcher's haptics for one kind of event, played the same
// wherever that event happens. The system's touch-feedback setting still
// decides whether anything is felt; the launcher's own per-gesture switches
// are the caller's to ask.
object Haptics {

    // A drop that landed confirms; one that didn't rejects (Android 11 on
    // has both; before it only a landing ticks). Every drag's drop: an item
    // on the home screen or dock, and every reorder (drawer list, folder,
    // tabs, feed cards, home pages).
    fun drop(view: View, landed: Boolean) {
        val constant = dropConstant(landed, Build.VERSION.SDK_INT) ?: return
        view.performHapticFeedback(constant)
    }

    // A gesture bound to an action has fired: a swipe or double tap on an
    // icon, or on the home screen.
    fun gesture(view: View) {
        view.performHapticFeedback(gestureConstant(Build.VERSION.SDK_INT))
    }

    // The constants by Android version, apart for the tests. null: none.
    // The newer ones are plain numbers, read only where sdk says they exist:
    // lint can't see that through the parameter.
    @android.annotation.SuppressLint("InlinedApi")
    internal fun dropConstant(landed: Boolean, sdk: Int): Int? = when {
        sdk >= Build.VERSION_CODES.R ->
            if (landed) HapticFeedbackConstants.CONFIRM else HapticFeedbackConstants.REJECT
        landed -> HapticFeedbackConstants.VIRTUAL_KEY
        else -> null
    }

    @android.annotation.SuppressLint("InlinedApi")
    internal fun gestureConstant(sdk: Int): Int =
        if (sdk >= Build.VERSION_CODES.R) HapticFeedbackConstants.GESTURE_START else HapticFeedbackConstants.VIRTUAL_KEY
}
