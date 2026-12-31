package com.jwlei.nebula.widget

import com.jwlei.nebula.widget.own.PhotoStore
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

// The parts of putting Nebula's own widgets back (RenamedWidgets) that need no
// phone: the ids it notes down and the pictures it copies. The layout and the
// settings are in LostWidgetsTest.
class RenamedWidgetsTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun frame(id: String, vararg pictures: String) = File(folder.root, id).apply {
        mkdirs()
        pictures.forEach { File(this, it).writeText("$id $it") }
    }

    private fun held(id: String): Map<String, String> =
        File(folder.root, id).listFiles().orEmpty().associate { it.name to it.readText() }

    @Test
    fun theNotedIdsReadBack() {
        val ids = mapOf(12 to 40, 13 to 41)
        assertEquals(ids, WidgetIdPairs.decode(WidgetIdPairs.encode(ids)))
        assertEquals(emptyMap<Int, Int>(), WidgetIdPairs.decode(WidgetIdPairs.encode(emptyMap())))
        assertEquals(emptyMap<Int, Int>(), WidgetIdPairs.decode(null))
        assertEquals(mapOf(1 to 2), WidgetIdPairs.decode("1:2,x:3,4"))
    }

    @Test
    fun aFramesPicturesAreCopiedAndTheOldStay() {
        val old = frame("7", "00.jpg", "01.jpg")
        repeat(2) { PhotoStore.copy(old, File(folder.root, "40")) }
        assertEquals(held("7"), held("40"))
        assertEquals(2, held("7").size)
    }

    // A copy cut short has only part of them, under a name nothing reads.
    @Test
    fun aCopyCutShortIsMadeAgain() {
        val old = frame("7", "00.jpg", "01.jpg")
        frame("40.new", "00.jpg", "09.jpg")
        PhotoStore.copy(old, File(folder.root, "40"))
        assertEquals(held("7"), held("40"))
        assertFalse(File(folder.root, "40.new").exists())
    }

    @Test
    fun noPicturesLeaveTheNewFrameAlone() {
        frame("40", "00.jpg")
        PhotoStore.copy(File(folder.root, "7"), File(folder.root, "40"))
        assertEquals(1, held("40").size)
    }
}
