package com.jwlei.nebula.ui

import android.content.Context
import com.jwlei.nebula.R
import kotlin.math.ceil

// Nebula: how tall a search bar is drawn, the home screen's and the drawer's
// each by its own setting. Only the bar: its text, icons and buttons keep
// their size, and what stands by it keeps its distance from the bar's edges.
internal object SearchBarHeight {

    // Until it is set, and what is then not stored.
    const val DEFAULT_DP = BottomChrome.SEARCH_BAR_HEIGHT_DP
    const val MAX_DP = 72

    // The thinnest: a bar's icons with as much room over and under them as a
    // line of text has round it. Its buttons' own empty room reaches past the
    // edge there, and they are touched past it too (TouchRoom.attachBar).
    const val MIN_DP = 32

    // Kept clear over and under the text.
    private const val EDGE_DP = 2

    // A line of text is this much taller than its size.
    private const val LINE = 1.34f

    // The thinnest that holds a bar's text too, which the phone's font size
    // can make taller than the icons. textDp: its size.
    fun leastDp(textDp: Float): Int = (ceil(textDp * LINE).toInt() + 2 * EDGE_DP).coerceIn(MIN_DP, DEFAULT_DP)

    fun leastDp(context: Context): Int = leastDp(textDp(context))

    fun dp(stored: Int?, textDp: Float): Int = stored?.coerceIn(leastDp(textDp), MAX_DP) ?: DEFAULT_DP

    fun of(context: Context, bar: DesktopSearchBarConfig): Int = dp(bar.height, textDp(context))

    fun of(context: Context, bar: DrawerSearchBarConfig): Int = dp(bar.height, textDp(context))

    fun stored(dp: Int): Int? = dp.takeUnless { it == DEFAULT_DP }

    // The corner of a bar so tall, its Corner radius being radius: at the top
    // of that slider (max) a full pill, whatever the height.
    fun cornerDp(radius: Int, max: Int, heightDp: Int): Float {
        val pill = heightDp / 2f
        return if (radius >= max) pill else radius.coerceAtLeast(0).toFloat().coerceAtMost(pill)
    }

    fun corner(bar: DesktopSearchBarConfig, heightDp: Int): Float =
        cornerDp(bar.radius, DesktopSearchBarConfig.MAX_RADIUS, heightDp)

    // An unset radius is the full pill.
    fun corner(bar: DrawerSearchBarConfig, heightDp: Int): Float =
        cornerDp(bar.radius ?: DrawerSearchBarConfig.MAX_RADIUS, DrawerSearchBarConfig.MAX_RADIUS, heightDp)

    private fun textDp(context: Context): Float =
        context.resources.getDimension(R.dimen.text_body) / context.resources.displayMetrics.density
}
