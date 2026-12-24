package com.supernova.launcher.modes

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.ui.ChangedApps
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ListRowShowsTest {

    private val mail = LaunchableApp("com.mail", "com.mail.Main", "Mail")
    private val maps = LaunchableApp("com.maps", "com.maps.Main", "Maps")
    private val folder = ListRow.Folder(0, "Both", listOf(maps, mail), open = false)

    private fun mailChanged(icons: Boolean, onFolders: Boolean = true) =
        ChangedApps(icons, onFolders) { packageName, _, _ -> packageName == "com.mail" }

    @Test
    fun `a badge is drawn on the app's rows and on the folders that hold it`() {
        val badge = mailChanged(icons = false)
        assertTrue(ListRow.App(mail).shows(badge))
        assertTrue(ListRow.Member(mail).shows(badge))
        assertFalse(ListRow.App(maps).shows(badge))
        assertFalse(ListRow.Letter("M").shows(badge))
        assertTrue(folder.shows(badge))
    }

    @Test
    fun `with folder badges off a badge draws no folder`() {
        assertFalse(folder.shows(mailChanged(icons = false, onFolders = false)))
    }

    @Test
    fun `an icon is in the folders that hold it too`() {
        assertTrue(folder.shows(mailChanged(icons = true)))
    }

    @Test
    fun `the favorites are one row, drawn again for any of them`() {
        val badge = mailChanged(icons = false)
        assertTrue(ListRow.Favorites(listOf(ListRow.Fav(maps), ListRow.Fav(mail))).shows(badge))
        assertTrue(ListRow.Favorites(listOf(ListRow.Fav(maps), folder)).shows(badge))
        assertFalse(ListRow.Favorites(listOf(ListRow.Fav(maps))).shows(badge))
    }
}
