package com.supernova.launcher.ui.theme

import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull

// Every preset is a file in the app, Nebula's own through PlainLook, and
// every file there is a preset's: one dropped in without an entry, or an
// entry whose file was renamed, shows here rather than on a phone.
class PresetFilesTest {

    private val folder = File("src/main/resources/presets")

    @Test
    fun everyPresetReadsItsFile() {
        assertNull(ColorPreset.DEFAULT.theme)
        assertEquals(ThemeFiles.FORMAT, PlainLook.theme.nebulaTheme)
        for (preset in ColorPreset.entries - ColorPreset.DEFAULT) assertNotNull(preset.theme, "$preset")
    }

    @Test
    fun everyFileIsAPresets() {
        val files = folder.list().orEmpty().filter { it.endsWith(".json") }.map { it.removeSuffix(".json") }.toSet()
        assertEquals(ColorPreset.entries.mapNotNull { it.file }.toSet() + PlainLook.FILE, files)
    }

    // One without corners of its own would keep the corners of whichever
    // preset was worn before it.
    @Test
    fun everyPresetBringsItsCorners() {
        assertNotNull(PlainLook.theme.corners)
        for (preset in ColorPreset.entries - ColorPreset.DEFAULT) assertNotNull(preset.theme?.corners, "$preset")
    }

    // Each is a look apart, or the Theme page couldn't tell which is worn.
    @Test
    fun noTwoPresetsAreOneLook() {
        val looks = ColorPreset.entries.map { ColorPresets.of(ColorPresets.onPlain(it)) }
        assertEquals(ColorPreset.entries, looks)
    }
}
