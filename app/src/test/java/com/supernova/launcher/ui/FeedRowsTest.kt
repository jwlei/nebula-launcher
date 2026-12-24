package com.supernova.launcher.ui

import com.supernova.launcher.feed.CalendarCardSource.CalendarState
import com.supernova.launcher.feed.ContactsCardSource.ContactsState
import com.supernova.launcher.feed.FeedCard
import com.supernova.launcher.ui.FeedAdapter.Companion.changedRows
import com.supernova.launcher.ui.FeedAdapter.Row
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A ready-made card's news binds its own row again; the cards beside it, a
// hosted widget's among them, are left as they are.
class FeedRowsTest {

    private val widget = Row.Custom(FeedCard(id = "widget", appWidgetId = 7))
    private val shortcuts = Row.Custom(FeedCard(id = "shortcuts", name = "Chats"))
    private val asking = Row.CalendarRow(CalendarState.NeedsPermission)
    private val granted = Row.CalendarRow(CalendarState.Events(emptyList()))

    @Test
    fun onlyTheRowWithNewsIsBoundAgain() =
        assertEquals(listOf(1), changedRows(listOf(widget, asking, shortcuts), listOf(widget, granted, shortcuts)))

    @Test
    fun theSameRowsAgainBindNothing() {
        val again = listOf(Row.Custom(widget.card.copy()), Row.CalendarRow(CalendarState.NeedsPermission))

        assertEquals(emptyList<Int>(), changedRows(listOf(widget, asking), again))
    }

    @Test
    fun aCardThatComesGoesOrMovesBindsThemAll() {
        val contacts = Row.Contacts(ContactsState.NeedsPermission)

        assertNull(changedRows(listOf(widget), listOf(contacts, widget)))
        assertNull(changedRows(listOf(widget, asking), listOf(widget)))
        assertNull(changedRows(listOf(widget, shortcuts), listOf(shortcuts, widget)))
    }
}
