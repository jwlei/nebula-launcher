package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View

// RecyclerView with a runtime height cap: content-sized until the cap, then it
// scrolls. RecyclerView has no maxHeight of its own, and sizing a grid from an
// estimated row height left an empty band under short grids. The folder popup
// and the floating search window both size a card this way.
// Nebula: its rows can fade out at its edges as the drawer's do
// (EdgeFadeRecyclerView), which the full-screen search window has.
class BoundedRecyclerView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : EdgeFadeRecyclerView(context, attrs) {

    // NO_CAP = no cap. Zero is a real cap: a card with no room gets no list.
    var maxHeight: Int = NO_CAP
        set(value) {
            if (field == value) return
            field = value
            requestLayout()
        }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        var spec = heightSpec
        val mode = View.MeasureSpec.getMode(heightSpec)
        // An exact height (the horizontal paging viewport) is never capped.
        if (maxHeight >= 0 && mode != View.MeasureSpec.EXACTLY) {
            val size = View.MeasureSpec.getSize(heightSpec)
            val capped = if (mode == View.MeasureSpec.UNSPECIFIED) maxHeight else minOf(size, maxHeight)
            spec = View.MeasureSpec.makeMeasureSpec(capped, View.MeasureSpec.AT_MOST)
        }
        super.onMeasure(widthSpec, spec)
    }

    companion object {
        const val NO_CAP = -1
    }
}
