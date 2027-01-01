package com.jwlei.nebula.ui.backdrop

import android.os.Build
import android.os.CancellationSignal
import android.view.View
import android.view.Window
import android.view.WindowInsets
import android.view.WindowInsetsAnimationControlListener
import android.view.WindowInsetsAnimationController
import androidx.annotation.RequiresApi

// Nebula: the status bar off the screen while the wallpaper's picture is taken
// (BackdropCapture), so that its clock and icons aren't in it. A workaround:
// Android lets no launcher read the wallpaper without access to all files, which
// Nebula doesn't ask for, so the picture is a screenshot, with all that is on the
// screen. The bar goes at once, not with Android's own fade, and the window
// is laid out as if it were there, so nothing moves. Where it doesn't go in
// time, BarFill paints over what it draws.
@RequiresApi(Build.VERSION_CODES.R)
internal class CaptureBar {

    private var held: Window? = null
    private var asking: CancellationSignal? = null

    // then: once the bar is gone, or won't go. Not after show().
    fun hide(window: Window, then: () -> Unit) {
        val decor = window.decorView
        val controller = window.insetsController
        // Hidden already, by the user's own setting: nothing to bring back.
        if (controller == null || !isShown(decor)) return then()
        val ask = CancellationSignal()
        held = window
        asking = ask
        keepRoom(decor)
        val late = Runnable { ask.cancel() }
        var told = false
        fun tell() {
            decor.removeCallbacks(late)
            if (!told && asking === ask) {
                told = true
                then()
            }
        }
        controller.controlWindowInsetsAnimation(BAR, 0, null, ask, object : WindowInsetsAnimationControlListener {
            override fun onReady(animation: WindowInsetsAnimationController, types: Int) {
                animation.finish(false)
                tell()
            }

            override fun onFinished(animation: WindowInsetsAnimationController) = Unit

            override fun onCancelled(animation: WindowInsetsAnimationController?) = tell()
        })
        if (!told) decor.postDelayed(late, LATE_MS)
    }

    fun show() {
        val window = held ?: return
        held = null
        asking?.let {
            asking = null
            it.cancel()
        }
        window.insetsController?.show(BAR)
    }

    // The room the bar had, until insets come with it back.
    private fun keepRoom(decor: View) = decor.setOnApplyWindowInsetsListener { view, now ->
        val shown = now.isVisible(BAR)
        if (shown && held == null) view.setOnApplyWindowInsetsListener(null)
        view.onApplyWindowInsets(if (shown) now else now.withBar())
    }

    private fun WindowInsets.withBar(): WindowInsets = WindowInsets.Builder(this)
        .setInsets(BAR, getInsetsIgnoringVisibility(BAR))
        .setVisible(BAR, true)
        .build()

    companion object {
        private val BAR = WindowInsets.Type.statusBars()
        // Another window may have the say over the bar, and never answer.
        private const val LATE_MS = 300L

        // By what the system says, whatever room is kept.
        fun isShown(decor: View): Boolean = decor.rootWindowInsets?.isVisible(BAR) == true
    }
}
