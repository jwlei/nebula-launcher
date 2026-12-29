package com.jwlei.nebula.widget

import com.jwlei.nebula.widget.FolderWidgetSettings.HeaderAt
import com.jwlei.nebula.widget.FolderWidgetSettings.Kind
import com.jwlei.nebula.widget.FolderWidgetSettings.Source
import com.jwlei.nebula.data.FolderLook
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.FolderHint
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.FolderWidgetContent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
        assertTrue(new.scrollHint)
    }

    // As the folder has them until the widget is given its own.
    @Test
    fun itsLabelsAreTheFoldersUntilSetHere() {
        val new = store.decode(null)
        assertEquals(listOf(true, false), listOf(true, false).map(new::showsLabels))
        assertFalse(new.copy(labels = false).showsLabels(folder = true))
        assertTrue(new.copy(labels = true).showsLabels(folder = false))
    }

    // The widget's own over its folder's, over the Folders page's.
    @Test
    fun whatIsNotSetOnTheWidgetIsItsFolders() {
        val launcher = LauncherPrefs()
        val folder = FolderLook(paddingH = 10, paddingV = 20, labels = false)
        val own = FolderWidgetSettings(look = FolderLook(paddingH = 3, showCount = true))
        val content = FolderWidgetContent(FolderWidgetContent.State.SHOWN, look = folder)
        val drawn = content.prefs(launcher, own).folders
        assertEquals(3, drawn.folderPaddingH)
        assertEquals(20, drawn.folderPaddingV)
        assertTrue(drawn.folderShowCount)
        assertFalse(drawn.folderLabels)
        assertEquals(FolderLooks.prefs(launcher, folder), content.prefs(launcher, FolderWidgetSettings()))
    }

    // As it always moved: the arrow and soft edge, up and down, and sideways
    // by pages in a stack that keeps the swipes up and down.
    @Test
    fun untilSetItScrollsAndHintsAsItAlwaysDid() {
        val new = store.decode(null)
        assertEquals(FolderHint.SOFT_ARROW, new.hint)
        assertNull(new.copy(scrollHint = false).hint)
        assertEquals(FolderScroll.VERTICAL, new.moves(stackUpDown = false))
        assertEquals(FolderScroll.HORIZONTAL, new.moves(stackUpDown = true))
    }

    @Test
    fun aStackThatTurnsUpAndDownLeavesItOnlySideways() {
        val moves = FolderScroll.entries.associateWith { FolderWidgetSettings(scroll = it) }
        moves.forEach { (picked, set) ->
            assertEquals(picked, set.moves(stackUpDown = false))
            assertEquals(picked.with(vertical = false), set.moves(stackUpDown = true))
        }
    }

    @Test
    fun settingsComeBackAsSaved() {
        val own = FolderWidgetSettings(
            Source(Kind.OWN, name = "Work", apps = listOf("0/com.a/com.a.Main", "10/com.b/com.b.Main")),
            columns = 4, rows = 2, header = false, headerAt = HeaderAt.BOTTOM_CENTER,
            labels = false, scrollHint = false, hintLook = FolderHint.DOTS, scroll = FolderScroll.VERTICAL_PAGES,
            look = FolderLook(iconScale = 1.2f, paddingH = 4, showCount = true)
        )
        assertEquals(own, store.decode(store.encode(own)))
    }

    @Test
    fun whatCannotBeReadIsTheDefaultAndNumbersAreBroughtBack() {
        assertEquals(FolderWidgetSettings(), store.decode("""{"headerAt":"SIDEWAYS"}"""))
        assertEquals(FolderWidgetSettings.MAX, store.decode("""{"columns":99}""").columns)
        assertEquals(FolderWidgetSettings.AUTO, store.decode("""{"rows":-2}""").rows)
    }

    // b is private: it isn't among those shown, and is back between the same
    // two places once it is shown again.
    @Test
    fun aNewOrderKeepsThePlaceOfAnAppThatDoesNotShow() {
        val own = Source(Kind.OWN, apps = listOf("a", "b", "c", "d"))
        assertEquals(listOf("d", "b", "a", "c"), own.arranged(listOf("d", "a", "c")).apps)
        assertEquals(own, own.arranged(listOf("a", "c", "d")))
    }

    @Test
    fun aFolderIsTheSameOneWithItsAppsMovedAbout() {
        val own = Source(Kind.OWN, apps = listOf("a", "b"))
        assertTrue(own.isFolderOf(own.arranged(listOf("b", "a"))))
        assertFalse(own.isFolderOf(null))
        assertFalse(Source(Kind.HOME, id = "1").isFolderOf(Source(Kind.HOME, id = "2")))
    }

    // What is shown may be behind what is kept.
    @Test
    fun aNewOrderNeitherAddsNorLosesAnApp() {
        val own = Source(Kind.OWN, apps = listOf("a", "b", "c"))
        assertEquals(listOf("c", "a", "b"), own.arranged(listOf("c", "gone", "a", "b")).apps)
        assertEquals(listOf("b", "a", "c"), own.arranged(listOf("b", "a")).apps)
    }

    @Test
    fun resetKeepsTheFolder() {
        val folder = Source(Kind.HOME, id = "item")
        val set = FolderWidgetSettings(folder, columns = 3, header = false, headerAt = HeaderAt.TOP_END)
        assertEquals(FolderWidgetSettings(folder), set.reset())
    }
}
