package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.feed.FeedOrder
import com.supernova.launcher.feed.MediaCardSource.MediaState
import org.junit.Assert.assertEquals
import org.junit.Test

// The buttons of the feed's empty page: a ready-made card that is off, and
// media while it waits for notification access.
class ReadyMadeOfferedTest {

    private val allOn = LauncherPrefs(feedShowMedia = true, feedShowCalendar = true, feedShowContacts = true)

    @Test
    fun mediaWithoutAccessHasItsButtonThoughItIsOn() =
        assertEquals(listOf(FeedOrder.MEDIA), readyMadeOffered(allOn, MediaState.NeedsAccess))

    @Test
    fun mediaWithNothingPlayingHasNone() =
        assertEquals(emptyList<String>(), readyMadeOffered(allOn, null))

    @Test
    fun theCardsThatAreOffHaveTheirs() {
        val allOff = LauncherPrefs(feedShowMedia = false, feedShowCalendar = false, feedShowContacts = false)

        assertEquals(
            listOf(FeedOrder.MEDIA, FeedOrder.CALENDAR, FeedOrder.CONTACTS),
            readyMadeOffered(allOff, null)
        )
    }
}
