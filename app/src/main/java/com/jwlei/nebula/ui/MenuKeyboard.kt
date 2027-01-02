package com.jwlei.nebula.ui

import android.os.Build
import android.view.View
import android.widget.PopupWindow
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Nebula: whether the keyboard stays up under a long-press menu. Results in the
// search window, and the drawer's rows over a search bar at the bottom, stand on
// the keyboard: closed by the menu, it let them drop away from under it. So it
// stays, and the menu keeps clear of it, unless it leaves too little room, as on
// a phone on its side.
internal object MenuKeyboard {
    // The least height a menu is given over the keyboard.
    const val LEAST_ROOM_DP = 240

    // Before the menu is measured: the keyboard is kept through the menu taking
    // focus, or sent away. What under says.
    fun keep(menu: PopupWindow, over: View): Int {
        val keyboard = under(over)
        if (keyboard == 0) over.hideKeyboardForWindow() else menu.inputMethodMode = PopupWindow.INPUT_METHOD_NOT_NEEDED
        return keyboard
    }

    // How much of the window's foot the keyboard that stays is over; 0 with none
    // up, or one that is to go. Its height is told from Android 11 on.
    fun under(view: View): Int {
        val insets = ViewCompat.getRootWindowInsets(view)
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R || insets == null) return 0
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        return kept(view.rootView.height, barsRound(view).top, keyboard, view.context.dp(LEAST_ROOM_DP))
    }

    fun kept(window: Int, top: Int, keyboard: Int, least: Int): Int =
        if (window - top - keyboard >= least) keyboard else 0
}
