package com.supernova.launcher.ui.backdrop

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import androidx.annotation.RequiresApi
import androidx.core.graphics.withClip
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Nebula: a surface's shape and colour, as the GradientDrawable it replaces,
// with its part of the blurred wallpaper (Backdrop) drawn under the colour,
// clipped to the shape. It stays a GradientDrawable, so the code that
// recolours a surface in place (background as? GradientDrawable) still does.
// Drawn only while blur is on for the surface and its colour lets some
// wallpaper through: an opaque colour hides it, and a clear one (a
// wireframe bar, a card without its plate) has nothing to blur behind,
// except the home screen's, whose clear colour is the blurred wallpaper
// itself (clearToo). unblurred: the picture as taken, even at strength 0
// (the Style sheet's stage, which shows the wallpaper a sample stands on).
class BackdropDrawable(
    private val surface: SurfaceId,
    private val clearToo: Boolean = false,
    private val unblurred: Boolean = false
) : GradientDrawable() {

    // A strength (0-100) to draw at instead of the surface's pref: the
    // settings previews, which show a slider's value before it is saved.
    var strength: Int? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    // The border that fades the surface away (SurfaceBorder); null for none.
    var fade: EdgeFade? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }

    // The view this draws on, when its callback isn't it: a layer of a
    // LayerDrawable (the Style sheet's stage) calls back to the layer.
    var host: View? = null

    // Where the screen is drawn: null, at this view's place on it; else
    // stood in for by stage (a settings preview), as stageMap places it.
    var stage: View? = null
    var stageMap: StageMap = StageMap.CENTER

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val area = RectF()
    private val whole = RectF()
    private val screen = RectF()
    private val at = IntArray(2)
    private val corner = FloatArray(2)
    private val toScreen = Matrix()
    private val fromScreen = Matrix()
    private val stageToScreen = Matrix()
    private val screenToStage = Matrix()

    override fun draw(canvas: Canvas) {
        val edges = fade ?: return drawSurface(canvas)
        whole.set(bounds)
        val layer = canvas.saveLayer(whole, null)
        drawSurface(canvas)
        edges.erase(canvas, whole, cornerRadii?.max() ?: cornerRadius)
        canvas.restoreToCount(layer)
    }

    // A faded edge casts no shadow: it would draw the edge again.
    override fun getOutline(outline: Outline) {
        super.getOutline(outline)
        if (fade != null) outline.alpha = 0f
    }

    private fun drawSurface(canvas: Canvas) {
        val view = host ?: callback as? View
        if (view != null) Backdrop.track(view)
        val blur = strength ?: BackdropStrength.of(Backdrop.prefs, surface)
        if (view != null && drawsPicture(blur) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val context = view.context
            val picture = Backdrop.picture(context, blur)
            when {
                picture != null -> drawBackdrop(canvas, view, picture, Backdrop.screenWidth, Backdrop.screenHeight)
                // A preview without a capture: the sample wallpaper.
                stage != null && Backdrop.knownMissing -> {
                    val sample = SampleWallpaper.saved(context)
                    val stand = SampleWallpaper.picture(context, blur, Backdrop.redraw)
                    drawBackdrop(canvas, view, stand, sample.screenWidth, sample.screenHeight)
                }
            }
        }
        super.draw(canvas)
    }

    private fun drawsPicture(blur: Int): Boolean = (blur > 0 || unblurred) && seeThrough()

    private fun seeThrough(): Boolean {
        val alpha = (color?.defaultColor ?: 0) ushr ALPHA_SHIFT
        return alpha < OPAQUE && (clearToo || alpha > 0)
    }

    // The whole screen's image, drawn where the screen is from this view:
    // through the view's own transform to the screen (its place, and any
    // scale on the way, as a preview shrunk to fit has), turned round.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun drawBackdrop(
        canvas: Canvas, view: View, picture: BlurLevels.Picture, screenWidth: Int, screenHeight: Int
    ) {
        place(view, screenWidth, screenHeight)
        if (!toScreen.invert(fromScreen)) return
        screen.set(0f, 0f, screenWidth.toFloat(), screenHeight.toFloat())
        area.set(bounds)
        clip.rewind()
        clip.addRoundRect(area, cornerRadii ?: FloatArray(CORNERS) { cornerRadius }, Path.Direction.CW)
        paint.alpha = alpha
        canvas.withClip(clip) {
            concat(fromScreen)
            drawBitmap(picture.under, null, screen, paint)
            picture.over?.let {
                paint.alpha = (alpha * picture.share).roundToInt()
                drawBitmap(it, null, screen, paint)
            }
        }
    }

    // toScreen: from this view to the screen, or to the screen stage stands
    // in for: the stage's width is the screen's, and stageMap says which
    // part of the screen's height it shows.
    @RequiresApi(Build.VERSION_CODES.Q)
    private fun place(view: View, screenWidth: Int, screenHeight: Int) {
        val stage = stage
        if (stage == null || stage.width == 0 || screenWidth == 0) {
            mapToScreen(view, toScreen)
            return
        }
        mapToScreen(view, toScreen)
        mapToScreen(stage, stageToScreen)
        if (!stageToScreen.invert(screenToStage)) return
        // view -> screen -> stage, then stage -> the screen it stands for.
        toScreen.postConcat(screenToStage)
        val scale = screenWidth / stage.width.toFloat()
        val top = stageMap.top(stage.height * scale, screenHeight.toFloat())
        toScreen.postScale(scale, scale)
        toScreen.postTranslate(0f, top)
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private fun mapToScreen(view: View, matrix: Matrix) {
        matrix.reset()
        view.transformMatrixToGlobal(matrix)
        // Wherever that ends, the view's corner is where the screen has it.
        corner[0] = 0f
        corner[1] = 0f
        matrix.mapPoints(corner)
        view.getLocationOnScreen(at)
        matrix.postTranslate(at[0] - corner[0], at[1] - corner[1])
    }

    // Which part of the screen's height a stage shows: its foot (the
    // dock), its middle, or its top.
    enum class StageMap {
        TOP, CENTER, BOTTOM;

        // The screen's y at the stage's top, for a stage shown stageHeight
        // tall in screen pixels.
        fun top(stageHeight: Float, screenHeight: Float): Float = when (this) {
            TOP -> 0f
            CENTER -> (screenHeight - stageHeight) / 2
            BOTTOM -> screenHeight - stageHeight
        }
    }

    companion object {
        private const val ALPHA_SHIFT = 24
        private const val OPAQUE = 0xFF
        // GradientDrawable's radii: x and y for each of the four corners.
        private const val CORNERS = 8

        // plain's shape and colour, ready to draw the backdrop under them.
        fun from(plain: GradientDrawable, surface: SurfaceId) = BackdropDrawable(surface).apply {
            shape = plain.shape
            color = plain.color
            val radii = plain.cornerRadii
            if (radii != null) cornerRadii = radii else cornerRadius = plain.cornerRadius
            alpha = plain.alpha
        }
    }
}
