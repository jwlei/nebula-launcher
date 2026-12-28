package com.supernova.launcher.ui

import android.animation.ValueAnimator
import android.view.View
import androidx.core.animation.doOnEnd

// Nebula: the outline that stays in the place a home screen item is dragged
// from, until it is let go (LiveDragController). It is its page's background,
// so an icon that moves into the place lies over it.
internal class DragOrigin {

    private var make: (() -> ItemRing)? = null

    // The page's views that have it now: two with infinite scroll.
    private val shown = HashMap<View, ItemRing>()
    private var opacity = 0f
    private var fade: ValueAnimator? = null

    fun show(ms: Long, make: () -> ItemRing) {
        clear()
        this.make = make
        fadeTo(OPACITY, ms) {}
    }

    // Every frame of the drag: its page can be made anew under it, or go to
    // another view.
    fun follow(pages: List<View>) {
        val make = make ?: return
        (shown.keys - pages.toSet()).forEach(::takeOff)
        // Only a page new to it is touched: drawing one anew each frame would
        // keep the frames coming.
        pages.filter { it !in shown }.forEach { page ->
            shown[page] = make().also {
                it.set(0f, opacity)
                page.background = it
            }
        }
    }

    // Let go: it fades as the item goes where it goes.
    fun leave(ms: Long) = fadeTo(0f, ms, ::clear)

    fun clear() {
        fade.also { fade = null }?.cancel()
        shown.keys.toList().forEach(::takeOff)
        make = null
        opacity = 0f
    }

    private fun takeOff(page: View) {
        if (page.background === shown.remove(page)) page.background = null
    }

    private fun fadeTo(to: Float, ms: Long, there: () -> Unit) {
        fade.also { fade = null }?.cancel()
        if (ms <= 0L || opacity == to) {
            set(to)
            there()
            return
        }
        fade = ValueAnimator.ofFloat(opacity, to).apply {
            duration = ms
            interpolator = Motion.OUT
            addUpdateListener { set(it.animatedValue as Float) }
            doOnEnd {
                if (fade === it) {
                    fade = null
                    there()
                }
            }
            start()
        }
    }

    private fun set(opacity: Float) {
        this.opacity = opacity
        shown.values.forEach { it.set(0f, opacity) }
    }

    private companion object {
        const val OPACITY = 0.4f
    }
}
