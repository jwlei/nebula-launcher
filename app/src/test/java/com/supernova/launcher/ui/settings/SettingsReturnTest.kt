package com.supernova.launcher.ui.settings

import com.supernova.launcher.ui.settings.SettingsReturn.Companion.WITHIN_MS
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SettingsReturnTest {

    private val leftAt = 1_000_000L

    @Test
    fun `opened again within five minutes it is still on the page left`() {
        assertTrue(SettingsReturn.restores(leftAt, leftAt))
        assertTrue(SettingsReturn.restores(leftAt, leftAt + WITHIN_MS - 1))
    }

    @Test
    fun `opened five minutes or more after leaving it starts on the first page`() {
        assertFalse(SettingsReturn.restores(leftAt, leftAt + WITHIN_MS))
        assertFalse(SettingsReturn.restores(leftAt, leftAt + WITHIN_MS * 100))
    }

    @Test
    fun `never left before it starts on the first page`() {
        assertFalse(SettingsReturn.restores(null, leftAt))
    }

    @Test
    fun `a clock that went backwards starts on the first page`() {
        assertFalse(SettingsReturn.restores(leftAt, leftAt - 1))
    }

    @Test
    fun `five minutes is the window`() {
        assertTrue(WITHIN_MS == 5 * 60 * 1000L)
    }
}
