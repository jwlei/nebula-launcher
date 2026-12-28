package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View
import com.supernova.launcher.R

// Nebula: the thin rule between the favorites row and the app list, half as
// wide as the row, whatever the columns. Its parent centres it.
class DrawerRule @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {
    init {
        setBackgroundResource(R.drawable.bg_drawer_divider)
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) = setMeasuredDimension(
        MeasureSpec.getSize(widthMeasureSpec) / 2, getDefaultSize(suggestedMinimumHeight, heightMeasureSpec)
    )
}
