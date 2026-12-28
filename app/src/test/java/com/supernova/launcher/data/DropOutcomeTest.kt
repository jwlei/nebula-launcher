package com.supernova.launcher.data

import com.supernova.launcher.data.WorkspaceGeometry.ReorderMove
import com.supernova.launcher.data.WorkspaceGeometry.cellRect
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

// What a drop does (DropOutcome), which the hover's frame shows beforehand.
class DropOutcomeTest {

    private fun icon(id: String, cellX: Int, cellY: Int) = LauncherItem(
        id = id, itemType = ItemType.APP, page = 0, cellX = cellX, cellY = cellY, label = id
    )

    private fun widget(id: String, cellX: Int, cellY: Int, spanX: Int, spanY: Int) = LauncherItem(
        id = id, itemType = ItemType.WIDGET, page = 0, cellX = cellX, cellY = cellY, spanX = spanX, spanY = spanY
    )

    private fun model(vararg items: LauncherItem) =
        LauncherModel(version = CURRENT_MODEL_VERSION, items = items.toList())

    // Every cell of the grid but the ones named holds an icon.
    private fun fullPage(cols: Int, rows: Int, vararg free: Pair<Int, Int>) = LauncherModel(
        version = CURRENT_MODEL_VERSION,
        items = (0 until rows).flatMap { y -> (0 until cols).map { x -> x to y } }
            .filter { it !in free }.map { (x, y) -> icon("$x,$y", x, y) }
    )

    @Before
    @After
    fun overlapOff() {
        WorkspaceGeometry.allowWidgetOverlap = false
        WorkspaceGeometry.allowPlacementOverlap = false
    }

    @Test
    fun aFreeCellTakesIt() {
        val aim = DropAim(0, cellRect(3, 3, 1, 1), movingId = "a")
        assertEquals(DropOutcome.Place(aim.target), DropOutcome.of(model(icon("a", 0, 0)), aim, 5 to 5))
    }

    // A taken cell is no refusal while its icon can step aside.
    @Test
    fun aNeighbourThatCanMoveIsPushedAside() {
        val aim = DropAim(0, cellRect(2, 2, 1, 1), movingId = "a")
        assertEquals(
            DropOutcome.Place(aim.target, listOf(ReorderMove("b", 1, 0))),
            DropOutcome.of(model(icon("a", 0, 0), icon("b", 2, 2)), aim, 5 to 5)
        )
    }

    // A widget as wide as the page, over rows with no room for it to go to.
    private val heldWidget = model(widget("w", 0, 0, 3, 2), icon("a", 2, 2))

    @Test
    fun overOneThatCannotMoveItLandsOnTheNearestFreeCell() {
        val aim = DropAim(0, cellRect(0, 1, 1, 1), movingId = "a")
        assertEquals(DropOutcome.Elsewhere(cellRect(0, 2, 1, 1)), DropOutcome.of(heldWidget, aim, 3 to 3))
    }

    // What the sheet adds is made only where it is let go.
    @Test
    fun aNewWidgetThereIsRefused() {
        val aim = DropAim(0, cellRect(0, 1, 1, 1), onlyThere = true)
        assertEquals(DropOutcome.Refused(aim.target), DropOutcome.of(heldWidget, aim, 3 to 3))
    }

    @Test
    fun aFullPageRefusesIt() {
        val aim = DropAim(0, cellRect(1, 1, 1, 1))
        assertEquals(DropOutcome.Refused(aim.target), DropOutcome.of(fullPage(3, 3), aim, 3 to 3))
    }

    // Its own cell counts as free: moved within a full page, it trades places.
    @Test
    fun onAFullPageItsOwnCellMakesRoom() {
        val aim = DropAim(0, cellRect(1, 1, 1, 1), movingId = "0,1")
        assertTrue(DropOutcome.of(fullPage(3, 3), aim, 3 to 3) is DropOutcome.Place)
    }

    @Test
    fun overAnIconsMiddleItJoinsIt() {
        val aim = DropAim(0, cellRect(2, 2, 1, 1), movingId = "a", joins = "b")
        assertEquals(
            DropOutcome.Join("b", cellRect(2, 2, 1, 1)),
            DropOutcome.of(model(icon("a", 0, 0), icon("b", 2, 2)), aim, 5 to 5)
        )
    }

    @Test
    fun aFoldersAppOverItsOwnFolderGoesBack() {
        val folder = icon("f", 2, 2).copy(itemType = ItemType.FOLDER)
        val inside = icon("a", 0, 0).copy(container = ContainerType.FOLDER, folderId = "f")
        val aim = DropAim(0, cellRect(2, 2, 1, 1), movingId = "a", joins = "f")
        assertEquals(DropOutcome.GoesBack, DropOutcome.of(model(folder, inside), aim, 5 to 5))
    }

    // Half a widget past the edge (Fine positioning) still lands there.
    @Test
    fun aWidgetHangingOverTheEdgeIsPlaced() {
        val target = WorkspaceGeometry.CellRect(-0.5f, 0f, 1.5f, 1f)
        val aim = DropAim(0, target, movingId = "w")
        assertEquals(DropOutcome.Place(target), DropOutcome.of(model(widget("w", 0, 0, 2, 1)), aim, 4 to 4))
    }

    // One and a half cells wide, sent elsewhere it takes whole ones.
    @Test
    fun partsOfACellRoundUpElsewhere() {
        val wide = widget("w", 0, 0, 4, 3)
        val moving = widget("m", 0, 3, 1, 1)
        val aim = DropAim(0, WorkspaceGeometry.CellRect(0.5f, 0f, 2f, 1f), movingId = "m")
        val lands = DropOutcome.Elsewhere(cellRect(0, 3, 2, 1))
        assertEquals(lands, DropOutcome.of(model(wide, moving, icon("i", 3, 3)), aim, 4 to 4))
    }

    // The slowest question: every cell of the largest grid taken.
    @Test
    fun theLargestFullGridIsAnsweredInTime() {
        val full = fullPage(LARGEST, LARGEST)
        val times = (0 until RUNS).map { run ->
            val aim = DropAim(0, cellRect(run % LARGEST, run / LARGEST, 1, 1))
            val from = System.nanoTime()
            assertTrue(DropOutcome.of(full, aim, LARGEST to LARGEST) is DropOutcome.Refused)
            (System.nanoTime() - from) / NANOS_A_MS
        }
        println("24x24 full page, ms: first ${times.first()}, median ${times.sorted()[RUNS / 2]}, worst ${times.max()}")
        assertTrue(times.sorted()[RUNS / 2] < LIMIT_MS)
    }

    private companion object {
        const val LARGEST = 24
        const val RUNS = 60
        const val NANOS_A_MS = 1_000_000.0
        const val LIMIT_MS = 50.0
    }
}
