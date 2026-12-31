package com.jwlei.nebula.ui.theme

import com.jwlei.nebula.data.DockPrefs
import com.jwlei.nebula.data.LauncherPrefs
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class WornThemeTest {

    private val file = File.createTempFile("worn", ".json").apply { delete() }.also { it.deleteOnExit() }
    private val themes = SavedThemes(file)
    private val worn = WornTheme(themes, ThemeNames("My theme"))

    private val solid = LauncherPrefs()
    private val clear = LauncherPrefs(dock = DockPrefs(dockBgOpacity = 0.25f))

    @Test
    fun theThemeWithTheLookInUseIsNamed() {
        assertNull(worn.name(solid))

        themes.save(ThemeFiles.of(solid, "Day"))
        themes.save(ThemeFiles.of(clear, "Evening"))

        assertEquals("Day", worn.name(solid))
        assertEquals("Evening", worn.name(clear))
        assertNull(worn.name(LauncherPrefs(dock = DockPrefs(dockBgOpacity = 0.75f))))
    }

    // The settings stay as they are through both: only the file tells.
    @Test
    fun aThemeRenamedOrDeletedIsSeenAtOnce() {
        themes.save(ThemeFiles.of(clear, "Evening"))
        assertEquals("Evening", worn.name(clear))

        themes.rename("Evening", "Late evening")
        assertEquals("Late evening", worn.name(clear))

        themes.delete("Late evening")
        assertNull(worn.name(clear))
    }

    @Test
    fun everyChangeToTheFileIsTold() {
        var told = 0
        val watched = SavedThemes(file) { told++ }
        watched.save(ThemeFiles.of(solid, "Day"))
        watched.rename("Day", "Night")
        watched.delete("Night")
        assertEquals(3, told)
    }

    @Test
    fun aThemeSavedUnderTheNameOfferedIsNamedInTheAppsLanguage() {
        themes.save(ThemeFiles.of(clear, "My theme"))
        assertEquals("Моя тема", WornTheme(themes, ThemeNames("Моя тема")).name(clear))
        assertEquals("My theme", worn.name(clear))
    }
}
