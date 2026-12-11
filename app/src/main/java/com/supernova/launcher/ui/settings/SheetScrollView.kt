package com.supernova.launcher.ui.settings

import android.content.Context
import android.util.AttributeSet
import android.view.View
import androidx.core.widget.NestedScrollView

// Nebula: the scrolling part of a colour sheet (sheet_style_picker). It is
// never taller than the screen leaves under what sits above it in the sheet
// (the title, the sample and the slots), so those stay in sight while its
// content, the picker or a long palette, scrolls inside it.
class SheetScrollView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : NestedScrollView(context, attrs) {

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val room = maxHeight()
        val spec = if (room > 0) MeasureSpec.makeMeasureSpec(room, MeasureSpec.AT_MOST) else heightMeasureSpec
        super.onMeasure(widthMeasureSpec, spec)
    }

    // The window's height up to the status bar, less the views above this
    // one in its parent: the sheet may rise all the way to the status bar.
    private fun maxHeight(): Int {
        val parent = parent as? android.view.ViewGroup ?: return 0
        val above = (0 until parent.indexOfChild(this)).sumOf { i ->
            parent.getChildAt(i).takeIf { it.visibility != View.GONE }?.measuredHeight ?: 0
        }
        val screen = rootView.height.takeIf { it > 0 } ?: resources.displayMetrics.heightPixels
        // The sheet pads itself clear of the status and navigation bars.
        val bars = androidx.core.view.ViewCompat.getRootWindowInsets(this)
            ?.getInsets(androidx.core.view.WindowInsetsCompat.Type.systemBars())
        return screen - (bars?.top ?: 0) - (bars?.bottom ?: 0) - above
    }
}
