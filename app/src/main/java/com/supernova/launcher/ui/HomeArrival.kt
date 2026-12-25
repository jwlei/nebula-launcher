package com.supernova.launcher.ui

import com.supernova.launcher.databinding.ActivityLauncherBinding
import kotlin.math.hypot

// Nebula: Returning home as it plays, on the page in view and the dock
// (HomeMotion). How far each has come is ReturningHome's times.
internal sealed class HomeArrival(protected val tiles: List<HomeTile>) : HomeMove {

    override fun putBack() = tiles.forEach { it.putBack() }

    protected fun progress(ms: Float, late: Float, lasts: Float): Float =
        Motion.OUT.getInterpolation(((ms - late) / lasts).coerceIn(0f, 1f))

    class IconsSettle(tiles: List<HomeTile>, width: Int, height: Int) : HomeArrival(tiles) {
        private val late = tiles.map {
            val away = hypot(it.at.exactCenterX() - width / 2f, it.at.exactCenterY() - height / 2f)
            SettleTimes.lateMs(away, reach = hypot(width / 2f, height / 2f))
        }

        override val backMs = SettleTimes.ICON_MS + SettleTimes.LATEST_MS

        override fun back(ms: Float) = tiles.forEachIndexed { index, tile ->
            val at = progress(ms, late[index], SettleTimes.ICON_MS)
            tile.place(scale = SettleTimes.scale(at), alpha = at)
        }
    }

    class RowsRise(tiles: List<HomeTile>, private val density: Float) : HomeArrival(tiles) {
        private val late: List<Float> = run {
            val rows = RiseTimes.rowsOf(tiles.filterNot { it.inDock }.map { it.at.bottom }, (ROW_DP * density).toInt())
            val count = (rows.maxOrNull() ?: 0) + 1
            val inOrder = rows.iterator()
            tiles.map { if (it.inDock) 0f else RiseTimes.lateMs(inOrder.next(), count) }
        }

        override val backMs = (late.maxOrNull() ?: 0f) + RiseTimes.ROW_MS

        override fun back(ms: Float) = tiles.forEachIndexed { index, tile ->
            if (tile.inDock) {
                tile.place(alpha = progress(ms, late[index], RiseTimes.DOCK_MS))
            } else {
                val at = progress(ms, late[index], RiseTimes.ROW_MS)
                tile.place(dy = RiseTimes.RISE_DP * density * (1f - at), alpha = at)
            }
        }
    }

    companion object {
        // Icons set apart by the finest placing are still a row.
        private const val ROW_DP = 24f

        // On a screen of that size.
        fun of(kind: ReturningHome, tiles: List<HomeTile>, width: Int, height: Int, density: Float): HomeArrival? =
            when (kind) {
                ReturningHome.NONE -> null
                ReturningHome.ICONS_SETTLE -> IconsSettle(tiles, width, height)
                ReturningHome.ROWS_RISE -> RowsRise(tiles, density)
            }

        fun of(kind: ReturningHome, binding: ActivityLauncherBinding): HomeArrival? = binding.root.let {
            of(kind, HomeTile.all(binding), it.width, it.height, it.resources.displayMetrics.density)
        }
    }
}
