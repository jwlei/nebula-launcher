package com.supernova.launcher.ui

import java.io.File
import kotlin.test.Test
import kotlin.test.assertContentEquals
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class OwnFontTest {

    // C3: Custom is offered whether or not there is a file yet.
    @Test
    fun customIsAlwaysOffered() {
        assertEquals(LabelFont.entries, com.supernova.launcher.ui.settings.CustomFont.offered)
        assertTrue(LabelFont.OWN in com.supernova.launcher.ui.settings.CustomFont.offered)
    }

    // C3: removing the file puts every place that had Custom on the default.
    @Test
    fun removingTheFileResetsEveryCustom() {
        val labels = LabelConfig().with(LabelContext.DOCK, LabelOverride(font = LabelFont.OWN.name))
            .with(LabelContext.DRAWER, LabelOverride(font = LabelFont.SERIF.name))
        val prefs = com.supernova.launcher.data.LauncherPrefs(
            labelFont = LabelFont.OWN,
            labelConfig = labels.encode(),
            homeScreens = com.supernova.launcher.modes.HomeScreens(
                list = com.supernova.launcher.modes.HomeList(font = LabelFont.OWN.name)
            ).encode()
        )

        val reset = com.supernova.launcher.ui.settings.CustomFont.withoutOwn(prefs)

        assertEquals(LabelFont.DEFAULT, reset.labelFont)
        val config = LabelConfig.decode(reset.labelConfig)
        assertEquals(null, config.stored(LabelContext.DOCK).font)
        assertEquals(LabelFont.SERIF.name, config.stored(LabelContext.DRAWER).font)
        assertEquals("", com.supernova.launcher.modes.HomeScreens.decode(reset.homeScreens).list.font)
    }

    @Test
    fun withNoCustomNothingIsWritten() {
        val prefs = com.supernova.launcher.data.LauncherPrefs(labelFont = LabelFont.SERIF)
        assertEquals(emptyList(), com.supernova.launcher.ui.settings.CustomFont.resetWrites(prefs))
    }

    @Test
    fun copiedWholeUpToTheLimit() {
        val bytes = ByteArray(20_000) { it.toByte() }
        val file = File.createTempFile("font", null)
        try {
            assertTrue(OwnFont.copy(bytes.inputStream(), file, limit = 20_000))
            assertContentEquals(bytes, file.readBytes())
            assertFalse(OwnFont.copy(bytes.inputStream(), file, limit = 19_999))
        } finally {
            file.delete()
        }
    }
}
