package com.supernova.launcher.data

import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Test

class AppIndexTest {

    private val english = Locale.ENGLISH
    private val norwegian = Locale.forLanguageTag("nb-NO")

    private fun keys(labels: List<String>, locale: Locale) = AppIndex.group(labels, locale) { it }.map { it.first }

    @Test
    fun `digits come first, each its own, then letters, then other`() {
        val labels = listOf("Maps", "1Password", "3DMark", "#Hashtag", "Alarm", "Bank", "Mail", "😀 Smile")
        assertEquals(listOf("1", "3", "A", "B", "M", "#"), keys(labels, english))
    }

    @Test
    fun `numbers together share # with the symbols, first, in the order they came`() {
        val labels = listOf("#Hashtag", "1Password", "3DMark", "Alarm", "Maps")
        assertEquals(
            listOf("#" to listOf("#Hashtag", "1Password", "3DMark"), "A" to listOf("Alarm"), "M" to listOf("Maps")),
            AppIndex.group(labels, english, numbersTogether = true) { it }
        )
    }

    @Test
    fun `an entry keeps its apps in the order they came`() {
        val groups = AppIndex.group(listOf("Mail", "Maps", "Media"), english) { it }
        assertEquals(listOf("M" to listOf("Mail", "Maps", "Media")), groups)
    }

    @Test
    fun `lower case and leading spaces don't make a new entry`() {
        assertEquals("M", AppIndex.keyOf("  morphe", english))
    }

    @Test
    fun `an accented letter joins its plain letter in English`() {
        assertEquals("E", AppIndex.keyOf("Éclair", english))
    }

    @Test
    fun `Norwegian keeps Æ, Ø and Å as letters of their own, after Z`() {
        val labels = listOf("Åpen", "Zoom", "Østlandet", "Ærfugl", "Alarm")
        assertEquals(listOf("A", "Z", "Æ", "Ø", "Å"), keys(labels, norwegian))
    }

    // Nebula: as the letter column files them, not one entry per character.
    @Test
    fun `names the letter column files together share its entry`() {
        val column = mapOf("\u5fae\u4fe1" to "W", "\u738b\u8005" to "W", "Maps" to "M")
        val groups = AppIndex.group(
            listOf("\u5fae\u4fe1", "Maps", "\u738b\u8005"), english, letterOf = column::getValue
        ) { it }
        assertEquals(listOf("M" to listOf("Maps"), "W" to listOf("\u5fae\u4fe1", "\u738b\u8005")), groups)
    }

    @Test
    fun `a column letter that only repeats the first keeps the index's own`() {
        assertEquals("E", AppIndex.keyOf("\u00c9clair", english) { it.take(1) })
    }

    @Test
    fun `a blank name goes under other`() {
        assertEquals(AppIndex.OTHER, AppIndex.keyOf(" ", english))
    }
}
