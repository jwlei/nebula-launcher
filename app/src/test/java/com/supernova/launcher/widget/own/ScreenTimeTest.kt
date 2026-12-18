package com.supernova.launcher.widget.own

import com.supernova.launcher.widget.own.ScreenTime.Kind.LEFT
import com.supernova.launcher.widget.own.ScreenTime.Kind.SCREEN_OFF
import com.supernova.launcher.widget.own.ScreenTime.Kind.SHOWN
import com.supernova.launcher.widget.own.ScreenTime.Use
import kotlin.test.Test
import kotlin.test.assertEquals

class ScreenTimeTest {

    private val minute = 60_000L

    private fun totals(vararg uses: Use, to: Long = 100 * minute, skip: Set<String> = emptySet()) =
        ScreenTime.totals(uses.toList(), 0L, to, skip)

    @Test
    fun timeInFrontIsSummedPerAppMostFirst() {
        val day = totals(
            Use("mail", 1 * minute, SHOWN), Use("mail", 4 * minute, LEFT),
            Use("maps", 4 * minute, SHOWN), Use("maps", 14 * minute, LEFT),
            Use("mail", 20 * minute, SHOWN), Use("mail", 22 * minute, LEFT)
        )
        assertEquals(listOf("maps" to 10 * minute, "mail" to 5 * minute), day)
    }

    // The record of a day starts and ends mid-use.
    @Test
    fun anAppInFrontAtEitherEndCountsToThatEnd() {
        val day = totals(Use("book", 30 * minute, LEFT), Use("chat", 90 * minute, SHOWN))
        assertEquals(listOf("book" to 30 * minute, "chat" to 10 * minute), day)
    }

    @Test
    fun theScreenGoingOffEndsWhatWasInFront() {
        val day = totals(Use("video", 10 * minute, SHOWN), Use("", 25 * minute, SCREEN_OFF))
        assertEquals(listOf("video" to 15 * minute), day)
    }

    // An app's second screen is shown before its first one leaves.
    @Test
    fun overlappingScreensOfOneAppCountOnce() {
        val day = totals(
            Use("shop", 10 * minute, SHOWN), Use("shop", 12 * minute, SHOWN),
            Use("shop", 12 * minute, LEFT), Use("shop", 20 * minute, LEFT)
        )
        assertEquals(listOf("shop" to 10 * minute), day)
    }

    @Test
    fun skippedAppsAndGlimpsesAreLeftOut() {
        val day = totals(
            Use("home", 0, SHOWN), Use("home", 50 * minute, LEFT),
            Use("peek", 60 * minute, SHOWN), Use("peek", 60 * minute + 400, LEFT),
            skip = setOf("home")
        )
        assertEquals(emptyList(), day)
    }

    @Test
    fun aTimeReadsAsHoursAndMinutes() {
        assertEquals(3 to 12, ScreenTime.hoursAndMinutes(192 * minute + 59_000))
        assertEquals(0 to 0, ScreenTime.hoursAndMinutes(59_000))
    }
}
