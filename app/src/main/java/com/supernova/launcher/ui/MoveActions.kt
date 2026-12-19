package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.supernova.launcher.R

// Nebula: Move up and Move down for a row that is otherwise reordered by
// dragging its handle, which a screen reader or a switch cannot do. Set on
// every bind: each replaces the pair before rather than adding to it.
object MoveActions {

    private val MOVES = listOf(
        Triple(R.id.a11y_move_up, R.string.a11y_move_up, -1),
        Triple(R.id.a11y_move_down, R.string.a11y_move_down, 1)
    )

    // step moves the row by delta and says whether it could.
    fun set(view: View, step: (delta: Int) -> Boolean) {
        for ((id, label, delta) in MOVES) {
            ViewCompat.replaceAccessibilityAction(
                view, AccessibilityActionCompat(id, null), view.context.getString(label)
            ) { _, _ ->
                // Said from the window: a move may redraw the list, row and all.
                val window = view.rootView
                step(delta).also { moved ->
                    if (moved) window.announceForAccessibility(view.context.getString(R.string.a11y_moved))
                }
            }
        }
    }
}
