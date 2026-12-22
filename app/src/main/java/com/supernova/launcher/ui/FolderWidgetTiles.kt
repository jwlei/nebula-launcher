package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.view.MotionEvent
import android.view.View
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderWidgetGrid.Box
import com.supernova.launcher.widget.FolderWidgetSettings

// Nebula: a Folder widget's icons: the tiles an open folder's card has
// (FolderMemberAdapter), in the grid that fits the room this view is given
// (FolderWidgetGrid), fitted again with each new size. What doesn't fit is
// scrolled to (FolderWidgetScroll).
@SuppressLint("ViewConstructor")
internal class FolderWidgetTiles(
    context: Context,
    private val viewModel: LauncherViewModel,
    private val icons: ItemIcons
) : EdgeFadeRecyclerView(context) {

    // What a tap and a hold on an icon do, given its tile. No hold where the
    // widget is only shown.
    class Acts(val tap: (LauncherItem, View) -> Unit, val hold: ((LauncherItem, View) -> Unit)?)

    // Where the finger that is down landed: on an icon or its name, or
    // beside them, though in the same cell.
    private enum class Press { NONE, ICON, BESIDE }

    val scroll = FolderWidgetScroll(this)
    var tiles: FolderMemberAdapter? = null
        private set
    private var settings = FolderWidgetSettings()
    private var textColor: Int? = null
    // The room the grid was last fitted to; null to fit it again.
    private var fitted: Box? = null
    private var fromStart = true
    private var smooth = true
    // Whether every icon is in the cache: until then one that isn't leaves
    // its place empty rather than being rendered on the main thread.
    private var rendered = false
    private var press = Press.NONE
    private var holds = false

    // An icon's hold is its own; one beside it is the widget's.
    val holdsPress: Boolean get() = holds && press == Press.ICON

    var sideways: Boolean
        get() = scroll.sideways
        set(value) {
            if (scroll.sideways == value) return
            scroll.sideways = value
            fitted = null
            requestLayout()
        }

    init {
        // A corner badge reaches past its tile (#669).
        clipChildren = false
        isNestedScrollingEnabled = false
        itemAnimator = null
    }

    // prefs: the folder's (FolderLooks.prefs), with the widget's own labels.
    fun show(content: FolderWidgetContent, prefs: LauncherPrefs, settings: FolderWidgetSettings, acts: Acts) {
        // Another folder starts from its first icon; the same one, changed,
        // stays where it was scrolled to.
        if (settings.source?.isFolderOf(this.settings.source) != true) fromStart = true
        this.settings = settings
        scroll.hint = settings.scrollHint
        smooth = Animations.enabled(prefs)
        holds = acts.hold != null
        val next = FolderMemberAdapter(
            appCatalog = viewModel.appCatalog(),
            showLabels = prefs.folderLabels,
            labelPrefs = prefs,
            iconScale = FolderLooks.iconScale(prefs),
            onClick = { item -> acts.tap(item, tileOf(item) ?: this) },
            // A screen reader's comes with no finger down, on an icon.
            onLongPress = acts.hold?.let { hold ->
                { tile, item -> if (press != Press.BESIDE) hold(item, tile) }
            }
        )
        icons.drawFolderTiles(next)
        val own = next.shortcutIcon
        next.shortcutIcon = { item ->
            val inside = content.folders[item.id]
            if (inside != null) {
                icons.drawerFolderIcon(inside, viewModel.drawerFolderApps(inside), nested = false)
            } else {
                own(item) ?: placeOf(item)
            }
        }
        val spacing = FolderSpacing.of(prefs)
        next.cellPaddingPx =
            FolderPopup.cellPadPx(context, spacing.paddingH) to FolderPopup.cellPadPx(context, spacing.paddingV)
        next.labelColor = textColor
        next.submit(content.items)
        tiles = next
        render(next)
        fitted = null
        requestLayout()
    }

    fun wear(text: Int) {
        textColor = text
        tiles?.labelColor = text
        refreshIcons()
    }

    fun refreshIcons() {
        tiles?.refreshIcons()
    }

    private fun tileOf(item: LauncherItem): View? =
        tiles?.positionOf(item.id)?.let(::findViewHolderForAdapterPosition)?.itemView

    // Nothing in the place of an icon still to be rendered.
    private fun placeOf(item: LauncherItem): Drawable? {
        val app = item.takeUnless { rendered }?.toLaunchableApp() ?: return null
        val missing = viewModel.appCatalog().cachedIcon(app, item.appEdit) == null
        return if (missing) Color.TRANSPARENT.toDrawable() else null
    }

    private fun render(shown: FolderMemberAdapter) {
        val late = ItemIcons.LateIcons()
        shown.members.filter { it.itemType != ItemType.FOLDER }.forEach { item ->
            item.toLaunchableApp()?.let { icons.cachedOrLater(it, item.appEdit, late) }
        }
        rendered = false
        val pending = late.start(viewModel.appCatalog()) {
            if (tiles === shown) {
                rendered = true
                refreshIcons()
            }
        }
        if (!pending) rendered = true
    }

    override fun onMeasure(widthSpec: Int, heightSpec: Int) {
        val width = MeasureSpec.getSize(widthSpec)
        val height = MeasureSpec.getSize(heightSpec)
        // Measured many times over while something moves; laid out only for a
        // new size, or for a folder just shown (which clears fitted).
        if (fitted?.width != width || fitted?.height != height) layFor(width, height)
        super.onMeasure(widthSpec, heightSpec)
    }

    private fun layFor(width: Int, height: Int) {
        val box = Box(width, height)
        val shown = tiles?.takeUnless { box.isEmpty } ?: return
        fitted = box
        val from = if (fromStart) FolderWidgetScroll.Place(0) else scroll.place
        fromStart = false
        shown.members.maxByOrNull { it.shownLabel.length }?.let { longest ->
            scroll.lay(fit(shown, longest, box), box.width, from, smooth)
        }
        // Set again even when it is the same one: its tiles are made anew,
        // at their cells' new size.
        adapter = shown
    }

    // longest: the member with the longest name, whose tile takes the most
    // lines: every other is as high or lower.
    private fun fit(shown: FolderMemberAdapter, longest: LauncherItem, box: Box): FolderWidgetGrid {
        val narrowest = FolderPopup.narrowestCellPx(context, shown.iconScale) + 2 * shown.cellPaddingPx.first
        val least = dp(LEAST_ICON_DP)
        val full = shown.measure(longest, narrowest.coerceAtLeast(1), this)
        val lowest = full.heightPx - (full.iconPx - least).coerceAtLeast(0)
        val tile = FolderWidgetGrid.Tile(narrowest.coerceAtLeast(1), full.heightPx, lowest)
        val fit = FolderWidgetGrid.fit(shown.itemCount, box, tile, settings)
        val drawn = shown.measure(longest, fit.cellWidth, this)
        val spare = fit.cellHeight - drawn.heightPx
        shown.cellWidthPx = fit.cellWidth
        shown.cell = FolderMemberAdapter.Cell(
            heightPx = fit.cellHeight,
            topPx = spare.coerceAtLeast(0) / 2,
            maxIconPx = if (spare < 0) (drawn.iconPx + spare).coerceAtLeast(least) else Int.MAX_VALUE
        )
        return fit
    }

    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_DOWN) {
            val tile = findChildViewUnder(ev.x, ev.y)
            press = if (tile != null && onIcon(tile, ev.x, ev.y)) Press.ICON else Press.BESIDE
        }
        val handled = super.dispatchTouchEvent(ev)
        val over = ev.actionMasked == MotionEvent.ACTION_UP || ev.actionMasked == MotionEvent.ACTION_CANCEL
        if (over) press = Press.NONE
        return handled
    }

    private companion object {
        // The smallest an icon gets, in rows set by hand that are lower than
        // its full size.
        const val LEAST_ICON_DP = 24
    }
}

// Whether a point of the list's is on this tile's icon, or as near as a
// finger aimed at it lands, or on its name.
private fun onIcon(tile: View, x: Float, y: Float): Boolean {
    val at = Rect()
    val label = tile.findViewById<View>(R.id.label)
    val left = (x - tile.left).toInt()
    val top = (y - tile.top).toInt()
    label.getHitRect(at)
    if (label.isVisible && at.contains(left, top)) return true
    tile.findViewById<View>(R.id.icon).getHitRect(at)
    val near = tile.context.dp(NEAR_ICON_DP)
    at.inset(-near, -near)
    return at.contains(left, top)
}

private const val NEAR_ICON_DP = 8
