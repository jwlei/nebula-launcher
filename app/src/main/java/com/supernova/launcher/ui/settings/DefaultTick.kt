package com.supernova.launcher.ui.settings

import android.graphics.drawable.GradientDrawable
import android.widget.SeekBar
import androidx.core.view.doOnLayout

// Nebula: a short mark on a settings bar where its default sits, drawn in
// the bar's overlay while the value is elsewhere, so a bar shows how far it
// has moved and where to go back to (E2). Hidden at the default, where the
// thumb already stands.
class DefaultTick(private val seek: SeekBar, color: Int) {
    private val density = seek.resources.displayMetrics.density
    private val mark = GradientDrawable().apply {
        setColor(color)
        cornerRadius = density
    }
    private var fraction: Float? = null

    // The default's place along the bar, 0 to 1, or null for none.
    fun show(fraction: Float?) {
        this.fraction = fraction
        seek.overlay.remove(mark)
        if (fraction == null) return
        seek.doOnLayout { place() }
    }

    private fun place() {
        val at = fraction ?: return
        val track = seek.width - seek.paddingLeft - seek.paddingRight
        if (track <= 0) return
        val x = seek.paddingLeft + (at.coerceIn(0f, 1f) * track).toInt()
        val half = (WIDTH_DP * density / 2).toInt().coerceAtLeast(1)
        val height = (HEIGHT_DP * density).toInt()
        val top = (seek.height - height) / 2
        mark.setBounds(x - half, top, x + half, top + height)
        seek.overlay.remove(mark)
        seek.overlay.add(mark)
    }

    companion object {
        private const val WIDTH_DP = 2f
        private const val HEIGHT_DP = 14f

        // Where default sits on a bar from min to max; null when it is off
        // the bar or is the value now, so no mark shows.
        fun fractionOf(default: Int, value: Int, min: Int, max: Int): Float? =
            if (default == value || max <= min || default !in min..max) null
            else (default - min).toFloat() / (max - min)
    }
}
