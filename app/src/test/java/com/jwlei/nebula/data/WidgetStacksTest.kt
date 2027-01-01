package com.jwlei.nebula.data

import com.jwlei.nebula.modes.HomePiece
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertSame

class WidgetStacksTest {

    private val clock = StackedWidget(1, "a/.Clock", "Clock")
    private val notes = StackedWidget(2, "b/.Notes", "Notes", userSerial = 10L)
    private val item = LauncherItem(
        id = "w", itemType = ItemType.WIDGET, cellX = 1, spanX = 3,
        appWidgetId = 1, widgetProvider = "a/.Clock", label = "Clock"
    )
    private val stack = item.copy(stacked = listOf(notes))
    private fun model(vararg items: LauncherItem) = LauncherModel(items = items.toList())

    @Test
    fun aWidgetAloneIsAStackOfOneAndAPieceIsNone() {
        assertEquals(listOf(clock), WidgetStacks.of(item))
        assertEquals(listOf(clock, notes), WidgetStacks.of(stack))
        assertEquals(emptyList(), WidgetStacks.of(item.copy(widgetProvider = HomePiece.LIST.provider)))
        assertEquals(emptyList(), WidgetStacks.of(item.copy(itemType = ItemType.APP)))
    }

    @Test
    fun aPlacedStackIsOneEvenWithASingleWidget() {
        assertEquals(false, WidgetStacks.isStack(item))
        assertEquals(true, WidgetStacks.isStack(stack))
        assertEquals(true, WidgetStacks.isStack(item.copy(stackStyle = StackStyle())))
        // A piece is no widget of a stack, whatever it carries.
        val piece = item.copy(widgetProvider = HomePiece.LIST.provider, stackStyle = StackStyle())
        assertEquals(false, WidgetStacks.isStack(piece))
        assertEquals(StackStyle(), WidgetStacks.style(stack))
    }

    @Test
    fun everyIdIsKeptTrackOf() {
        assertEquals(listOf(1, 2), WidgetStacks.ids(stack))
        assertEquals(listOf(2), WidgetStacks.ids(stack.copy(appWidgetId = null)))
    }

    @Test
    fun addingStopsAtTheMost() {
        val full = (1..6).fold(model(item)) { model, id ->
            WidgetStacks.edited(model, "w") { it + StackedWidget(id + 10, "c/.W") }
        }
        assertEquals(listOf(1, 11, 12, 13), WidgetStacks.ids(full.items.single()))
    }

    @Test
    fun anOrderMovesWidgetsAndNeverAddsOrLosesOne() {
        val mail = StackedWidget(3, "c/.Mail", "Mail")
        val turned = WidgetStacks.edited(model(stack), "w") { WidgetStacks.ordered(it, listOf(notes, clock)) }
        assertEquals(listOf(notes, clock), WidgetStacks.of(turned.items.single()))
        assertEquals(listOf(2, 1), WidgetStacks.ids(turned.items.single()))
        // Added and taken out while the list was open.
        assertEquals(listOf(notes, clock, mail), WidgetStacks.ordered(listOf(clock, mail, notes), listOf(notes, clock)))
        assertEquals(listOf(clock), WidgetStacks.ordered(listOf(clock), listOf(notes, clock)))
    }

    @Test
    fun theNextTakesTheFirstsPlaceWhereItWas() {
        val left = WidgetStacks.edited(model(stack), "w") { it - clock }.items.single()
        assertEquals(listOf(notes), WidgetStacks.of(left))
        assertEquals(stack.cellX to stack.spanX, left.cellX to left.spanX)
        assertEquals(left, WidgetStacks.only(stack, 1))
    }

    @Test
    fun anUninstalledAppTakesOnlyItsOwnWidgets() {
        val both = model(stack, item.copy(id = "alone"))
        val left = PackageRemoval.applied(both, "a", 0L, 0L)
        assertEquals(listOf("w"), left.items.map { it.id })
        assertEquals(listOf(notes), WidgetStacks.of(left.items.single()))
        assertSame(both, PackageRemoval.applied(both, "other", 0L, 0L))
    }

    // A widget goes with its own profile's app: the personal copy leaving
    // keeps the work profile's widget, and the work copy takes it.
    @Test
    fun anUninstallTakesOnlyItsOwnProfilesWidgets() {
        val work = model(item.copy(id = "work", userSerial = 10L))
        assertSame(work, PackageRemoval.applied(work, "a", 0L, 0L))
        assertEquals(emptyList<String>(), PackageRemoval.applied(work, "a", 10L, 0L).items.map { it.id })
    }

    @Test
    fun aRestoreFollowsOrClearsEveryOneOfThem() {
        val moved = RestoredWidgets.withRemappedIds(model(stack), mapOf(1 to 10, 2 to 20)) { _, _ -> true }
        assertEquals(listOf(10, 20), WidgetStacks.ids(moved.items.single()))
        val cleared = RestoredWidgets.withStaleCleared(model(stack)) { id, _ -> id == 1 }
        assertEquals(listOf(clock, notes.copy(appWidgetId = null)), WidgetStacks.of(cleared.items.single()))
        assertEquals(1, RestoredWidgets.needingRebind(cleared))
    }
}
