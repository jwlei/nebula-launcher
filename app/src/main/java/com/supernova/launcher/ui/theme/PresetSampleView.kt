package com.supernova.launcher.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.view.View
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.BackdropStrength

// Nebula: a preset on a small screen, as the settings it writes would draw
// it: the app drawer over the wallpaper, with its search bar, a menu and
// icons on it.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class PresetSampleView(
    context: Context,
    // The settings drawn: a preset's, or a saved theme's (ThemesSheet).
    private val worn: LauncherPrefs
) : View(context) {

    constructor(context: Context, prefs: LauncherPrefs, preset: ColorPreset) :
        this(context, LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset)))

    private val painter = SamplePainter(this)
    private val icons = PresetSampleIcons(GlassPrefs.icons(worn))
    private val panel = plate(SurfaceId.DRAWER, PANEL_RADIUS)
    private val bar = plate(SurfaceId.DRAWER_SEARCH_BAR, BAR_HEIGHT / 2)
    private val menu = plate(SurfaceId.POPUP, MENU_RADIUS)

    private fun plate(id: SurfaceId, radius: Float) =
        SamplePainter.Plate(Styles.resolve(context, worn).of(id), BackdropStrength.of(worn, id), radius)

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val edge = painter.dp(EDGE)
        panel.area.set(edge, h * PANEL_TOP, w - edge, h - edge)
        val inner = edge + painter.dp(PAD)
        val under = panel.area.top + painter.dp(PAD)
        bar.area.set(inner, under, w - inner, under + painter.dp(BAR_HEIGHT))
        val top = bar.area.bottom + painter.dp(PAD)
        menu.area.set(w * MENU_LEFT, top, w - inner, top + painter.dp(MENU_HEIGHT))
    }

    override fun onDraw(canvas: Canvas) = painter.screen(canvas, BackdropStrength.of(worn, SurfaceId.HOME)) {
        painter.plate(this, panel)
        painter.plate(this, bar)
        icons.draw(this, panel.area, painter::dp) { left, y, length ->
            painter.line(this, left, y, length, panel.resolved.text)
        }
        painter.plate(this, menu)
        painter.field(this, bar)
        painter.rows(this, menu)
    }

    private companion object {
        const val EDGE = 6f
        const val PAD = 6f
        // The wallpaper shows alone over the panel.
        const val PANEL_TOP = 0.2f
        const val PANEL_RADIUS = 10f
        const val BAR_HEIGHT = 14f
        const val MENU_LEFT = 0.34f
        const val MENU_HEIGHT = 38f
        const val MENU_RADIUS = 7f
    }
}
