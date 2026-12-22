package com.supernova.launcher.ui.settings

import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.gesture.Gesture

// Nebula: a gesture's name on the Gestures page and over its picker. The
// home screen's two sideways swipes turn the page until there is none left
// that way (HomeSwipeClassifier), and say so here. An icon's swipes and the
// A-Z list's have no such limit and keep the plain names (EnumLabels).
internal object GestureTitles {

    @StringRes
    fun of(gesture: Gesture): Int = when (gesture) {
        Gesture.SWIPE_LEFT -> R.string.gesture_swipe_left_last_page
        Gesture.SWIPE_RIGHT -> R.string.gesture_swipe_right_first_page
        else -> EnumLabels.of(gesture)
    }
}
