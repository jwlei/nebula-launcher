package com.supernova.launcher.modes

import android.content.Context
import android.graphics.Color
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import com.supernova.launcher.R
import com.supernova.launcher.ui.dp

// The favorites, apps and widgets, as one row of the A-Z list: one under the
// other, or in a grid (TilePacking). It is at least as tall as the list, so
// every app starts below it, and stands at that room's top, middle or bottom.
class FavoritesSection(context: Context) : ViewGroup(context) {

    interface Host {
        fun wear(view: AppRow, item: ListRow)
        // Null while the widget can't be shown: its name stands in.
        fun widget(widget: FavoriteWidget): View?
        fun onMissing(widget: FavoriteWidget)
    }

    // The least height it takes.
    var room: () -> Int = { 0 }

    private val rows = ArrayList<AppRow>()
    private var cells: List<TilePacking.Cell> = emptyList()
    private var columns = 1
    private var gap = 0
    private var grow = ListGrow.TOP
    private var rowHeight = 0
    private var top = 0

    init {
        clipChildren = false
    }

    fun show(items: List<ListRow>, look: ListLook, host: Host) {
        val list = look.list
        columns = if (list.favoriteGrid) list.favoriteColumns.coerceAtLeast(1) else 1
        gap = dp(list.favoritesLook.gap)
        grow = list.grow
        var used = 0
        val views = items.map { item ->
            if (item is ListRow.Widget) {
                host.widget(item.widget)
                    ?: WidgetStandIn.of(context, item.widget) { host.onMissing(item.widget) }
            } else {
                if (used == rows.size) rows += AppRow(context)
                rows[used++].also { host.wear(it, item) }
            }
        }
        cells = TilePacking.pack(items.map(::spanOf), columns)
        hold(views)
        requestLayout()
    }

    // Left alone up to the first that differs: a widget taken out and put
    // back starts its list over, and a screen reader loses its place on a
    // row that is: a folder's, as its apps come in under it.
    private fun hold(views: List<View>) {
        val kept = children.zip(views.asSequence()).takeWhile { (now, next) -> now === next }.count()
        removeViews(kept, childCount - kept)
        views.drop(kept).forEach {
            (it.parent as? ViewGroup)?.removeView(it)
            addView(it, LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
    }

    private fun spanOf(item: ListRow): TilePacking.Span {
        val widget = (item as? ListRow.Widget)?.widget ?: return TilePacking.Span(1, 1)
        return TilePacking.Span(widget.cols, widget.rows)
    }

    // The open folder's row while a screen reader is on one of its apps:
    // where it reads on from once they are gone.
    fun folderRead(): View? {
        val here = rows.filter { it.parent === this }
        val inside = here.any { it.shown is ListRow.Member && it.isAccessibilityFocused }
        return if (inside) here.firstOrNull { (it.shown as? ListRow.Folder)?.open == true } else null
    }

    // The app or the widget there, in this view.
    fun itemAt(x: Float, y: Float): View? =
        children.firstOrNull { x >= it.left && x < it.right && y >= it.top && y < it.bottom }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.getSize(widthMeasureSpec)
        val apps = children.filterIsInstance<AppRow>()
        val any = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        apps.forEach { it.measure(exactly(width / columns), any) }
        // One height for all of them, so a widget covers whole rows.
        rowHeight = apps.maxOfOrNull { it.measuredHeight } ?: dp(ROW_DP)
        children.zip(cells.asSequence()).forEach { (view, cell) ->
            val around = insets(view)
            view.measure(
                exactly(width / columns * cell.cols - around.first * 2),
                exactly(rowHeight * cell.rows - around.second * 2)
            )
        }
        val content = rowHeight * TilePacking.rows(cells)
        val free = (room() - content).coerceAtLeast(0)
        top = when (grow) {
            ListGrow.TOP -> 0
            ListGrow.CENTER -> free / 2
            ListGrow.BOTTOM -> (free - dp(FOOT_DP)).coerceAtLeast(0)
        }
        setMeasuredDimension(width, content + free)
    }

    // An app's row has its gap inside it, a widget is given one.
    private fun insets(view: View): Pair<Int, Int> =
        if (view is AppRow) 0 to 0 else (if (columns > 1) dp(WIDGET_SIDE_DP) else 0) to gap / 2

    private fun exactly(size: Int) = MeasureSpec.makeMeasureSpec(size.coerceAtLeast(0), MeasureSpec.EXACTLY)

    override fun onLayout(changed: Boolean, l: Int, t: Int, r: Int, b: Int) {
        val column = width / columns
        children.zip(cells.asSequence()).forEach { (view, cell) ->
            val around = insets(view)
            val first = if (layoutDirection == LAYOUT_DIRECTION_RTL) columns - cell.x - cell.cols else cell.x
            val x = column * first + around.first
            val y = top + rowHeight * cell.y + around.second
            view.layout(x, y, x + view.measuredWidth, y + view.measuredHeight)
        }
    }

    companion object {
        // A row's height where there is no app to take it from.
        const val ROW_DP = 72
        private const val WIDGET_SIDE_DP = 4
        // Clear of the list's fading edge.
        private const val FOOT_DP = 32
    }
}

// A widget's name in its place: one to set up again, or a preview's.
object WidgetStandIn {
    fun of(context: Context, widget: FavoriteWidget, onSetUp: (() -> Unit)? = null): View = TextView(context).apply {
        setBackgroundResource(R.drawable.bg_widget_fallback)
        gravity = Gravity.CENTER
        setTextColor(Color.WHITE)
        text = if (onSetUp == null) widget.label else context.getString(R.string.widget_finish_setup, widget.label)
        onSetUp?.let { setUp -> setOnClickListener { setUp() } }
    }
}
