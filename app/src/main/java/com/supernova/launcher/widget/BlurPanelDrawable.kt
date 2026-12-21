package com.supernova.launcher.widget

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.PixelFormat
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.View
import com.supernova.launcher.ui.backdrop.BackdropDrawable
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: a Blur panel as its host view draws it: the blurred wallpaper
// where the panel sits, under its tint, rounded, inset by its margins.
// A clear tint still shows the blur (clearToo), which is the point.
class BlurPanelDrawable(private val view: View, private val id: Int) : Drawable() {

    private var config = BlurPanelConfig()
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
        config = WidgetLooks.worn(view.context, BlurPanels.of(view.context, id))
        val density = view.resources.displayMetrics.density
        inner.setColor(HexColor.parse(config.color) ?: android.graphics.Color.TRANSPARENT)
        inner.cornerRadius = config.cornerDp * density
        inner.strength = BlurPanelConfig.strength(config.blur)
        // Its own border, over the Widgets look's while it wears that.
        SurfaceBorder.apply(inner, WidgetBorder.outline(config, WidgetLooks.shared.outline), density)
        place(bounds)
        invalidateSelf()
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
    }

    override fun draw(canvas: Canvas) = inner.draw(canvas)

    override fun setAlpha(alpha: Int) {
        inner.alpha = alpha
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        inner.colorFilter = colorFilter
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
