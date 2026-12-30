package com.jwlei.nebula.ui

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.annotation.StringRes
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.children
import androidx.core.view.doOnAttach
import com.google.android.material.snackbar.Snackbar
import com.jwlei.nebula.R

// Nebula: every snackbar is made here, so they are all the one pill the
// system's launcher shows: centred, as wide as its line needs and no
// narrower than the system's. The pill's shape, colours and text are the
// theme's (Widget.Nebula.Snackbar); its width and place are layout
// params, which a style can't set over Material's own layout.
object PillBar {

    fun make(host: View, text: CharSequence, duration: Int): Snackbar =
        Snackbar.make(host, text, duration).also(::place)

    fun make(host: View, @StringRes text: Int, duration: Int): Snackbar =
        make(host, host.resources.getText(text), duration)

    // Whether a bar up over `root` is under that point of the screen. It
    // shows in root itself, or in the window's content around it.
    fun isAt(root: ViewGroup, x: Int, y: Int): Boolean =
        listOfNotNull(root, root.parent as? ViewGroup).any { layer ->
            layer.children.any {
                it.getTag(R.id.tag_pill_bar) == true && it.isShown && it.screenRect().contains(x, y)
            }
        }

    // Before the bar is shown, so its params are changed in place: set anew,
    // Material takes them for the bar's resting margins.
    private fun place(bar: Snackbar) {
        val view = bar.view
        view.setTag(R.id.tag_pill_bar, true)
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
