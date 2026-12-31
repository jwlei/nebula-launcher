package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.SystemBarIcons

// Nebula: the navigation bar along the foot of a preview that shows the home
// screen's (StatusBand is the top's): the phone's own kind, the gesture
// handle or the three buttons, on the wallpaper when see-through or on its
// black band when not, light or dark as the home screen asks the system for
// (SystemBarIcons.lightNavBar). A picture laid over the dock's column, whose
// bottom edge is the screen's.
internal class NavBand(private val context: Context) : Drawable() {

    private val density = context.resources.displayMetrics.density
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG)
    private val back = Path()
    private var tall = 0
    private var buttons = false
    private var opaque = false

    // tall: the bar's height in px, 0 on a phone that shows none. buttons:
    // whether it has any, or the gesture handle alone.
    fun show(prefs: LauncherPrefs, tall: Int, buttons: Boolean) {
        this.tall = tall
        this.buttons = buttons
        opaque = !prefs.screen.transparentNav
        ink.color = if (SystemBarIcons.lightNavBar(context, prefs)) DARK_ICONS else LIGHT_ICONS
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        if (tall <= 0) return
        val foot = bounds.bottom.toFloat()
        val top = foot - tall
        if (opaque) {
            val icons = ink.color
            ink.color = Color.BLACK
            canvas.drawRect(bounds.left.toFloat(), top, bounds.right.toFloat(), foot, ink)
            ink.color = icons
        }
        if (buttons) drawButtons(canvas, (top + foot) / 2) else drawHandle(canvas, (top + foot) / 2)
    }

    private fun drawHandle(canvas: Canvas, middle: Float) {
        val wide = HANDLE_DP * density / 2
        val thick = HANDLE_THICK_DP * density / 2
        val x = bounds.exactCenterX()
        canvas.drawRoundRect(x - wide, middle - thick, x + wide, middle + thick, thick, thick, ink)
    }

    // Back, Home and Recents, a quarter of the width apart.
    private fun drawButtons(canvas: Canvas, middle: Float) {
        val half = BUTTON_DP * density / 2
        val apart = bounds.width() * BUTTONS_APART
        val home = bounds.exactCenterX()
        back.rewind()
        back.moveTo(home - apart + half, middle - half)
        back.lineTo(home - apart + half, middle + half)
        back.lineTo(home - apart - half, middle)
        back.close()
        canvas.drawPath(back, ink)
        canvas.drawCircle(home, middle, half, ink)
        canvas.drawRect(home + apart - half, middle - half, home + apart + half, middle + half, ink)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val HANDLE_DP = 108
        const val HANDLE_THICK_DP = 4
        const val BUTTON_DP = 14
        const val BUTTONS_APART = 0.25f
        // The system's dark and light navigation bar icons.
        const val DARK_ICONS = -0x23000000
        const val LIGHT_ICONS = Color.WHITE
    }
}
