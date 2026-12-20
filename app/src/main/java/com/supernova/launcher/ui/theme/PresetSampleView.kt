package com.supernova.launcher.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.graphics.RectF
import android.view.View
import androidx.core.graphics.ColorUtils
import com.supernova.launcher.R
import com.supernova.launcher.data.GlassPrefs
import com.supernova.launcher.data.LauncherPreferences
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.DesktopSearchBarConfig
import com.supernova.launcher.ui.DockBgStyle
import com.supernova.launcher.ui.DockPill
import com.supernova.launcher.ui.LabelStyler
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.backdrop.BackdropStrength

// Nebula: a preset on a small screen, as the settings it writes would draw
// it: the home screen over the wallpaper, with apps on it, one of them
// long-pressed and its menu open, the search bar, and the dock under it.
// Laid out by shares of the view's height, so the first run's small tiles
// and the Theme page's tall ones show the same screen.
@SuppressLint("ViewConstructor") // Only ever made here, never from a layout.
internal class PresetSampleView(
    context: Context,
    // The settings drawn: a preset's, or a saved theme's (ThemesSheet).
    private val worn: LauncherPrefs
) : View(context) {

    constructor(context: Context, prefs: LauncherPrefs, preset: ColorPreset) :
        this(context, LauncherPreferences.applied(prefs, ColorPresets.writes(prefs, preset)))

    private val painter = SamplePainter(this)
    private val styles = Styles.resolve(context, worn)
    private val icons = PresetSampleIcons(GlassPrefs.icons(worn))
    private val homeBar = SearchBarConfig.decode(worn.searchBarConfig).desktop
    // Nebula: where the bar is, if anywhere, as the home screen places it.
    private val barAt = SearchBarPlacement.onHome(worn, homeBar)
    private val barShown = barAt != SearchBarPlacement.NONE && barAt != SearchBarPlacement.WIDGET
    private val labels = LabelStyler.parseColor(worn.labelColor, context.getColor(R.color.onWallpaper))
    private val dock = plate(SurfaceId.DOCK)
    private val bar = plate(SurfaceId.SEARCH_BAR, fill = barFill(styles.of(SurfaceId.SEARCH_BAR)))
    private val menu = plate(SurfaceId.POPUP, radius = MENU_RADIUS)

    // The apps' top-left corners and size, on the page and in the dock.
    private val page = List(COLUMNS * ROWS) { RectF() }
    private val docked = List(COLUMNS) { RectF() }

    private fun plate(id: SurfaceId, radius: Float = 0f, fill: Int? = null): SamplePainter.Plate {
        val resolved = styles.of(id)
        return SamplePainter.Plate(resolved, BackdropStrength.of(worn, id), radius, fill ?: resolved.surface)
    }

    // The home bar's own opacity, unless the style sets one (SearchBarView).
    private fun barFill(resolved: ResolvedSurface): Int =
        if (resolved.styledAlpha != null) {
            resolved.surface
        } else {
            ColorUtils.setAlphaComponent(resolved.surface, (homeBar.alpha.coerceIn(0f, 1f) * OPAQUE).toInt())
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        val edge = painter.dp(EDGE)
        val slot = (w - 2 * edge) / COLUMNS
        val size = minOf(slot * ICON_OF_SLOT, h * ICON_OF_HEIGHT)
        val density = resources.displayMetrics.density
        val barHeight = h * BAR_HEIGHT
        bar.radiusDp = barHeight / density / 2 * homeBar.radius / DesktopSearchBarConfig.MAX_RADIUS
        val foot = layoutFoot(w, h, size, barHeight)
        val middle = dock.area.centerY()
        docked.forEachIndexed { at, app ->
            val center = edge + slot * (at + HALF)
            app.set(center - size / 2, middle - size / 2, center + size / 2, middle + size / 2)
        }

        // From the top down, under a bar pinned there: the apps' rows, and
        // the menu under the one pressed.
        if (barAt == SearchBarPlacement.TOP) bar.area.set(edge, edge, w - edge, edge + barHeight)
        val shift = if (barAt == SearchBarPlacement.TOP) bar.area.bottom else 0f
        page.forEachIndexed { at, app ->
            val center = edge + slot * (at % COLUMNS + HALF)
            val top = shift + h * (PAGE_TOP + ROW_PITCH * (at / COLUMNS))
            app.set(center - size / 2, top, center + size / 2, top + size)
        }
        val pressed = page[PRESSED]
        val menuTop = pressed.bottom + h * GAP
        val menuBottom = minOf(menuTop + h * MENU_HEIGHT, foot - h * GAP)
        val menuLeft = minOf(pressed.left, w - edge - w * MENU_WIDTH)
        menu.area.set(menuLeft, menuTop, menuLeft + w * MENU_WIDTH, menuBottom)
    }

    // From the foot up, as the home screen stacks them: a bar under the dock
    // (or alone, with no dock), the dock, a bar over it. Returns the top of
    // the highest.
    private fun layoutFoot(w: Int, h: Int, iconSize: Float, barHeight: Float): Float {
        val edge = painter.dp(EDGE)
        var foot = h - edge
        val barAbove = barShown && barAt == SearchBarPlacement.DOCK_ABOVE && worn.dockEnabled
        if (barShown && barAt != SearchBarPlacement.TOP && !barAbove) {
            bar.area.set(edge, foot - barHeight, w - edge, foot)
            foot = bar.area.top - h * GAP
        }
        if (worn.dockEnabled) {
            val dockHeight = iconSize + 2 * h * DOCK_PAD
            dock.area.set(edge, foot - dockHeight, w - edge, foot)
            dock.radiusDp = dockRadius(dockHeight / resources.displayMetrics.density)
            foot = dock.area.top - h * GAP
        }
        if (barAbove) {
            bar.area.set(edge, foot - barHeight, w - edge, foot)
            foot = bar.area.top - h * GAP
        }
        return foot + h * GAP
    }

    // The dock's corners as LauncherActivity rounds them, scaled to this
    // smaller dock, and never past a pill.
    private fun dockRadius(heightDp: Float): Float = when (worn.dockBgStyle) {
        DockBgStyle.SQUARE -> 0f
        else -> minOf(DockPill.radiusDp(worn) * heightDp / REAL_DOCK_DP, heightDp / 2)
    }

    // Nebula: what the home screen shows as set: its tint over the
    // wallpaper, names only with labels on, the bar where it is placed and
    // the dock while it is on.
    override fun onDraw(canvas: Canvas) = painter.screen(canvas, BackdropStrength.of(worn, SurfaceId.HOME)) {
        drawColor(styles.of(SurfaceId.HOME).surface)
        page.forEachIndexed { at, app ->
            // The pressed app's name is under its menu.
            icons.icon(this, app, at)
            if (at != PRESSED && worn.showLabels) name(this, app, labels)
        }
        painter.plate(this, menu)
        painter.rows(this, menu, MENU_ROWS)
        if (barShown) {
            painter.plate(this, bar)
            painter.field(this, bar)
        }
        if (!worn.dockEnabled) return@screen
        // A dock with no background shows its apps on the wallpaper alone.
        if (worn.dockBgStyle != DockBgStyle.NONE) painter.plate(this, dock)
        docked.forEachIndexed { at, app -> icons.icon(this, app, COLUMNS * ROWS + at) }
    }

    private fun name(canvas: Canvas, app: RectF, color: Int) {
        val length = app.width() * NAME_SHARE
        painter.line(canvas, app.centerX() - length / 2, app.bottom + app.height() * NAME_GAP, length, color)
    }

    private companion object {
        const val OPAQUE = 255
        const val HALF = 0.5f
        const val EDGE = 8f
        const val COLUMNS = 4
        const val ROWS = 2
        // The second row's second app: its menu opens over the space below.
        const val PRESSED = COLUMNS + 1
        const val ICON_OF_SLOT = 0.55f
        const val ICON_OF_HEIGHT = 0.085f
        // Shares of the height.
        const val PAGE_TOP = 0.08f
        const val ROW_PITCH = 0.16f
        const val GAP = 0.025f
        const val DOCK_PAD = 0.025f
        const val BAR_HEIGHT = 0.075f
        const val MENU_HEIGHT = 0.22f
        // Of the width.
        const val MENU_WIDTH = 0.56f
        const val MENU_RADIUS = 8f
        const val MENU_ROWS = 4
        const val NAME_SHARE = 0.8f
        // Of the icon's height, between it and its name.
        const val NAME_GAP = 0.3f
        // About how tall the real dock is, for its radius here.
        const val REAL_DOCK_DP = 80f
    }
}
