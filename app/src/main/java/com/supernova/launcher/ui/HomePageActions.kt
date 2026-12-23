package com.supernova.launcher.ui

import android.os.Bundle
import android.view.View
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.supernova.launcher.R
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureAction
import com.supernova.launcher.gesture.GestureBinding
import com.supernova.launcher.ui.settings.EnumLabels
import com.supernova.launcher.ui.settings.bindingLabel

// Nebula: a home page's ways to the drawer, search and the feed for a screen
// reader. They open with swipes, which TalkBack's own gestures take first;
// on the page they are actions in TalkBack's menu instead, running what a
// gesture runs. Edit mode holds the page, so they wait it out.
object HomePageActions {

    private val OFFERED = listOf(
        GestureAction.OPEN_DRAWER to R.string.action_open_drawer,
        GestureAction.OPEN_SEARCH to R.string.action_open_search,
        GestureAction.OPEN_FEED to R.string.action_open_the_feed,
        // Where pages are moved, removed and made the home page with
        // buttons: in edit mode a page is moved by dragging it.
        GestureAction.DESKTOP_PREVIEWS to R.string.page_overview
    )

    // The home screen's own gestures, as settings has them, each an action
    // named for the gesture and what it runs ("Swipe down, Notifications"):
    // read as the screen reader asks, so a change in settings shows at once.
    // One that runs what an action above runs is left to that one.
    private val IDS = mapOf(
        Gesture.SWIPE_UP to R.id.a11y_home_swipe_up,
        Gesture.SWIPE_DOWN to R.id.a11y_home_swipe_down,
        Gesture.DOUBLE_TAP to R.id.a11y_home_double_tap,
        Gesture.PINCH_IN to R.id.a11y_home_pinch_in,
        Gesture.PINCH_OUT to R.id.a11y_home_pinch_out,
        Gesture.TWO_FINGER_SWIPE_UP to R.id.a11y_home_two_finger_swipe_up,
        Gesture.TWO_FINGER_SWIPE_DOWN to R.id.a11y_home_two_finger_swipe_down,
        Gesture.SWIPE_LEFT to R.id.a11y_home_swipe_left,
        Gesture.SWIPE_RIGHT to R.id.a11y_home_swipe_right,
        Gesture.DOUBLE_TAP_SWIPE_UP to R.id.a11y_home_double_tap_swipe_up,
        Gesture.DOUBLE_TAP_SWIPE_DOWN to R.id.a11y_home_double_tap_swipe_down,
        Gesture.TWO_FINGER_ROTATE_CW to R.id.a11y_home_two_finger_rotate_cw,
        Gesture.TWO_FINGER_ROTATE_CCW to R.id.a11y_home_two_finger_rotate_ccw,
    )

    // A page is bound again on every change to it; it takes the actions once,
    // so bindings gives the gestures as set now.
    fun attach(page: WorkspaceCanvas, actions: ActionRunner, bindings: () -> Map<Gesture, GestureBinding>) {
        if (page.getTag(R.id.tag_home_page_actions) != null) return
        page.setTag(R.id.tag_home_page_actions, true)
        ViewCompat.setAccessibilityDelegate(page, Delegate(page, actions, bindings))
        for ((action, label) in OFFERED) {
            ViewCompat.addAccessibilityAction(page, page.context.getString(label)) { _, _ ->
                !page.itemsInert() && actions.run(GestureBinding(action))
            }
        }
    }

    private class Delegate(
        private val page: WorkspaceCanvas,
        private val actions: ActionRunner,
        private val bindings: () -> Map<Gesture, GestureBinding>
    ) : AccessibilityDelegateCompat() {

        private fun spoken(): Map<Gesture, GestureBinding> = bindings().filter { (gesture, bound) ->
            gesture in IDS && bound.action != GestureAction.NONE && OFFERED.none { it.first == bound.action }
        }

        override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
            super.onInitializeAccessibilityNodeInfo(host, info)
            val context = host.context
            for ((gesture, bound) in spoken()) {
                val name = context.getString(
                    R.string.a11y_named,
                    context.getString(EnumLabels.of(gesture)),
                    bindingLabel(context, bound)
                )
                info.addAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat(IDS.getValue(gesture), name))
            }
        }

        override fun performAccessibilityAction(host: View, action: Int, args: Bundle?): Boolean {
            val gesture = IDS.entries.firstOrNull { it.value == action }?.key
                ?: return super.performAccessibilityAction(host, action, args)
            return !page.itemsInert() && gesture in spoken() && actions.runGesture(gesture)
        }
    }
}
