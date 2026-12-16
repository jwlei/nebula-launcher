package com.supernova.launcher.search

import com.supernova.launcher.search.QuickAction.Alarm
import com.supernova.launcher.search.QuickAction.Event
import com.supernova.launcher.search.QuickAction.Site
import com.supernova.launcher.search.QuickAction.Timer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class QuickActionsTest {

    private val actions = QuickActions(
        QuickActions.Words(
            timer = listOf("timer", "timer for", "set a timer for"),
            alarm = listOf("alarm", "wake me at"),
            event = listOf("event", "new event"),
            hours = listOf("h", "hour", "hours"),
            minutes = listOf("m", "min", "minutes"),
            seconds = listOf("s", "sec")
        )
    )

    private fun parse(query: String) = actions.parse(query)

    @Test
    fun timersByNameOrByUnits() {
        assertEquals(Timer(300, onEnter = true), parse("timer 5"))
        assertEquals(Timer(300, onEnter = true), parse("Set a timer for 5 min"))
        assertEquals(Timer(5400, onEnter = true), parse("timer 1h30m"))
        assertEquals(Timer(90, onEnter = false), parse("90 sec"))
        assertEquals(Timer(3661, onEnter = false), parse("1 hour 1 min 1 s"))
    }

    @Test
    fun noTimerOfNothingOrLongerThanADay() {
        listOf("timer", "timer 0", "0 min", "25 h", "timer soon", "5", "99999 hours")
            .forEach { assertNull(parse(it), it) }
    }

    @Test
    fun alarmsInEitherClock() {
        assertEquals(Alarm(7, 0, onEnter = true), parse("alarm 7"))
        assertEquals(Alarm(7, 30, onEnter = true), parse("wake me at 7.30"))
        assertEquals(Alarm(19, 30, onEnter = false), parse("7:30 pm"))
        assertEquals(Alarm(0, 0, onEnter = false), parse("12am"))
        assertEquals(Alarm(12, 0, onEnter = false), parse("12 p.m."))
        assertEquals(Alarm(23, 59, onEnter = false), parse("23:59"))
    }

    @Test
    fun aNumberIsNoAlarmAndNeitherIsATimeThatIsnt() {
        listOf("7", "7.30", "24:00", "7:60", "13 pm", "0am", "alarm clock").forEach { assertNull(parse(it), it) }
    }

    @Test
    fun anEventKeepsItsTitleAsTyped() {
        assertEquals(Event("Dentist at 3"), parse("new event Dentist at 3"))
        assertNull(parse("event"))
        assertNull(parse("eventful"))
    }

    @Test
    fun webAddresses() {
        assertEquals(Site("https://example.com"), parse("example.com"))
        assertEquals(Site("https://sub.example.co.uk:8080/a?b=c#d"), parse("sub.example.co.uk:8080/a?b=c#d"))
        assertEquals(Site("http://Example.com/A"), parse("HTTP://Example.com/A"))
        assertEquals(Site("http://192.168.1.1"), parse("192.168.1.1"))
        assertEquals(Site("https://b\u00fccher.de"), parse("b\u00fccher.de"))
    }

    @Test
    fun noAddressInPlainWords() {
        listOf("example", "e.g", "1.5", "hello. world", "a@b.com", "wait...", "-a.com", "http://", "5*8.2")
            .forEach { assertNull(parse(it), it) }
    }

    // Nebula: a file's name is no site, unless written as one.
    @Test
    fun aFileNameIsNoAddress() {
        listOf("readme.md", "notes.txt", "Photo.JPG", "app.apk").forEach { assertNull(parse(it), it) }
        assertEquals(Site("https://www.readme.md"), parse("www.readme.md"))
        assertEquals(Site("https://readme.md/about"), parse("readme.md/about"))
        assertEquals(Site("https://readme.md"), parse("https://readme.md"))
    }

    @Test
    fun aSiteWaitsForAnAppOnEnter() {
        assertEquals(false, Site("https://booking.com").overApps)
        assertEquals(true, Timer(300, onEnter = true).overApps)
    }
}
