package com.supernova.launcher.ui.settings.preview

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.widget.FrameLayout
import androidx.core.graphics.withClip
import com.supernova.launcher.data.StackStyle
import com.supernova.launcher.ui.StackDots

// Nebula: the Widget stack the widget on a widget's page is in: its style,
// how many it holds and which of them this one is, and what its background
// is drawn with.
class ShownStack(val style: StackStyle, val count: Int, val index: Int, val panelColor: Int, val cornerDp: Int)

// Nebula: the stack round the widget in its page's preview
// (WidgetPagePreview), drawn as the home screen draws it (WidgetStackView):
// its background, its padding and its dots. Nothing round a widget alone.
@android.annotation.SuppressLint("ViewConstructor") // Only ever made in code.
internal class StackFrame(context: Context) : FrameLayout(context) {

    private val dots = StackDots(this)
    private val panel = Paint(Paint.ANTI_ALIAS_FLAG)
    private val density = resources.displayMetrics.density
    private var stack: ShownStack? = null

    init {
        setWillNotDraw(false)
        // A widget's background shadow falls past it.
        clipChildren = false
        clipToPadding = false
    }

    fun show(next: ShownStack?) {
        stack = next
        val inset = inset(next, density)
        setPadding(inset, inset, inset, inset)
        if (next != null) {
            panel.color = next.panelColor
            panel.alpha = next.style.backgroundAlpha * ALPHA_MAX / StackStyle.MAX_ALPHA
        }
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val shown = stack?.takeIf { it.style.backgroundAlpha > 0 } ?: return
        val corner = shown.cornerDp * density
        canvas.drawRoundRect(0f, 0f, width.toFloat(), height.toFloat(), corner, corner, panel)
    }

    // A stack cuts its widgets at the edges of its padding.
    override fun dispatchDraw(canvas: Canvas) {
        val shown = stack ?: return super.dispatchDraw(canvas)
        canvas.withClip(paddingLeft, paddingTop, width - paddingRight, height - paddingBottom) {
            super.dispatchDraw(canvas)
        }
        if (shown.style.indicator == StackStyle.Indicator.NONE) return
        val top = shown.style.indicator == StackStyle.Indicator.DOTS_TOP
        dots.draw(canvas, shown.count, shown.index, top)
    }

    companion object {
        private const val ALPHA_MAX = 255

        // The stack's padding on each side, in px.
        fun inset(stack: ShownStack?, density: Float): Int = ((stack?.style?.paddingDp ?: 0) * density).toInt()
    }
}
