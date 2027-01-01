package com.jwlei.nebula.onboarding

import android.content.Context
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.util.AttributeSet
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import com.jwlei.nebula.R
import com.jwlei.nebula.data.ContainerType
import com.jwlei.nebula.data.ItemType
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherModel
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.WorkspaceGeometry
import com.jwlei.nebula.ui.BarWidth
import com.jwlei.nebula.ui.BottomChrome
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.DockContent
import com.jwlei.nebula.ui.DockFrame
import com.jwlei.nebula.ui.DockWidth
import com.jwlei.nebula.ui.FadingTextView
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LabelStyler
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.SearchBarView
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.math.roundToInt

// The first run's live preview: the home screen's first page and its dock,
// laid out at the screen's own size from the settings and the layout as
// they are now, with the launcher's own icons, labels and search bar. The
// wallpaper isn't drawn: the pane this sits in shows the real one through
// (PreviewPane). Its parent scales it down to fit, or up close to the dock
// for the steps about icons (see camera).
class HomePreviewView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : FrameLayout(context, attrs) {

    // The home screen this stands for, in pixels, and the system bars over it.
    var homeWidth = 0
    var homeHeight = 0
    var topInset = 0
    var bottomInset = 0

    // Nebula: what stands how far from what; even ones for the first run.
    internal var gaps = HomeGaps()

    // Nebula: the view that stands for the screen, by which the dock and the
    // search bar find their part of the wallpaper to blur; null where the real
    // wallpaper shows through (the first run).
    internal var stage: View? = null

    // Nebula: where things stand, as last bound; null before.
    internal var stands: HomeStands? = null
        private set

    // Nebula: where the page ends and the dock or the search bar starts, as
    // last bound; 0 before.
    var pageBottom = 0
        private set

    init {
        // Icons' shadows fall outside them (ShadowedIconDrawable), below
        // a dock icon past its column.
        clipChildren = false
        clipToPadding = false
    }

    // Nebula: stands for a home screen of `size` (width to height); false
    // when it already did, so the caller draws again only on a change.
    fun standFor(size: Pair<Int, Int>): Boolean {
        val changed = homeWidth != size.first || homeHeight != size.second
        homeWidth = size.first
        homeHeight = size.second
        return changed
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(
            MeasureSpec.makeMeasureSpec(homeWidth, MeasureSpec.EXACTLY),
            MeasureSpec.makeMeasureSpec(homeHeight, MeasureSpec.EXACTLY)
        )
    }

    // Rebuilds the whole page: binds are rare (a choice tapped) and the
    // page is a dozen views. `icons` holds each item's icon by its id.
    fun bind(prefs: LauncherPrefs, model: LauncherModel, icons: Map<String, Drawable>) {
        removeAllViews()
        if (homeWidth <= 0 || homeHeight <= 0) return
        val chrome = chromeFor(prefs)
        pageBottom = chrome.top
        // A bar pinned at the top pushes the grid down under it.
        val gridTop = (chrome.gridTop ?: topInset) + dp(gaps.over)
        val lowBar = chrome.barTop != null && chrome.gridTop == null
        val floor = HomeGaps.gridFloor(prefs.dock, lowBar, chrome.top, homeHeight - bottomInset, dp(gaps.arrow))
        val gridBottom = floor - dp(gaps.under)
        val sidePad = dp(gaps.sides)
        stands = HomeStands(
            homeWidth, topInset, homeHeight - bottomInset,
            gridFrom = chrome.gridTop ?: topInset, grid = gridTop to gridBottom, sides = sidePad,
            bar = chrome.barTop?.let { it to it + dp(gaps.barHeight) },
            dock = chrome.dockTop?.let { it to it + chrome.dockHeight }
        )
        val cols = prefs.home.gridCols.coerceAtLeast(1)
        val rows = prefs.home.gridRows.coerceAtLeast(1)
        val cellW = (homeWidth - 2 * sidePad) / cols.toFloat()
        val cellH = (gridBottom - gridTop) / rows.toFloat()

        // Placed as the home screen places them: an item off this grid
        // takes the cell it would be fitted to there.
        WorkspaceGeometry.fitted(model, cols, rows, prefs.home.subgrid, prefs.widgets.widgetPrecision).items
            .filter { it.container == ContainerType.WORKSPACE && it.page == 0 }
            .forEach { item ->
                val rect = WorkspaceGeometry.itemRect(item, cols, rows)
                val view = if (item.itemType == ItemType.WIDGET) {
                    widgetPlate(context, prefs, dp(WIDGET_RADIUS_DP).toFloat())
                } else {
                    val size = desktopIcon(context, prefs, cellW, cellH)
                    iconColumn(item, icons[item.id], prefs, size, prefs.labels.showLabels, LabelContext.DESKTOP)
                }
                addAt(
                    view, sidePad + rect.left * cellW, gridTop + rect.top * cellH,
                    (rect.right - rect.left) * cellW, (rect.bottom - rect.top) * cellH
                )
            }

        chrome.dockTop?.let { dockTop -> addDock(prefs, model, icons, dockTop, chrome) }
        chrome.barTop?.let { barTop -> addBar(prefs, barTop) }
        for (i in 0 until childCount) (getChildAt(i).background as? BackdropDrawable)?.stage = stage
    }

    // Where the dock and the search bar sit, from the bottom up, as the home
    // screen stacks them. gridTop is set when the bar sits at the top instead.
    // Nebula: the dock's frame (its margin at the sides and its icons' room)
    // and how far its background reaches under its icons: behind the
    // navigation bar, to the screen's foot.
    private class Chrome(
        val top: Int,
        val dockTop: Int?,
        val dockHeight: Int,
        val barTop: Int?,
        val gridTop: Int? = null
    ) {
        lateinit var frame: DockFrame.Frame
        lateinit var rows: DockContent.Home
        var reach = 0
    }

    // Nebula: placed as the home screen places them (LauncherActivity): the
    // bar where its mode lets it be (SearchBarPlacement.onHome), the dock
    // off its sides and the screen's foot as its frame and bottom margin
    // say, on the navigation bar when it runs edge to edge.
    private fun chromeFor(prefs: LauncherPrefs): Chrome {
        val placement = SearchBarPlacement.onHome(prefs, SearchBarConfig.decode(prefs.search.searchBarConfig).desktop)
        val dock = prefs.dock.dockEnabled
        val bg = prefs.dock.dockBgStyle != DockBgStyle.NONE
        val underBar = dock && placement.underDock
        val behindNav = bg && prefs.dock.dockBgBehindNav && !underBar
        val fullBleed = bg && DockWidth.rests(prefs) && !behindNav && !underBar
        val margin = if (behindNav || fullBleed) 0 else dp(SurfaceSpacing.dockBottomMargin(prefs))
        val frame = DockFrame.of(
            prefs, resources.displayMetrics.density, behindNav || fullBleed, behindNav, BarWidth.screenDp(context)
        )
        val rows = DockContent.home(context, prefs)
        val dockHeight = rows.height + frame.padTop + frame.padBottom
        return placed(prefs, placement, homeHeight - bottomInset - margin, dockHeight).apply {
            this.frame = frame
            this.rows = rows
            reach = if (behindNav) bottomInset else 0
        }
    }

    // dockFoot: where the dock's icons end when nothing is under it.
    private fun placed(prefs: LauncherPrefs, placement: SearchBarPlacement, dockFoot: Int, dockHeight: Int): Chrome {
        val bottom = homeHeight - bottomInset - dp(gaps.barFoot)
        val barHeight = dp(gaps.barHeight)
        val gap = dp(gaps.barToDock)
        val dock = prefs.dock.dockEnabled
        if (placement == SearchBarPlacement.TOP) {
            val bar = BottomChrome.topBar(resources.displayMetrics.density, topInset, gaps.barTop, gaps.barHeight)
            val dockTop = if (dock) dockFoot - dockHeight else null
            return Chrome(dockTop ?: bottom, dockTop, if (dock) dockHeight else 0, bar.barTop, bar.pagerTop)
        }
        return when {
            dock && placement.underDock -> {
                val barTop = bottom - barHeight
                val dockTop = barTop - gap - dockHeight
                Chrome(dockTop, dockTop, dockHeight, barTop)
            }
            placement == SearchBarPlacement.DOCK_ABOVE && dock -> {
                val dockTop = dockFoot - dockHeight
                val barTop = dockTop - gap - barHeight
                Chrome(barTop, dockTop, dockHeight, barTop)
            }
            placement == SearchBarPlacement.PERSISTENT -> Chrome(bottom - barHeight, null, 0, bottom - barHeight)
            dock -> Chrome(dockFoot - dockHeight, dockFoot - dockHeight, dockHeight, null)
            else -> Chrome(bottom, null, 0, null)
        }
    }

    private fun addDock(
        prefs: LauncherPrefs,
        model: LauncherModel,
        icons: Map<String, Drawable>,
        top: Int,
        chrome: Chrome
    ) {
        val height = chrome.dockHeight
        val frame = chrome.frame
        val width = homeWidth - 2 * frame.margin
        val plate = View(context)
        // Nebula: painted as the dock is (DockPlate): its colour or gradient,
        // border, shadow and blur.
        if (com.jwlei.nebula.ui.DockPlate.dress(plate, prefs)) {
            if (chrome.reach > 0) {
                // Behind the navigation bar its foot is square, as there.
                val radius = com.jwlei.nebula.ui.DockPlate
                    .homeRadiusPx(prefs, resources.displayMetrics.density, squareBottom = true)
                (plate.background as? GradientDrawable)?.cornerRadii =
                    floatArrayOf(radius, radius, radius, radius, 0f, 0f, 0f, 0f)
            }
            addAt(plate, frame.margin.toFloat(), top.toFloat(), width.toFloat(), (height + chrome.reach).toFloat())
        }
        val count = prefs.dock.dockCount.coerceAtLeast(1)
        val slot = (width - 2 * frame.padSide) / count.toFloat()
        val start = frame.margin + frame.padSide
        val rows = chrome.rows
        model.items
            // Nebula: a docked widget has no icon to draw here; its slot stays empty.
            .filter { it.container == ContainerType.DOCK && it.rank in 0 until count * rows.rows }
            .filter { it.itemType != ItemType.WIDGET }
            .forEach { item ->
                val view = iconColumn(item, icons[item.id], prefs, rows.icon, prefs.dock.dockLabels, LabelContext.DOCK)
                val rowTop = top + frame.padTop + rows.top(item.rank / count)
                addAt(view, start + item.rank % count * slot, rowTop.toFloat(), slot, rows.row.toFloat())
            }
    }

    private fun addBar(prefs: LauncherPrefs, top: Int) {
        val bar = SearchBarView(context).apply {
            interactive = false
            isClickable = false
            isLongClickable = false
            importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS
        }
        // Nebula: in from the sides as the home screen's (SurfaceSpacing).
        val side = dp(SurfaceSpacing.barSide(prefs, BarWidth.screenDp(context)))
        addAt(bar, side.toFloat(), top.toFloat(), (homeWidth - 2 * side).toFloat(), dp(gaps.barHeight).toFloat())
        val surface = Styles.resolve(context, prefs).of(SurfaceId.SEARCH_BAR)
        bar.apply(
            SearchBarConfig.decode(prefs.search.searchBarConfig).desktop, surface,
            com.jwlei.nebula.ui.theme.SurfaceShadows.of(prefs, SurfaceId.SEARCH_BAR), gaps.barHeight
        )
    }

    // An icon and its label, as item_icon.xml builds one: the icon at size,
    // and the label under it.
    @Suppress("LongParameterList")
    private fun iconColumn(
        item: LauncherItem,
        icon: Drawable?,
        prefs: LauncherPrefs,
        size: Int,
        labels: Boolean,
        labelContext: LabelContext
    ): View {
        val column = LinearLayout(context)
        column.orientation = LinearLayout.VERTICAL
        column.gravity = Gravity.CENTER
        column.clipChildren = false
        val image = ImageView(context)
        if (icon != null) {
            image.setImageDrawable(icon)
        } else {
            // A folder, or an app this phone can't draw: a plain plate.
            image.setImageDrawable(GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(PLACEHOLDER)
            })
        }
        column.addView(image, LinearLayout.LayoutParams(size, size))
        if (labels) {
            val label = FadingTextView(context)
            label.text = item.label
            label.maxLines = 1
            label.gravity = Gravity.CENTER_HORIZONTAL
            label.setPadding(dp(2), resources.getDimensionPixelSize(R.dimen.icon_label_gap), dp(2), 0)
            LabelStyler.apply(label, prefs, onWallpaper = true, context = labelContext)
            column.addView(label, LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT))
        }
        return column
    }

    private fun addAt(view: View, left: Float, top: Float, width: Float, height: Float) {
        addView(view, LayoutParams(width.roundToInt(), height.roundToInt()).apply {
            leftMargin = left.roundToInt()
            topMargin = top.roundToInt()
        })
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).roundToInt()

    private companion object {
        const val WIDGET_RADIUS_DP = 16
        const val PLACEHOLDER = 0x40FFFFFF
    }
}

// An icon on the page: at the icon size, shrunk to fit its cell.
private fun desktopIcon(context: Context, prefs: LauncherPrefs, cellW: Float, cellH: Float): Int {
    val labelRoom = if (prefs.labels.showLabels) context.dp(LABEL_ROOM_DP) else 0
    val inset = context.dp(ICON_INSET_DP)
    return minOf(context.dp(ICON_DP) * prefs.icons.iconScale, cellW - inset, cellH - labelRoom - inset)
        .roundToInt().coerceAtLeast(1)
}

private const val ICON_DP = 48
private const val ICON_INSET_DP = 8
private const val LABEL_ROOM_DP = 22

// Nebula: a widget's place, in the widgets' look, their colour, corners and
// border, as a widget the launcher draws wears it. radius: when its style
// sets none.
private fun widgetPlate(context: Context, prefs: LauncherPrefs, radius: Float): View = View(context).apply {
    val look = Styles.resolve(context, prefs).of(SurfaceId.WIDGETS)
    val density = resources.displayMetrics.density
    background = GradientDrawable().apply {
        val radii = look.cornerRadiiDp
        if (radii != null) {
            cornerRadii = FloatArray(radii.size) { radii[it] * density }
        } else {
            cornerRadius = radius
        }
        setColor(look.surface)
    }
    SurfaceBorder.apply(this, look.outline, density)
}
