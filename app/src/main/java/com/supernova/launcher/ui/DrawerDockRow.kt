package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes

// Nebula: the drawer's dock (data/DrawerDock), a panel in the drawer's sheet
// over its tab bar, its cells lined up with the drawer's columns as the top
// row's are (FrequentAppsRowView.bindLabeled). Coloured as the DRAWER_DOCK
// surface, the drawer's until it has its own; shaped and spaced by the
// dock's own options. With a dock per tab, a tab swipe carries its row with
// the finger and brings the next tab's in beside it (follow), as the list
// does; a tab picked slides its row in (slideIn). DrawerController places
// it, gives it its entries and hides it.
class DrawerDockRow(private val context: Context) {
    private val row = FrequentAppsRowView(context)

    // The next tab's, beside it while a swipe moves it.
    private val peek = FrequentAppsRowView(context).apply { visibility = View.GONE }

    val view: FrameLayout = FrameLayout(context).apply {
        visibility = View.GONE
        clipChildren = false
        clipToPadding = false
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
        addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
        addView(peek, FrameLayout.LayoutParams(MATCH, WRAP))
    }

    // The drawer's columns and its cells' look; sidePx its side padding,
    // which the panel stands in from, so its cells sit over the columns.
    class Cells(val columns: Int, val look: FrequentAppsRowView.CellLook, val sidePx: Int)

    // Under it, at the sheet's foot: the navigation bar's.
    var footInset = 0
        set(value) {
            if (field == value) return
            field = value
            shownDock?.let(::place)
        }

    private var shownDock: DrawerDock? = null
    private var shownCells: Cells? = null
    private var textColor = 0

    // What it showed last: a bind with the same is skipped.
    private var shownKey: String? = null
    private var peekKey: String? = null

    fun hide() {
        if (peek.isVisible) return
        view.visibility = View.GONE
    }

    fun show(
        prefs: LauncherPrefs,
        dock: DrawerDock,
        entries: List<FrequentAppsRowView.Entry>,
        cells: Cells,
        key: String
    ) {
        view.visibility = View.VISIBLE
        shownDock = dock
        shownCells = cells
        place(dock)
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
        textColor = resolved.text
        view.background = if (dock.background) {
            val radius = context.dp(if (dock.pill) PILL_DP else dock.radiusDp).toFloat()
            SurfaceShapes.background(resolved.surface, null, radius, SurfaceId.DRAWER_DOCK)
        } else {
            null
        }
        if (dock.background) {
            SurfaceBorder.apply(view, resolved.outline, context.resources.displayMetrics.density)
        } else {
            view.foreground = null
        }
        val own = StyleConfig.decode(prefs.styleConfig).isOwn(SurfaceId.DRAWER_DOCK)
        val fullKey = "$key|${resolved.surface}|${resolved.text}|$own"
        if (fullKey == shownKey) return
        shownKey = fullKey
        row.bindLabeled(entries, resolved.text, cells.columns, sidePaddingDp = 0, look = cells.look)
    }

    // A swipe at offset (px, the list's), the next tab's entries coming in
    // from side (1 from the right). Bound once per tab.
    fun follow(offset: Float, side: Int, key: String, entries: () -> List<FrequentAppsRowView.Entry>) {
        val cells = shownCells ?: return
        if (key != peekKey) {
            peekKey = key
            peek.bindLabeled(entries(), textColor, cells.columns, sidePaddingDp = 0, look = cells.look)
        }
        view.visibility = View.VISIBLE
        view.clipChildren = true
        peek.visibility = View.VISIBLE
        row.translationX = offset
        peek.translationX = offset + side * width()
    }

    // Its width; before its first layout (just put up for a swipe) the
    // sheet's less its margins, so the next tab's row starts beside it.
    private fun width(): Int {
        if (view.width > 0) return view.width
        val parentWidth = (view.parent as? View)?.width ?: 0
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams
        return parentWidth - (lp?.leftMargin ?: 0) - (lp?.rightMargin ?: 0)
    }

    // In place again: the swipe landed or went back.
    fun settle() {
        if (!peek.isVisible && row.translationX == 0f) return
        row.translationX = 0f
        peek.visibility = View.GONE
        peek.translationX = 0f
        peekKey = null
        view.clipChildren = false
    }

    // A tab picked: its row slides in from that side and fades up, with
    // the list.
    fun slideIn(direction: Int, fraction: Float, durationMs: Long) {
        if (!view.isVisible || view.width == 0) return
        row.animate().cancel()
        row.translationX = direction * view.width * fraction
        row.alpha = 0f
        row.animate().setDuration(durationMs).setInterpolator(Motion.OUT).translationX(0f).alpha(1f).start()
    }

    // Round it the dock's margins, the drawer's side padding added, so its
    // cells stay over the columns; inside it the dock's padding.
    private fun place(dock: DrawerDock) {
        val side = (shownCells?.sidePx ?: 0) + context.dp(dock.marginHDp)
        val vertical = context.dp(dock.marginVDp)
        val pad = context.dp(dock.paddingDp)
        view.setPadding(0, pad, 0, pad)
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.leftMargin == side && lp.topMargin == vertical && lp.bottomMargin == vertical + footInset) return
        lp.setMargins(side, vertical, side, vertical + footInset)
        view.layoutParams = lp
    }

    private companion object {
        const val PILL_DP = 999
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
