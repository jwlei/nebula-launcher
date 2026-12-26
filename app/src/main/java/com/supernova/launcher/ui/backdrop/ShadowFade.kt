package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.view.View
import kotlin.math.roundToInt

// Nebula: a view whose background paints a shadow (ShadowPainter) fades itself.
// Faded by the system it is drawn into a layer as large as its bounds, which
// cut the shadow off all round and left its corners alone, a box round the dock
// (#16). Its own layer has room for the shadow. Still one layer, and not each
// part faded by itself, which would show the background through the icons on it.
//
// The view hands both its overrides over: onSetAlpha to fadesItself, draw to
// drawFaded. Both ask the background as it is now, so they never disagree. One
// with no such shadow is left to the system, which fades a lift (elevation) too.
internal val View.fadesItself: Boolean get() = shadowReach > 0f

internal inline fun View.drawFaded(canvas: Canvas, drawWhole: (Canvas) -> Unit) {
    val reach = shadowReach
    if (reach <= 0f || alpha >= 1f) {
        drawWhole(canvas)
        return
    }
    if (alpha <= 0f) return
    val layer = canvas.saveLayerAlpha(
        -reach, -reach, width + reach, height + reach, (alpha * FADE_OPAQUE).roundToInt()
    )
    drawWhole(canvas)
    canvas.restoreToCount(layer)
}

// How far past the view's bounds its background's shadow shows; 0 for none.
internal val View.shadowReach: Float get() = (background as? BackdropDrawable)?.shadow?.reachPx ?: 0f

internal const val FADE_OPAQUE = 255
