package com.jwlei.nebula.ui.settings.preview

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.View
import androidx.core.graphics.ColorUtils
import com.jwlei.nebula.ui.settings.Measure

// Nebula: the mark a preview draws over itself while a spacing bar moves: a
// dotted line at both edges of the stretch of the screen the bar sets, and
// nothing between them, so what is there stays in sight. No number (the row
// has it) and no words. The lines lie on the preview's picture, which is what
// has the stretch: its own, or the end of the home screen it shows for as long
// as the mark does (HomeEnd). Everything is worked out in place(), so drawing
// makes nothing new.
// onShown: how much of it shows now, 0 to 1, at each change.
internal class MeasureMark(private val host: View, private val onShown: (Float) -> Unit) {

    private val density = host.resources.displayMetrics.density

    // The measure it shows; null while it shows none.
    var measure: Measure? = null
        private set

    private val fade = MarkFade(host) { shown ->
        if (shown <= 0f) measure = null
        onShown(shown)
    }

    // White dots on a slightly larger dark one each, to be seen on any
    // wallpaper.
    private val dot = dotPaint(Color.WHITE, DOT_DP)
    private val rim = dotPaint(Color.BLACK, DOT_DP + 2 * RIM_DP)

    // What place() worked out: x and y of each dot, line by line.
    private var lines: List<FloatArray> = emptyList()

    private fun dotPaint(color: Int, dp: Float) = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        this.color = color
        strokeWidth = dp * density
        strokeCap = Paint.Cap.ROUND
    }

    // At once, and for as long as nothing lets it go.
    fun show(measure: Measure) {
        this.measure = measure
        fade.show()
    }

    // Let go: it stays a moment, then fades over ms (0: goes at once).
    fun fade(ms: Long) {
        if (measure != null) fade.leave(ms)
    }

    // Gone at once: its preview has left the screen.
    fun drop() = fade.drop()

    // lit: where its stretch is in the host's picture, the two sides' or one
    // across; none where the screen as set has no such stretch, and nothing
    // is drawn.
    fun place(lit: List<Band>) {
        val half = rim.strokeWidth / 2
        val card = Band(half, half, host.width - half, host.height - half)
        lines = BandPlace.edges(lit).map { BandPlace.dots(it, STEP_DP * density, card) }
        host.invalidate()
    }

    fun draw(canvas: Canvas) {
        val shown = fade.shown
        if (shown <= 0f) return
        rim.color = ColorUtils.setAlphaComponent(Color.BLACK, (RIM_ALPHA * shown).toInt())
        dot.color = ColorUtils.setAlphaComponent(Color.WHITE, (OPAQUE * shown).toInt())
        lines.forEach { canvas.drawPoints(it, rim) }
        lines.forEach { canvas.drawPoints(it, dot) }
    }

    private companion object {
        const val DOT_DP = 2f
        const val RIM_DP = 0.75f
        const val STEP_DP = 5f
        const val OPAQUE = 255
        const val RIM_ALPHA = 0x99
    }
}
