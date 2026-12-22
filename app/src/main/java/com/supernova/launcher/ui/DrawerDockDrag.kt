package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.GradientDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap

// Nebula: an app or folder held in the drawer dock and moved. Along the dock
// it lands in the cell under the finger, which can leave cells empty
// between ("x x o x"); over the list it comes off the dock, back into the
// tab's list; over a tab in the tab bar it goes into that tab. Held at the
// drawer's top it leaves for the home screen, as the list's drag does (the
// controller's hand-off). What a drop does is the drawer's (onDrop); cells
// are counted in columns, as DrawerDock.cells has them.
class DrawerDockDrag(
    private val parts: Parts,
    private val onDrop: (Drop) -> Unit
) : LiveDragController.WindowDrag {

    // row: the dock's cells; host: where the picture is drawn; tabAt: the
    // tab bar's tab under a point on the screen, with its bounds there;
    // home: the way on to the home screen, at the drawer list's top.
    class Parts(
        val row: View,
        val host: ViewGroup,
        val columns: Int,
        val tabAt: (Float, Float) -> Pair<Any, Rect>?,
        val home: HomeDropMark
    )

    // from: the cell it was held in.
    sealed class Drop(val from: Int) {
        class Place(from: Int, val to: Int) : Drop(from)
        class Off(from: Int) : Drop(from)
        class ToTab(from: Int, val tab: Any) : Drop(from)
    }

    private val row get() = parts.row
    private val host get() = parts.host
    private val context get() = row.context
    private var picture: BitmapDrawable? = null
    private val home get() = parts.home
    private var held: View? = null
    private var from = 0
    private var grabX = 0f
    private var grabY = 0f

    // What a let-go now would do.
    private var drop: Drop? = null

    // Round the cell or tab it would land in.
    private val mark = GradientDrawable().apply {
        cornerRadius = context.dp(MARK_RADIUS_DP).toFloat()
        setStroke(context.dp(MARK_STROKE_DP), MARK_COLOR)
        setColor(MARK_FILL)
    }

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        PressScale.release(anchor)
        val cell = childOf(row, anchor) ?: return false
        val rowAt = screenAt(row)
        val cellAt = screenAt(cell)
        from = columnAt(row, parts.columns, cellAt[0] + cell.width / 2f - rowAt[0])
        grabX = grabRawX - cellAt[0]
        grabY = grabRawY - cellAt[1]
        picture = cell.drawToBitmap().toDrawable(context.resources).also { host.overlay.add(it) }
        held = cell.also { it.alpha = 0f }
        place(rawX, rawY)
        home.show()
        return true
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        // A tab bar at the top lies above the list, where the way home is:
        // a tab under the finger is a place to drop on first.
        val tab = parts.tabAt(rawX, rawY)
        val atTop = tab == null && home.holds(rawY)
        home.armed(atTop)
        val column = columnAt(row, parts.columns, rawX - screenAt(row)[0])
        drop = when {
            atTop -> null
            row.isShown && rawY in rowBand() ->
                Drop.Place(from, column).also { markRect(columnRect(row, parts.columns, column)) }
            tab != null -> Drop.ToTab(from, tab.first).also { markRect(tab.second) }
            else -> Drop.Off(from)
        }
        if (drop == null || drop is Drop.Off) host.overlay.remove(mark)
        return !atTop
    }

    override fun drop() {
        val made = drop
        Haptics.drop(host, landed = made != null)
        end()
        made?.takeUnless { it is Drop.Place && it.to == it.from }?.let(onDrop)
    }

    override fun cancel() = end()

    override fun handOff() = end()

    // Home only after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.HOLD_MS
    override val leavesOnRelease: Boolean get() = false

    override fun pictureRect(): RectF? {
        val bounds = picture?.bounds ?: return null
        val hostAt = screenAt(host)
        return RectF(bounds).apply { offset(hostAt[0].toFloat(), hostAt[1].toFloat()) }
    }

    private fun end() {
        picture?.let(host.overlay::remove)
        picture = null
        host.overlay.remove(mark)
        home.hide()
        held?.alpha = 1f
        held = null
        drop = null
    }

    // Over the dock, or near enough above or below it, on the screen.
    private fun rowBand(): ClosedFloatingPointRange<Float> {
        val top = screenAt(row)[1].toFloat()
        val slack = context.dp(ROW_SLACK_DP)
        return top - slack..top + row.height + slack
    }

    // A rect on the screen, marked in the host.
    private fun markRect(onScreen: Rect) {
        val hostAt = screenAt(host)
        mark.bounds = Rect(onScreen).apply { offset(-hostAt[0], -hostAt[1]) }
        host.overlay.remove(mark)
        host.overlay.add(mark)
        // The picture stays over the mark.
        picture?.let {
            host.overlay.remove(it)
            host.overlay.add(it)
        }
    }

    // The picture at the finger, held where it was grabbed, a touch larger.
    private fun place(rawX: Float, rawY: Float) {
        val drawable = picture ?: return
        val hostAt = screenAt(host)
        val w = drawable.bitmap.width
        val h = drawable.bitmap.height
        val left = (rawX - hostAt[0] - grabX * LIFT).toInt()
        val top = (rawY - hostAt[1] - grabY * LIFT).toInt()
        drawable.bounds = Rect(left, top, left + (w * LIFT).toInt(), top + (h * LIFT).toInt())
        host.invalidate()
    }

    private companion object {
        const val LIFT = 1.08f
        const val ROW_SLACK_DP = 16
        const val MARK_RADIUS_DP = 14
        const val MARK_STROKE_DP = 2
        const val MARK_COLOR = 0x99FFFFFF.toInt()
        const val MARK_FILL = 0x22FFFFFF
    }
}

private fun screenAt(view: View) = IntArray(2).also(view::getLocationOnScreen)

// The child of parent the view is in.
private fun childOf(parent: View, view: View): View? {
    var child: View = view
    while (true) {
        val up = child.parent as? View ?: return null
        if (up === parent) return child
        child = up
    }
}

// A column of the row, on the screen.
private fun columnRect(row: View, columns: Int, column: Int): Rect {
    val rowAt = screenAt(row)
    val width = (row.width - row.paddingLeft - row.paddingRight) / columns
    val left = rowAt[0] + row.paddingLeft + column * width
    return Rect(left, rowAt[1], left + width, rowAt[1] + row.height)
}

// The column a point on the row falls in, x from the row's left.
private fun columnAt(row: View, columns: Int, x: Float): Int {
    val inner = row.width - row.paddingLeft - row.paddingRight
    val width = inner / columns.toFloat()
    return if (inner <= 0) 0 else ((x - row.paddingLeft) / width).toInt().coerceIn(0, columns - 1)
}
