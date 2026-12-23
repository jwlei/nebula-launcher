package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Typeface
import android.text.TextUtils
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.isVisible
import com.supernova.launcher.AppFormat
import com.supernova.launcher.R
import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import com.supernova.launcher.widget.FolderWidgetSettings.Side

// Nebula: a Folder widget's header: the folder's name and, where folders
// show it, how many apps it holds, as on an open folder's card; at the
// widget's top or foot, on either side or in the middle (HeaderAt).
@SuppressLint("ViewConstructor")
internal class FolderWidgetHeader(context: Context) : LinearLayout(context) {

    private val name = line(R.dimen.text_body).apply {
        typeface = Typeface.DEFAULT_BOLD
        ellipsize = TextUtils.TruncateAt.END
        ViewCompat.setAccessibilityHeading(this, true)
    }
    private val count = line(R.dimen.text_secondary).apply {
        setPaddingRelative(resources.getDimensionPixelSize(R.dimen.space_sm), 0, 0, 0)
    }

    init {
        orientation = HORIZONTAL
        addView(name)
        addView(count)
    }

    // count: null for none.
    fun show(title: String, apps: Int?, at: HeaderAt) {
        name.text = title
        count.text = apps?.let { AppFormat.number(context, it) }
        count.isVisible = apps != null
        gravity = Gravity.CENTER_VERTICAL or when (at.side) {
            Side.START -> Gravity.START
            Side.CENTER -> Gravity.CENTER_HORIZONTAL
            Side.END -> Gravity.END
        }
        // Its gap is towards the icons.
        val side = resources.getDimensionPixelSize(R.dimen.space_xs)
        val gap = resources.getDimensionPixelSize(R.dimen.space_sm)
        setPaddingRelative(side, if (at.top) 0 else gap, side, if (at.top) gap else 0)
    }

    fun wear(text: Int) {
        name.setTextColor(text)
        count.setTextColor(ColorUtils.setAlphaComponent(text, COUNT_ALPHA))
    }

    // A long name gives way to the count, not the count to the name.
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        if (count.isVisible) count.measure(any, any)
        val taken = paddingLeft + paddingRight + if (count.isVisible) count.measuredWidth else 0
        name.maxWidth = (MeasureSpec.getSize(widthMeasureSpec) - taken).coerceAtLeast(0)
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun line(size: Int) = TextView(context).apply {
        maxLines = 1
        setTextSize(TypedValue.COMPLEX_UNIT_PX, resources.getDimension(size))
        textAlignment = View.TEXT_ALIGNMENT_VIEW_START
    }

    private companion object {
        // As the count on the folder's card (FolderPopup).
        const val COUNT_ALPHA = 0xB3
    }
}
