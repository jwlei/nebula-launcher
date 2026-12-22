package com.supernova.launcher.ui

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.view.View
import androidx.core.graphics.drawable.toDrawable
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderWidgetGrid.Box
import com.supernova.launcher.widget.FolderWidgetSettings

// Nebula: a Folder widget's icons: the tiles an open folder's card has
// (FolderMemberAdapter), in the grid that fits the room this view is given
// (FolderWidgetGrid), fitted again with each new size. hold: a screen
// reader's long press on an icon, which is the widget's own.
@SuppressLint("ViewConstructor")
internal class FolderWidgetTiles(
    context: Context,
    private val viewModel: LauncherViewModel,
    private val icons: ItemIcons,
    hold: () -> Unit
) : EdgeFadeRecyclerView(context) {

    private val columns = Columns(context)
    private var tiles: FolderMemberAdapter? = null
    private var settings = FolderWidgetSettings()
    private var textColor: Int? = null
    // The room the grid was last fitted to; null to fit it again.
    private var fitted: Box? = null
    // Whether every icon is in the cache: until then one that isn't leaves
    // its place empty rather than being rendered on the main thread.
    private var rendered = false

    init {
        layoutManager = columns
        // A corner badge reaches past its tile (#669).
        clipChildren = false
        isNestedScrollingEnabled = false
        itemAnimator = null
        addOnChildAttachStateChangeListener(object : OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(view: View) = ViewCompat.replaceAccessibilityAction(
                view, AccessibilityActionCompat.ACTION_LONG_CLICK, null
            ) { _, _ ->
                hold()
                true
            }

            override fun onChildViewDetachedFromWindow(view: View) = Unit
        })
    }

    // prefs: the folder's (FolderLooks.prefs). onTap: with the tile tapped.
    fun show(
        content: FolderWidgetContent,
        prefs: LauncherPrefs,
        settings: FolderWidgetSettings,
        onTap: (LauncherItem, View) -> Unit
    ) {
        this.settings = settings
        val next = FolderMemberAdapter(
            appCatalog = viewModel.appCatalog(),
            showLabels = prefs.folderLabels,
            labelPrefs = prefs,
            iconScale = FolderLooks.iconScale(prefs),
            onClick = { item -> onTap(item, tileOf(item) ?: this) },
            onLongPress = null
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
        val box = Box(MeasureSpec.getSize(widthSpec), MeasureSpec.getSize(heightSpec))
        val shown = tiles
        if (shown != null && box != fitted && !box.isEmpty) {
            fitted = box
            shown.members.maxByOrNull { it.shownLabel.length }?.let { fit(shown, it, box) }
            // Set again even when it is the same one: its tiles are made
            // anew, at their cells' new size.
            adapter = shown
        }
        super.onMeasure(widthSpec, heightSpec)
    }

    // longest: the member with the longest name, whose tile takes the most
    // lines: every other is as high or lower.
    private fun fit(shown: FolderMemberAdapter, longest: LauncherItem, box: Box) {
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
        columns.spanCount = fit.columns
        columns.scrolls = fit.scrolls
        fadeTop = if (fit.scrolls) dp(FADE_DP) else 0
        fadeBottom = fadeTop
    }

    // Scrolls only where there is more to see: a swipe over a widget that
    // shows everything is the home screen's.
    private class Columns(context: Context) : GridLayoutManager(context, 1) {
        var scrolls = false
        override fun canScrollVertically(): Boolean = scrolls && super.canScrollVertically()
    }

    private companion object {
        // The smallest an icon gets, in rows set by hand that are lower than
        // its full size.
        const val LEAST_ICON_DP = 24

        // Shorter than the drawer's: a widget may be one row high.
        const val FADE_DP = 16
    }
}
