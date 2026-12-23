package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.ColorFilter
import android.graphics.Outline
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.view.ViewOutlineProvider
import android.widget.FrameLayout
import androidx.core.graphics.withClip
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

// A page's picture: the wallpaper, the page on it, and an outline over both.
// What is in it and the ripple of a press are kept inside the outline.
@SuppressLint("ViewConstructor")
internal class PagePictureView(
    context: Context,
    val shape: PagePreviewShape,
    accent: Int,
    private val wallpaper: PreviewWallpaper
) : FrameLayout(context) {

    private val radii = shape.radii()
    private val inside = Path()
    private val all = RectF()
    private val outline = GradientDrawable().apply {
        setColor(Color.TRANSPARENT)
        cornerRadii = radii
        setStroke(context.dp(1), STROKE)
    }

    // Round the picture, with a little room between: its parents don't clip.
    private val ring = GradientDrawable().apply {
        setColor(Color.TRANSPARENT)
        cornerRadii = FloatArray(radii.size) { radii[it] + dp(RING_ROOM_DP) }
        setStroke(context.dp(RING_DP), accent)
    }

    // The page in view.
    var inView = false
        set(value) {
            field = value
            isSelected = value
            invalidate()
        }

    // In the hand, off the others: it has the ring too, and a shadow.
    var held = false
        set(value) {
            field = value
            elevation = if (value) dp(HELD_DP).toFloat() else 0f
            invalidate()
        }

    init {
        setWillNotDraw(false)
        foreground = PressScale.ripple(Color.WHITE, radii)
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                outline.setRoundRect(0, 0, view.width, view.height, shape.corners.max())
        }
        PressScale.attach(this)
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        all.set(0f, 0f, w.toFloat(), h.toFloat())
        inside.rewind()
        inside.addRoundRect(all, radii, Path.Direction.CW)
        outline.setBounds(0, 0, w, h)
        val out = dp(RING_ROOM_DP)
        ring.setBounds(-out, -out, w + out, h + out)
    }

    override fun onDraw(canvas: Canvas) = wallpaper.drawPage(canvas, all, inside)

    override fun dispatchDraw(canvas: Canvas) {
        canvas.withClip(inside) { super.dispatchDraw(this) }
        if (inView || held) ring.draw(canvas) else outline.draw(canvas)
    }

    companion object {
        // From the picture's edge to the ring's outer one.
        const val RING_ROOM_DP = 5
        private const val RING_DP = 3
        private const val HELD_DP = 12
        private const val STROKE = 0x47FFFFFF
    }
}

// The picture in a page's column, which is its first child.
internal val View.pagePicture: PagePictureView? get() = (this as? ViewGroup)?.getChildAt(0) as? PagePictureView

// The place a held page would land in, drawn under the pages.
internal class PreviewSlot(context: Context) : Drawable() {

    private val shape = GradientDrawable().apply {
        setColor(FILL)
        setStroke(context.dp(2), STROKE)
    }
    private var shown = false

    // Where the column's picture lies once the column has gone `by`.
    fun show(column: View, by: PreviewOffset) {
        val picture = column.pagePicture ?: return
        val left = column.left + picture.left + by.x
        val top = column.top + picture.top + by.y
        shape.cornerRadii = picture.shape.radii()
        shape.setBounds(left, top, left + picture.width, top + picture.height)
        shown = true
        invalidateSelf()
    }

    fun hide() {
        shown = false
        invalidateSelf()
    }

    override fun draw(canvas: Canvas) {
        if (shown) shape.draw(canvas)
    }

    override fun setAlpha(alpha: Int) = Unit

    override fun setColorFilter(filter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val FILL = 0x14FFFFFF
        const val STROKE = 0x66FFFFFF
    }
}
