package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs

// The vertical layout of the home screen's bottom chrome: the dock, the
// desktop search bar, the swipe arrow and the page indicator, and the
// floor the workspace ends on. Every number is a height above the window's
// bottom edge in pixels, ready to be a view's bottom margin.
// LauncherActivity.applyDockChrome measures the dock, resolves the prefs and
// applies what comes back; the rules live here so they can be tested apart
// from the views.
internal object BottomChrome {

    // Where the desktop search bar landed after resolving its placement
    // against the current dock state.
    enum class BarSlot { ABOVE_DOCK, BELOW_DOCK, BOTTOM, TOP }

    fun barSlot(bar: DesktopSearchBarConfig, dockEnabled: Boolean): BarSlot? =
        when (SearchBarPlacement.fromName(bar.placement)) {
            SearchBarPlacement.NONE, SearchBarPlacement.WIDGET -> null
            SearchBarPlacement.DOCK_ABOVE -> if (dockEnabled) BarSlot.ABOVE_DOCK else null
            SearchBarPlacement.DOCK_BELOW -> if (dockEnabled) BarSlot.BELOW_DOCK else null
            SearchBarPlacement.PERSISTENT -> if (dockEnabled) BarSlot.BELOW_DOCK else BarSlot.BOTTOM
            SearchBarPlacement.TOP -> BarSlot.TOP
        }

    // The dock background can span the window only on a row of its own
    // with no search bar below. Use the same width before and after layout.
    fun edgeToEdge(prefs: LauncherPrefs, slot: BarSlot?, sideBySide: Boolean = false): Boolean {
        val bottomRow = !sideBySide && slot != BarSlot.BELOW_DOCK
        // Nebula: no room beside the background is its side margin at 0 (DockFrame).
        val toEdges = prefs.dock.dockBgBehindNav || DockFrame.bgSide(prefs) == 0
        return bottomRow && prefs.dock.dockBgStyle != DockBgStyle.NONE && toEdges
    }

    // Nebula: barGap is an above-dock bar's gap to the dock, in px (null: the
    // band's, SearchBarGap), barHeight how tall any bar is, in dp.
    class Spec(
        val density: Float,
        val landscape: Boolean,
        // The navigation bar's height: the chrome sits above it while the
        // wallpaper keeps running underneath.
        val navInset: Int,
        val dockEnabled: Boolean,
        // An overlay dock draws over the workspace and reserves nothing.
        val dockOverlay: Boolean,
        // The dock's background runs to the window's bottom edge, the
        // navigation bar folded into its own padding.
        val dockBehindNav: Boolean,
        // The dock's background rests on the navigation bar.
        val dockFullBleed: Boolean,
        // Nebula: a floating dock's distance from the bottom, in px (null: 10dp).
        val dockMargin: Int? = null,
        // As laid out, padding included.
        val dockHeight: Int,
        // From the dock's top edge down to its icons' top.
        val dockIconInset: Int,
        // No background: the dock's padding is empty space.
        val dockBare: Boolean,
        val slot: BarSlot?,
        val arrowWanted: Boolean,
        val arrowHeight: Int,
        val indicatorOn: Boolean,
        // The page padding under the grid's bottom row.
        val pagePadding: Int,
        // A phone in landscape: the bar and the dock share one row, side by
        // side, so the grid loses one row's height to them instead of two.
        val sideBySide: Boolean = false,
        // Nebula: how much lower the dock's bottom edge sits so its icons
        // stay put when the background reaches further under them than the
        // icons' padding does (DockFrame), in px; negative raises it.
        val dockLift: Int = 0,
        val barGap: Int? = null,
        val barHeight: Int = SEARCH_BAR_HEIGHT_DP,
        // Nebula: pagePadding is the whole room under the grid (GridRoom), with
        // no band of the bar's in it.
        val pageRoomSet: Boolean = false,
        // Nebula: a below-dock bar's gap to the dock, in px (null: the band's),
        // and from the dock's bottom edge up to its icons' bottom, which that
        // gap is measured by.
        val barGapUnder: Int? = null,
        val dockIconFoot: Int = 0,
        // Nebula: how far the lowest bar stands over the navigation bar, in px
        // (null: where its band puts it, SearchBarFoot).
        val barFoot: Int? = null
    ) {
        // Nebula: a gap somebody set, in px, as this screen draws it. It is a
        // number for an upright screen, so on its side it shrinks as the
        // page's own padding does (pagePaddingVPx), past what it is there
        // unset where that is as much as upright (full).
        fun sideways(gap: Int, full: Int = 0): Int = when {
            !landscape || gap <= full -> gap
            else -> full + ((gap - full) * LANDSCAPE_PADDING_V_SCALE).toInt()
        }
    }

    class Result(
        val dockBottom: Int,
        val barBottom: Int,
        val arrowBottom: Int,
        val indicatorBottom: Int,
        val pagerBottom: Int
    )

    fun layout(s: Spec): Result {
        fun dp(value: Int): Int = (value * s.density).toInt()
        // A bar pinned at the top (topBar) leaves the bottom as if it were off.
        val slot = s.slot.takeUnless { it == BarSlot.TOP }

        val dockReservesSpace = s.dockEnabled && !s.dockOverlay
        // A bar at the bottom sits in the middle of a band over the
        // navigation bar, and a below-dock bar pushes the dock up over that
        // band. The band is 90dp, and the dock's
        // icons keep 12dp clear of it - 6dp of that is the padding under a
        // dock icon column. It used to be 8dp under the bar and 6dp over it,
        // which sat the dock right on the bar. Landscape keeps that tight
        // stack: every dp of it comes out of the grid's rows.
        val barMargin = if (s.landscape) dp(8) else (dp(BAR_BAND_DP) - dp(SEARCH_BAR_HEIGHT_DP)) / 2
        // Nebula: the band is 90dp round a bar of the usual height: a taller
        // or thinner one keeps the room over and under it, and the band with
        // the dock and the grid gives or takes the difference.
        val barToDock = if (s.landscape) dp(6) else barMargin + dp(BAR_BAND_TO_DOCK_DP)

        // Behind-nav mode is the one place the bottom inset becomes padding
        // instead of margin: the slab runs to the window edge, the icons stay
        // above the bar.
        val sharedRow = s.sideBySide && slot != null
        // Nebula: a bar under the dock stands in its band, or as far over the
        // navigation bar as it is set to (barFoot), and the dock stands on it:
        // by the band, or by a gap of the bar's own (gapUnder), which is to
        // the background's edge, so the lift that edge has is not added.
        val barFloor = (s.barFoot?.let(s::sideways) ?: barMargin) + s.navInset
        val ownGap = gapUnder(s).takeIf { slot == BarSlot.BELOW_DOCK && !sharedRow }
        val dockLift = if (ownGap == null) s.dockLift else 0
        val dockBottom = when {
            sharedRow -> dp(10) + s.navInset
            slot == BarSlot.BELOW_DOCK -> barFloor + dp(s.barHeight) + (ownGap ?: barToDock)
            s.dockBehindNav -> 0
            s.dockFullBleed -> s.navInset
            else -> s.sideways(s.dockMargin ?: dp(DOCK_MARGIN_DP), full = dp(DOCK_MARGIN_DP)) + s.navInset
        }.let { if (s.dockBehindNav) it else (it + dockLift).coerceAtLeast(0) }
        // Where the dock's top edge sits, and the one number everything
        // stacked on the dock is spaced from.
        val dockTop = dockBottom + s.dockHeight

        // Every bottom margin carries the navigation bar on top of its design
        // value, except the above-dock bar's: it clears the dock, which
        // carries the inset already.
        val barBottom = if (sharedRow) {
            // Beside the dock, centred on its row.
            dockBottom + (s.dockHeight - dp(s.barHeight)) / 2
        } else when (slot) {
            // Over the dock, the band sits on the dock as the dock sits on it
            // below: the layout is the same two rows in either order.
            // Nebula: a gap of its own is from what is seen of the dock: its
            // icons with no background, else the background's top edge, and
            // never over icons that one drawn in under them leaves higher.
            BarSlot.ABOVE_DOCK -> dockTop + when {
                s.barGap != null && s.dockBare -> s.sideways(s.barGap) - s.dockIconInset
                s.barGap != null -> maxOf(s.sideways(s.barGap), -s.dockIconInset)
                s.landscape -> dp(DOCK_SEARCH_BAR_GAP_DP)
                else -> dp(BAR_BAND_TO_DOCK_DP) + barMargin
            }
            BarSlot.BELOW_DOCK -> barFloor
            BarSlot.BOTTOM -> {
                val unset = if (s.landscape) dp(LONE_BAR_FOOT_LAND_DP) else barMargin
                (s.barFoot?.let { s.sideways(it, full = unset) } ?: unset) + s.navInset
            }
            BarSlot.TOP, null -> dp(16) + s.navInset
        }
        val barEdge = barBottom + dp(s.barHeight)

        // The workspace and indicator clear whichever of the dock and the
        // search bar ends up on top - which one that is depends on the slot,
        // and a below-dock bar has already pushed the dock up rather than
        // adding a band of its own. An overlay dock keeps its
        // content-underneath philosophy, so it reserves nothing, and neither
        // does its bar. A bar on top clears the grid by its band, not its
        // edge.
        val barReservesSpace = slot != null && (dockReservesSpace || !s.dockEnabled)
        val bandAbove = if (s.landscape || s.pageRoomSet) 0 else barMargin
        val barTop = if (barReservesSpace) barEdge + bandAbove else 0
        val chromeTop = maxOf(if (dockReservesSpace) dockTop else 0, barTop)
        // The top of the chrome as drawn: what the workspace clears, or the
        // overlay dock (or a bar above it) the workspace runs under. 0 with
        // nothing at the bottom at all.
        val overlayDock = s.dockEnabled && !dockReservesSpace
        val visibleTop = when {
            chromeTop > 0 -> chromeTop
            overlayDock -> maxOf(dockTop, if (slot == BarSlot.ABOVE_DOCK) barEdge else 0)
            else -> 0
        }

        // The swipe arrow takes a strip of its own above the dock: the
        // workspace and the page indicator move up to make
        // room. Over an overlay dock it reserves nothing, like the dock
        // itself.
        val arrowStrip = if (s.arrowWanted && dockReservesSpace) {
            dp(if (s.landscape) SWIPE_ARROW_STRIP_LAND_DP else SWIPE_ARROW_STRIP_DP)
        } else {
            0
        }
        // The height over visibleTop the arrow takes.
        val arrowSpace = when {
            !s.arrowWanted -> 0
            dockReservesSpace -> arrowStrip
            else -> dp(if (s.landscape) OVERLAY_ARROW_BAND_LAND_DP else OVERLAY_ARROW_BAND_DP)
        }
        // The middle of the gap between the dock and the grid, or of its own
        // strip when the page indicator sits over it.
        val arrowBand = if (dockReservesSpace && !s.indicatorOn) arrowSpace + s.pagePadding else arrowSpace
        val arrowBottom = visibleTop + (arrowBand - s.arrowHeight) / 2

        // The page indicator's centre line: 12dp over the dock's icons, the
        // middle of the strip kept between the dock and the grid. A dock
        // without a background leaves its padding empty, and the indicator
        // sits in it; a dock background, a search
        // bar or the arrow's strip under it keeps it 4dp clear of their top
        // edge instead. Over a bar on top it rides the top of the bar's band
        // - the dock's top, as 12dp over the icons is below it - for as
        // long as the band leaves that clearance.
        val markHalf = (PageIndicatorView.MARK_HEIGHT_DP * s.density / 2).toInt()
        val bareDockUnder = s.dockEnabled && visibleTop == dockTop && arrowSpace == 0 && s.dockBare
        val barOnTop = barReservesSpace && barTop == chromeTop && arrowSpace == 0
        val clearance = dp(INDICATOR_CLEARANCE_DP) + markHalf
        val indicatorCenter = when {
            bareDockUnder -> dockTop - s.dockIconInset + dp(INDICATOR_OVER_ICONS_DP)
            // Nebula: in a room of its own where the band had it, as far as
            // the room reaches.
            barOnTop && s.pageRoomSet -> chromeTop + maxOf(clearance, minOf(barMargin, s.pagePadding - clearance))
            barOnTop -> chromeTop + maxOf(0, clearance - bandAbove)
            visibleTop > 0 -> visibleTop + arrowSpace + clearance
            // Nothing under it: it rests on the navigation bar.
            else -> (PageIndicatorView.HEIGHT_DP * s.density / 2).toInt() + s.navInset
        }

        // The grid sits on what is under it and moves up for the indicator
        // only as far as the page padding under its bottom row falls short.
        // It used to keep a 12dp band over the dock whether or not there was
        // an indicator to go in it, which with the page padding and the
        // dock's own made the gap between them far too wide. Over an
        // overlay dock it stays put: the workspace runs under that dock.
        // With nothing at the bottom the grid runs down to the navigation
        // bar: a 10dp band kept over it put the bottom row out of reach of a
        // drop there (#492).
        val pagerFloor = if (chromeTop > 0) chromeTop + arrowStrip else s.navInset
        val pagerBottom = if (s.indicatorOn && !overlayDock) {
            maxOf(pagerFloor, indicatorCenter + markHalf - s.pagePadding)
        } else {
            pagerFloor
        }
        val indicatorBottom = indicatorCenter - (PageIndicatorView.HEIGHT_DP * s.density / 2).toInt()
        return Result(dockBottom, barBottom, arrowBottom, indicatorBottom, pagerBottom)
    }

    // Nebula: how far over a bar under it the dock's bottom edge stands by a
    // gap of the bar's own, null with none. As over the dock, the gap is from
    // what is seen of it: its icons with no background, else the background's
    // bottom edge, and never under icons that one drawn in over them leaves
    // lower.
    private fun gapUnder(s: Spec): Int? = when {
        s.barGapUnder == null -> null
        s.dockBare -> s.sideways(s.barGapUnder) - s.dockIconFoot
        else -> maxOf(s.sideways(s.barGapUnder), -s.dockIconFoot)
    }

    // A bar pinned at the top: its top margin, just under the status bar,
    // and the workspace's top margin, just under the bar.
    class Top(val barTop: Int, val pagerTop: Int)

    // Nebula: gapDp, its distance from the status bar (SearchBarGap);
    // heightDp, how tall it is.
    fun topBar(
        density: Float,
        statusInset: Int,
        gapDp: Int = TOP_BAR_GAP_DP,
        heightDp: Int = SEARCH_BAR_HEIGHT_DP
    ): Top {
        fun dp(value: Int): Int = (value * density).toInt()
        val barTop = statusInset + dp(gapDp)
        return Top(barTop, barTop + dp(heightDp) + dp(TOP_BAR_TO_GRID_DP))
    }

    // The desktop search bar's own height, matching activity_launcher.xml,
    // until it is set (SearchBarHeight).
    const val SEARCH_BAR_HEIGHT_DP = 56

    // The band a bar at the bottom centres in
    // and how much more a below-dock bar's dock clears it by.
    const val BAR_BAND_DP = 90
    const val BAR_BAND_TO_DOCK_DP = 6
    // A floating dock's distance from the navigation bar until it is set, and
    // a bar's in landscape with no dock.
    private const val DOCK_MARGIN_DP = 10
    private const val LONE_BAR_FOOT_LAND_DP = 16
    // The gap between the dock and an above-dock search bar in landscape.
    private const val DOCK_SEARCH_BAR_GAP_DP = 4
    // A top bar's gap under the status bar, and the workspace's under it.
    const val TOP_BAR_GAP_DP = 6
    private const val TOP_BAR_TO_GRID_DP = 6
    // The strip the swipe arrow adds above the dock.
    private const val SWIPE_ARROW_STRIP_DP = 16
    private const val SWIPE_ARROW_STRIP_LAND_DP = 10
    // The band the swipe arrow centres in over an overlay dock, which
    // reserves no strip for it.
    private const val OVERLAY_ARROW_BAND_DP = 12
    private const val OVERLAY_ARROW_BAND_LAND_DP = 6
    // Where the page indicator's centre goes: this far over a bare dock's
    // icons, and this far plus half its tallest mark clear of a dock
    // background, a bar or the arrow's strip.
    private const val INDICATOR_OVER_ICONS_DP = 12
    private const val INDICATOR_CLEARANCE_DP = 4
}
