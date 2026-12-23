package com.supernova.launcher.ui

import android.view.View
import android.widget.Button
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import com.supernova.launcher.R

// Nebula: what a screen reader calls a view that is drawn as one thing and
// acts as another. A text that takes a tap is read as plain text, with
// nothing to say it does anything; a title is read as one more line, and
// can't be jumped to as a heading.
object SpokenRole {

    // A text or a box that acts as a button. Set before any accessibility
    // action is added to the view: those build on the delegate set here.
    fun button(view: View) {
        ViewCompat.setAccessibilityDelegate(view, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Button::class.java.name
            }
        })
    }

    // The space round a card, whose tap closes it: a stop with no name to a
    // screen reader, which closes the card with Back. Its tap is left out
    // rather than the view itself, which may be the named pane (PaneTitles).
    fun outside(view: View) {
        ViewCompat.setAccessibilityDelegate(view, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                // A view that takes a tap takes the focus too, and either makes a stop.
                info.isClickable = false
                info.isFocusable = false
                info.removeAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK)
                info.removeAction(AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_FOCUS)
            }
        })
    }

    fun heading(view: View) = ViewCompat.setAccessibilityHeading(view, true)

    // A row that opens and closes what is under it. Which it is now is only
    // drawn, by its chevron: said too, with what a tap will do.
    fun folds(row: View, expanded: Boolean) {
        val context = row.context
        ViewCompat.setStateDescription(
            row, context.getString(if (expanded) R.string.a11y_expanded else R.string.a11y_collapsed)
        )
        ViewCompat.replaceAccessibilityAction(
            row,
            AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK,
            context.getString(if (expanded) R.string.a11y_collapse else R.string.a11y_expand),
            null
        )
    }

    // A reused row that folds nothing now.
    fun plain(row: View) {
        ViewCompat.setStateDescription(row, null)
        ViewCompat.replaceAccessibilityAction(
            row, AccessibilityNodeInfoCompat.AccessibilityActionCompat.ACTION_CLICK, null, null
        )
    }

    // Has the screen reader read from this view on: what a tap put on screen
    // in place of the view it was on. Does nothing with no screen reader.
    // Lint forbids moving its focus; here it follows the user's own tap,
    // which took away the view it was on or asked for this one to be shown.
    // Only for that: never to pull focus to something that merely appeared.
    @android.annotation.SuppressLint("AccessibilityFocus")
    fun readFrom(view: View) {
        view.post {
            view.performAccessibilityAction(AccessibilityNodeInfoCompat.ACTION_ACCESSIBILITY_FOCUS, null)
        }
    }
}
