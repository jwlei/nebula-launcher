package com.supernova.launcher.ui

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.StringRes
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.doOnAttach
import com.google.android.material.snackbar.Snackbar
import com.supernova.launcher.R

// Nebula: every snackbar is made here, so they are all the one pill the
// system's launcher shows: centred, as wide as its line needs and no
// narrower than the system's. The pill's shape, colours and text are the
// theme's (Widget.Supernova.Snackbar); its width and place are layout
// params, which a style can't set over Material's own layout.
object PillBar {

    fun make(host: View, text: CharSequence, duration: Int): Snackbar =
        Snackbar.make(host, text, duration).also(::place)

    fun make(host: View, @StringRes text: Int, duration: Int): Snackbar =
        make(host, host.resources.getText(text), duration)

    // Before the bar is shown, so its params are changed in place: set anew,
    // Material takes them for the bar's resting margins.
    private fun place(bar: Snackbar) {
        val view = bar.view
        val params = view.layoutParams
        params.width = ViewGroup.LayoutParams.WRAP_CONTENT
        when (params) {
            is CoordinatorLayout.LayoutParams -> params.gravity = PLACE
            is FrameLayout.LayoutParams -> params.gravity = PLACE
        }
        // The width of what it shows in is known once it is in it.
        view.doOnAttach {
            val parent = it.parent as? View ?: return@doOnAttach
            it.minimumWidth = minWidthPx(
                parentPx = parent.width,
                sideRoomPx = it.resources.getDimensionPixelSize(R.dimen.snackbar_side_room),
                maxPx = it.resources.getDimensionPixelSize(R.dimen.snackbar_max_width)
            )
        }
    }

    // A short line's pill: the side room free at each side, on a wide
    // screen no wider than a pill gets. A longer line widens it from there.
    fun minWidthPx(parentPx: Int, sideRoomPx: Int, maxPx: Int): Int =
        (parentPx - 2 * sideRoomPx).coerceIn(0, maxPx)

    private const val PLACE = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
}
