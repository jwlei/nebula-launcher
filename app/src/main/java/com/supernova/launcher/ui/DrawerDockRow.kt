package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// Nebula: the drawer's dock (data/DrawerDock), a panel in the drawer's sheet
// over its tab bar, its cells lined up with the drawer's columns as the top
// row's are (FrequentAppsRowView.bindLabeled). Coloured as the DRAWER_DOCK
// surface, the home dock's until it has its own; its panel shaped as the
// dock's background, none while the dock has none and it follows the dock.
// DrawerController places it, gives it its entries and hides it.
class DrawerDockRow(private val context: Context) {
    private val row = FrequentAppsRowView(context)

    val view: FrameLayout = FrameLayout(context).apply {
        visibility = View.GONE
        clipChildren = false
        clipToPadding = false
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
        addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
    }

    // Under it, at the sheet's foot: the navigation bar's.
    var footInset = 0
        set(value) {
            if (field == value) return
            field = value
            place(sidePx)
        }

    private var sidePx = 0

    private fun place(side: Int) {
        sidePx = side
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        val vertical = context.dp(MARGIN_DP)
        if (lp.leftMargin == side && lp.topMargin == vertical && lp.bottomMargin == vertical + footInset) return
        lp.setMargins(side, vertical, side, vertical + footInset)
        view.layoutParams = lp
    }

    // What it showed last: a bind with the same is skipped.
    private var shownKey: String? = null

    fun hide() {
        view.visibility = View.GONE
    }

    // The drawer's columns and its cells' look; sidePx its side padding,
    // which the panel stands in from, so its cells sit over the columns.
    class Cells(val columns: Int, val look: FrequentAppsRowView.CellLook, val sidePx: Int)

    fun show(prefs: LauncherPrefs, entries: List<FrequentAppsRowView.Entry>, cells: Cells, key: String) {
        view.visibility = View.VISIBLE
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
        place(cells.sidePx)
        val own = StyleConfig.decode(prefs.styleConfig).isOwn(SurfaceId.DRAWER_DOCK)
        view.background = if (prefs.dockBgStyle == DockBgStyle.NONE && !own) {
            null
        } else {
            val radius = if (prefs.dockBgStyle == DockBgStyle.SQUARE) {
                0f
            } else {
                context.dp(DockPill.radiusDp(prefs)).toFloat()
            }
            SurfaceShapes.background(resolved.surface, null, radius, SurfaceId.DRAWER_DOCK)
        }
        SurfaceBorder.apply(view, resolved.outline, context.resources.displayMetrics.density)
        val fullKey = "$key|${resolved.surface}|${resolved.text}"
        if (fullKey == shownKey) return
        shownKey = fullKey
        row.bindLabeled(entries, resolved.text, cells.columns, sidePaddingDp = 0, look = cells.look)
    }

    // A rebind is due: icons or labels changed under the same entries.
    fun invalidate() {
        shownKey = null
    }

    private companion object {
        const val MARGIN_DP = 6
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
