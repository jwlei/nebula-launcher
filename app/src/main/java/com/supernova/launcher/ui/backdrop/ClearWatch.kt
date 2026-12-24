package com.supernova.launcher.ui.backdrop

import android.view.View
import android.view.ViewTreeObserver

// Nebula: a picture of the wallpaper is due, and something is open over the
// home screen (the drawer, a menu) or has its focus. Waits for it to be clear
// again: looked at as the home screen draws, and as it gets the focus back, so
// nothing runs while nothing changes.
internal class ClearWatch(
    private val decor: View,
    private val clear: () -> Boolean,
    private val then: () -> Unit
) : ViewTreeObserver.OnPreDrawListener, ViewTreeObserver.OnWindowFocusChangeListener {

    private var observer: ViewTreeObserver? = null

    fun start() {
        if (observer?.isAlive == true) return
        observer = decor.viewTreeObserver.also {
            it.addOnPreDrawListener(this)
            it.addOnWindowFocusChangeListener(this)
        }
    }

    fun stop() {
        observer?.takeIf { it.isAlive }?.let {
            it.removeOnPreDrawListener(this)
            it.removeOnWindowFocusChangeListener(this)
        }
        observer = null
    }

    override fun onPreDraw(): Boolean {
        look()
        return true
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) = look()

    private fun look() {
        if (!clear()) return
        stop()
        then()
    }
}
