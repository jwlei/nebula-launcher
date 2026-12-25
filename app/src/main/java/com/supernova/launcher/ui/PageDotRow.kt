package com.supernova.launcher.ui

import android.graphics.Canvas
import android.graphics.Paint
import android.view.View

// Nebula: the page indicator's DOTS as drawn, out of PageIndicatorView: a dot a
// page, the home page's a small house where it is marked, and the current
// page's mark over them. paint: in the indicator's color.
internal class PageDotRow(private val view: View, private val paint: Paint) {
    private val house = HouseMark()
    private val currentHouse = HouseMark()

    // home: the page to mark, null for none.
    fun draw(canvas: Canvas, pageCount: Int, scroll: Float, home: Int?) {
        val density = view.resources.displayMetrics.density
        val (radius, firstX, spacing) = PageIndicatorMath.dotRow(pageCount, view.width.toFloat(), density)
        val y = view.height / 2f
        val alpha = paint.alpha
        val homeDot = PageIndicatorMath.homeDot(home, pageCount)
        paint.alpha = (alpha * INACTIVE_ALPHA).toInt()
        for (i in 0 until pageCount) {
            val x = firstX + i * spacing
            if (i == homeDot) {
                house.draw(canvas, x, y, radius * HOUSE_SCALE, paint)
            } else {
                canvas.drawCircle(x, y, radius, paint)
            }
        }
        // The current page's, turning into the house as it gets there.
        val at = PageIndicatorMath.wrapped(scroll, pageCount)
        val x = firstX + at * spacing
        val size = radius * PageIndicatorMath.CIRCLE_CURRENT_SCALE
        val housing = homeDot?.let { PageIndicatorMath.homeShare(at, it) } ?: 0f
        if (housing < 1f) {
            paint.alpha = (alpha * (1f - housing)).toInt()
            canvas.drawCircle(x, y, size, paint)
        }
        if (housing > 0f) {
            paint.alpha = (alpha * housing).toInt()
            currentHouse.draw(canvas, x, y, size, paint)
        }
    }

    private companion object {
        // Launcher3's resting dots are half their color.
        const val INACTIVE_ALPHA = 0.5f

        // A resting house is a little over a dot's size: its corners leave it
        // looking smaller than the round.
        const val HOUSE_SCALE = 1.25f
    }
}
