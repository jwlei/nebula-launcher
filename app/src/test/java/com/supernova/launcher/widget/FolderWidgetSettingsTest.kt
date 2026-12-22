package com.supernova.launcher.widget

import com.supernova.launcher.widget.FolderWidgetSettings.HeaderAt
import com.supernova.launcher.widget.FolderWidgetSettings.Kind
import com.supernova.launcher.widget.FolderWidgetSettings.Side
import com.supernova.launcher.widget.FolderWidgetSettings.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A Folder widget's settings as they are stored by widget id.
class FolderWidgetSettingsTest {

    private val store = FolderWidgetSettings.store

    @Test
    fun aNewWidgetIsAutoWithItsHeaderOnTop() {
        val new = store.decode(null)
        assertNull(new.source)
        assertEquals(FolderWidgetSettings.AUTO, new.columns)
        assertEquals(FolderWidgetSettings.AUTO, new.rows)
        assertTrue(new.header)
        assertEquals(HeaderAt.TOP_START, new.headerAt)
    }

    @Test
    fun settingsComeBackAsSaved() {
        val own = FolderWidgetSettings(
            Source(Kind.OWN, name = "Work", apps = listOf("0/com.a/com.a.Main", "10/com.b/com.b.Main")),
            columns = 4, rows = 2, header = false, headerAt = HeaderAt.BOTTOM_CENTER
        )
        assertEquals(own, store.decode(store.encode(own)))
    }

    @Test
    fun whatCannotBeReadIsTheDefaultAndNumbersAreBroughtBack() {
        assertEquals(FolderWidgetSettings(), store.decode("""{"headerAt":"SIDEWAYS"}"""))
        assertEquals(FolderWidgetSettings.MAX, store.decode("""{"columns":99}""").columns)
        assertEquals(FolderWidgetSettings.AUTO, store.decode("""{"rows":-2}""").rows)
    }

    // Top and bottom, each at the start, in the middle and at the end.
    @Test
    fun theHeaderHasSixPlaces() {
        val places = HeaderAt.entries.map { it.top to it.side }
        assertEquals(6, places.distinct().size)
        assertEquals(true to Side.END, HeaderAt.TOP_END.let { it.top to it.side })
    }

    @Test
    fun resetKeepsTheFolder() {
        val folder = Source(Kind.HOME, id = "item")
        val set = FolderWidgetSettings(folder, columns = 3, header = false, headerAt = HeaderAt.TOP_END)
        assertEquals(FolderWidgetSettings(folder), set.reset())
    }
}
