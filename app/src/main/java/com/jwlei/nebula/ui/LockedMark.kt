package com.jwlei.nebula.ui

import android.content.res.ColorStateList
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.doOnLayout
import com.jwlei.nebula.R

// Nebula: what a lock blocks, as its menu draws it (LockedLook): its icon and
// label fainter, a padlock at the row's end or on the corner of an icon alone,
// or both, the padlock then as faint as the icon. It takes its tap as ever, and
// a screen reader says it is locked.
internal object LockedMark {

    // strength: what a dimmed one keeps of its own.
    fun on(action: View, look: LockedLook, strength: Float, ink: Int) {
        ViewCompat.setStateDescription(action, action.context.getString(R.string.edit_layout_locked))
        // As quiet as a dimmed row's icon, which starts out fainter than the label.
        val quiet = Color.alpha(ink) * MenuIcon.IMAGE_ALPHA / OPAQUE
        val mark = if (look.dims) ColorUtils.setAlphaComponent(ink, quiet) else ink
        if (action is LinearLayout) {
            // Its parts, not the row: that would fade a pill's own plate.
            if (look.dims) action.children.forEach { it.alpha *= strength }
            if (look.padlock) atEnd(action, mark, if (look.dims) strength else 1f)
        } else {
            if (look.dims) action.alpha = strength
            if (look.padlock) onCorner(action, mark)
        }
    }

    private fun atEnd(row: LinearLayout, ink: Int, strength: Float) {
        val context = row.context
        // The label takes the room left, as beside a fold's chevron (MenuFolds).
        row.getChildAt(1).layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        val padlock = ImageView(context).apply {
            setImageResource(R.drawable.ic_padlock)
            imageTintList = ColorStateList.valueOf(ink)
            alpha = strength
            importantForAccessibility = View.IMPORTANT_FOR_ACCESSIBILITY_NO
        }
        val size = context.dp(SIZE_DP)
        row.addView(padlock, LinearLayout.LayoutParams(size, size).apply {
            gravity = Gravity.CENTER_VERTICAL
            marginStart = context.dp(GAP_DP)
        })
    }

    private fun onCorner(icon: View, ink: Int) {
        val padlock = AppCompatResources.getDrawable(icon.context, R.drawable.ic_padlock)?.mutate() ?: return
        padlock.setTint(ink)
        icon.doOnLayout {
            val size = it.context.dp(CORNER_DP)
            val edge = it.context.dp(CORNER_IN_DP)
            val left = if (it.layoutDirection == View.LAYOUT_DIRECTION_RTL) edge else it.width - edge - size
            padlock.setBounds(left, it.height - edge - size, left + size, it.height - edge)
            it.overlay.add(padlock)
        }
    }

    private const val OPAQUE = 255
    private const val SIZE_DP = 16
    private const val GAP_DP = 12
    private const val CORNER_DP = 13
    private const val CORNER_IN_DP = 6
}
