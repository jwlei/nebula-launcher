package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.GestureAction

// Nebula: the gestures an icon on home, in the dock or in a folder can have an
// action bound to: a target ("pkg/cls@user", an action uri, an intent uri; see
// launchSwipeAction) and the label the Edit sheet shows, kept on the item. Up
// and down are upstream's fields, the others Nebula's.
enum class IconGesture {
    UP,
    DOWN,
    LEFT,
    RIGHT,
    DOUBLE_TAP;

    val sideways: Boolean get() = this == LEFT || this == RIGHT

    companion object {
        // The swipe a finger made, dx to the right and dy downward on the
        // screen, once it has gone `min` along its main direction; null while
        // it has not, or for a direction the icon has nothing on.
        fun swipeOf(dx: Float, dy: Float, min: Float, bound: Set<IconGesture>): IconGesture? {
            val vertical = kotlin.math.abs(dy) > kotlin.math.abs(dx)
            val gesture = when {
                vertical && dy <= -min -> UP
                vertical && dy >= min -> DOWN
                !vertical && dx <= -min -> LEFT
                !vertical && dx >= min -> RIGHT
                else -> null
            }
            return gesture?.takeIf { it in bound }
        }
    }
}

// Both null for nothing.
data class GesturePick(val target: String?, val label: String?) {
    companion object {
        val NONE = GesturePick(null, null)
    }
}

fun LauncherItem.gestureTarget(gesture: IconGesture): String? = when (gesture) {
    IconGesture.UP -> swipeAction
    IconGesture.DOWN -> swipeActionDown
    IconGesture.LEFT -> swipeActionLeft
    IconGesture.RIGHT -> swipeActionRight
    IconGesture.DOUBLE_TAP -> doubleTapAction
}

fun LauncherItem.gestureLabel(gesture: IconGesture): String? = when (gesture) {
    IconGesture.UP -> swipeLabel
    IconGesture.DOWN -> swipeLabelDown
    IconGesture.LEFT -> swipeLabelLeft
    IconGesture.RIGHT -> swipeLabelRight
    IconGesture.DOUBLE_TAP -> doubleTapLabel
}

fun LauncherItem.withGesture(gesture: IconGesture, target: String?, label: String?): LauncherItem = when (gesture) {
    IconGesture.UP -> copy(swipeAction = target, swipeLabel = label)
    IconGesture.DOWN -> copy(swipeActionDown = target, swipeLabelDown = label)
    IconGesture.LEFT -> copy(swipeActionLeft = target, swipeLabelLeft = label)
    IconGesture.RIGHT -> copy(swipeActionRight = target, swipeLabelRight = label)
    IconGesture.DOUBLE_TAP -> copy(doubleTapAction = target, doubleTapLabel = label)
}

// The gestures the icon has an action on. A swipe-to-open folder's swipe up
// is its own (it opens the folder), whatever action it still holds.
val LauncherItem.boundGestures: Set<IconGesture>
    get() = IconGesture.entries.filterTo(mutableSetOf()) { gestureTarget(it) != null }.apply {
        if (itemType == ItemType.FOLDER && swipeToOpen) add(IconGesture.UP)
    }

// Whether the gesture opens the folder itself: a swipe-to-open folder's swipe
// up, whatever it still holds, and any gesture with the Open folder action.
fun LauncherItem.opensFolderOn(gesture: IconGesture): Boolean = itemType == ItemType.FOLDER &&
    ((swipeToOpen && gesture == IconGesture.UP) ||
        ActionShortcut.decode(gestureTarget(gesture))?.action == GestureAction.OPEN_FOLDER)

// Whether the gesture opens the icon's own long-press menu.
fun LauncherItem.longPressesOn(gesture: IconGesture): Boolean =
    ActionShortcut.decode(gestureTarget(gesture))?.action == GestureAction.LONG_PRESS

// What the icon's touch handling and its swipe mark hang on, for the views'
// change checks.
val LauncherItem.gestureKey: String
    get() = IconGesture.entries.joinToString(",") { gestureTarget(it).orEmpty() } + ",$swipeToOpen"
