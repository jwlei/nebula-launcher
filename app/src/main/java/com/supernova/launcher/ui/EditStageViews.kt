package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.BlurMaskFilter
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.view.View
import androidx.core.graphics.withClip
import androidx.core.graphics.withSave
import androidx.core.graphics.withTranslation
import androidx.core.view.isVisible
import com.supernova.launcher.R

// Nebula: what edit mode draws round and over the pager (EditStage). Neither
// takes touches or has anything to say to a screen reader. Both work in the
// window's px: a small page is its whole window, drawn at its scale.
@SuppressLint("ViewConstructor")
internal abstract class EditStageView(context: Context, protected val stage: EditStage) : View(context) {

    private val shape = Path()
    protected val density = resources.displayMetrics.density

    init {
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    // The screen's own corners where Android says what they are.
    fun corner(): Float {
        val corners = ScreenCorners.of(rootWindowInsets)
        val own = maxOf(corners.topLeft, corners.topRight, corners.bottomLeft, corners.bottomRight)
        return if (own > 0) own.toFloat() else CORNER_DP * density
    }

    // A page's outline at full size; round: how much of its corners it has.
    fun outline(round: Float): Path = shape.apply {
        rewind()
        val radius = corner() * round
        addRoundRect(0f, 0f, width.toFloat(), height.toFloat(), radius, radius, Path.Direction.CW)
    }

    protected inline fun Canvas.onPage(page: EditCarousel.Page, draw: Canvas.() -> Unit) =
        withTranslation(page.left, page.top) {
            scale(page.scale, page.scale)
            draw()
        }

    private companion object {
        // Of a phone's screen that doesn't tell its corners.
        const val CORNER_DP = 44
    }
}

// Under the pager: the wallpaper round the pages, a shadow under the one in
// view, and the wallpaper in each, with its grid's cells on it.
@SuppressLint("ViewConstructor")
internal class EditStageBack(context: Context, stage: EditStage) : EditStageView(context, stage) {

    val wallpaper = EditWallpaper(this)
    private val shadow = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }

    // A page's outline at its place, and the way there: kept, not made anew each frame.
    private val cut = Path()
    private val toPage = Matrix()

    override fun onDraw(canvas: Canvas) {
        val carousel = stage.carousel()
        val pages = stage.places().map(carousel::page)
        val outline = outline(stage.open)
        // Only round the pages: with no picture of the wallpaper they are
        // windows to the real one.
        canvas.withSave {
            pages.forEach { page ->
                toPage.setScale(page.scale, page.scale)
                toPage.postTranslate(page.left, page.top)
                outline.transform(toPage, cut)
                clipOutPath(cut)
            }
            wallpaper.drawAround(this, stage.open)
            pages.forEach { drawShadow(this, it) }
        }
        pages.forEach { page ->
            canvas.onPage(page) { withClip(outline) { drawFading(this) } }
        }
        stage.cells.draw(canvas, stage.open, carousel::page)
    }

    // Skia blurs a rounded shape from a kept profile, so it costs no bitmap.
    private fun drawShadow(canvas: Canvas, page: EditCarousel.Page) {
        if (page.dim >= 1f) return
        shadow.maskFilter = BlurMaskFilter(SHADOW_DP * density / page.scale, BlurMaskFilter.Blur.NORMAL)
        shadow.alpha = (SHADOW_ALPHA * stage.open * (1f - page.dim)).toInt()
        canvas.onPage(page) {
            translate(0f, SHADOW_DOWN_DP * density / page.scale)
            drawPath(outline(stage.open), shadow)
        }
    }

    // The picture comes in over the real wallpaper, which it covers in place
    // as edit mode opens: at once, a scrolled wallpaper would jump.
    private fun drawFading(canvas: Canvas) {
        if (stage.open >= 1f) {
            drawUnder(canvas)
            return
        }
        val alpha = (stage.open * OPAQUE).toInt()
        val layer = canvas.saveLayerAlpha(0f, 0f, width.toFloat(), height.toFloat(), alpha)
        drawUnder(canvas)
        canvas.restoreToCount(layer)
    }

    // What lies under a home page: the wallpaper, the home screen's own
    // color on it (the root's background) and the bars' scrims. False with no
    // picture to draw; the real ones show then.
    fun drawUnder(canvas: Canvas): Boolean {
        val home = parent as? View
        if (home == null || !wallpaper.drawPage(canvas)) return false
        home.background?.draw(canvas)
        listOf(R.id.scrimTop, R.id.scrimBottom).forEach { id ->
            val scrim: View? = home.findViewById(id)
            if (scrim?.isVisible == true) {
                canvas.withTranslation(scrim.left.toFloat(), scrim.top.toFloat()) { scrim.draw(this) }
            }
        }
        return true
    }

    private companion object {
        const val SHADOW_DP = 26f
        const val SHADOW_DOWN_DP = 12f
        const val SHADOW_ALPHA = 0x80
        const val OPAQUE = 0xFF
    }
}

// Over the pager: the dock and search bar on every page, the pages beside the
// one in view dimmed, and a thin light line round each.
@SuppressLint("ViewConstructor")
internal class EditStageFront(context: Context, stage: EditStage) : EditStageView(context, stage) {

    private val dim = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        color = Color.WHITE
    }

    override fun onDraw(canvas: Canvas) {
        val carousel = stage.carousel()
        val outline = outline(stage.open)
        val dock = stage.chrome.picture
        stage.places().map(carousel::page).forEach { page ->
            canvas.onPage(page) {
                if (dock != null) withClip(outline) { drawPicture(dock) }
                dim.alpha = (DIM * page.dim).toInt()
                if (dim.alpha > 0) drawPath(outline, dim)
                line.strokeWidth = density / page.scale
                line.alpha = (stage.open * (LINE + (LINE_BESIDE - LINE) * page.dim)).toInt()
                drawPath(outline, line)
            }
        }
    }

    private companion object {
        // Of 255: 38% dark beside, a line at 28%, and at 16% beside.
        const val DIM = 0x61
        const val LINE = 0x48
        const val LINE_BESIDE = 0x29
    }
}
