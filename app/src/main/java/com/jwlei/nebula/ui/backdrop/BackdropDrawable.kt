package com.jwlei.nebula.ui.backdrop

import android.graphics.Canvas
import android.graphics.Matrix
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.view.View
import android.view.ViewGroup
import androidx.annotation.RequiresApi
import androidx.core.graphics.withClip
import com.jwlei.nebula.ui.theme.GradientDirection
import com.jwlei.nebula.ui.theme.GradientPick
import com.jwlei.nebula.ui.theme.radiiOrNull
import com.jwlei.nebula.ui.theme.SurfaceGradients
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.WallpaperGradient
import kotlin.math.roundToInt

// Nebula: a surface's shape and colour, as the GradientDrawable it replaces,
// with its part of the blurred wallpaper (Backdrop) under the colour, clipped
// to the shape. Still a GradientDrawable, for the code that recolours a
// surface in place (background as? GradientDrawable). The blur is drawn only
// while it is on for the surface and the colour lets some wallpaper through. A
// clear colour (a wireframe bar, a card without its plate) has nothing to blur
// behind, except the home screen's, which is the blurred wallpaper itself
// (clearToo). unblurred: the picture as taken, even at strength 0 (the Style
// sheet's stage, which shows the wallpaper a sample stands on).
// TooManyFunctions: setColor, which may lay the wallpaper gradient, is one more.
@Suppress("TooManyFunctions")
open class BackdropDrawable(
    val surface: SurfaceId,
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

    // Nebula: its own shadow (SurfaceShadows, CastShadow), painted round its
    // shape and never under it; null for none.
    var shadow: com.jwlei.nebula.ui.theme.SurfaceShadows.Painted? = null
        set(value) {
            if (field == value) return
            field = value
            invalidateSelf()
        }
    private var painter: ShadowPainter? = null

    // The view this draws on, for one no view or drawable holds as its own:
    // the widget Background panel's, which its wrapper draws by hand.
    var host: View? = null

    // The view this draws on: host, else the end of its callbacks' chain: a
    // layer (the Style sheet's stage, a colour sheet's preview) calls back to
    // its LayerDrawable, not to the view. Not named view: in an apply on this
    // drawable that name would hide the caller's own.
    internal val drawnOn: View?
        get() {
            var at: Callback? = callback
            while (at is Drawable) at = at.callback
            return host ?: at as? View
        }

    // Where the screen is drawn: null, at this view's place on it; else
    // stood in for by stage (a settings preview), as stageMap places it.
    var stage: View? = null
    var stageMap: StageMap = StageMap.CENTER

    // What this stands on, when more than the wallpaper (BehindSurface): drawn
    // in its place once its blur is made.
    internal var scene: BlurLevels? = null
        set(value) {
            field = value
            invalidateSelf()
        }

    private val blur: Int get() = strength ?: BackdropStrength.of(Backdrop.prefs, surface)

    // Nebula: which wallpaper gradient fills it (WallpaperGradient), or null
    // for none: the surface's style says (SurfaceGradients), unless the
    // drawable's owner does (a Background panel's own look).
    var gradient: (() -> GradientPick?)? = null

    // The colour last set, which a gradient fill keeps for its alpha.
    private var fillArgb = 0
    protected val fill: Int get() = color?.defaultColor ?: fillArgb

    override fun setColor(argb: Int) {
        fillArgb = argb
        val own = gradient
        // The ends as the styles' resolve read them; else off the view.
        val pick = if (own == null) SurfaceGradients.pick(surface) else own()
        val ends = pick?.let {
            WallpaperGradient.known(it, argb) ?: drawnOn?.let { v -> WallpaperGradient.ends(v.context, it, argb) }
        }
        if (pick != null && ends != null) {
            orientation = GradientDirection.orientation(pick.direction)
            colors = ends
        } else {
            super.setColor(argb)
        }
    }

    // Whether it draws a blur now: one is set, and its colour lets it through.
    val showsBlur: Boolean get() = drawsPicture(blur)

    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val clip = Path()
    private val tint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val whole = RectF()
    private val screen = RectF()
    private val lies = FloatArray(PictureFit.EDGES)
    private val at = IntArray(2)
    private val corner = FloatArray(2)
    private val toScreen = Matrix()
    private val fromScreen = Matrix()
    private val stageToScreen = Matrix()
    private val screenToStage = Matrix()

    override fun draw(canvas: Canvas) {
        val view = drawnOn
        if (view != null) Backdrop.track(view)
        val blur = blur
        whole.set(bounds)
        val edges = fade
        if (edges == null) {
            shapeOf(0f)
            drawShadow(canvas, clip)
            drawPicture(canvas, view, blur)
            super.draw(canvas)
            line.draw(canvas, this, radii)
        } else {
            drawFading(canvas, view, blur, edges)
        }
    }

    // Its shadow round this shape: none with a faded edge, which is no edge
    // to cast one, nor with nothing to cast it, no colour and no blur.
    protected fun drawShadow(canvas: Canvas, shape: Path) {
        val cast = shadow ?: return
        if (fade != null || (fill ushr ALPHA_SHIFT == 0 && !showsBlur)) return
        (painter ?: ShadowPainter().also { painter = it }).draw(canvas, shape, cast, alpha)
    }

    // The blur alone, in this shape, for a subclass that draws its own.
    protected fun drawBlur(canvas: Canvas, shape: Path) {
        val view = drawnOn
        if (view != null) Backdrop.track(view)
        clip.set(shape)
        drawPicture(canvas, view, blur)
    }

    // The surface under its fade, in two layers: a lighter blur that reaches
    // nearer the edge, and over it the blur and the colour in full. Both
    // start a little outside the surface where its parent lets it draw there
    // (the dock's does), so the fade takes less from the surface itself.
    private fun drawFading(canvas: Canvas, view: View?, blur: Int, edges: EdgeFade) {
        val room = (view?.parent as? ViewGroup)?.clipChildren == false
        if (room) edges.grow(whole)
        val out = if (room) edges.outset else 0f
        shapeOf(out)
        val corner = radii?.max() ?: cornerRadius
        val under = canvas.saveLayer(whole, null)
        drawPicture(canvas, view, (blur * LIGHT_BLUR).roundToInt())
        edges.light.erase(canvas, whole, corner)
        canvas.restoreToCount(under)
        val over = canvas.saveLayer(whole, null)
        drawPicture(canvas, view, blur)
        tint.color = fill
        tint.alpha = (fill ushr ALPHA_SHIFT) * alpha / OPAQUE
        canvas.drawPath(clip, tint)
        edges.erase(canvas, whole, corner)
        canvas.restoreToCount(over)
    }

    // clip, as the surface's shape over whole, its round corners grown by out.
    private fun shapeOf(out: Float) {
        RoundCorners.grow(radii, cornerRadius, out, grown)
        clip.rewind()
        clip.addRoundRect(whole, grown, Path.Direction.CW)
    }

    // The radii as last set, kept here: GradientDrawable's getter hands out
    // a copy, and every frame reads them. Null while one radius is set.
    protected var radii: FloatArray? = null
        private set
    private val grown = FloatArray(RoundCorners.COUNT)

    override fun setCornerRadii(radii: FloatArray?) {
        super.setCornerRadii(radii)
        this.radii = radii?.copyOf()
    }

    override fun setCornerRadius(radius: Float) {
        super.setCornerRadius(radius)
        radii = null
    }

    // Its border (SurfaceBorder), or an outlined bar's line: drawn here, on the
    // edge the blur and the shadow keep to, not as GradientDrawable's stroke
    // (EdgeLine).
    private val line = EdgeLine()
    protected val strokePx: Int get() = line.widthPx
    protected val strokeColor: Int get() = line.color

    override fun setStroke(width: Int, color: Int) {
        super.setStroke(0, color)
        line.widthPx = width
        line.color = color
        invalidateSelf()
    }

    // A faded edge casts no shadow: it would draw the edge again. Nor does one
    // with a line fainter than the colour in it get the system's lift, as
    // with GradientDrawable's own stroke.
    override fun getOutline(outline: Outline) {
        super.getOutline(outline)
        val fainter = strokePx > 0 && strokeColor ushr ALPHA_SHIFT != fill ushr ALPHA_SHIFT
        if (fade != null || fainter) outline.alpha = 0f
    }

    // The wallpaper's picture inside clip, blurred this much.
    private fun drawPicture(canvas: Canvas, view: View?, blur: Int) {
        if (view != null && drawsPicture(blur) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val context = view.context
            val behind = scene?.picture(blur, context.resources.displayMetrics.density)
            val picture = behind ?: Backdrop.picture(context, blur)
            when {
                // Laid out for this screen as it was made (BehindSurface).
                behind != null -> {
                    val now = Backdrop.screen(context)
                    drawBackdrop(canvas, view, behind, now.width, now.height)
                }
                picture != null -> drawBackdrop(canvas, view, picture, Backdrop.screenWidth, Backdrop.screenHeight)
                // A preview without a capture: the sample wallpaper.
                stage != null && Backdrop.knownMissing -> {
                    val sample = SampleWallpaper.saved(context)
                    val stand = SampleWallpaper.picture(context, blur, Backdrop.redraw)
                    drawBackdrop(canvas, view, stand, sample.screenWidth, sample.screenHeight)
                }
            }
        }
    }

    private fun drawsPicture(blur: Int): Boolean {
        val alpha = fill ushr ALPHA_SHIFT
        val seeThrough = alpha < OPAQUE && (clearToo || alpha > 0)
        return (blur > 0 || unblurred) && seeThrough
    }

    // The whole screen's image, drawn where the screen is from this view:
    // through the view's own transform to the screen (its place, and any
    // scale on the way, as a preview shrunk to fit has), turned round. One of
    // another screen fills this one (PictureFit); a stage stands for the
    // image's own.
    @RequiresApi(Build.VERSION_CODES.R)
    private fun drawBackdrop(canvas: Canvas, view: View, picture: BlurLevels.Picture, width: Int, height: Int) {
        place(view, width, height)
        if (!toScreen.invert(fromScreen)) return
        val now = if (stage == null) Backdrop.screen(view.context) else null
        PictureFit.fill(width, height, now?.width ?: width, now?.height ?: height, lies)
        screen.set(lies[PictureFit.LEFT], lies[PictureFit.TOP], lies[PictureFit.RIGHT], lies[PictureFit.BOTTOM])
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

    // Which part of the screen's height a stage shows; the dock is at BOTTOM.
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
        // The blur that leads into a fade, as a share of the surface's.
        private const val LIGHT_BLUR = 0.35f

        // plain's shape and colour, ready to draw the backdrop under them.
        fun from(plain: GradientDrawable, surface: SurfaceId) = BackdropDrawable(surface).also { copy(plain, it) }

        // plain's shape, colour, corners and alpha onto another (its stroke
        // is not told: SurfaceBorder lays it again).
        fun copy(plain: GradientDrawable, into: BackdropDrawable) = into.apply {
            shape = plain.shape
            // A plain colour through setColor, which may make it the
            // wallpaper gradient; one already a gradient (SurfaceGradients.fill)
            // by its first end, which carries its alpha.
            val solid = plain.color
            val ends = plain.colors
            when {
                solid != null && !solid.isStateful -> setColor(solid.defaultColor)
                solid == null && ends != null && ends.isNotEmpty() -> setColor(ends[0])
                else -> color = solid
            }
            val radii = plain.radiiOrNull()
            if (radii != null) cornerRadii = radii else cornerRadius = plain.cornerRadius
            alpha = plain.alpha
        }
    }
}

// A surface's round corners grown by out, written into a kept array: the
// shape is made again on every frame.
internal object RoundCorners {
    // GradientDrawable's radii: x and y for each of the four corners.
    const val COUNT = 8
    const val TL_X = 0
    const val TL_Y = 1
    const val TR_X = 2
    const val TR_Y = 3
    const val BR_X = 4
    const val BR_Y = 5
    const val BL_X = 6
    const val BL_Y = 7

    // radii as set, or radius for every corner when they aren't; a square
    // corner stays square.
    fun grow(radii: FloatArray?, radius: Float, out: Float, into: FloatArray) {
        for (i in 0 until COUNT) {
            val corner = radii?.getOrNull(i) ?: radius
            into[i] = if (corner > 0f) (corner + out).coerceAtLeast(0f) else 0f
        }
    }

    // radii as Android draws them on a round rect so wide and high, in
    // place: where the two on a side are more than the side, all eight
    // shrink alike (DockShape.fitted, for a dock's four).
    fun fit(radii: FloatArray, width: Float, height: Float) {
        val across = maxOf(radii[TL_X] + radii[TR_X], radii[BR_X] + radii[BL_X])
        val down = maxOf(radii[TR_Y] + radii[BR_Y], radii[BL_Y] + radii[TL_Y])
        val scale = minOf(share(width, across), share(height, down))
        if (scale < 1f) for (i in 0 until COUNT) radii[i] *= scale
    }

    // How much of a side's two radii it has room for.
    private fun share(side: Float, both: Float): Float = if (both > side) side / both else 1f

    // The corners of a line `inset` inside an edge with these: about the
    // same centres, so the line is as far from the edge round a corner as
    // along a side. At the edge's own radii it comes away from the corner.
    fun inside(edge: FloatArray, inset: Float, into: FloatArray) = grow(edge, 0f, -inset, into)
}
