package com.supernova.launcher.ui.theme

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotEquals
import kotlin.test.assertTrue

class SystemColorsTest {

    @Test
    fun keyFollowsEveryColorAndItsPlace() {
        val colors = listOf(0xFFB3C6F9.toInt(), 0xFF2A3042.toInt(), 0xFFB8C6EE.toInt())
        val key = SystemColors.keyOf(colors)
        assertEquals(key, SystemColors.keyOf(colors.toList()))
        assertEquals(16, key.length)
        for (i in colors.indices) {
            val moved = colors.toMutableList().also { it[i] = it[i] xor 1 }
            assertNotEquals(key, SystemColors.keyOf(moved))
        }
        assertNotEquals(key, SystemColors.keyOf(colors.reversed()))
    }

    @Test
    fun sameColorsOutdateNothing() {
        assertFalse(THEMED.outdates(THEMED.copy(), iconPack = true))
        assertFalse(THEMED.outdates(null, iconPack = true))
    }

    @Test
    fun themedColorsOutdateThemedIconsOnly() {
        for (look in listOf(LOOK.copy(plate = 9), LOOK.copy(glyph = 9))) {
            assertTrue(THEMED.outdates(look.copy(themed = true), iconPack = false))
            assertFalse(LOOK.outdates(look, iconPack = true))
        }
    }

    // Settings and the home screen each hear of the switch, and share the icon
    // cache: the one that hears second finds it emptied already, with its own
    // icons still as they were.
    @Test
    fun themedIconsTurnedOnOrOffOutdatesEveryIcon() {
        assertTrue(THEMED.outdates(LOOK, iconPack = false))
        assertTrue(LOOK.outdates(THEMED, iconPack = false))
    }

    @Test
    fun iconsMadeForAppsWithoutOneOutdateThemedIconsOnly() {
        assertTrue(THEMED.outdates(THEMED.copy(autogen = true), iconPack = false))
        assertFalse(LOOK.outdates(LOOK.copy(autogen = true), iconPack = false))
    }

    // Themed icons drawn with their plate and without it are different
    // icons in the same colours: turning the plate off or on redraws them.
    @Test
    fun plateOnOrOffOutdatesThemedIconsOnly() {
        assertTrue(THEMED.outdates(THEMED.copy(bare = true), iconPack = false))
        assertFalse(LOOK.outdates(LOOK.copy(bare = true), iconPack = true))
    }

    // A Custom palette's plate and glyph stay as they are when Android's
    // palette changes: only a pack's icons may be out of date.
    @Test
    fun systemColorsOutdatePackIconsOnly() {
        assertTrue(LOOK.outdates(LOOK.copy(systemColors = "old"), iconPack = true))
        assertFalse(THEMED.outdates(THEMED.copy(systemColors = "old"), iconPack = false))
    }

    private companion object {
        val LOOK = IconLook(plate = 1, glyph = 2, systemColors = "new")
        val THEMED = LOOK.copy(themed = true)
    }
}
