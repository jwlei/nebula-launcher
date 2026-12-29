package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.BottomChrome.BarSlot
import com.jwlei.nebula.ui.DockShape
import com.jwlei.nebula.ui.SearchBarConfig
import com.jwlei.nebula.ui.SearchBarGap
import com.jwlei.nebula.ui.SearchBarHeight
import com.jwlei.nebula.ui.SearchBarPlacement
import com.jwlei.nebula.ui.settings.PreviewFold
import com.jwlei.nebula.ui.settings.PreviewKind
import kotlin.math.ceil

// Nebula: what the home search bar's page shows its bar with: what the bar
// stands by on the home screen, so its distance can be seen.
internal enum class BarStage {
    // The bar on the wallpaper.
    ALONE,

    // The dock as set, the bar over or under it.
    DOCK,

    // The status bar over it.
    STATUS_BAR,

    // Placed by a dock that is off, the home screen shows no bar either.
    NOWHERE;

    companion object {
        // onPage: over a settings page. A colour sheet is about the bar alone.
        fun of(prefs: LauncherPrefs, onPage: Boolean): BarStage {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
            val placement = DockShape.barPlacement(prefs, bar)
            if (!onPage) return ALONE
            return when (DockShape.slot(placement, prefs.dock.dockEnabled)) {
                BarSlot.ABOVE_DOCK, BarSlot.BELOW_DOCK -> DOCK
                BarSlot.TOP -> STATUS_BAR
                BarSlot.BOTTOM -> ALONE
                null -> if (placement in BY_DOCK) NOWHERE else ALONE
            }
        }

        // The preview whose room for the sample wallpaper's label this one
        // has: at the foot, under the dock's icons or the lowest a bar at the
        // top goes (FOOT_DP).
        fun labelledAs(kind: PreviewKind, prefs: LauncherPrefs): PreviewKind {
            if (kind != PreviewKind.SEARCH_BAR) return kind
            return when (of(prefs, onPage = true)) {
                DOCK, STATUS_BAR -> PreviewKind.DOCK
                ALONE, NOWHERE -> kind
            }
        }

        // The room under a bar at the top at its lowest, the label's and the
        // arrow's.
        const val FOOT_DP = PreviewFold.ROOM_DP

        // How far down from the card's top a bar gap dp from the status bar
        // is, and what is left under it: the same card at every gap and height.
        fun topMarginDp(gap: Int): Int = StatusBand.HEIGHT_DP + gap
        fun footMarginDp(gap: Int, height: Int): Int = FOOT_DP + SearchBarGap.MAX_DP - gap + spareDp(height)

        // What a bar so tall leaves of the tallest.
        fun spareDp(height: Int): Int = SearchBarHeight.MAX_DP - height

        // Over and under a bar alone on its card, which is as tall at every
        // height.
        fun aloneMarginDp(height: Int): Int = (ALONE_CARD_DP - height) / 2
        private const val ALONE_CARD_DP = 112

        // On the folded strip, how far in from the card's end the arrow's disc
        // reaches (activity_settings.xml), and a little more.
        const val ARROW_REACH_DP = 36

        // That reach in a preview drawn at scale, rounded up.
        fun arrowRoom(reachPx: Int, scale: Float): Int = if (scale > 0f) ceil(reachPx / scale).toInt() else 0

        // The bar's left and right margins: its own at both sides, and clear
        // of the arrow at the end.
        fun sides(own: Int, arrow: Int, rtl: Boolean): Pair<Int, Int> {
            val end = maxOf(own, arrow)
            return if (rtl) end to own else own to end
        }

        private val BY_DOCK = setOf(SearchBarPlacement.DOCK_ABOVE, SearchBarPlacement.DOCK_BELOW)
    }
}
