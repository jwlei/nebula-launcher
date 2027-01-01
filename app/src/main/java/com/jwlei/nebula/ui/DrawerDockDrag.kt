package com.jwlei.nebula.ui

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.runLogged
import kotlin.math.floor
import kotlin.math.roundToInt

// Nebula: an entry held in the drawer dock and moved. Along the dock
// it lands in the cell under the finger, which can leave cells empty between,
// a wide widget with its middle there;
// over the list it comes off the dock; over a tab in the tab bar it goes into
// that tab. Held at the drawer's top it leaves for the home screen, as the
// list's drag does (the controller's hand-off). Cells are counted in columns,
// as DrawerDock.cells has them. A widget or a shortcut goes along the dock or off
// it alone.
class DrawerDockDrag(
    private val parts: Parts,
    private val onDrop: (Drop) -> Unit
) : LiveDragController.WindowDrag {

    // row: the dock's cells; host: where the picture is drawn; tabAt: the
    // tab bar's tab under a point on the screen, with its bounds there;
    // home: the way on to the home screen, at the drawer's top. takes:
    // whether an entry may be let go at a column (DrawerDock.withPlaced).
    class Parts(
        val row: View,
        val host: ViewGroup,
        val columns: Int,
        val tabAt: (Float, Float) -> Pair<Any, Rect>?,
        val home: HomeDropMark,
        val takes: (key: String, column: Int) -> Boolean
    )

    // key: the entry held (DrawerDock). to: the column it starts in.
    sealed class Drop(val key: String) {
        class Place(key: String, val to: Int) : Drop(key)
        class Off(key: String) : Drop(key)
        class ToTab(key: String, val tab: Any) : Drop(key)
    }

    private val row get() = parts.row
    private val host get() = parts.host
    private val context get() = row.context
    private var picture: BitmapDrawable? = null
    private val home get() = parts.home
    private var held: View? = null

    // The entry held, the column it started in and how many it takes.
    private var key = ""
    private var from = 0
    private var span = 1
    private var grabX = 0f
    private var grabY = 0f

    // What a let-go now would do.
    private var drop: Drop? = null

    // Round the cell or tab it would land in.
    private val outline = DropOutline(host)

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        PressScale.release(anchor)
        val cell = cellOf(row, anchor)
        val lifted = cell?.let { runLogged("draw dock drag picture") { it.drawToBitmap() }.getOrNull() }
        if (cell == null || lifted == null) return false
        val rowAt = screenAt(row)
        val cellAt = screenAt(cell)
        key = cell.getTag(R.id.tag_dock_entry) as String
        val one = (row.width - row.paddingLeft - row.paddingRight) / parts.columns.toFloat()
        span = (cell.width / one).roundToInt().coerceIn(1, parts.columns)
        from = columnAt(row, parts.columns, cellAt[0] + one / 2f - rowAt[0])
        grabX = grabRawX - cellAt[0]
        grabY = grabRawY - cellAt[1]
        picture = lifted.toDrawable(context.resources).also { host.overlay.add(it) }
        held = cell.also { it.alpha = 0f }
        place(rawX, rawY)
        home.show()
        return true
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        // A tab bar at the top can lie where the way home is: a tab under
        // the finger is a place to drop on first.
        val tab = parts.tabAt(rawX, rawY)
        val atTop = tab == null && home.holds(rawY)
        home.armed(atTop)
        drop = when {
            atTop -> null
            row.isShown && rawY in rowBand() -> placeAt(dockStart(along(row, rawX), parts.columns, span))
            tab != null -> Drop.ToTab(key, tab.first).takeIf { goesFurther(key) }
                ?.also { outline.show(tab.second, picture) }
            else -> Drop.Off(key)
        }
        if (drop == null || drop is Drop.Off) outline.hide()
        return !atTop
    }

    // Its columns from there outlined; null where the dock has no room for it.
    private fun placeAt(start: Int): Drop? {
        if (start != from && !parts.takes(key, start)) return null
        outline.show(DropOutline.columnRect(row, parts.columns, start, span), picture)
        return Drop.Place(key, start)
    }

    override fun drop() {
        val made = drop
        Haptics.drop(host, landed = made != null)
        end()
        made?.takeUnless { it is Drop.Place && it.to == from }?.let(onDrop)
    }

    override fun cancel() = end()

    override fun handOff() = end()

    // On to the home screen after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.holdMs
    override val leavesOnRelease: Boolean get() = false
    override val homeLocked: Boolean get() = home.locked
    override val leavesWindow: Boolean get() = parts.home.open

    override fun pictureRect(): RectF? {
        val bounds = picture?.bounds ?: return null
        val hostAt = screenAt(host)
        return RectF(bounds).apply { offset(hostAt[0].toFloat(), hostAt[1].toFloat()) }
    }

    private fun end() {
        picture?.let(host.overlay::remove)
        picture = null
        outline.hide()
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

    companion object {
        private const val LIFT = 1.08f
        private const val ROW_SLACK_DP = 16

        // Whether an entry can also go into a tab or on to the home screen:
        // an app and a folder can, a widget and a shortcut are the dock's.
        fun goesFurther(key: String): Boolean = DrawerDock.appOf(key) != null || DrawerDock.folderOf(key) != null

        // The key of the entry a view in the dock belongs to.
        fun keyOf(row: View, view: View): String? = cellOf(row, view)?.getTag(R.id.tag_dock_entry) as? String
    }
}

private fun screenAt(view: View) = IntArray(2).also(view::getLocationOnScreen)

// The entry's cell the view is, or is in.
private fun cellOf(row: View, view: View): View? = generateSequence(view) { it.parent as? View }
    .takeWhile { it !== row }.firstOrNull { it.getTag(R.id.tag_dock_entry) != null }

// How far across the row a point on the screen is, 0 to 1.
private fun along(row: View, rawX: Float): Float {
    val inner = row.width - row.paddingLeft - row.paddingRight
    return (rawX - screenAt(row)[0] - row.paddingLeft) / inner.coerceAtLeast(1)
}

// Where something [span] columns wide starts with its middle nearest the
// finger, which is [along] of the way across the dock. Pure for tests.
internal fun dockStart(along: Float, columns: Int, span: Int): Int =
    floor(along * columns - (span - 1) / 2f).toInt().coerceIn(0, (columns - span).coerceAtLeast(0))

// The column a point on the row falls in, x from the row's left.
internal fun columnAt(row: View, columns: Int, x: Float): Int {
    val inner = row.width - row.paddingLeft - row.paddingRight
    val width = inner / columns.toFloat()
    return if (inner <= 0) 0 else ((x - row.paddingLeft) / width).toInt().coerceIn(0, columns - 1)
}
