package com.supernova.launcher.search

import kotlin.test.Test
import kotlin.test.assertEquals

class PhoneSettingsTest {

    private val pages = listOf(
        "Display" to "brightness, screen",
        "Battery saver" to "power saving",
        "Cast" to "screen mirroring, tv",
        "Screen lock" to "pin"
    )

    private fun match(query: String) = PhoneSettings.match(query, pages) { it }.map { it.first }

    @Test
    fun foundByNameThenByOtherWords() {
        assertEquals(listOf("Screen lock", "Display", "Cast"), match("screen"))
        assertEquals(listOf("Display"), match("Bright"))
        assertEquals(listOf("Battery saver"), match("saver"))
        assertEquals(listOf("Cast"), match("mirroring"))
    }

    @Test
    fun notByTwoLettersTyposOrTheMiddleOfAWord() {
        listOf("di", "dixplay", "play", "atter").forEach { assertEquals(emptyList(), match(it), it) }
    }
}
