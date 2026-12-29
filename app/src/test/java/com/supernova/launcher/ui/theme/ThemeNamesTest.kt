package com.supernova.launcher.ui.theme

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

class ThemeNamesTest {

    private val german = ThemeNames("Mein Design")

    private fun theme(name: String) = ThemeFile(nebulaTheme = ThemeFiles.FORMAT, name = name)

    private fun shown(vararg themes: ThemeFile): List<String> = german.of(themes.toList()).map { it.name }

    @Test
    fun theNameOfferedFollowsTheLanguage() {
        assertEquals(listOf("Mein Design"), shown(theme("My theme")))
        assertEquals(listOf("Mein Design"), shown(theme("Моя тема")))
        assertEquals(listOf("Mein Design 2"), shown(theme("My theme 2")))
        assertEquals(listOf("My theme"), ThemeNames("My theme").of(listOf(theme("Mein Design"))).map { it.name })
    }

    @Test
    fun aNameTheUserTypedStays() {
        assertEquals(listOf("Dusk"), shown(theme("Dusk")))
        assertEquals(listOf("My theme for work"), shown(theme("My theme for work")))
        assertEquals(listOf("my theme"), shown(theme("my theme")))
    }

    @Test
    fun noTwoThemesReadTheSame() {
        assertEquals(listOf("Mein Design", "My theme"), shown(theme("My theme"), theme("Mein Design")))
        assertEquals(listOf("Mein Design", "Mi tema"), shown(theme("My theme"), theme("Mi tema")))
    }

    // A theme doesn't say who named it: typed as the app offers it, the name
    // is taken for the app's.
    @Test
    fun aNameTypedAsTheAppOffersItFollowsTheLanguageToo() {
        val file = File.createTempFile("names", ".json").apply { delete() }.also { it.deleteOnExit() }
        val themes = SavedThemes(file)
        themes.save(theme("Dusk"))
        themes.rename("Dusk", "My theme")
        assertEquals("Mein Design", german.of(themes.all()).single().name)
        assertEquals("My theme", themes.all().single().name)
    }

    // Only what is shown is translated, so the saved theme is found by both.
    @Test
    fun aLookSavedUnderAShownNameTakesThatThemesPlace() {
        val named = german.of(listOf(theme("My theme"), theme("Dusk")))
        assertEquals(setOf("Dusk", "Mein Design", "My theme"), ThemeNames.taken(named).toSet())
        assertEquals("My theme", ThemeNames.kept(named, "Mein Design"))
        assertEquals("Dawn", ThemeNames.kept(named, "Dawn"))
    }

    // A language added, or its name for it changed: add it there, and keep
    // the old one, which themes on phones still have.
    @Test
    fun everyLanguagesNameIsKnown() {
        val res = listOf(File("src/main/res"), File("app/src/main/res")).first { it.isDirectory }
        val offered = Regex("<string name=\"theme_default_name\">(.*?)</string>")
        val inRes = res.walk().filter { it.name == "nebula_settings_strings.xml" }
            .mapNotNull { offered.find(it.readText())?.groupValues?.get(1) }.toList()
        assertTrue(inRes.size >= 17, "found $inRes")
        assertEquals(emptyList(), inRes - ThemeNames.OFFERED)
    }
}
