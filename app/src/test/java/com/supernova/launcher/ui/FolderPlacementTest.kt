package com.supernova.launcher.ui

import com.supernova.launcher.data.FolderDirection
import com.supernova.launcher.data.FolderGrow
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.FolderOpen
import com.supernova.launcher.ui.FolderPlacement.Box
import com.supernova.launcher.ui.FolderPlacement.Room
import com.supernova.launcher.ui.backdrop.PointedDrawable
import com.supernova.launcher.ui.settings.FolderOpenRows
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderPlacementTest {
    // 1000 x 2000, a 20 margin, 8 between card and icon, the dock from 1800.
    private val room = Room(width = 1000, height = 2000, margin = 20, gap = 8, floor = 1800)

    private fun place(
        open: FolderOpen,
        icon: Box,
        grow: FolderGrow = FolderGrow.BOTTOM,
        h: Int = 300,
        direction: FolderDirection? = null
    ) = FolderPlacement.place(
        open, FolderLook(grow = grow, direction = direction), room, FolderPlacement.Card(400, h), icon
    )

    @Test
    fun `a folder set to open down opens below even low on the screen`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1000, 100, 100), direction = FolderDirection.DOWN)
        assertEquals(1100 + 8, top)
    }

    @Test
    fun `a folder set to open up opens below when there is no room above`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 100, 100, 100), direction = FolderDirection.UP)
        assertEquals(200 + 8, top)
    }

    @Test
    fun `Centered turns a card that follows the settings into one spot for its row`() {
        val window = com.supernova.launcher.ui.FolderMode.WINDOW
        assertEquals(FolderOpen.SAME_ROW, FolderLook().centred(window, true).open)
        assertEquals(null, FolderLook().centred(com.supernova.launcher.ui.FolderMode.IMMERSIVE, true).open)
        assertEquals(FolderOpen.STATIC, FolderLook(open = FolderOpen.STATIC).centred(window, true).open)
        assertEquals(null, FolderLook().centred(window, false).open)
    }

    @Test
    fun `an icon low on the screen opens its folder on the row above`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1400, 100, 100))
        assertEquals(1400 - 8 - 300, top)
    }

    @Test
    fun `an icon high on the screen opens its folder on the row below`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 300, 100, 100))
        assertEquals(400 + 8, top)
    }

    @Test
    fun `a card with room on neither side goes as far from the finger as it can`() {
        assertEquals(20, place(FolderOpen.WINDOW, Box(100, 1000, 100, 100), h = 1000).second)
        assertEquals(1800 - 1000, place(FolderOpen.WINDOW, Box(100, 700, 100, 100), h = 1000).second)
    }

    @Test
    fun `a folder in the dock opens above the dock`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(100, 1850, 100, 100))
        assertEquals(1800 - 300, top)
    }

    @Test
    fun `the window card is centred on its icon, inside the margin`() {
        assertEquals(400 + 50 - 200, place(FolderOpen.WINDOW, Box(400, 300, 100, 100)).first)
        assertEquals(20, place(FolderOpen.WINDOW, Box(0, 300, 100, 100)).first)
        assertEquals(1000 - 400 - 20, place(FolderOpen.WINDOW, Box(900, 300, 100, 100)).first)
    }

    @Test
    fun `same row folders open in one spot whatever their column`() {
        val a = place(FolderOpen.SAME_ROW, Box(0, 1400, 100, 100))
        val b = place(FolderOpen.SAME_ROW, Box(800, 1400, 100, 100))
        assertEquals(a, b)
        assertEquals((1000 - 400) / 2, a.first)
    }

    @Test
    fun `a static folder keeps the edge it grows from`() {
        val icon = Box(100, 300, 100, 100)
        assertEquals(1800 - 300, place(FolderOpen.STATIC, icon, FolderGrow.BOTTOM).second)
        assertEquals(20, place(FolderOpen.STATIC, icon, FolderGrow.TOP).second)
        assertEquals((20 + 1800 - 300) / 2, place(FolderOpen.STATIC, icon, FolderGrow.CENTER).second)
    }

    @Test
    fun `a folder set to open on its icon is centred over it`() {
        val (left, top) = place(FolderOpen.WINDOW, Box(450, 900, 100, 100), direction = FolderDirection.ON_ICON)
        assertEquals(500 - 400 / 2, left)
        assertEquals(950 - 300 / 2, top)
    }

    @Test
    fun `a card on its icon stays inside the screen and above the dock`() {
        val (_, high) = place(FolderOpen.WINDOW, Box(450, 40, 100, 100), direction = FolderDirection.ON_ICON)
        assertEquals(20, high)
        val (_, low) = place(FolderOpen.WINDOW, Box(450, 1650, 100, 100), direction = FolderDirection.ON_ICON)
        assertEquals(1800 - 300, low)
    }

    @Test
    fun `a dock folder set to open on its icon still opens above the dock`() {
        val (_, top) = place(FolderOpen.WINDOW, Box(450, 1820, 100, 100), direction = FolderDirection.ON_ICON)
        // Its foot on the line the dock keeps clear, as any dock folder's.
        assertEquals(1800 - 300, top)
    }

    @Test
    fun `Centered puts a card on its icon in the middle of the screen, on the icon's row`() {
        val (left, top) = place(FolderOpen.SAME_ROW, Box(100, 900, 100, 100), direction = FolderDirection.ON_ICON)
        assertEquals((1000 - 400) / 2, left)
        assertEquals(950 - 300 / 2, top)
    }

    @Test
    fun `the Folders page offers two places, on the folder's row or one row away`() {
        assertEquals(listOf(FolderDirection.ON_ICON, null), FolderOpenRows.PAGE_SIDES)
        assertEquals(
            listOf(FolderDirection.ON_ICON, FolderDirection.AWAY),
            FolderOpenRows.SIDES
        )
    }

    @Test
    fun `a folder of its own one row away opens away from the finger over a page set to its row`() {
        val look = FolderLook(direction = FolderDirection.AWAY).over(FolderLook(direction = FolderDirection.ON_ICON))
        assertEquals(FolderDirection.AWAY, look.direction)
        val icon = Box(100, 1400, 100, 100)
        val card = FolderPlacement.Card(400, 300)
        assertEquals(1400 - 8 - 300, FolderPlacement.place(FolderOpen.WINDOW, look, room, card, icon).second)
        assertEquals(place(FolderOpen.WINDOW, Box(100, 300, 100, 100)), place(
            FolderOpen.WINDOW, Box(100, 300, 100, 100), direction = FolderDirection.AWAY
        ))
    }

    // A 400 x 300 card at left 300, its arrow kept 40 from its sides.
    private fun arrow(top: Int, icon: Box) =
        FolderPlacement.arrow(left = 300, top = top, card = FolderPlacement.Card(400, 300), icon = icon, inset = 40)

    @Test
    fun `the arrow of a card above its icon points down from the card's foot, over the icon`() {
        val arrow = arrow(top = 592, icon = Box(450, 900, 100, 100))!!
        assertEquals(500, arrow.centerX)
        assertEquals(592 + 300, arrow.edgeY)
        assertEquals(true, arrow.down)
    }

    @Test
    fun `the arrow of a card below its icon points up from the card's top`() {
        val arrow = arrow(top = 1008, icon = Box(450, 900, 100, 100))!!
        assertEquals(1008, arrow.edgeY)
        assertEquals(false, arrow.down)
    }

    @Test
    fun `the arrow keeps clear of the card's corners when the icon is off to the side`() {
        val arrow = arrow(top = 592, icon = Box(640, 900, 100, 100))!!
        assertEquals(300 + 400 - 40, arrow.centerX)
    }

    @Test
    fun `an arrow over its icon's middle stands straight`() {
        assertEquals(0f, arrow(top = 592, icon = Box(450, 900, 100, 100))!!.slant)
    }

    @Test
    fun `an arrow a corner keeps off its icon's middle leans along the line to it`() {
        // From the card's foot at 892 to the icon's middle at 950: 58 down.
        val right = arrow(top = 592, icon = Box(640, 900, 100, 100))!!
        assertEquals((690 - 660) / 58f, right.slant)
        val left = arrow(top = 592, icon = Box(255, 900, 100, 100))!!
        assertEquals((305 - 340) / 58f, left.slant)
        // Under its icon it leans the same way, up at it.
        val under = arrow(top = 1008, icon = Box(640, 900, 100, 100))!!
        assertEquals((690 - 660) / 58f, under.slant)
    }

    @Test
    fun `an arrow leans no further than it can and still be one`() {
        val card = FolderPlacement.Card(400, 300)
        val near = FolderPlacement.arrow(300, 592, card, Box(250, 893, 100, 10), inset = 200)!!
        assertEquals(-1.5f, near.slant)
    }

    @Test
    fun `a leaning arrow is handed to the card with its tip that far aside`() {
        val leaning = FolderPlacement.Arrow(centerX = 340, edgeY = 600, down = true, slant = -0.5f)
        assertEquals(-8f, FolderPlacement.onCard(leaning, 300, 16f).lean)
    }

    @Test
    fun `a centred card's arrow points at its icon, in the same box as the card's place`() {
        val icon = Box(560, 300, 100, 100)
        val card = FolderPlacement.Card(400, 300)
        val (left, top) = FolderPlacement.place(FolderOpen.SAME_ROW, FolderLook(), room, card, icon)
        assertEquals((1000 - 400) / 2, left)
        val arrow = FolderPlacement.arrow(left, top, card, icon, inset = 40)!!
        assertEquals(610, arrow.centerX)
        assertEquals(false, arrow.down)
    }

    @Test
    fun `a centred card's arrow keeps clear of its corner when the icon's middle is near its edge`() {
        val icon = Box(630, 300, 100, 100)
        val card = FolderPlacement.Card(400, 300)
        val (left, top) = FolderPlacement.place(FolderOpen.SAME_ROW, FolderLook(), room, card, icon)
        assertEquals(left + 400 - 40, FolderPlacement.arrow(left, top, card, icon, inset = 40)!!.centerX)
    }

    @Test
    fun `a centred card that leaves its icon's middle out has no arrow`() {
        val card = FolderPlacement.Card(400, 300)
        val right = Box(900, 300, 100, 100)
        val (rightLeft, rightTop) = FolderPlacement.place(FolderOpen.SAME_ROW, FolderLook(), room, card, right)
        assertEquals(null, FolderPlacement.arrow(rightLeft, rightTop, card, right, inset = 40))
        val leftIcon = Box(50, 1400, 100, 100)
        val (leftLeft, leftTop) = FolderPlacement.place(FolderOpen.SAME_ROW, FolderLook(), room, card, leftIcon)
        assertEquals(null, FolderPlacement.arrow(leftLeft, leftTop, card, leftIcon, inset = 40))
    }

    @Test
    fun `a card over its icon has no arrow`() {
        assertEquals(null, arrow(top = 800, icon = Box(450, 900, 100, 100)))
    }

    @Test
    fun `a card lifted over the keyboard is not at rest, so it has no arrow`() {
        assertEquals(false, FolderPlacement.atRest(translationY = 400f, restingY = 1100f))
        assertEquals(true, FolderPlacement.atRest(translationY = 1100f, restingY = 1100f))
        // Not placed yet: nothing to be lifted from.
        assertEquals(true, FolderPlacement.atRest(translationY = 0f, restingY = null))
    }

    // The card's plate draws the arrow (PointedDrawable): on its top edge
    // when the card is under its icon, the tip counted from the card's left.
    @Test
    fun theArrowIsHandedToTheCardInTheCardsOwnFrame() {
        val below = FolderPlacement.Arrow(centerX = 340, edgeY = 600, down = false)
        val under = FolderPlacement.onCard(below, 300, 16f)
        assertEquals(PointedDrawable.Arrow(PointedDrawable.Edge.TOP, along = 40f, heightPx = 16f), under)
        val over = FolderPlacement.onCard(FolderPlacement.Arrow(centerX = 340, edgeY = 600, down = true), 300, 16f)
        assertEquals(PointedDrawable.Edge.BOTTOM, over.edge)
    }

    // The Folders page's preview stands a card beside its icon: a 400 x 300
    // one, its arrow kept 40 from its corners, the icon counted from its own.
    private fun beside(icon: Box, inset: Int = 40) =
        FolderPlacement.besideArrow(FolderPlacement.Card(400, 300), icon, inset, heightPx = 16f)

    @Test
    fun `a card beside its icon has the arrow on that side, at the icon's middle`() {
        val before = beside(Box(-120, 100, 100, 100))
        assertEquals(PointedDrawable.Arrow(PointedDrawable.Edge.LEFT, along = 150f, heightPx = 16f), before)
        // Right to left the icon stands on the other side.
        val after = beside(Box(420, 100, 100, 100))
        assertEquals(PointedDrawable.Arrow(PointedDrawable.Edge.RIGHT, along = 150f, heightPx = 16f), after)
    }

    @Test
    fun `an arrow on a card's side keeps clear of its corners, where the card has room for that`() {
        assertEquals(40f, beside(Box(-120, -40, 100, 100))!!.along)
        assertEquals(260f, beside(Box(-120, 240, 100, 100))!!.along)
        assertEquals(150f, beside(Box(-120, 100, 100, 100), inset = 200)!!.along)
    }

    @Test
    fun `a card over its icon, or off its height, has no arrow on its side`() {
        assertEquals(null, beside(Box(-50, 100, 100, 100)))
        assertEquals(null, beside(Box(-120, 400, 100, 100)))
    }
}
