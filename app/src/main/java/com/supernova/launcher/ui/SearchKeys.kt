package com.supernova.launcher.ui

import android.view.KeyEvent
import android.view.View
import android.widget.EditText
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.RecyclerView

// Nebula: the search window from a keyboard or D-pad (tablets, DeX). Down
// from the search field moves into the results; the arrows then move between
// them as Android's focus search does, each row and tile showing its focus
// (ripple_icon, focus_icon), and Enter opens the one focused (a view's own
// click on a confirm key). Typing on a result goes back to the field.
internal object SearchKeys {

    fun attach(input: EditText, results: RecyclerView) {
        input.setOnKeyListener { _, keyCode, event ->
            keyCode == KeyEvent.KEYCODE_DPAD_DOWN && event.action == KeyEvent.ACTION_DOWN && focusFirst(results)
        }
        // Only keys no result took: letters, digits, Delete.
        ViewCompat.addOnUnhandledKeyEventListener(results) { _, event ->
            val typing = event.isPrintingKey || event.keyCode == KeyEvent.KEYCODE_DEL
            typing && event.action == KeyEvent.ACTION_DOWN && !input.hasFocus() && retype(input, event)
        }
    }

    // The first row on screen that takes focus, or the first tile of the grid.
    private fun focusFirst(results: RecyclerView): Boolean =
        (0 until results.childCount).any { results.getChildAt(it).requestFocus(View.FOCUS_DOWN) }

    private fun retype(input: EditText, event: KeyEvent): Boolean {
        input.requestFocus()
        input.setSelection(input.text?.length ?: 0)
        return input.dispatchKeyEvent(event)
    }
}
