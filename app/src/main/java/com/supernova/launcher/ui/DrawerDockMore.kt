package com.supernova.launcher.ui

import android.content.Context
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.TextView
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R

// Nebula: the drawer dock's "+n" in the panel's end corner while n entries
// wait past the columns (DrawerDock.overflow), so they aren't silently out
// of sight. Made and painted here for the dock (DrawerDockRow) and its
// settings preview alike.
object DrawerDockMore {

    private const val TEXT_SP = 11f
    private const val PAD_H_DP = 6
    private const val HEIGHT_DP = 18
    private const val PLATE_ALPHA = 0x33

    fun chip(context: Context): TextView = TextView(context).apply {
        visibility = View.GONE
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, TEXT_SP)
        val padH = context.dp(PAD_H_DP)
        setPadding(padH, 0, padH, 0)
        minHeight = context.dp(HEIGHT_DP)
        contentDescription = context.getString(R.string.drawer_dock_more_description)
        SpokenRole.button(this)
    }

    // In the panel's top end corner.
    fun params() = FrameLayout.LayoutParams(
        ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.END
    )

    // Shown for count above 0, in the dock's text colour on a plate of it.
    fun paint(chip: TextView, count: Int, textColor: Int) {
        chip.visibility = if (count > 0) View.VISIBLE else View.GONE
        if (count <= 0) return
        val context = chip.context
        chip.text = context.getString(R.string.drawer_dock_more, count)
        // Its name hides the "+3" from a screen reader, so the name counts them.
        chip.contentDescription = context.resources.getQuantityString(R.plurals.drawer_dock_more_count, count, count)
        chip.setTextColor(textColor)
        chip.background = GradientDrawable().apply {
            cornerRadius = context.dp(HEIGHT_DP).toFloat()
            setColor(ColorUtils.setAlphaComponent(textColor, PLATE_ALPHA))
        }
    }
}
