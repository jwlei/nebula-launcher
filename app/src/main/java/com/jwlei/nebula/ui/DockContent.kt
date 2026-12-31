package com.jwlei.nebula.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import androidx.core.view.updateLayoutParams
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DockRows
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.databinding.ItemIconBinding

// Nebula: how tall what a dock holds is, in px, before the room round it: the
// home screen lays its dock out by it, and the docks' Height adds the room to
// it for the number it shows.
internal object DockContent {

    // Over and under each column in its slot.
    const val SLOT_PADDING_V_DP = 2

    // One dock icon column with every label line its labels may take filled:
    // an icon dressed as LauncherActivity.viewForItem dresses a dock icon,
    // measured at the slot's width (0: not known yet). Without dock labels,
    // the bare icon.
    fun columnPx(context: Context, prefs: LauncherPrefs, iconPx: Int, slotWidthPx: Int): Int {
        val probe = ItemIconBinding.inflate(LayoutInflater.from(context))
        probe.icon.updateLayoutParams { width = iconPx; height = iconPx }
        probe.root.setPadding(0, context.dp(IconFitRoom.PADDING_DP), 0, context.dp(IconFitRoom.PADDING_DP))
        if (prefs.dock.dockLabels) {
            LabelStyler.apply(probe.label, prefs, onWallpaper = true, context = LabelContext.DOCK)
            // Never shown: any text gives the line its height.
            probe.label.setText(R.string.app_name)
            probe.label.minLines = probe.label.maxLines
        } else {
            probe.label.visibility = View.GONE
        }
        val width = if (slotWidthPx > 0) exactly(slotWidthPx) else UNBOUNDED
        probe.root.measure(width, UNBOUNDED)
        return probe.root.measuredHeight
    }

    // The home dock's rows that always show, on a screen as wide as this one
    // upright.
    fun homePx(context: Context, prefs: LauncherPrefs): Int = home(context, prefs).height

    // Its icons' size, one row's height and the gap between two, in px.
    class Home(val icon: Int, val row: Int, val gap: Int, val rows: Int) {
        val height: Int get() = rows * row + (rows - 1) * gap

        // How far down a row starts; row 0 is the bottom one (DockRows).
        fun top(at: Int): Int = (rows - 1 - at) * (row + gap)
    }

    fun home(context: Context, prefs: LauncherPrefs): Home {
        val density = context.resources.displayMetrics.density
        val screen = BarWidth.screenDp(context)
        val frame = DockFrame.of(prefs, density, edgeToEdge = false, behindNav = false, screen)
        val wide = (screen * density).toInt() - 2 * (frame.margin + frame.padSide)
        val slot = (wide / prefs.dock.dockCount.coerceAtLeast(1)).coerceAtLeast(1)
        // As the home screen draws an icon, where the dock's are its size.
        val home = (context.dp(IconFitRoom.BASE_DP) * prefs.icons.iconScale).toInt()
        val box = if (prefs.dock.dockMatchDesktop) {
            IconFitRoom.desktopDrawnBoxPx(
                prefs.home.gridCols, prefs.home.gridRows, home, context.dp(IconFitRoom.PADDING_DP)
            )
        } else {
            (context.dp(IconFitRoom.BASE_DP) * prefs.dock.dockIconScale).toInt()
        }
        val icon = IconFitRoom.dockBoxPx(box, slot)
        val row = columnPx(context, prefs, icon, slot) + 2 * context.dp(SLOT_PADDING_V_DP)
        return Home(icon, row, context.dp(DockRowStack.gapDp(prefs)), DockRows.shown(prefs))
    }

    // The drawer dock's one row, with the room the row keeps itself.
    fun drawerPx(context: Context, prefs: LauncherPrefs): Int {
        val dock = DrawerExtras.of(prefs).dock
        val icon = context.resources.displayMetrics.density.let { DrawerDockWidth.iconDp(prefs, it) * it }
        val look = FrequentAppsRowView.CellLook(icon.toInt().coerceAtLeast(1)) { label ->
            LabelStyler.apply(label, prefs, onWallpaper = false, context = LabelContext.DRAWER)
            label.visibility = if (prefs.drawer.drawerLabels && dock.labels) View.VISIBLE else View.GONE
        }
        val entry = FrequentAppsRowView.Entry(context.getString(R.string.app_name), icon = null) {}
        val row = FrequentAppsRowView(context)
        row.bindLabeled(listOf(entry), textColor = 0, columns = 1, sidePaddingDp = 0, look = look)
        row.measure(exactly(2 * icon.toInt().coerceAtLeast(1)), UNBOUNDED)
        return row.measuredHeight
    }

    private val UNBOUNDED = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)

    private fun exactly(px: Int) = View.MeasureSpec.makeMeasureSpec(px, View.MeasureSpec.EXACTLY)
}
