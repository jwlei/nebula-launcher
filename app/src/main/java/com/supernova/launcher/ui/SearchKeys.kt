package com.supernova.launcher.ui

import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import android.widget.EditText
import androidx.core.view.ViewCompat
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView

// Nebula: the search window from a keyboard or D-pad (tablets, DeX). Down
// from the search field moves into the results; the arrows then move between
// them as Android's focus search does, each row and tile showing its focus
// (ripple_icon, focus_icon), and Enter opens the one focused (a view's own
// click on a confirm key). Typing on a result goes back to the field.
internal object SearchKeys {

    // pinned: the rows that stay put between the field and the results (the
    // empty full-screen window's), which come first.
    fun attach(input: EditText, results: RecyclerView, pinned: RecyclerView? = null) {
        input.setOnKeyListener { _, keyCode, event ->
            // Nebula: up, where the results stand over the field (the
            // window that grows up from the keyboard).
            val over = (results.layoutManager as? LinearLayoutManager)?.reverseLayout == true
            val into = if (over) KeyEvent.KEYCODE_DPAD_UP else KeyEvent.KEYCODE_DPAD_DOWN
            keyCode == into && event.action == KeyEvent.ACTION_DOWN &&
                (pinned?.let(::focusFirst) == true || focusFirst(results))
        }
        // Only keys no result took: letters, digits, Delete. Asked of every
        // such list in the window, whatever has the focus: only the one that
        // has it answers. Delete in an empty field is taken by nothing, and
        // the closed drawer's list sent it, and the focus, to the drawer's
        // own field, behind the search window (#26).
        for (list in listOfNotNull(pinned, results)) {
            ViewCompat.addOnUnhandledKeyEventListener(list) { _, event ->
                val typing = event.isPrintingKey || event.keyCode == KeyEvent.KEYCODE_DEL
                typing && event.action == KeyEvent.ACTION_DOWN && list.hasFocus() && retype(input, event)
            }
        }
    }

    // The keyboard's search key, and Enter on a hardware keyboard, which
    // TextView hands over as IME_NULL on its press and again on its release:
    // the press submits, and both are taken, or the release moved focus to
    // the results instead of opening the first.
    fun onEditorAction(actionId: Int, event: KeyEvent?, submit: () -> Unit): Boolean {
        val search = actionId == EditorInfo.IME_ACTION_SEARCH
        val enterKey = event?.keyCode == KeyEvent.KEYCODE_ENTER || event?.keyCode == KeyEvent.KEYCODE_NUMPAD_ENTER
        val enter = actionId == EditorInfo.IME_NULL && enterKey
        val pressed = event != null && event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
        if (search || (enter && pressed)) submit()
        return search || enter
    }

    // The first row on screen that takes focus, or the first tile of the
    // grid. Not while the list is hidden: the drawer's field shows its own
    // list until a query is typed.
    private fun focusFirst(results: RecyclerView): Boolean =
        results.isShown && (0 until results.childCount).any { results.getChildAt(it).requestFocus(View.FOCUS_DOWN) }

    private fun retype(input: EditText, event: KeyEvent): Boolean {
        input.requestFocus()
        input.setSelection(input.text?.length ?: 0)
        return input.dispatchKeyEvent(event)
    }
}
