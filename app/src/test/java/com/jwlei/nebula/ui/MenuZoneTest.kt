package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// The long-press menu's rows in their order, for Position of app shortcuts.
class MenuZoneTest {

    private val notices = listOf("Notification", "=")
    private val contextual = listOf("New tab", "Move to Home")
    private val base = listOf("Add to", "Edit", "Remove")

    @Test
    fun atTheTopTheyAreUnderTheNotificationsAndOverTheRest() {
        assertEquals(
            notices + contextual + "-" + base, MenuZone.TOP.order(notices, contextual, base) { "-" }
        )
    }

    @Test
    fun atTheBottomTheyEndTheMenu() {
        assertEquals(
            notices + base + "-" + contextual, MenuZone.BOTTOM.order(notices, contextual, base) { "-" }
        )
    }

    @Test
    fun withoutTheDividerNothingIsBetween() {
        assertEquals(contextual + base, MenuZone.TOP.order(emptyList(), contextual, base) { null })
    }

    // A line needs something on both sides of it.
    @Test
    fun oneOfThemAloneHasNoDivider() {
        MenuZone.entries.forEach { zone ->
            assertEquals(notices + base, zone.order(notices, emptyList(), base) { "-" })
            assertEquals(contextual, zone.order(emptyList(), contextual, emptyList()) { "-" })
        }
    }
}
