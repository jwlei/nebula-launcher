package com.jwlei.nebula.ui.settings.preview

import android.content.Context
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DockBgStyle
import com.jwlei.nebula.ui.HomeEnds
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.settings.SurfaceOpacity
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.math.abs

// Nebula: which things in a preview have an edge of their own to see, so a
// measure that ends on it needs no dotted line there (MeasureMark).
internal class SeenEdges(val dock: Boolean, val bar: Boolean, val nav: Boolean, val status: Boolean) {

    // The heights with a border to see: the dock's and the bar's ends and the
    // navigation bar's top, each where it shows.
    fun atFoot(foot: MeasureBands.Foot): List<Int> = listOfNotNull(foot.nav.takeIf { nav }) +
        foot.dock?.takeIf { dock }?.let { listOf(it.from, it.to, foot.dockFloor) }.orEmpty() +
        foot.bar?.takeIf { bar }?.let { listOf(it.from, it.to) }.orEmpty()

    fun atHead(head: HomeEnds.Head): List<Int> =
        listOfNotNull(head.status.takeIf { status }) + head.bar?.takeIf { bar }?.toList().orEmpty()

    companion object {
        // Whether a stretch's end is on one of them, give or take a rounding.
        fun isOn(at: Int, borders: List<Int>): Boolean = borders.any { abs(it - at) <= 1 }

        // Under this much colour, a surface with no blur or border is as
        // good as clear.
        private const val LEAST_PERCENT = 10

        fun of(context: Context, prefs: LauncherPrefs) = SeenEdges(
            dock = shows(context, prefs, SurfaceId.DOCK),
            bar = shows(context, prefs, SurfaceId.SEARCH_BAR),
            nav = !prefs.screen.transparentNav,
            status = !prefs.screen.transparentStatus && !prefs.screen.hideStatusBar
        )

        fun shows(context: Context, prefs: LauncherPrefs, surface: SurfaceId): Boolean {
            if (surface == SurfaceId.DOCK && prefs.dock.dockBgStyle == DockBgStyle.NONE) return false
            return SurfaceOpacity.percent(context, prefs, surface) >= LEAST_PERCENT ||
                BackdropStrength.of(prefs, surface) > 0 ||
                Styles.resolve(context, prefs).of(surface).outline.widthDp > 0
        }
    }
}
