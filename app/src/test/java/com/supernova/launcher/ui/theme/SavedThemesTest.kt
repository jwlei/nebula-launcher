package com.supernova.launcher.ui.theme

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SavedThemesTest {

    private val file = File.createTempFile("themes", ".json").apply { delete() }.also { it.deleteOnExit() }
    private val themes = SavedThemes(file)

    private fun theme(name: String, alpha: Float = 1f) =
        ThemeFile(nebulaTheme = ThemeFiles.FORMAT, name = name, homeBarAlpha = alpha)

    @Test
    fun themesAreKeptByName() {
        assertEquals(emptyList(), themes.all())
        themes.save(theme("dusk"))
        themes.save(theme("Dawn"))
        assertEquals(listOf("Dawn", "dusk"), themes.all().map { it.name })

        // Saved again under its name, it takes the place of the one before.
        themes.save(theme("dusk", alpha = 0.5f))
        assertEquals(listOf(1f, 0.5f), themes.all().map { it.homeBarAlpha })

        themes.delete("Dawn")
        assertEquals(listOf("dusk"), SavedThemes(file).all().map { it.name })
    }

    @Test
    fun aRenameNeedsAFreeName() {
        themes.save(theme("Dusk"))
        themes.save(theme("Dawn"))

        assertFalse(themes.rename("Dusk", "Dawn"))
        assertFalse(themes.rename("Dusk", "   "))
        assertTrue(themes.rename("Dusk", " Night "))
        assertEquals(listOf("Dawn", "Night"), themes.all().map { it.name })
    }

    // One from a file or a backup never replaces the user's own.
    @Test
    fun aThemeFromOutsideGetsANameOfItsOwn() {
        themes.save(theme("Dusk"))

        assertEquals("Dusk", themes.add(theme("Dusk")).name)
        assertEquals(1, themes.all().size)
        assertEquals("Dusk 2", themes.add(theme("Dusk", alpha = 0.5f)).name)
        assertEquals("Dusk 3", themes.add(theme("Dusk", alpha = 0.2f)).name)
        assertEquals("Theme", themes.add(theme("", alpha = 0.1f)).name)
        assertEquals(4, themes.all().size)
    }

    // A theme a newer build saved (a surface this one doesn't know) is left
    // out of the list but kept in the file, through every change.
    @Test
    fun aThemeThisBuildCantReadIsKeptNotLost() {
        val newer = """{"nebulaTheme":1,"name":"Future","style":{"surfaces":{"HOLOGRAM":{}}}}"""
        val ours = ThemeFiles.encode(theme("Dusk"))
        file.writeText("[$ours,$newer]")

        assertEquals(listOf("Dusk"), themes.all().map { it.name })
        themes.save(theme("Dawn"))
        themes.delete("Dusk")
        assertEquals(listOf("Dawn"), themes.all().map { it.name })
        assertTrue("HOLOGRAM" in file.readText())
    }

    // A file cut short is copied aside before the next save writes over it.
    @Test
    fun aBrokenFileIsKeptAsideBeforeItIsWrittenOver() {
        file.writeText("""[{"nebulaTheme":1,"name":"Du""")
        assertEquals(emptyList(), themes.all())
        themes.save(theme("Dawn"))

        val aside = file.parentFile.listFiles { f -> f.name.startsWith("themes.unreadable-") }.orEmpty()
        aside.forEach(File::deleteOnExit)
        assertTrue(aside.any { it.readText().endsWith("\"Du") })
        assertEquals(listOf("Dawn"), themes.all().map { it.name })
    }

    @Test
    fun aLongNameKeepsRoomForItsNumber() {
        val long = "n".repeat(ThemeFiles.NAME_MAX)
        val second = SavedThemes.freeName(long, listOf(long))
        assertTrue(second.endsWith(" 2") && second.length <= ThemeFiles.NAME_MAX)
    }
}
