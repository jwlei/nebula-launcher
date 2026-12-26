package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderArrangement
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.ui.FolderPreviewLayout.Spot
import com.supernova.launcher.ui.settings.EnumLabels
import kotlinx.serialization.json.Json
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

// Every arrangement laid out in FolderPreviewLayout, by its style: how many
// apps it draws, where they stand for each count, and which lies on top.
class FolderPreviewStylesTest {

    private val most = mapOf(
        FolderPreviewStyle.FIRST_IN_FRONT to 2,
        FolderPreviewStyle.FIRST_ABOVE to 3,
        FolderPreviewStyle.RING_FIVE to 5,
        FolderPreviewStyle.FIRST_BESIDE to 4,
        FolderPreviewStyle.FIRST_CORNER to 6,
        FolderPreviewStyle.FIRST_ARC to 6,
        FolderPreviewStyle.HALO to 9,
        FolderPreviewStyle.FIRST_BADGE to 2,
        FolderPreviewStyle.TWO_OVER_THREE to 5,
        FolderPreviewStyle.CAROUSEL to 3,
        FolderPreviewStyle.PILE to 4,
        FolderPreviewStyle.TRAIL to 5,
        FolderPreviewStyle.GRID_NESTED to 16
    )

    private fun spots(style: FolderPreviewStyle, count: Int) = FolderPreviewLayout.spots(style, count)

    private fun full(style: FolderPreviewStyle) = spots(style, most.getValue(style))

    // How far from the icon's middle its corners are, to a side, as turned.
    private fun reach(spots: List<Spot>): Double = spots.maxOf {
        val turn = Math.toRadians(it.turn.toDouble())
        val half = it.size / 2 * (abs(cos(turn)) + abs(sin(turn)))
        maxOf(abs(it.left + it.size / 2 - 0.5), abs(it.top + it.size / 2 - 0.5)) + half
    }

    private fun assertSpots(style: FolderPreviewStyle, count: Int, vararg wanted: Spot) {
        val spots = spots(style, count)
        assertEquals(wanted.size, spots.size, "$style $count")
        wanted.zip(spots).forEach { (want, spot) ->
            val what = "$style $count: $want, $spot"
            assertEquals(want.left, spot.left, SLACK, what)
            assertEquals(want.top, spot.top, SLACK, what)
            assertEquals(want.size, spot.size, SLACK, what)
            assertEquals(want.turn, spot.turn, SLACK, what)
        }
    }

    @Test
    fun eachDrawsAsManyAsThereAreUpToItsMost() {
        for (style in FolderPreviewStyle.entries) assertEquals(most[style], FolderPreviewLayout.mostOf(style), "$style")
        for ((style, most) in most) for (count in 0..20) {
            assertEquals(count.coerceAtMost(most), spots(style, count).size, "$style $count")
        }
    }

    @Test
    fun allAreInsideTheIcon() {
        for ((style, most) in most) for (count in 1..most) {
            assertTrue(reach(spots(style, count)) <= 0.5 + SLACK, "$style $count")
        }
    }

    // On a round plate, round icons aren't cut by its edge, but for a hair of
    // Grid in a grid's small ones in the corners.
    @Test
    fun roundIconsFitARoundPlate() {
        val fitting = most.filterKeys { it.hasPlate && it != FolderPreviewStyle.GRID_NESTED }
        assertEquals(0.5032f, full(FolderPreviewStyle.GRID_NESTED).maxOf(::roundReach), SLACK)
        for ((style, most) in fitting) for (count in 1..most) for (spot in spots(style, count)) {
            val reach = roundReach(spot)
            assertTrue(reach <= 0.5f, "$style $count: $spot reaches $reach")
        }
    }

    private fun roundReach(spot: Spot): Float {
        val radius = spot.size / 2
        return hypot(spot.left + radius - 0.5f, spot.top + radius - 0.5f) + radius
    }

    // No fewer apps reach farther than a full one, which its cap is worked out from.
    @Test
    fun aFullOneReachesFarthest() {
        for ((style, most) in most) for (count in 1..most) {
            assertTrue(reach(spots(style, count)) <= reach(full(style)) + SLACK, "$style $count")
        }
    }

    @Test
    fun oneAppAloneIsLargerInTheMiddle() {
        val later = most.keys.filter { it.ordinal > FolderPreviewStyle.RING_FIVE.ordinal }
        val others = setOf(FolderPreviewStyle.FIRST_BADGE, FolderPreviewStyle.GRID_NESTED)
        for (style in later - others) assertSpots(style, 1, Spot(0.19f, 0.19f, 0.62f))
        assertSpots(FolderPreviewStyle.FIRST_BADGE, 1, Spot(0.07f, 0.07f, 0.86f))
        assertSpots(FolderPreviewStyle.FIRST_IN_FRONT, 1, Spot(0.08f, 0.08f, 0.84f))
        assertSpots(FolderPreviewStyle.FIRST_ABOVE, 1, Spot(0.19f, 0.19f, 0.62f))
        assertSpots(FolderPreviewStyle.RING_FIVE, 1, Spot(0.25f, 0.25f, 0.5f))
    }

    @Test
    fun theSecondShowsOverTheFirstsTopRightCorner() {
        for (count in 2..9) {
            assertSpots(FolderPreviewStyle.FIRST_IN_FRONT, count, Spot(0f, 0.16f, 0.84f), Spot(0.36f, 0f, 0.64f))
        }
    }

    @Test
    fun oneOrTwoSmallAppsStandUnderTheLargeOne() {
        val large = Spot(0.24f, 0.07f, 0.52f)
        assertSpots(FolderPreviewStyle.FIRST_ABOVE, 2, large, Spot(0.36f, 0.63f, 0.28f))
        for (count in 3..9) {
            assertSpots(
                FolderPreviewStyle.FIRST_ABOVE, count, large, Spot(0.2f, 0.63f, 0.28f), Spot(0.52f, 0.63f, 0.28f)
            )
        }
    }

    // Clockwise from the top, none in the middle: two at the sides a little
    // higher than the middle, two at the foot.
    @Test
    fun fiveAppsStandOnARing() {
        for (count in 5..9) {
            assertSpots(
                FolderPreviewStyle.RING_FIVE, count,
                Spot(0.34f, 0.03f, 0.32f), Spot(0.6348f, 0.2442f, 0.32f), Spot(0.5222f, 0.5908f, 0.32f),
                Spot(0.1578f, 0.5908f, 0.32f), Spot(0.0452f, 0.2442f, 0.32f)
            )
        }
    }

    @Test
    fun fewerThanFiveSpreadOnTheSameRing() {
        val style = FolderPreviewStyle.RING_FIVE
        assertSpots(style, 2, Spot(0.03f, 0.34f, 0.32f), Spot(0.65f, 0.34f, 0.32f))
        // A triangle and a diamond, both from the top.
        assertSpot(0.34f, 0.03f, spots(style, 3).first())
        val tops = spots(style, 4).map { it.top }
        listOf(0.03f, 0.34f, 0.65f, 0.34f).zip(tops).forEach { (want, top) -> assertEquals(want, top, SLACK) }
    }

    @Test
    fun theRingsAppsDontTouch() {
        for (count in 2..5) {
            val ring = spots(FolderPreviewStyle.RING_FIVE, count)
            for (a in ring) for (b in ring) if (a !== b) {
                assertTrue(hypot(a.left - b.left, a.top - b.top) > a.size, "$count: $a $b")
            }
        }
    }

    @Test
    fun threeStandInAColumnBesideTheFirst() {
        val first = Spot(0.06f, 0.23f, 0.54f)
        assertSpots(FolderPreviewStyle.FIRST_BESIDE, 2, first, Spot(0.64f, 0.39f, 0.22f))
        assertSpots(FolderPreviewStyle.FIRST_BESIDE, 3, first, Spot(0.64f, 0.26f, 0.22f), Spot(0.64f, 0.52f, 0.22f))
        assertSpots(
            FolderPreviewStyle.FIRST_BESIDE, 4,
            first, Spot(0.64f, 0.13f, 0.22f), Spot(0.64f, 0.39f, 0.22f), Spot(0.64f, 0.65f, 0.22f)
        )
    }

    // The first over four cells of a 3 x 3 grid, the others in these of its cells.
    @Test
    fun theOthersStandRoundTheFirstsCorner() {
        val cells = mapOf(
            2 to listOf(8), 3 to listOf(5, 7), 4 to listOf(5, 7, 8), 5 to listOf(2, 5, 6, 7), 6 to listOf(2, 5, 6, 7, 8)
        )
        val step = 0.7f / 3 + 0.03f
        for ((count, used) in cells) assertSpots(
            FolderPreviewStyle.FIRST_CORNER, count,
            Spot(0.12f, 0.12f, 1.4f / 3 + 0.03f),
            *used.map { Spot(0.12f + it % 3 * step, 0.12f + it / 3 * step, 0.7f / 3) }.toTypedArray()
        )
    }

    @Test
    fun theArcIsEvenAboutTheFoot() {
        assertSpots(FolderPreviewStyle.FIRST_ARC, 2, Spot(0.21f, 0.06f, 0.58f), Spot(0.42f, 0.805f, 0.16f))
        for (count in 2..6) {
            val small = spots(FolderPreviewStyle.FIRST_ARC, count).drop(1)
            assertEquals(small.sortedBy { it.left }, small, "left to right")
            small.zip(small.reversed()).forEach { (a, b) ->
                assertEquals(1f, a.left + b.right, SLACK)
                assertEquals(a.top, b.top, SLACK)
            }
        }
        assertSpot(0.0683f, 0.5766f, spots(FolderPreviewStyle.FIRST_ARC, 6)[1])
    }

    @Test
    fun theHaloStartsAtTheTopAndGoesClockwise() {
        val first = Spot(0.27f, 0.27f, 0.46f)
        assertSpots(FolderPreviewStyle.HALO, 2, first, Spot(0.425f, 0.04f, 0.15f))
        assertSpots(FolderPreviewStyle.HALO, 3, first, Spot(0.425f, 0.04f, 0.15f), Spot(0.425f, 0.81f, 0.15f))
        val full = spots(FolderPreviewStyle.HALO, 9)
        assertSpot(0.425f, 0.04f, full[1])
        assertSpot(0.81f, 0.425f, full[3])
        assertSpot(0.425f, 0.81f, full[5])
        assertSpot(0.04f, 0.425f, full[7])
    }

    // The badge is over the first app; everywhere else the first is on top.
    @Test
    fun onlyTheBadgeLiesOnTheFirst() {
        assertSpots(FolderPreviewStyle.FIRST_BADGE, 2, Spot(0f, 0f, 0.86f), Spot(0.58f, 0.58f, 0.42f))
        for ((style, most) in most) {
            val order = FolderPreviewLayout.drawOrder(style, most).toList()
            val badge = style == FolderPreviewStyle.FIRST_BADGE
            assertEquals(if (badge) listOf(0, 1) else (0 until most).reversed().toList(), order, "$style")
        }
        assertEquals(listOf(0), FolderPreviewLayout.drawOrder(FolderPreviewStyle.FIRST_BADGE, 1).toList())
        assertEquals(emptyList(), FolderPreviewLayout.drawOrder(FolderPreviewStyle.HALO, 0).toList())
    }

    @Test
    fun twoStandOverUpToThree() {
        val style = FolderPreviewStyle.TWO_OVER_THREE
        assertSpots(style, 2, Spot(0.1f, 0.31f, 0.38f), Spot(0.52f, 0.31f, 0.38f))
        val two = arrayOf(Spot(0.1f, 0.15f, 0.38f), Spot(0.52f, 0.15f, 0.38f))
        assertSpots(style, 3, *two, Spot(0.375f, 0.57f, 0.25f))
        assertSpots(style, 4, *two, Spot(0.235f, 0.57f, 0.25f), Spot(0.515f, 0.57f, 0.25f))
        assertSpots(
            style, 5, *two, Spot(0.095f, 0.57f, 0.25f), Spot(0.375f, 0.57f, 0.25f), Spot(0.655f, 0.57f, 0.25f)
        )
    }

    @Test
    fun theCarouselsOthersLookOutFromBehindTheFirst() {
        val style = FolderPreviewStyle.CAROUSEL
        assertSpots(style, 2, Spot(0.14f, 0.24f, 0.52f), Spot(0.48f, 0.31f, 0.38f))
        assertSpots(style, 3, Spot(0.24f, 0.24f, 0.52f), Spot(0.58f, 0.31f, 0.38f), Spot(0.04f, 0.31f, 0.38f))
    }

    // Each turned its own way about its own middle, the pile as a whole in
    // the middle of the icon whatever its count.
    @Test
    fun thePilesAppsAreTurned() {
        for (count in 2..4) {
            val pile = spots(FolderPreviewStyle.PILE, count)
            assertEquals(listOf(-6f, -20f, 14f, 26f).take(count), pile.map { it.turn })
            assertInTheMiddle(pile)
        }
        assertSpots(
            FolderPreviewStyle.PILE, 4,
            Spot(0.335f, 0.31f, 0.42f, -6f), Spot(0.135f, 0.16f, 0.42f, -20f),
            Spot(0.445f, 0.13f, 0.42f, 14f), Spot(0.195f, 0.45f, 0.42f, 26f)
        )
        val straight = most.keys - FolderPreviewStyle.PILE
        for (style in straight) assertTrue(full(style).all { it.turn == 0f }, "$style")
    }

    @Test
    fun theTrailShrinksAndItsAppsDontTouch() {
        for (count in 2..5) {
            val trail = spots(FolderPreviewStyle.TRAIL, count)
            assertEquals(listOf(0.46f, 0.32f, 0.26f, 0.21f, 0.16f).take(count), trail.map { it.size })
            for (a in trail) for (b in trail) if (a !== b) {
                val apart = a.right <= b.left || b.right <= a.left || a.bottom <= b.top || b.bottom <= a.top
                assertTrue(apart, "$count: $a $b")
            }
            if (count < 5) assertInTheMiddle(trail)
        }
        assertSpot(0.07f, 0.155f, spots(FolderPreviewStyle.TRAIL, 5).first())
    }

    // Up to four a cell each, then the cells turn into small grids from the
    // last back.
    @Test
    fun aGridInAGridFillsFromItsLastCell() {
        val cells = listOf(
            listOf(1), listOf(1, 1), listOf(1, 1, 1), listOf(1, 1, 1, 1),
            listOf(1, 1, 1, 2), listOf(1, 1, 1, 3), listOf(1, 1, 1, 4),
            listOf(1, 1, 4, 2), listOf(1, 1, 4, 3), listOf(1, 1, 4, 4),
            listOf(1, 4, 4, 2), listOf(1, 4, 4, 3), listOf(1, 4, 4, 4),
            listOf(4, 4, 4, 2), listOf(4, 4, 4, 3), listOf(4, 4, 4, 4),
            listOf(4, 4, 4, 4)
        )
        cells.forEachIndexed { index, wanted ->
            val count = index + 1
            assertEquals(wanted, NestedGridLayout.cells(count), "$count")
            // Which cell each app is drawn in, and at which size.
            val drawnIn = spots(FolderPreviewStyle.GRID_NESTED, count).map { spot ->
                val cell = (if (spot.left < 0.5f) 0 else 1) + (if (spot.top < 0.5f) 0 else 2)
                cell to if (spot.size > 0.3f) 1 else 4
            }
            val expected = wanted.flatMapIndexed { cell, apps -> List(apps) { cell to if (apps == 1) 1 else 4 } }
            assertEquals(expected, drawnIn, "$count")
        }
    }

    @Test
    fun aGridInAGridIsTheGridUntilItIsFull() {
        val grid = arrayOf(
            Spot(0.12f, 0.12f, 0.36f), Spot(0.52f, 0.12f, 0.36f), Spot(0.12f, 0.52f, 0.36f), Spot(0.52f, 0.52f, 0.36f)
        )
        for (count in 1..4) assertSpots(FolderPreviewStyle.GRID_NESTED, count, *grid.take(count).toTypedArray())
        // The seventh fills the small grid, and with it the last cell.
        assertSpots(
            FolderPreviewStyle.GRID_NESTED, 7, *grid.take(3).toTypedArray(),
            Spot(0.52f, 0.52f, 0.165f), Spot(0.715f, 0.52f, 0.165f),
            Spot(0.52f, 0.715f, 0.165f), Spot(0.715f, 0.715f, 0.165f)
        )
    }

    private fun assertInTheMiddle(spots: List<Spot>) {
        assertEquals(1f, spots.minOf { it.left } + spots.maxOf { it.right }, SLACK)
        assertEquals(1f, spots.minOf { it.top } + spots.maxOf { it.bottom }, SLACK)
    }

    private fun assertSpot(left: Float, top: Float, spot: Spot) {
        assertEquals(left, spot.left, SLACK)
        assertEquals(top, spot.top, SLACK)
    }

    // Names of its own, in the menus.
    @Test
    fun everyStyleHasItsName() {
        val names = FolderPreviewStyle.entries.map { EnumLabels.of(it) }
        assertEquals(FolderPreviewStyle.entries.size, names.toSet().size)
    }

    // As a folder's own arrangement is kept, in the store and in a backup.
    @Test
    fun everyArrangementIsReadBackAsItWasStored() {
        for (choice in FolderArrangement.CHOICES) {
            val look = FolderLook(iconApps = choice)
            val stored = Json.encodeToString(FolderLook.serializer(), look)
            assertEquals(look, Json.decodeFromString(FolderLook.serializer(), stored))
        }
    }

    private companion object {
        const val SLACK = 0.0001f
    }
}
