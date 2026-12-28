package com.supernova.launcher.ui

import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.view.View
import android.view.ViewGroup
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.drawToBitmap
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.TopRowPins
import com.supernova.launcher.data.TopRowPlace

// Nebula: where an app let go now would be pinned in the drawer's top rows:
// the place among the pinned apps showing, and its cell on the screen. over:
// the cell the finger is on, which is that one or a later one.
class TopRowLanding(val index: Int, val cell: Rect, val over: Int)

// Nebula: the top rows' cells, counted along the rows from the first, as the
// apps in them are. rows: the rows showing, the first pins' first: the top
// one, or at the drawer's bottom the lowest.
internal class TopRowGrid(private val rows: () -> List<View>, private val columns: () -> Int) {

    // The rows' cell a view is, or is in; null for any other view.
    fun cellViewOf(view: View): View? {
        val shown = rows()
        return generateSequence(view) { it.parent as? View }.firstOrNull { cell -> shown.any { it === cell.parent } }
    }

    // Which cell that is, counted along the rows.
    fun cellOf(cellView: View): Int? {
        val row = cellView.parent as? ViewGroup ?: return null
        val line = rows().indexOf(row)
        return if (line < 0) null else line * columns() + row.indexOfChild(cellView)
    }

    // The cell under a point on the screen, or within slackPx above or below
    // the rows; null off them, or while they don't show.
    fun cellAt(rawX: Float, rawY: Float, slackPx: Int): Int? {
        val shown = rows().filter { it.isShown && it.width > 0 && inSight(it) }
        val count = columns()
        val heights = shown.map { IntArray(2).also(it::getLocationOnScreen)[1] to it.height }
        val line = TopRowPlace.lineAt(heights, rawY, slackPx)
        if (line == null || count <= 0) return null
        val row = shown[line]
        val inner = row.width - row.paddingLeft - row.paddingRight
        val x = rawX - IntArray(2).also(row::getLocationOnScreen)[0] - row.paddingLeft
        val column = if (inner <= 0) 0 else (x * count / inner).toInt().coerceIn(0, count - 1)
        return line * count + if (rtl(row)) count - 1 - column else column
    }

    // Not on the first of the Horizontal pages while another is turned to.
    private fun inSight(row: View): Boolean {
        val left = IntArray(2).also(row::getLocationInWindow)[0]
        return left < row.rootView.width && left + row.width > 0
    }

    fun rectOf(cell: Int): Rect? {
        val count = columns()
        val row = rows().getOrNull(cell / count)?.takeIf { it.isShown } ?: return null
        val column = cell % count
        return DropOutline.columnRect(row, count, if (rtl(row)) count - 1 - column else column)
    }

    private fun rtl(row: View): Boolean = row.layoutDirection == View.LAYOUT_DIRECTION_RTL
}

// Nebula: the top rows' cells as places among the pinned apps, for a drag
// (TopRowDrag, and the list's DrawerReorderDrag) and for a screen reader's
// Move earlier and Move later. A cell is counted along the rows from the
// first, as the apps are (DrawerController.topRowApps); the pinned apps are
// the first of them, so a place past the last pin is the end of the pins.
// apps: what the rows hold, in order. tab: whose rows they are, by its dock's
// key.
@Suppress("TooManyFunctions")
internal class TopRowCells(
    private val viewModel: LauncherViewModel,
    val grid: TopRowGrid,
    private val tab: () -> String?,
    private val apps: () -> List<LaunchableApp>
) {

    private fun pins(): TopRowPins = DrawerExtras.of(viewModel.state.value.prefs).topRow.forTab(tab())

    // The pinned apps the rows hold, in order.
    private fun shownPins(): List<String> {
        val pins = pins()
        return apps().map(TopRowPins::keyOf).takeWhile(pins::holds)
    }

    val atBottom: Boolean get() = pins().place == TopRowPlace.BOTTOM

    fun keyAt(cell: Int): String? = apps().getOrNull(cell)?.let(TopRowPins::keyOf)

    fun isPinned(key: String): Boolean = pins().holds(key)

    // Where the app held at that point would be pinned; null off the rows.
    fun landing(key: String, rawX: Float, rawY: Float, slackPx: Int = 0): TopRowLanding? {
        val cell = grid.cellAt(rawX, rawY, slackPx) ?: return null
        val index = pins().landing(key, cell, shownPins().size)
        return grid.rectOf(index)?.let { TopRowLanding(index, it, cell) }
    }

    // For an app held in the list: not one of the private space, which the
    // rows never show.
    fun landing(app: LaunchableApp, rawX: Float, rawY: Float): TopRowLanding? =
        if (app.privateSpace) null else landing(TopRowPins.keyOf(app), rawX, rawY)

    // Pinned at that place among the pins showing, or moved there.
    fun pin(key: String, index: Int) {
        val shown = shownPins()
        viewModel.editTopRow(tab()) { withPinAt(key, index, shown) }
    }

    fun pin(app: LaunchableApp, index: Int) = pin(TopRowPins.keyOf(app), index)

    // Off the rows; what it returns puts it back where it was, on that tab.
    fun unpin(key: String): () -> Unit {
        val from = tab()
        val before = pins().pins
        viewModel.editTopRow(from) { withoutPin(key) }
        return { viewModel.editTopRow(from) { withPinBack(before, key) } }
    }

    // Don't suggest, on an app that fills the rows.
    fun suggestedActions(host: View, app: LaunchableApp): List<IconAction> =
        if (isPinned(TopRowPins.keyOf(app))) emptyList() else TopRowMenu.suggestedActions(host, viewModel, app)

    // A pinned app's Move earlier and Move later, for a screen reader; none
    // at an end, nor while the drawer is locked.
    fun moveActions(app: LaunchableApp): List<IconAction> {
        val key = TopRowPins.keyOf(app)
        val shown = shownPins()
        val at = shown.indexOf(key)
        if (at < 0 || DrawerExtras.of(viewModel.state.value.prefs).locked) return emptyList()
        return listOfNotNull(
            IconAction(R.id.a11y_move_earlier, R.string.a11y_move_earlier) { pin(key, at - 1) }.takeIf { at > 0 },
            IconAction(R.id.a11y_move_later, R.string.a11y_move_later) { pin(key, at + 1) }
                .takeIf { at < shown.lastIndex }
        )
    }
}

// Nebula: an app held in the drawer's top rows and moved, as one held in the
// drawer dock is (DrawerDockDrag): its picture lifts, and the place it would
// take among the pinned apps is outlined. Let go there, a pinned app moves to
// that place and any other is pinned at it; a pinned app let go over the list,
// which is below the rows or, with them at the bottom, above, is unpinned. Held at the drawer's top it leaves for the
// home screen (the controller's hand-off).
internal class TopRowDrag(
    private val cells: TopRowCells,
    // Where the picture is drawn: the drawer's root.
    private val host: ViewGroup,
    private val home: HomeDropMark,
    // A pinned app was let go over the list: its key, and the way back.
    private val onUnpinned: (String, () -> Unit) -> Unit
) : LiveDragController.WindowDrag {

    private val context get() = host.context
    private val outline = DropOutline(host)
    private var picture: BitmapDrawable? = null
    private var held: View? = null
    private var key: String? = null
    private var from = -1
    private var start = -1
    private var grabX = 0f
    private var grabY = 0f

    // What a let-go now would do: the place among the pins, OFF for a pinned
    // app over the list, null for nothing.
    private var to: Int? = null

    override fun begin(anchor: View, grabRawX: Float, grabRawY: Float, rawX: Float, rawY: Float): Boolean {
        PressScale.release(anchor)
        val view = cells.grid.cellViewOf(anchor)
        val cell = view?.let(cells.grid::cellOf)
        val app = cell?.let(cells::keyAt)
        if (view == null || cell == null || app == null) return false
        key = app
        start = cell
        from = if (cells.isPinned(app)) cell else -1
        val at = IntArray(2).also(view::getLocationOnScreen)
        grabX = grabRawX - at[0]
        grabY = grabRawY - at[1]
        picture = view.drawToBitmap().toDrawable(context.resources).also { host.overlay.add(it) }
        held = view.also { it.alpha = 0f }
        place(rawX, rawY)
        home.show()
        return true
    }

    override fun move(rawX: Float, rawY: Float): Boolean {
        place(rawX, rawY)
        val atTop = home.holds(rawY)
        home.armed(atTop)
        val landing = key?.takeUnless { atTop }?.let { cells.landing(it, rawX, rawY, context.dp(ROW_SLACK_DP)) }
            // An app that isn't pinned, back on its own cell, stays as it is.
            ?.takeUnless { from < 0 && it.over == start }
        to = when {
            landing != null -> landing.index.also { outline.show(landing.cell, picture) }
            !atTop && from >= 0 && overList(rawY) -> OFF
            else -> null
        }
        if (landing == null) outline.hide()
        return !atTop
    }

    // On the list's side of the rows, not past them: over them is the way
    // home at the top, under them the dock or the bars at the bottom.
    private fun overList(rawY: Float): Boolean {
        val view = held ?: return false
        val top = IntArray(2).also(view::getLocationOnScreen)[1]
        return if (cells.atBottom) rawY < top + view.height else rawY > top
    }

    override fun drop() {
        val app = key
        val made = to
        Haptics.drop(host, landed = made != null)
        end()
        when {
            app == null || made == null || made == from -> Unit
            made == OFF -> onUnpinned(app, cells.unpin(app))
            else -> cells.pin(app, made)
        }
    }

    override fun cancel() = end()

    override fun handOff() = end()

    // Home only after a hold on the plate (HomeDropMark).
    override val exitDelayMs: Long get() = HomeDropMark.HOLD_MS
    override val leavesOnRelease: Boolean get() = false

    override fun pictureRect(): RectF? {
        val bounds = picture?.bounds ?: return null
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
        return RectF(bounds).apply { offset(hostAt[0].toFloat(), hostAt[1].toFloat()) }
    }

    private fun end() {
        picture?.let(host.overlay::remove)
        picture = null
        outline.hide()
        home.hide()
        held?.alpha = 1f
        held = null
        key = null
        to = null
    }

    // The picture at the finger, held where it was grabbed, a touch larger.
    private fun place(rawX: Float, rawY: Float) {
        val drawable = picture ?: return
        val hostAt = IntArray(2).also(host::getLocationOnScreen)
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
        const val OFF = Int.MIN_VALUE
    }
}
