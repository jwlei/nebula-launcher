package com.jwlei.nebula.ui

import android.view.View
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat

// Where show() put the menu, so a row taken out can shrink it in place.
internal data class Placement(
    val left: Int, val top: Int, val height: Int, val above: Boolean, val maxHeight: Int
)

// The system bars and cutouts round the window the menu opens in.
internal fun barsRound(anchor: View): androidx.core.graphics.Insets = ViewCompat.getRootWindowInsets(anchor)?.getInsets(
    WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout()
) ?: androidx.core.graphics.Insets.NONE

// The middle of the window between its bars, and the menu's width there.
// pad: the room round it for its shadow.
internal fun centredIn(over: View, menu: View, pad: Int): Pair<Int, Placement> {
    val window = over.rootView
    val bars = barsRound(over)
    val (across, down) = window.width - bars.left - bars.right to window.height - bars.top - bars.bottom
    menu.measure(
        View.MeasureSpec.makeMeasureSpec(across + pad * 2, View.MeasureSpec.AT_MOST),
        View.MeasureSpec.makeMeasureSpec(down + pad * 2, View.MeasureSpec.AT_MOST)
    )
    val (width, height) = menu.measuredWidth - pad * 2 to menu.measuredHeight - pad * 2
    val (left, top) = bars.left + (across - width) / 2 to bars.top + (down - height) / 2
    return width to Placement(left, top, height, above = false, maxHeight = height + pad * 2)
}

// The launcher's own window or a sheet's, not a card's, which is a panel in one.
internal val View.isApplicationWindow: Boolean
    get() = (layoutParams as? android.view.WindowManager.LayoutParams)?.type in
        android.view.WindowManager.LayoutParams.FIRST_APPLICATION_WINDOW..
        android.view.WindowManager.LayoutParams.LAST_APPLICATION_WINDOW

// The window a menu for the anchor opens in: the sheet it is in, which the
// launcher's own would put the menu under, or else the launcher's.
internal fun applicationWindow(context: android.content.Context, anchor: View): View =
    anchor.rootView.takeIf { it.isApplicationWindow }
        ?: (context as? android.app.Activity)?.window?.decorView ?: anchor
