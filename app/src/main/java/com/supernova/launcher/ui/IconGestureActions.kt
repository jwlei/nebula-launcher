package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R
import com.supernova.launcher.data.IconGesture

// Nebula: an icon's own swipes and double tap as actions, named for the
// gesture and what it runs ("Swipe up, Camera"): a screen reader takes those
// gestures for itself, so they never reach the icon. Set on every bind; a
// gesture no longer bound loses its action.
object IconGestureActions {

    private val IDS = mapOf(
        IconGesture.UP to R.id.a11y_gesture_up,
        IconGesture.DOWN to R.id.a11y_gesture_down,
        IconGesture.LEFT to R.id.a11y_gesture_left,
        IconGesture.RIGHT to R.id.a11y_gesture_right,
        IconGesture.DOUBLE_TAP to R.id.a11y_gesture_double_tap
    )

    private val NAMES = mapOf(
        IconGesture.UP to R.string.gesture_swipe_up,
        IconGesture.DOWN to R.string.gesture_swipe_down,
        IconGesture.LEFT to R.string.gesture_swipe_left,
        IconGesture.RIGHT to R.string.gesture_swipe_right,
        IconGesture.DOUBLE_TAP to R.string.gesture_double_tap
    )

    fun set(view: View, bound: Set<IconGesture>, label: (IconGesture) -> String?, run: (IconGesture) -> Unit) {
        for ((gesture, id) in IDS) {
            if (gesture !in bound) {
                ViewCompat.removeAccessibilityAction(view, id)
                continue
            }
            val name = view.context.getString(NAMES.getValue(gesture))
            val spoken = label(gesture)?.takeIf { it.isNotBlank() }
                ?.let { view.context.getString(R.string.a11y_named, name, it) } ?: name
            ViewCompat.replaceAccessibilityAction(view, AccessibilityActionCompat(id, null), spoken) { _, _ ->
                run(gesture)
                true
            }
        }
    }
}
