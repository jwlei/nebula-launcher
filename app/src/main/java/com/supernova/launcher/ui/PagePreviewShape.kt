package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Path
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.FrameLayout
import kotlin.math.roundToInt

// Nebula: the screen the home pages are on, which their pictures in Desktop
// previews are shaped as. Its size is the window's own, so it is right turned,
// on either screen of a foldable and in split screen.
internal class PreviewScreen(val width: Int, val height: Int, private val corners: ScreenCorners) {

    // That screen at pictureWidth, its corners made smaller with it.
    // plainCorner: for a corner that is square, or that Android doesn't report.
    fun picture(pictureWidth: Int, plainCorner: Float): PagePreviewShape {
        val scale = pictureWidth / width.toFloat()
        val clockwise = listOf(corners.topLeft, corners.topRight, corners.bottomRight, corners.bottomLeft)
        return PagePreviewShape(
            pictureWidth,
            (height * scale).roundToInt().coerceAtLeast(1),
            clockwise.map { if (it > 0) it * scale else plainCorner }
        )
    }

    companion object {
        fun of(window: View): PreviewScreen {
            val metrics = window.resources.displayMetrics
            return PreviewScreen(
                window.width.takeIf { it > 0 } ?: metrics.widthPixels,
                window.height.takeIf { it > 0 } ?: metrics.heightPixels,
                ScreenCorners.of(window.rootWindowInsets)
            )
        }
    }
}

// A picture's size and its corners' radii, clockwise from the top left.
internal data class PagePreviewShape(val width: Int, val height: Int, val corners: List<Float>) {

    // As Android takes them: across and down, for each corner.
    fun radii(): FloatArray = corners.flatMap { listOf(it, it) }.toFloatArray()
}

// A page's picture, or the "+". What is in it and the ripple of a press are
// kept inside the outline, which is drawn over them. accent: the outline of
// the page in view, null for any other.
@SuppressLint("ViewConstructor")
internal class PagePictureView(context: Context, shape: PagePreviewShape, accent: Int?) : FrameLayout(context) {

    private val radii = shape.radii()
    private val inside = Path()
    private val outline = GradientDrawable().apply {
        setColor(Color.TRANSPARENT)
        cornerRadii = radii
        if (accent == null) setStroke(context.dp(1), STROKE) else setStroke(context.dp(2), accent)
    }

    init {
        background = GradientDrawable().apply {
            setColor(FILL)
            cornerRadii = radii
        }
        foreground = PressScale.ripple(Color.WHITE, radii)
        PressScale.attach(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        inside.rewind()
        inside.addRoundRect(0f, 0f, w.toFloat(), h.toFloat(), radii, Path.Direction.CW)
        outline.setBounds(0, 0, w, h)
    }

    override fun dispatchDraw(canvas: Canvas) {
        val whole = canvas.save()
        canvas.clipPath(inside)
        super.dispatchDraw(canvas)
        canvas.restoreToCount(whole)
        outline.draw(canvas)
    }

    private companion object {
        const val FILL = 0x33000000
        const val STROKE = 0x66FFFFFF
    }
}
