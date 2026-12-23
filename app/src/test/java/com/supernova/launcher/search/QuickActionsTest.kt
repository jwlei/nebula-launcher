package com.supernova.launcher.search

import com.supernova.launcher.search.QuickAction.Alarm
import com.supernova.launcher.search.QuickAction.Event
import com.supernova.launcher.search.QuickAction.Phone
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

    private fun dialed(query: String) = (parse(query) as? Phone)?.number

    @Test
    fun phoneNumbersAsPeopleWriteThem() {
        assertEquals(Phone("+47 900 12 345", "+4790012345"), parse(" +47 900 12 345 "))
        assertEquals("90012345", dialed("90012345"))
        assertEquals("22122026", dialed("22 12 20 26"))
        assertEquals("2125551234", dialed("(212) 555-1234"))
        assertEquals("2125551234", dialed("(212) 555 - 1234"))
        assertEquals("+4790012345", dialed("(+47) 90012345"))
        assertEquals("123456789012345", dialed("123456789012345"))
        assertEquals("+123456789012345", dialed("+123456789012345"))
    }

    @Test
    fun theZeroInBracketsIsNotDialedFromAbroad() {
        assertEquals("+442079460000", dialed("+44 (0)20 7946 0000"))
        assertEquals("00442079460000", dialed("0044 (0)20 7946 0000"))
        assertEquals("02079460000", dialed("(0)20 7946 0000"))
    }

    // To the calculator these are sums.
    @Test
    fun aNumberWithOnlyDashesIsAPhonesWhereItCanBeNothingElse() {
        assertEquals("2125551234", dialed("212-555-1234"))
        assertEquals("18005551234", dialed("1-800-555-1234"))
        assertEquals("09012345678", dialed("090-1234-5678"))
        listOf("1000-250-125", "2025-2026", "1000000-250000", "100-200-1000").forEach { assertNull(parse(it), it) }
    }

    @Test
    fun noPhoneNumberInASumADateOrAnAddress() {
        listOf(
            "250 000 - 100 000", "1 000 000 - 1",
            "1000000+1", "2(3456789)", "(1234)(5678)", "1234567*2", "3.1415926", "1,234,567",
            "22-12-2026", "01-12-2026", "22 12 2026", "2026-12-22", "2026 12 22", "2026-12-22 10-30", "22.12.2026"
        ).forEach { assertNull(dialed(it), it) }
        assertEquals(Site("http://192.168.1.10"), parse("192.168.1.10"))
    }

    @Test
    fun noPhoneNumberTooShortOrTooLong() {
        listOf("123456", "+47 1234", "1234567890123456", "4111 1111 1111 1111", "+", "-5551234", "555 1234 x")
            .forEach { assertNull(parse(it), it) }
    }

    // It may as well be something to look up.
    @Test
    fun enterDoesNotCall() {
        assertEquals(false, Phone("90012345", "90012345").onEnter)
    }

    @Test
    fun aSiteWaitsForAnAppOnEnter() {
        assertEquals(false, Site("https://booking.com").overApps)
        assertEquals(true, Timer(300, onEnter = true).overApps)
    }
}
