package com.jwlei.nebula.ui

import com.jwlei.nebula.data.HomePrefs
import com.jwlei.nebula.data.LabelPrefs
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
        assertEquals(LabelFont.entries, com.jwlei.nebula.ui.settings.CustomFont.offered)
        assertTrue(LabelFont.OWN in com.jwlei.nebula.ui.settings.CustomFont.offered)
    }

    // C3: removing the file puts every place that had Custom on the default.
    @Test
    fun removingTheFileResetsEveryCustom() {
        val labels = LabelConfig().with(LabelContext.DOCK, LabelOverride(font = LabelFont.OWN.name))
            .with(LabelContext.DRAWER, LabelOverride(font = LabelFont.SERIF.name))
        val prefs = com.jwlei.nebula.data.LauncherPrefs(
            labels = LabelPrefs(
                labelFont = LabelFont.OWN,
                labelConfig = labels.encode()
            ),
            home = HomePrefs(
                homeScreens = com.jwlei.nebula.modes.HomeScreens(
                    list = com.jwlei.nebula.modes.HomeList(font = LabelFont.OWN.name)
                ).encode()
            )
        )

        val reset = com.jwlei.nebula.ui.settings.CustomFont.withoutOwn(prefs)

        assertEquals(LabelFont.DEFAULT, reset.labels.labelFont)
        val config = LabelConfig.decode(reset.labels.labelConfig)
        assertEquals(null, config.stored(LabelContext.DOCK).font)
        assertEquals(LabelFont.SERIF.name, config.stored(LabelContext.DRAWER).font)
        assertEquals("", com.jwlei.nebula.modes.HomeScreens.decode(reset.home.homeScreens).list.font)
    }

    @Test
    fun withNoCustomNothingIsWritten() {
        val prefs = com.jwlei.nebula.data.LauncherPrefs(labels = LabelPrefs(labelFont = LabelFont.SERIF))
        assertEquals(emptyList(), com.jwlei.nebula.ui.settings.CustomFont.resetWrites(prefs))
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
