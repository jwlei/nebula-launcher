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

    // The screen's height, less the sheet's room for the status bar, less
    // the views above this one in its parent.
    private fun maxHeight(): Int {
        val parent = parent as? android.view.ViewGroup ?: return 0
        val above = (0 until parent.indexOfChild(this)).sumOf { i ->
            parent.getChildAt(i).takeIf { it.visibility != View.GONE }?.measuredHeight ?: 0
        }
        val screen = resources.displayMetrics.heightPixels
        return (screen * SHEET_SHARE).toInt() - above
    }

    private companion object {
        // Bottom sheets stop short of the status bar.
        const val SHEET_SHARE = 0.9f
    }
}
