package com.supernova.launcher.ui

import android.view.View
import androidx.core.view.WindowInsetsAnimationCompat
import androidx.core.view.WindowInsetsCompat

// Nebula: how the search window comes and goes. The full-screen sheet fades
// in rising, as it did. A floating window grows out of the edge its field
// is on: down from the top, or up from the keyboard (its pivot is set where
// it is laid out, SearchController). The one on the keyboard leaves its
// translation alone: that follows the keyboard (SearchWindowRide).
internal enum class SearchWindowMotion(private val fromDp: Float, private val toDp: Float, private val small: Float) {
    SHEET(SHEET_IN_DP, SHEET_OUT_DP, 1f),
    DOWN(-WINDOW_DP, -WINDOW_DP, SMALL),
    UP(0f, 0f, SMALL);

    private val slides: Boolean get() = this != UP

    // ms: 0 and it is there at once.
    fun open(view: View, ms: Long) {
        view.animate().cancel()
        if (ms <= 0L) {
            put(view, 1f, 1f, 0f)
            return
        }
        put(view, 0f, small, view.dp(fromDp))
        val coming = view.animate().alpha(1f).scaleX(1f).scaleY(1f)
        if (slides) coming.translationY(0f)
        coming.setDuration(ms).setInterpolator(Motion.OUT).start()
    }

    fun close(view: View, ms: Long, gone: () -> Unit) {
        view.animate().cancel()
        if (ms <= 0L) {
            view.alpha = 0f
            gone()
            return
        }
        val going = view.animate().alpha(0f).scaleX(small).scaleY(small)
        if (slides) going.translationY(view.dp(toDp))
        going.setDuration(ms).setInterpolator(Motion.OUT).withEndAction(gone).start()
    }

    private fun put(view: View, alpha: Float, scale: Float, shift: Float) {
        view.alpha = alpha
        view.scaleX = scale
        view.scaleY = scale
        if (slides) view.translationY = shift
    }
}

// The sheet's rise in and sink out, a window's short slide from its edge,
// and the size a window grows from.
private const val SHEET_IN_DP = 24f
private const val SHEET_OUT_DP = 16f
private const val WINDOW_DP = 10f
private const val SMALL = 0.96f

// Nebula: the window on the keyboard rides it up and down. Its bottom
// margin takes the keyboard's end height in one step (the insets arrive
// once, SearchController.padWindow); this holds the card back by that step
// and lets it go as the keyboard moves. A ride cut short by the next (the
// keyboard turned back half way) is taken up from where the card is.
internal class SearchWindowRide(
    private val card: View,
    private val rides: () -> Boolean,
    // The keyboard has come to rest.
    private val onRest: () -> Unit
) : WindowInsetsAnimationCompat.Callback(DISPATCH_MODE_CONTINUE_ON_SUBTREE) {

    // The card's bottom on screen before the keyboard moved, and the step
    // its layout then took.
    private var from = 0
    private var held = 0f
    private var riding = false
    private var latest: WindowInsetsAnimationCompat? = null

    // How far down the ride holds the card now; 0 at rest.
    var shift = 0f
        private set

    // The keyboard is on its way up or down.
    val busy: Boolean get() = latest != null

    override fun onPrepare(animation: WindowInsetsAnimationCompat) {
        if (!ofKeyboard(animation)) return
        latest = animation
        from = card.bottom + shift.toInt()
    }

    override fun onStart(
        animation: WindowInsetsAnimationCompat,
        bounds: WindowInsetsAnimationCompat.BoundsCompat
    ): WindowInsetsAnimationCompat.BoundsCompat {
        if (animation === latest) {
            riding = rides()
            held = (from - card.bottom).toFloat()
            if (riding) hold(held) else shift = 0f
        }
        return bounds
    }

    override fun onProgress(
        insets: WindowInsetsCompat,
        running: MutableList<WindowInsetsAnimationCompat>
    ): WindowInsetsCompat {
        val keyboard = running.firstOrNull { it === latest }
        if (riding && keyboard != null) hold(held * (1f - keyboard.interpolatedFraction))
        return insets
    }

    override fun onEnd(animation: WindowInsetsAnimationCompat) {
        if (animation !== latest) return
        latest = null
        if (riding) hold(0f) else shift = 0f
        riding = false
        onRest()
    }

    // The window growing out of the search bar (SearchBarGrow) adds its own
    // move to this one before the frame is drawn.
    private fun hold(px: Float) {
        shift = px
        card.translationY = px
    }

    private fun ofKeyboard(animation: WindowInsetsAnimationCompat): Boolean =
        animation.typeMask and WindowInsetsCompat.Type.ime() != 0
}
