package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import androidx.appcompat.content.res.AppCompatResources
import com.supernova.launcher.R

// Nebula: while an icon is held in the drawer, a half circle hangs from the
// top of the list with a house in it: holding there takes the icon on to the
// home screen. Faint until the finger is there. Drawn in the host's overlay,
// over everything and touching nothing.
class HomeDropMark(private val host: ViewGroup, private val list: View) {

    private val context get() = host.context

    private val mark = Dome(context.dp(ICON_DP), AppCompatResources.getDrawable(context, R.drawable.ic_home_house))

    private var shown = false

    fun show() {
        val width = context.dp(WIDTH_DP)
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        val listAt = IntArray(2).also(list::getLocationOnScreen)
        val left = listAt[0] - hostAt[0] + (list.width - width) / 2
        val top = listAt[1].coerceAtLeast(0) - hostAt[1]
        mark.setBounds(left, top, left + width, top + width / 2)
        armed(false)
        if (!shown) host.overlay.add(mark)
        shown = true
    }

    // The finger is where a hold takes it home.
    fun armed(on: Boolean) {
        mark.alpha = if (on) ARMED_ALPHA else RESTING_ALPHA
        host.invalidate()
    }

    fun hide() {
        host.overlay.remove(mark)
        shown = false
    }

    // The lower half of a circle as wide as its bounds, its flat side on
    // the top edge, and the house in the middle of what shows.
    private class Dome(private val iconSize: Int, icon: Drawable?) : Drawable() {
        private val house = icon?.mutate()?.apply { setTint(ICON_COLOR) }
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = PLATE_COLOR }
        private val oval = RectF()
        private var shade = ARMED_ALPHA

        override fun draw(canvas: Canvas) {
            val box = bounds
            oval.set(box.left.toFloat(), box.top - box.height().toFloat(), box.right.toFloat(), box.bottom.toFloat())
            paint.alpha = Color.alpha(PLATE_COLOR) * shade / FULL
            canvas.drawArc(oval, 0f, HALF_TURN, true, paint)
            house?.let {
                val left = box.centerX() - iconSize / 2
                val top = box.top + (box.height() - iconSize) / 2
                it.setBounds(left, top, left + iconSize, top + iconSize)
                it.alpha = shade
                it.draw(canvas)
            }
        }

        override fun setAlpha(alpha: Int) {
            shade = alpha
            invalidateSelf()
        }

        override fun setColorFilter(colorFilter: ColorFilter?) = Unit

        @Deprecated("Deprecated in Drawable")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private companion object {
        const val WIDTH_DP = 112
        const val ICON_DP = 28
        const val PLATE_COLOR = 0x66000000
        const val ICON_COLOR = 0xFFFFFFFF.toInt()
        const val RESTING_ALPHA = 140
        const val ARMED_ALPHA = 255
        const val FULL = 255
        const val HALF_TURN = 180f
    }
}
