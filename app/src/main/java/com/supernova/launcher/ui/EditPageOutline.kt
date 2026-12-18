package com.supernova.launcher.ui

import android.animation.Animator
import android.animation.AnimatorListenerAdapter
import android.animation.ValueAnimator
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.LayerDrawable
import android.view.View
import kotlin.math.roundToInt

// Nebula: a line around the home page while edit mode holds it shrunk, so the
// page can be told from the wallpaper around it. It is the page's foreground:
// it stays in place while the pages turn inside it, and shrinks with the page,
// so its widths are worked out for the scale the page ends at. A light line
// between two dark hairlines, which shows on a pale wallpaper and a dark one.
class EditPageOutline(private val page: View) {

    private var fade: ValueAnimator? = null

    // The page ends at scale: the line fades in as the page shrinks to it.
    fun show(scale: Float, durationMs: Long) {
        val density = page.resources.displayMetrics.density
        val edge = onScreen(EDGE_DP * density, scale)
        val line = onScreen(LINE_DP * density, scale)
        val corner = CORNER_DP * density / scale.coerceAtLeast(SMALLEST)
        val outline = LayerDrawable(
            arrayOf(ring(DARK, line + 2 * edge, corner), ring(LIGHT, line, corner - edge))
        )
        outline.setLayerInset(1, edge, edge, edge, edge)
        // It goes on from where the last one was, when edit mode opens again while it fades.
        outline.alpha = page.foreground?.alpha ?: 0
        page.foreground = outline
        fadeTo(outline, SOLID, durationMs)
    }

    fun hide(durationMs: Long) {
        val outline = page.foreground ?: return
        fadeTo(outline, 0, durationMs) { if (page.foreground === outline) page.foreground = null }
    }

    private fun fadeTo(outline: Drawable, alpha: Int, durationMs: Long, end: () -> Unit = {}) {
        fade?.cancel()
        fade = ValueAnimator.ofInt(outline.alpha, alpha).apply {
            duration = durationMs
            addUpdateListener { outline.alpha = it.animatedValue as Int }
            addListener(object : AnimatorListenerAdapter() {
                override fun onAnimationEnd(animation: Animator) {
                    if (fade === animation) {
                        fade = null
                        end()
                    }
                }
            })
            start()
        }
    }

    private fun ring(color: Int, width: Int, corner: Float) = GradientDrawable().apply {
        setColor(Color.TRANSPARENT)
        setStroke(width, color)
        cornerRadius = corner.coerceAtLeast(0f)
    }

    companion object {
        private const val LINE_DP = 1.5f
        private const val EDGE_DP = 0.75f
        private const val CORNER_DP = 18f
        private const val LIGHT = 0xE6FFFFFF.toInt()
        private const val DARK = 0x59000000
        private const val SOLID = 255
        private const val SMALLEST = 0.1f

        // The width to give a line on a view drawn at scale, for it to show
        // as px wide; never less than one pixel of the view.
        fun onScreen(px: Float, scale: Float): Int = (px / scale.coerceAtLeast(SMALLEST)).roundToInt().coerceAtLeast(1)
    }
}
