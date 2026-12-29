package com.jwlei.nebula.ui.settings.preview

import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockPlate
import com.jwlei.nebula.ui.DrawerDockWidth
import com.jwlei.nebula.ui.FrequentAppsRowView
import com.jwlei.nebula.ui.settings.DrawerDockSpacing
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceShapes

// Nebula: the drawer dock in the App drawer's preview (SettingsPreviewView),
// under the list as the real one lies over its foot (DrawerDockRow): its
// panel coloured as DRAWER_DOCK, shaped, padded and spaced by the dock's own
// options, its labels the dock's. The panel's look is set as it is built;
// tick moves only what a bar on the dock's page drags (padding, margins,
// radius, labels), as SettingsPreviewView's tick may.
internal class DrawerDockPreview(
    val panel: ViewGroup,
    private val labels: List<TextView>,
    prefs: LauncherPrefs,
    // The panel's background made one that draws the dock's own blur.
    blurred: (Drawable) -> Drawable
) {
    private val context = panel.context
    private val text = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK).text

    init {
        val dock = dock(prefs)
        val look = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
        if (dock.background) {
            val plain = SurfaceShapes.background(look.surface, null, radius(dock), SurfaceId.DRAWER_DOCK)
            panel.background = blurred(plain)
            // Nebula: its shadow, as the drawer dock paints it.
            (panel.background as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.shadow =
                com.jwlei.nebula.ui.backdrop.CastShadow.painted(panel, prefs, SurfaceId.DRAWER_DOCK)
            SurfaceBorder.apply(panel, look.outline, context.resources.displayMetrics.density)
        } else if (look.outline.widthDp > 0) {
            // A border with no background, round a clear shape.
            panel.background = SurfaceShapes.background(Color.TRANSPARENT, null, radius(dock))
            SurfaceBorder.apply(panel, look.outline, context.resources.displayMetrics.density)
        }
    }

    // The dock's icons against the drawer's, 1 the same.
    fun iconScale(prefs: LauncherPrefs): Float = dock(prefs).iconScale / PERCENT

    fun tick(prefs: LauncherPrefs) {
        val dock = dock(prefs)
        val room = DrawerDockSpacing.room(prefs, dock)
            .copy(marginSide = DrawerDockWidth.margin(prefs, DrawerDockWidth.of(context, prefs)))
        // The dock's padding and the room its row of cells keeps itself.
        val cells = FrequentAppsRowView.Room.VERTICAL_DP
        val inward = context.dp(room.paddingSide)
        panel.setPadding(inward, context.dp(room.paddingTop + cells), inward, context.dp(room.paddingBottom + cells))
        // Padding below 0: the icons reach past the panel.
        panel.clipChildren = false
        panel.clipToPadding = false
        (panel.background as? GradientDrawable)?.cornerRadius = radius(dock)
        // Nebula: its shadow as the bars set it, as built.
        if (dock.background) {
            (panel.background as? com.jwlei.nebula.ui.backdrop.BackdropDrawable)?.shadow =
                com.jwlei.nebula.ui.backdrop.CastShadow.painted(panel, prefs, SurfaceId.DRAWER_DOCK)
        }
        (panel.layoutParams as? ViewGroup.MarginLayoutParams)?.let { lp ->
            val side = context.dp(prefs.drawer.drawerPaddingH + room.marginSide) - inward
            lp.setMargins(side, context.dp(room.marginTop), side, context.dp(room.marginBottom))
            panel.layoutParams = lp
        }
        // After the drawer's own label styling, which colours them as its own.
        val shown = prefs.drawer.drawerLabels && dock.labels
        labels.forEach {
            it.visibility = if (shown) View.VISIBLE else View.GONE
            it.setTextColor(text)
        }
    }

    private fun radius(dock: DrawerDock): Float = context.dp(DockPlate.drawerRadiusDp(dock)).toFloat()

    private fun dock(prefs: LauncherPrefs): DrawerDock = DrawerExtras.of(prefs).dock

    private companion object {
        const val PERCENT = 100f
    }
}
