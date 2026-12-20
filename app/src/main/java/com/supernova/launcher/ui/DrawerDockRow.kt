package com.supernova.launcher.ui

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.backdrop.CastShadow
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceShapes
import com.supernova.launcher.ui.settings.DrawerDockSpacing
import com.supernova.launcher.ui.theme.SurfaceRoom

// Nebula: the drawer's dock (data/DrawerDock), a panel in the drawer's sheet
// over the foot of its list, its cells lined up with the drawer's columns as
// the top row's are (FrequentAppsRowView.bindLabeled). It lies over the
// list's lowest row rather than below the list, so the list keeps one
// height on every tab, dock or none, and scrolls under it; the list pads
// its end by space while a dock shows, so its last row comes to rest clear.
// Coloured as the DRAWER_DOCK surface, the drawer's until it has its own;
// shaped and spaced by the dock's own options.
//
// With a dock per tab, a tab swipe (follow) between two docks keeps the
// panel still and carries the rows; to or from a tab with none, the whole
// panel goes or comes with its tab, so a tab without a dock never shows an
// empty panel or another tab's icons. A tab picked slides its row in
// (slideIn). DrawerController places it, gives it its entries and hides it.
class DrawerDockRow(private val context: Context) {
    private val row = FrequentAppsRowView(context)

    // Its cells' row, for a drag to find a column under the finger.
    val cellsRow: View get() = row

    // The next tab's, beside it while a swipe moves it.
    private val peek = FrequentAppsRowView(context).apply { visibility = View.GONE }

    // Nebula: "+n" in the panel's end corner while n entries wait past the
    // columns (DrawerDock.overflow), so they aren't silently out of sight.
    private val more = TextView(context).apply {
        visibility = View.GONE
        gravity = Gravity.CENTER
        setTextSize(TypedValue.COMPLEX_UNIT_SP, MORE_TEXT_SP)
        val padH = context.dp(MORE_PAD_H_DP)
        setPadding(padH, 0, padH, 0)
        minHeight = context.dp(MORE_HEIGHT_DP)
        contentDescription = context.getString(R.string.drawer_dock_more_description)
        SpokenRole.button(this)
    }

    val view: FrameLayout = Overlay(context).apply {
        visibility = View.GONE
        clipChildren = false
        clipToPadding = false
        // It holds the presses over it: one on its empty part, between or
        // beside its cells, would reach the list under it.
        isClickable = true
        layoutParams = LinearLayout.LayoutParams(MATCH, WRAP)
        addView(row, FrameLayout.LayoutParams(MATCH, WRAP))
        addView(peek, FrameLayout.LayoutParams(MATCH, WRAP))
        addView(more, FrameLayout.LayoutParams(WRAP, WRAP, Gravity.TOP or Gravity.END))
        addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> notifySpace() }
    }

    // The drawer's columns and its cells' look; sidePx its side padding,
    // which the panel stands in from, so its cells sit over the columns.
    class Cells(val columns: Int, val look: FrequentAppsRowView.CellLook, val sidePx: Int)

    // Under it, at the sheet's foot: the navigation bar's.
    var footInset = 0
        set(value) {
            if (field == value) return
            field = value
            if (shownDock != null) place(shownRoom)
        }

    // The room the list leaves at its end for the tab's own dock: the panel
    // and a margin over and under it. 0 with none, also while a swipe
    // brings one in over a tab without.
    val space: Int
        get() {
            val shown = shownDock != null && view.isVisible && ownShown
            if (!shown || view.measuredHeight == 0) return 0
            return DrawerDockSpacing.extent(view) + DrawerDockSpacing.around(context, shownRoom)
        }

    // How far up from the list's foot the dock reaches, its margin over it
    // included: the list draws no rows below that, so they stop at the row
    // above the dock rather than passing under it. 0 with none.
    val cover: Int
        get() = space.let { if (it == 0) 0 else it + footInset }

    // The same for the panel as it last measured, the tab's own dock or not:
    // how far up a neighbouring tab's list, sliding in with a dock of its
    // own, stops its rows.
    val reach: Int
        get() = room.let { if (it == 0) 0 else it + footInset }

    // The room such a dock takes at the list's end, as space does for the
    // tab's own: what a neighbouring tab's list pads its end by.
    val room: Int
        get() {
            if (shownDock == null || view.measuredHeight == 0) return 0
            return DrawerDockSpacing.extent(view) + DrawerDockSpacing.around(context, shownRoom)
        }

    // Told when space changes, so the list pads its end to match.
    var onSpaceChanged: (() -> Unit)? = null
    private var lastSpace = 0

    private var shownDock: DrawerDock? = null

    // Nebula: its room as drawn (DrawerDockSpacing.room), set with the dock.
    private var shownRoom = SurfaceRoom()
    private var shownCells: Cells? = null
    private var textColor = 0

    // Whether the row holds the tab's own dock, not the empty stand-in a
    // swipe from a tab without one puts up.
    private var ownShown = false

    // A hide asked for mid-swipe: done once the swipe settles.
    private var hideOnSettle = false

    // What it showed last: a bind with the same is skipped, and whether
    // that had entries (ownShown again, after a hide).
    private var shownKey: String? = null
    private var shownHadEntries = false
    private var peekKey: String? = null

    // The cells drawn again at the next show, key or not: what the key
    // can't see moved (a badge, a paused app, the calendar's day).
    fun invalidate() {
        shownKey = null
    }

    fun hide() {
        if (peek.isVisible) {
            hideOnSettle = true
            return
        }
        view.visibility = View.GONE
        ownShown = false
        notifySpace()
    }

    // entries is asked for only when the key differs from the one shown:
    // building them sorts the apps and draws the folders' icons.
    fun show(
        prefs: LauncherPrefs,
        dock: DrawerDock,
        entries: () -> List<FrequentAppsRowView.Entry>,
        cells: Cells,
        key: String
    ) {
        hideOnSettle = false
        view.visibility = View.VISIBLE
        shownDock = dock
        shownRoom = DrawerDockSpacing.room(prefs, dock)
        shownCells = cells
        place(shownRoom)
        val resolved = Styles.resolve(context, prefs).of(SurfaceId.DRAWER_DOCK)
        textColor = resolved.text
        val radius = context.dp(if (dock.pill) PILL_DP else dock.radiusDp).toFloat()
        // With no background, a clear one of the same shape, for a border.
        val outlined = resolved.outline.widthDp > 0
        view.background = when {
            dock.background -> SurfaceShapes.background(resolved.surface, null, radius, SurfaceId.DRAWER_DOCK)
            outlined -> SurfaceShapes.background(Color.TRANSPARENT, null, radius)
            else -> null
        }
        // Nebula: its shadow round the background, none without one; before
        // its border, which a plain shape made one that paints it takes again.
        val shadow = CastShadow.painted(view, prefs, SurfaceId.DRAWER_DOCK)?.takeIf { dock.background }
        CastShadow.on(view, SurfaceId.DRAWER_DOCK, shadow, prefs)
        casts = shadow != null
        val config = StyleConfig.decode(prefs.styleConfig)
        val own = config.isOwn(SurfaceId.DRAWER_DOCK)
        if (dock.background || outlined) {
            SurfaceBorder.apply(view, resolved.outline, context.resources.displayMetrics.density)
        } else {
            view.foreground = null
        }
        // Its own blur, the wallpaper's picture behind it; the drawer's
        // shows through it until it has a style of its own.
        if (dock.background && own) Backdrop.apply(view, SurfaceId.DRAWER_DOCK)
        val fullKey = "$key|${resolved.surface}|${resolved.text}|$own"
        if (fullKey == shownKey) {
            ownShown = shownHadEntries
            notifySpace()
            return
        }
        val list = entries()
        ownShown = list.isNotEmpty()
        shownHadEntries = ownShown
        shownKey = fullKey
        row.bindLabeled(list, resolved.text, cells.columns, sidePaddingDp = 0, look = cells.look)
        measureNow()
        notifySpace()
    }

    // Nebula: the "+n" for count entries that don't fit, none at 0; a tap
    // hands it to onTap, which lists them. Call after show (its text colour).
    fun showOverflow(count: Int, onTap: (View) -> Unit) {
        more.isVisible = count > 0
        if (count <= 0) return
        more.text = context.getString(R.string.drawer_dock_more, count)
        // Its name hides the "+3" from a screen reader, so the name counts them.
        more.contentDescription = context.resources.getQuantityString(R.plurals.drawer_dock_more_count, count, count)
        more.setTextColor(textColor)
        more.background = GradientDrawable().apply {
            cornerRadius = context.dp(MORE_HEIGHT_DP).toFloat()
            setColor((MORE_PLATE_ALPHA shl ALPHA_SHIFT) or (textColor and RGB_MASK))
        }
        more.setOnClickListener(onTap)
    }

    // Measured here rather than at the next layout, so space is known in the
    // frame the tab's rows arrive: waiting a layout, the list drew them under
    // the dock for a frame (the flash on landing on a tab with a dock).
    private fun measureNow() {
        val parent = view.parent as? View
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams
        val width = if (parent == null || lp == null) 0 else
            parent.width - parent.paddingLeft - parent.paddingRight - lp.leftMargin - lp.rightMargin
        if (width <= 0) return
        view.measure(
            View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
            View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED)
        )
    }

    // Which of the two tabs a swipe passes between have a dock.
    enum class Passing {
        DOCK_TO_DOCK,

        // This tab has none: the panel was put up empty (show) to bring the
        // next tab's in.
        FROM_EMPTY,

        // The next tab has none.
        TO_EMPTY
    }

    // A swipe at offset (px, the list's, whose pages are pageWidth apart),
    // the next tab coming in from the other side: from the right for a
    // swipe left. The next tab's entries are bound once per tab.
    fun follow(
        offset: Float,
        pageWidth: Int,
        passing: Passing,
        key: String,
        entries: () -> List<FrequentAppsRowView.Entry>
    ) {
        val cells = shownCells ?: return
        val side = if (offset < 0) 1 else -1
        view.visibility = View.VISIBLE
        if (passing == Passing.TO_EMPTY) {
            // The panel goes with its tab; nothing comes in.
            peek.visibility = View.GONE
            peekKey = null
            row.translationX = 0f
            view.translationX = offset
            return
        }
        if (key != peekKey) {
            peekKey = key
            peek.bindLabeled(entries(), textColor, cells.columns, sidePaddingDp = 0, look = cells.look)
            peek.visibility = View.VISIBLE
            // reach, which cuts the incoming list, with this row in it.
            measureNow()
        }
        peek.visibility = View.VISIBLE
        if (passing == Passing.FROM_EMPTY) {
            // The panel comes in with its tab, the next tab's row in it.
            row.translationX = 0f
            peek.translationX = 0f
            view.translationX = offset + side * pageWidth
        } else {
            // Dock to dock: the panel stays, the rows pass through it, as far
            // as its icons reach past it with padding below 0.
            view.clipBounds = android.graphics.Rect(
                view.paddingLeft.coerceAtMost(0), view.paddingTop.coerceAtMost(0),
                view.width - view.paddingRight.coerceAtMost(0), view.height - view.paddingBottom.coerceAtMost(0)
            )
            view.translationX = 0f
            row.translationX = offset
            peek.translationX = offset + side * view.width
        }
    }

    // In place again: the swipe landed or went back.
    fun settle() {
        val moved = peek.isVisible || row.translationX != 0f || view.translationX != 0f
        if (!moved && !hideOnSettle) return
        view.translationX = 0f
        row.translationX = 0f
        peek.visibility = View.GONE
        peek.translationX = 0f
        peekKey = null
        view.clipBounds = null
        if (hideOnSettle || !ownShown) {
            hideOnSettle = false
            hide()
        }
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

    private fun notifySpace() {
        val now = space
        if (now == lastSpace) return
        lastSpace = now
        onSpaceChanged?.invoke()
    }

    // Nebula: whether it paints a shadow now (SurfaceShadows), which reaches
    // past the panel: the drawer's sheet then doesn't clip it.
    var casts = false
        private set

    // Round it the dock's margins, the drawer's side padding added, so its
    // cells stay over the columns, and its foot the dock's bottom margin
    // above the list's (Overlay sets its top; its top margin is in space);
    // inside it the dock's padding. Side padding below 0 moves the panel's
    // ends in by as much as its margin and its cells back out by its
    // padding, so they keep over the columns.
    private fun place(room: SurfaceRoom) {
        val inward = context.dp(room.paddingSide)
        val side = (shownCells?.sidePx ?: 0) + context.dp(room.marginSide) - inward
        val bottom = context.dp(room.marginBottom) + footInset
        view.setPadding(inward, context.dp(room.paddingTop), inward, context.dp(room.paddingBottom))
        val lp = view.layoutParams as? ViewGroup.MarginLayoutParams ?: return
        if (lp.leftMargin == side && lp.rightMargin == side && lp.bottomMargin == bottom) return
        lp.leftMargin = side
        lp.rightMargin = side
        lp.bottomMargin = bottom
        view.layoutParams = lp
    }

    // A panel that takes no room in the sheet's column: measured, it pulls
    // its top up by its own height and foot margin, so the sheet lays it
    // over the end of the list above it (drawn after it, so on top) and
    // the list keeps its height.
    private class Overlay(context: Context) : FrameLayout(context) {
        override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
            super.onMeasure(widthMeasureSpec, heightMeasureSpec)
            (layoutParams as? ViewGroup.MarginLayoutParams)?.let { it.topMargin = -(measuredHeight + it.bottomMargin) }
        }
    }

    private companion object {
        const val PILL_DP = 999
        const val MORE_TEXT_SP = 11f
        const val MORE_PAD_H_DP = 6
        const val MORE_HEIGHT_DP = 18
        const val MORE_PLATE_ALPHA = 0x33
        const val ALPHA_SHIFT = 24
        const val RGB_MASK = 0xFFFFFF
        const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
        const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    }
}
