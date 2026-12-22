package com.supernova.launcher.ui

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.coordinatorlayout.widget.CoordinatorLayout
import androidx.core.view.ViewCompat
import com.supernova.launcher.databinding.ViewSearchOverlayBinding

// Nebula: where the search window stands in the screen: the full-screen sheet
// fills it, a floating card keeps its gaps and wraps its list, and the one
// that grows up stands at the foot (SearchController).
internal object SearchWindowCard {

    // The card's distance from the window's top and bottom edges. A short
    // window (a phone on its side) keeps both small: the full gaps, and the
    // keyboard, left its list less than a row.
    fun topPx(view: View): Int = gapPx(view, TOP_DP)

    fun bottomPx(view: View): Int = gapPx(view, BOTTOM_DP)

    private fun gapPx(view: View, full: Float): Int {
        val short = view.resources.configuration.screenHeightDp < SHORT_WINDOW_DP
        return view.dp(if (short) SHORT_GAP_DP else full).toInt()
    }

    // footPx: what a card that grows up stands on (the keyboard and its gap).
    fun place(ui: ViewSearchOverlayBinding, floats: Boolean, up: Boolean, footPx: Int) {
        (ui.root.layoutParams as? ViewGroup.MarginLayoutParams)?.let { params ->
            (params as? CoordinatorLayout.LayoutParams)?.gravity = if (up) Gravity.BOTTOM else Gravity.TOP
            val side = if (floats) ui.root.dp(SearchWindowLook.SIDE_DP).toInt() else 0
            params.leftMargin = side
            params.rightMargin = side
            params.topMargin = if (floats) topPx(ui.root) else 0
            params.bottomMargin = when {
                up -> footPx
                floats -> bottomPx(ui.root)
                else -> 0
            }
            // The floating card wraps its list; the full-screen sheet fills
            // the window.
            params.height = if (floats) ViewGroup.LayoutParams.WRAP_CONTENT else ViewGroup.LayoutParams.MATCH_PARENT
            ui.root.layoutParams = params
            // The inset listener caps the card's list from these margins.
            ViewCompat.requestApplyInsets(ui.root)
        }
        (ui.searchResults.layoutParams as? LinearLayout.LayoutParams)?.let { list ->
            list.height = if (floats) ViewGroup.LayoutParams.WRAP_CONTENT else 0
            list.weight = if (floats) 0f else 1f
            ui.searchResults.layoutParams = list
        }
    }

    private const val TOP_DP = 48f
    private const val BOTTOM_DP = 160f

    // A window under this tall (dp) takes the small gap on both sides.
    private const val SHORT_WINDOW_DP = 480
    private const val SHORT_GAP_DP = 16f
}
