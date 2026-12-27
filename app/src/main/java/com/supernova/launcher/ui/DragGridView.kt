package com.supernova.launcher.ui

import android.content.Context
import android.util.AttributeSet
import android.view.View

// The drag grid: what a page shows while an item is moved or resized over it.
// A page carries two of these, fed together (DragGridOverlay): the grid's dots
// under the page's items (DragDotsView), and over them the frame of what
// the drop will do (DropFrameView). Both span the whole page rather than just
// the canvas, so nothing is cut off at the grid's outer edge. The dragged
// picture floats above both in DragLayer. This is what the two share: a layer
// that takes no touches and fades in and out.
abstract class DragGridView(context: Context, attrs: AttributeSet?) : View(context, attrs) {

    protected val density: Float = resources.displayMetrics.density

    // Between the first show and dismiss().
    protected var showing = false
        private set

    init {
        // Draw-only: touches go to the page's items and canvas.
        isClickable = false
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
        visibility = INVISIBLE
    }

    // Fades in over `fadeMs` (0 shows it at once), unless it already shows.
    protected fun appear(fadeMs: Long) {
        if (showing) return
        showing = true
        animate().cancel()
        // Caught mid fade-out, it fades back in from where it is.
        if (visibility != VISIBLE) {
            alpha = 0f
            visibility = VISIBLE
        }
        if (fadeMs > 0L) animate().alpha(1f).setDuration(fadeMs).setInterpolator(Motion.OUT).start() else alpha = 1f
    }

    // Fades out over `fadeMs` (0 hides it at once).
    fun dismiss(fadeMs: Long) {
        if (!showing) return
        showing = false
        animate().cancel()
        if (fadeMs > 0L && isShown) {
            animate().alpha(0f).setDuration(fadeMs).setInterpolator(Motion.OUT)
                .withEndAction { if (!showing) clear() }.start()
        } else {
            clear()
        }
    }

    // Faded as it is drawn, not through a layer: a layer is cut at the view's
    // bounds, and the grid goes on past them to the screen's edges.
    override fun hasOverlappingRendering() = false

    protected open fun clear() {
        visibility = INVISIBLE
    }
}
