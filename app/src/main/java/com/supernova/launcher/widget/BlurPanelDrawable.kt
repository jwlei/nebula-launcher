package com.supernova.launcher.widget

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.BorderSides
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SideOutlineDrawable
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a Blur panel as its host view draws it: the blurred wallpaper
// where the panel sits, under its tint, rounded, inset by its margins.
// A clear tint still shows the blur (clearToo), which is the point.
class BlurPanelDrawable(private val view: View, private val id: Int) : Drawable() {

    private var config = BlurPanelConfig()
    private var outline = SurfaceBorder.Outline.NONE
    // A border along some sides only (a folder card's), drawn over inner,
    // whose stroke can't leave sides out; null for any other.
    private var sideLine: Drawable? = null
    private val inner = BackdropDrawable(SurfaceId.HOME, clearToo = true).also {
        it.host = view
        it.gradient = { config.gradientPick() }
    }

    init {
        refresh()
        BlurPanels.track(view, id)
    }

    // The panel's look, read again (BlurPanels.save).
    fun refresh() {
        config = WidgetLooks.worn(view.context, id, lookIn(view, id))
        val density = view.resources.displayMetrics.density
        inner.setColor(HexColor.parse(config.color) ?: android.graphics.Color.TRANSPARENT)
        round(density)
        inner.strength = BlurPanelConfig.strength(config.blur)
        // Its own border, over the one it follows (WidgetBorder).
        outline = WidgetBorder.outline(config, WidgetLooks.followedOutline(id, config))
        SurfaceBorder.apply(inner, outline, density)
        sideLine = sideLine(density)
        place(bounds)
        invalidateSelf()
    }

    // One radius all round, or each corner's own while they are a folder
    // card's that differ (FolderCard.uneven).
    private fun round(density: Float) {
        val each = FolderCards.of(id)?.uneven(config)
        if (each == null) {
            inner.cornerRadius = config.cornerDp * density
        } else {
            // Each corner's radius across and down.
            inner.cornerRadii = FloatArray(each.size * 2) { each[it / 2] * density }
        }
    }

    // As faint as its colour is, and as the whole drawable is.
    private fun sideLine(density: Float): Drawable? {
        if (outline.widthDp == 0 || outline.fades || outline.sides == BorderSides.ALL) return null
        return SideOutlineDrawable({ inner }, outline, outline.widthDp * density).also {
            it.alpha = android.graphics.Color.alpha(outline.color) * inner.alpha / OPAQUE
        }
    }

    // Nebula: in a settings preview, the view standing for the screen and
    // the part of it shown, which the wallpaper is mapped by.
    fun stageOn(stage: View, map: BackdropDrawable.StageMap) {
        inner.stage = stage
        inner.stageMap = map
    }

    override fun onBoundsChange(bounds: Rect) = place(bounds)

    private fun place(bounds: Rect) {
        val density = view.resources.displayMetrics.density
        val x = (config.marginXDp * density).toInt().coerceAtMost(bounds.width() / 2)
        val y = (config.marginYDp * density).toInt().coerceAtMost(bounds.height() / 2)
        inner.setBounds(bounds.left + x, bounds.top + y, bounds.right - x, bounds.bottom - y)
        sideLine?.bounds = inner.bounds
    }

    override fun draw(canvas: Canvas) {
        inner.draw(canvas)
        sideLine?.draw(canvas)
    }

    override fun setAlpha(alpha: Int) {
        inner.alpha = alpha
        sideLine?.alpha = android.graphics.Color.alpha(outline.color) * alpha / OPAQUE
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        inner.colorFilter = colorFilter
        sideLine?.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT

    private companion object {
        const val OPAQUE = 0xFF
    }
}

// The widget's look, which a Folder widget has before any is stored; a view
// that is no widget's (a panel's sheet) shows the one stored.
private fun lookIn(view: View, id: Int): BlurPanelConfig {
    val provider = (view as? SupernovaWidgetHostView)?.appWidgetInfo?.provider?.flattenToString()
    return WidgetLooks.lookOf(view.context, id, provider) ?: BlurPanels.of(view.context, id)
}
