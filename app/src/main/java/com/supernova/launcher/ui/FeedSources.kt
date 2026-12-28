package com.supernova.launcher.ui

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.feed.CalendarCardSource
import com.supernova.launcher.feed.ContactsCardSource
import com.supernova.launcher.feed.MediaCardSource

// Nebula: what the feed's ready-made cards read, run together while the page
// shows (FeedController).
internal class FeedSources(
    private val media: MediaCardSource,
    private val calendar: CalendarCardSource,
    private val contacts: ContactsCardSource
) {

    // A source runs only while its card is on, or each opening read the
    // calendar and the starred contacts for cards nobody has.
    fun run(prefs: LauncherPrefs) {
        listOf(
            media to prefs.feedShowMedia,
            calendar to prefs.feedShowCalendar,
            contacts to prefs.feedShowContacts
        ).forEach { (source, on) -> if (on) source.onShown() else source.onHidden() }
    }

    fun stop() = listOf(media, calendar, contacts).forEach { it.onHidden() }

    // Those still waiting for access, or whose access changed.
    fun refresh() {
        media.refresh()
        if (calendar.state.value == CalendarCardSource.CalendarState.NeedsPermission) calendar.refresh()
        if (contacts.state.value == ContactsCardSource.ContactsState.NeedsPermission) contacts.refresh()
    }

    // With the home screen out of sight they stop listening, and the cards
    // stay as they are until it is back.
    fun setInFront(front: Boolean) {
        if (front) {
            media.resume()
            calendar.resume()
        } else {
            media.pause()
            calendar.pause()
        }
    }
}
