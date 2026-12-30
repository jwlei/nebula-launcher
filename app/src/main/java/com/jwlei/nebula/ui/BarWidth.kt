package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceSpacing
import kotlin.math.roundToInt

// Nebula: how wide a search bar or a dock is, in percent of the screen's width
// (Width on its page): another face on its side margin, which is what is
// stored, in dp. So nothing moves for a layout from before there was a Width,
// and a phone on its side keeps the margins it has upright.
// screenDp: the screen's width upright. leastDp: the narrowest the bar may
// get with what it holds still fitting. alwaysDp: the margin it could have
// before there was a Width.
internal class BarWidth(
    private val screenDp: Int,
    leastDp: Int,
    private val alwaysDp: Int = SurfaceSpacing.MARGIN_MAX
) {

    // The furthest in from each side the slider takes it.
    val mostSide: Int = (screenDp - leastDp).coerceAtLeast(0) / 2

    val leastPercent: Int get() = percent(mostSide)

    fun percent(side: Int): Int = (FULL - 2f * FULL * side / screenDp).roundToInt()

    // The margin at which the slider reads percent. The one it has now, or has
    // unset, where that reads the same, so a look at the page or a step there
    // and back moves nothing.
    fun side(percent: Int, now: Int, unset: Int = 0): Int = when (percent) {
        percent(now) -> now
        percent(unset) -> unset
        else -> (screenDp * (FULL - percent) / (2f * FULL)).roundToInt()
    }

    // The margin as drawn. One set on a wider screen (a tablet's backup) stops
    // where this bar gets too narrow, but never short of what the margins
    // always went to, so none of those moves.
    fun drawn(side: Int): Int = side.coerceIn(0, mostDrawn)

    val mostDrawn: Int get() = maxOf(mostSide, alwaysDp)

    companion object {
        const val FULL = 100

        // A screen no margin is too wide for, where there is none to ask.
        const val ANY_SCREEN = 10_000

        // The width upright, whichever way it is held now.
        fun screenDp(context: Context): Int = context.resources.configuration.smallestScreenWidthDp

        // The home screen's bar with its text and buttons.
        fun homeBar(prefs: LauncherPrefs, screenDp: Int): BarWidth {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).desktop
            return BarWidth(screenDp, barLeast(bar.hint, bar.chips.mapNotNull(SearchBarChip::fromName).distinct()))
        }

        // Its side margin, unset where it is what it has unset.
        fun withHomeSide(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
            SurfaceSpacing.with(prefs, SurfaceId.SEARCH_BAR) {
                it.copy(marginSide = dp.takeUnless { side -> side == SurfaceSpacing.BAR_SIDE })
            }

        // The drawer's row: its bar, and the buttons in it and beside it.
        fun drawerBar(prefs: LauncherPrefs, screenDp: Int): BarWidth {
            val bar = SearchBarConfig.decode(prefs.search.searchBarConfig).drawer
            val nebulas = listOf(
                DrawerSearchRow.besideField(prefs) != DrawerIndexButton.OFF,
                DrawerSortPlace.of(prefs, hasTabs = false).searchRow
            ).count { it }
            val buttons = SearchBarButtons.decode(prefs.drawer.drawerActionButtons)
            return BarWidth(screenDp, barLeast(bar.hint, buttons) + nebulas * BESIDE_DP)
        }

        private fun barLeast(hint: Boolean, buttons: List<SearchBarChip>): Int = maxOf(
            BAR_LEAST_DP,
            BAR_ENDS_DP + (if (hint) HINT_DP else 0) +
                buttons.sumOf { if (it == SearchBarChip.DATE) DATE_DP else BUTTON_DP }
        )

        // A dock with so many columns of icons, in from its own sides by inset.
        // Many of them already shrink to fit: those stop at most of the screen.
        fun dock(
            columns: Int,
            iconDp: Float,
            inset: Int,
            screenDp: Int,
            alwaysDp: Int = SurfaceSpacing.MARGIN_MAX
        ): BarWidth {
            val icons = (columns.coerceAtLeast(1) * (iconDp + ICON_GAP_DP)).roundToInt() + 2 * inset
            return BarWidth(screenDp, minOf(icons, (screenDp * DOCK_LEAST).roundToInt()), alwaysDp)
        }

        // The magnifier and the bar's own ends round it.
        private const val BAR_ENDS_DP = 58
        private const val HINT_DP = 60
        private const val BUTTON_DP = SearchBarButtons.BUTTON_DP + 2
        private const val DATE_DP = 92
        private const val BAR_LEAST_DP = 96
        private const val BESIDE_DP = 48
        private const val ICON_GAP_DP = 4
        private const val DOCK_LEAST = 0.75f
    }
}
