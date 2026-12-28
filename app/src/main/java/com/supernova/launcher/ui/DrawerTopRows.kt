package com.supernova.launcher.ui

import android.content.Context
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.core.view.isVisible
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs

// Nebula: the drawer's Top row as one to five rows of recently opened apps
// (DrawerExtras.drawerTopRows, Supernova #736). The first is the row there
// always was; the others are rows of the same kind right under it, in the same
// header, so all of it that goes by the header's height goes by theirs too.
// Or they are at the drawer's foot, the others over the first (DrawerFootRow).
internal class DrawerTopRows(context: Context, val first: FrequentAppsRowView) {

    // Under the first row in the drawer's header, over it at the foot.
    val more: LinearLayout = LinearLayout(context).apply {
        orientation = LinearLayout.VERTICAL
        visibility = View.GONE
    }

    private val rows = listOf(first) + List(TopRows.MAX - 1) { FrequentAppsRowView(context).also(more::addView) }

    // Each filled row's height without the room round them all (roomPx).
    private var heights: List<Int> = emptyList()
    private var roomPx = 0
    private var shown = 1

    // How tall the first row alone is, with the room round it.
    var lonePx = 0
        private set

    // Whether there is more than one to fit.
    val several: Boolean get() = heights.size > 1

    // At the drawer's bottom (DrawerFootRow): the first row is the lowest, the
    // nearest to the thumb, and the others stand on it.
    private var upward = false

    // From that place in the list's header, a neighbouring tab's, or the row
    // at the foot.
    fun putIn(holder: ViewGroup, at: Int = 0, upward: Boolean = false) {
        if (first.parent === holder && this.upward == upward) return
        if (this.upward != upward) {
            this.upward = upward
            more.removeAllViews()
            rows.drop(1).let { if (upward) it.reversed() else it }.forEach(more::addView)
            place(shown)
        }
        val order = if (upward) listOf(more, first) else listOf(first, more)
        order.forEach { view -> (view.parent as? ViewGroup)?.removeView(view) }
        order.forEachIndexed { index, view -> holder.addView(view, at + index) }
    }

    // What the rows past the first add to the header's height.
    val extraPx: Int get() = if (more.isVisible) heights.take(shown).drop(1).sum() else 0

    // widthPx: the grid's, for the rows' heights before they are laid out.
    fun bind(
        entries: List<FrequentAppsRowView.Entry>,
        textColor: Int,
        columns: Int,
        look: FrequentAppsRowView.CellLook,
        widthPx: Int
    ) {
        val cut = TopRows.cut(entries, columns)
        val width = View.MeasureSpec.makeMeasureSpec(widthPx, View.MeasureSpec.EXACTLY)
        val height = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        rows.forEach { it.removeAllViews() }
        rows.zip(cut).forEach { (row, apps) ->
            row.bindLabeled(apps, textColor, columns, sidePaddingDp = 0, look = look)
        }
        roomPx = first.paddingTop + first.paddingBottom
        first.measure(width, height)
        lonePx = first.measuredHeight
        // A lone row shows whatever the room, as it always did.
        heights = if (cut.size < 2) emptyList() else rows.take(cut.size).map { row ->
            row.measure(width, height)
            row.measuredHeight - roomPx
        }
        place(cut.size)
    }

    // The rows showing, the first pins' first (TopRowCells).
    fun shownRows(): List<View> = rows.take(shown).filter { it.isShown }

    // As many of the rows as fit in that height; true when that is another
    // number than shows.
    fun fit(heightPx: Int): Boolean {
        val fits = TopRows.fitting(heights, heightPx - roomPx)
        return (fits != shown).also { if (it) place(fits) }
    }

    fun show(visible: Boolean) {
        first.isVisible = visible
        more.isVisible = visible && shown > 1
    }

    // The rows sit as close as a grid's: the room a lone row keeps above and
    // below stays only outside them all.
    private fun place(count: Int) {
        shown = count
        val top = if (upward) count - 1 else 0
        val bottom = if (upward) 0 else count - 1
        rows.forEachIndexed { index, row ->
            row.setPadding(0, if (index == top) roomPx / 2 else 0, 0, if (index == bottom) roomPx / 2 else 0)
            if (index > 0) row.isVisible = index < count
        }
        more.isVisible = first.isVisible && count > 1
    }
}

// Nebula: how many top rows there are, by the setting, the apps and the room.
internal object TopRows {
    const val MAX = 5

    // How many rows of apps the list keeps under more than one top row.
    const val LIST_ROWS = 2

    // How much of a row a list has to keep over a row at the bottom.
    private const val LEAST_OF_A_ROW = 2f / 3

    fun of(prefs: LauncherPrefs): Int = DrawerExtras.of(prefs).drawerTopRows.coerceIn(1, MAX)

    // How many apps they have places for.
    fun slots(prefs: LauncherPrefs, columns: Int): Int = columns * of(prefs)

    // The apps row by row: no more rows than there are apps for, the last one
    // cut short by them.
    fun <T> cut(apps: List<T>, columns: Int): List<List<T>> = apps.chunked(columns)

    // What of the height they share with the list is theirs: the list keeps
    // room for two rows of its own (listRowPx), and the strip between them its
    // own. sharedPx: 0 or less while it isn't known, which leaves them one row.
    fun allowance(sharedPx: Int, stripPx: Int, listRowPx: Int): Int =
        if (sharedPx <= 0) 0 else (sharedPx - stripPx - LIST_ROWS * listRowPx).coerceAtLeast(0)

    // Whether a row at the drawer's bottom, which stays while the list scrolls,
    // leaves the list the icons of a row to scroll by, two thirds of it. On
    // its side with a dock a phone has no room for both, and the app list
    // would be out of reach. Not known yet (sharedPx 0 or less) it does.
    fun leavesList(sharedPx: Int, rowPx: Int, listRowPx: Int): Boolean =
        sharedPx <= 0 || sharedPx - rowPx >= listRowPx * LEAST_OF_A_ROW

    // How many of the rows this tall, one at least, fit in that height.
    fun fitting(heights: List<Int>, heightPx: Int): Int {
        var used = 0
        return heights.takeWhile { row ->
            used += row
            used <= heightPx
        }.size.coerceAtLeast(1)
    }

    // The rows a page of the Horizontal pages style holds in heightPx, of the
    // count set: the top rows past the first (extraPx) take the place of some,
    // rather than press every row on the page into what they leave.
    fun pageRows(set: Int, heightPx: Int, extraPx: Int): Int =
        if (extraPx <= 0 || heightPx <= 0) set else (set * heightPx / (heightPx + extraPx)).coerceAtLeast(1)
}

// Nebula: the height the top rows and the list have between them, as it is with
// no keyboard up: the rows would come and go with it. 0 until the drawer has
// been laid out in the window as it is.
internal class TopRowsRoom {
    private var keptPx = 0
    private var keptWidthPx = 0
    private var stale = true

    // Turned, or the window resized: every height is the old window's until
    // the next layout. By those, five upright rows stood in a drawer lying
    // down, which left the pages under them no height at all.
    fun onResized() {
        stale = true
        keptPx = 0
    }

    fun onLaidOut() {
        stale = false
    }

    fun of(laidOutPx: Int, widthPx: Int, keyboardUp: Boolean): Int {
        // The height kept is one screen's (DrawerController.gridRowsHeight).
        if (widthPx != keptWidthPx) keptPx = 0
        // Stale, none is kept: 0.
        if (stale || (keyboardUp && keptPx > 0)) return keptPx
        if (!keyboardUp && laidOutPx > 0) {
            keptPx = laidOutPx
            keptWidthPx = widthPx
        }
        return laidOutPx
    }
}
