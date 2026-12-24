package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.feed.CalendarCardSource.CalendarState
import com.supernova.launcher.feed.FeedOrder
import com.supernova.launcher.feed.MediaCardSource.MediaState
import com.supernova.launcher.ui.FeedAdapter.Row
import org.junit.Assert.assertEquals
import org.junit.Test

// The page of an empty feed: a button for a ready-made card that is off, and
// for media while it waits for notification access; a line for one that is on
// and has nothing to show.
class EmptyFeedTest {

    private val allOn = LauncherPrefs(feedShowMedia = true, feedShowCalendar = true, feedShowContacts = true)

    @Test
    fun mediaWithoutAccessHasItsButtonThoughItIsOn() =
        assertEquals(
            Row.Empty(readyMade = listOf(FeedOrder.MEDIA), quiet = emptyList()),
            emptyFeed(allOn, MediaState.NeedsAccess, calendar = null, contacts = null)
        )

    // Calendar has been read and is empty, contacts are still being read.
    @Test
    fun mediaWithNothingPlayingHasNothingToShow() =
        assertEquals(
            Row.Empty(readyMade = emptyList(), quiet = listOf(FeedOrder.MEDIA, FeedOrder.CALENDAR)),
            emptyFeed(allOn, media = null, calendar = CalendarState.Events(emptyList()), contacts = null)
        )

    @Test
    fun theCardsThatAreOffHaveTheirButtons() {
        val allOff = LauncherPrefs(feedShowMedia = false, feedShowCalendar = false, feedShowContacts = false)

        assertEquals(
            Row.Empty(listOf(FeedOrder.MEDIA, FeedOrder.CALENDAR, FeedOrder.CONTACTS), quiet = emptyList()),
            emptyFeed(allOff, media = null, calendar = null, contacts = null)
        )
    }
}
