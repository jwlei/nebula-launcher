package com.supernova.launcher.ui

import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.sin

// Nebula: where each arrangement of a folder's icon has its apps at 100:
// FolderIconDrawable draws them there, and how far they reach (FolderAppSize)
// and whether they fit the plate (FolderIconFit) are worked out from it.
internal object FolderIconApps {

    // An app in the icon: its middle from the icon's middle, its side, and
    // how far it is turned, as shares of the icon's side and in radians.
    data class App(val x: Float, val y: Float, val side: Float, val turn: Double = 0.0) {

        fun drawnIn(width: Int) = Drawn(x * width, y * width, side * width, Math.toDegrees(turn).toFloat())
    }

    // The same in an icon so many px wide, turned in degrees. A drawable's
    // bounds are whole: it is given px and scaled down to its side.
    class Drawn(val x: Float, val y: Float, side: Float, val turn: Float) {
        val px: Int = ceil(side).toInt().coerceAtLeast(1)
        val scale: Float = side / px
    }

    // Where a style draws the apps of a folder of `count`: FolderPreviewLayout's
    // spots, and the measures here for the styles that were there before it.
    fun of(style: FolderPreviewStyle, prioritizeFirst: Boolean, count: Int): List<App> = when {
        prioritizeFirst -> firstLarger(count)
        else -> when (style) {
            FolderPreviewStyle.GRID -> grid(count, 2, GRID_PADDING, GRID_GAP)
            FolderPreviewStyle.GRID_3X3 -> grid(count, THREE, GRID_3X3_PADDING, GRID_3X3_GAP)
            FolderPreviewStyle.GRID_AUTO -> of(FolderPreviewPick.autoGrid(count), false, count)
            FolderPreviewStyle.STACK -> stack(count.coerceAtMost(THREE))
            FolderPreviewStyle.FAN -> fan(count.coerceAtMost(THREE))
            FolderPreviewStyle.LINE -> line(count.coerceAtMost(THREE))
            FolderPreviewStyle.RADIAL -> radial(count.coerceAtMost(RADIAL_MOST), RADIAL_APP, RADIAL_FIRST)
            FolderPreviewStyle.RADIAL_DENSE -> radial(count.coerceAtMost(DENSE_MOST), DENSE_APP, DENSE_FIRST)
            else -> FolderPreviewLayout.spots(style, count).map(::app)
        }
    }

    // The first app last, on top, as in FolderPreviewLayout; but a fan is held
    // as cards are, the last on top.
    fun drawOrder(style: FolderPreviewStyle, prioritizeFirst: Boolean, shown: Int): IntProgression =
        if (style == FolderPreviewStyle.FAN && !prioritizeFirst) 0 until shown
        else FolderPreviewLayout.drawOrder(style, shown)

    private fun app(spot: FolderPreviewLayout.Spot) = App(
        spot.left + spot.size / 2 - MIDDLE, spot.top + spot.size / 2 - MIDDLE, spot.size,
        Math.toRadians(spot.turn.toDouble())
    )

    private fun grid(count: Int, columns: Int, padding: Float, gap: Float): List<App> {
        val cell = (1f - padding * 2 - gap * (columns - 1)) / columns
        val first = padding + cell / 2 - MIDDLE
        return List(count.coerceAtMost(columns * columns)) {
            App(first + it % columns * (cell + gap), first + it / columns * (cell + gap), cell)
        }
    }

    private fun stack(count: Int) = List(count) {
        val middle = (it - (count - 1) / 2f) * STACK_STEP
        App(middle, middle, STACK_APP)
    }

    // Turned about a point under the middle.
    private fun fan(count: Int): List<App> {
        val turns = when (count) {
            1 -> listOf(0.0)
            2 -> listOf(-FAN_TWO, FAN_TWO)
            else -> listOf(-FAN_THREE, 0.0, FAN_THREE)
        }
        return turns.map(Math::toRadians).map {
            App(FAN_PIVOT * sin(it).toFloat(), FAN_PIVOT * (1f - cos(it).toFloat()), MIDDLE, it)
        }
    }

    private fun line(count: Int): List<App> {
        val side = (LINE_WIDTH - LINE_GAP * (count - 1)) / count
        return List(count) { App((it - (count - 1) / 2f) * (side + LINE_GAP), 0f, side) }
    }

    private fun radial(count: Int, side: Float, first: Float) = listOf(App(0f, 0f, first)) + List(count - 1) {
        val angle = -PI / 2 + it * 2 * PI / (count - 1)
        App(RADIAL_RADIUS * cos(angle).toFloat(), RADIAL_RADIUS * sin(angle).toFloat(), side)
    }

    // Prioritize first icon: the next three in a row under it.
    private fun firstLarger(count: Int): List<App> {
        val row = (count - 1).coerceAtMost(THREE)
        return listOf(App(0f, EDGE + FIRST / 2 - MIDDLE, FIRST)) + List(row) {
            App((it - (row - 1) / 2f) * (MINI + MINI_GAP), MIDDLE - EDGE - MINI / 2, MINI)
        }
    }

    private const val MIDDLE = 0.5f
    private const val THREE = 3

    private const val GRID_PADDING = 0.12f
    private const val GRID_GAP = 0.04f
    private const val GRID_3X3_PADDING = 0.1f
    private const val GRID_3X3_GAP = 0.03f
    private const val STACK_APP = 0.52f
    private const val STACK_STEP = 0.12f
    private const val FAN_PIVOT = 0.3f
    private const val FAN_TWO = 14.0
    private const val FAN_THREE = 22.0
    private const val LINE_WIDTH = 0.8f
    private const val LINE_GAP = 0.06f
    private const val RADIAL_MOST = 7
    private const val RADIAL_RADIUS = 0.335f
    private const val RADIAL_APP = 0.26f
    private const val RADIAL_FIRST = 0.34f
    private const val DENSE_MOST = 9
    private const val DENSE_APP = 0.22f
    private const val DENSE_FIRST = 0.30f
    private const val EDGE = 0.08f
    private const val FIRST = 0.62f
    private const val MINI = 0.2f
    private const val MINI_GAP = 0.04f
}
