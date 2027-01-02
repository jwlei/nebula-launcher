package com.jwlei.nebula.data

import com.jwlei.nebula.data.DrawerPlaces.InAll
import com.jwlei.nebula.data.DrawerPlaces.Left
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class DrawerPlacesTest {

    private val app = "0/com.a/com.a.Main"

    private fun folder(name: String, vararg members: String, hideInAll: Boolean? = null, keep: Boolean? = null) =
        DrawerGroup(
            name, members.toSet(), type = DrawerGroupType.FOLDER, hideInAll = hideInAll, keepInMain = keep
        )

    private fun tab(name: String, vararg members: String, keep: Boolean = true) =
        DrawerGroup(name, members.toSet(), type = DrawerGroupType.TAB, keepInMain = keep)

    private fun key(folder: DrawerGroup) = TabFolders.keyOf(folder.id)

    private fun places(
        vararg groups: DrawerGroup,
        tabBar: Boolean = true,
        allHidden: Boolean = false,
        allHidesFolders: Boolean = false,
        allHidesFolderApps: Boolean = false
    ) = DrawerPlaces(
        groups.toList(), DrawerPlaces.Rules(tabBar, allHidden, allHidesFolders, allHidesFolderApps)
    )

    @Test
    fun `an app in nothing is in All only, and in a tab or folder in All too`() {
        assertEquals(InAll.Only, places(tab("Media"), folder("Music")).inAll(app))
        assertEquals(InAll.Too, places(tab("Media", app), folder("Music")).inAll(app))
        assertEquals(InAll.Too, places(tab("Media"), folder("Music", app)).inAll(app))
    }

    @Test
    fun `the tab or folder that hides its apps from All is named`() {
        val hiding = folder("Music", app, hideInAll = true)
        assertEquals(InAll.LeftOut("Music"), places(tab("Media"), hiding).inAll(app))
        assertEquals(InAll.LeftOut("Work"), places(tab("Work", app, keep = false)).inAll(app))
        val onWork = folder("Music", app)
        assertEquals(InAll.LeftOut("Music"), places(tab("Work", key(onWork), keep = false), onWork).inAll(app))
    }

    @Test
    fun `All's own switch leaves out what is in folders`() {
        val music = folder("Music", app)
        assertEquals(InAll.LeftOut("Music"), places(tab("Media"), music, allHidesFolderApps = true).inAll(app))
        val onTabAlone = places(tab("Media", app), folder("Music"), allHidesFolderApps = true)
        assertEquals(InAll.Too, onTabAlone.inAll(app))
    }

    @Test
    fun `with no tabs a folder has its apps to itself`() {
        assertEquals(InAll.LeftOut("Music"), places(folder("Music", app)).inAll(app))
        assertEquals(InAll.Too, places(folder("Music", app, keep = true)).inAll(app))
    }

    @Test
    fun `a tab nobody can open holds nothing and hides nothing`() {
        assertEquals(InAll.Only, places(tab("Work", app, keep = false), tabBar = false).inAll(app))
    }

    @Test
    fun `with All hidden an app is on a tab or nowhere`() {
        val music = folder("Music", app)
        assertNull(places(tab("Media", app), allHidden = true).inAll(app))
        assertNull(places(tab("Media", key(music)), music, allHidden = true).inAll(app))
        assertEquals(InAll.Nowhere, places(tab("Media"), music, allHidden = true).inAll(app))
        assertEquals(InAll.Nowhere, places(tab("Media"), allHidden = true).inAll(app))
    }

    @Test
    fun `a folder on no tab, with All's folders hidden, leaves its apps in All`() {
        val music = folder("Music", app, hideInAll = true)
        assertEquals(InAll.Too, places(tab("Media"), music, allHidesFolders = true).inAll(app))
        assertEquals(InAll.Nowhere, places(tab("Media"), music, allHidesFolders = true).inAll(key(music)))
    }

    @Test
    fun `ticks not saved yet are answered as if they were`() {
        val media = tab("Media", app)
        val music = folder("Music", hideInAll = true)
        val now = places(media, music)
        assertEquals(InAll.Too, now.inAll(app))
        assertEquals(InAll.LeftOut("Music"), now.with(app, setOf(music.id)).inAll(app))
        assertEquals(InAll.Only, now.with(app, emptySet()).inAll(app))
    }

    @Test
    fun `a deleted folder leaves its apps in All, or where else they are`() {
        val music = folder("Music", app, hideInAll = true)
        assertEquals(Left(listOf("All"), false), places(tab("Media"), music).afterDeleting(music, "All"))
        assertEquals(Left(listOf("All"), false), places(music).afterDeleting(music, "All"))
        val onWork = places(tab("Work", app, keep = false), music)
        assertEquals(Left(listOf("Work"), false), onWork.afterDeleting(music, "All"))
    }

    @Test
    fun `with All hidden a deleted folder's apps on no tab are in no list`() {
        val other = "0/com.b/com.b.Main"
        val music = folder("Music", app, other)
        val media = tab("Media", app, key(music))
        val left = places(media, music, allHidden = true).afterDeleting(music, "All")
        assertEquals(Left(listOf("Media"), true), left)
    }

    @Test
    fun `a folder shows in All and on the tabs it is on`() {
        val music = folder("Music")
        assertEquals(listOf("All", "Media"), places(tab("Media", key(music)), music).of(music, "All"))
        assertEquals(listOf("Work"), places(tab("Work", key(music), keep = false), music).of(music, "All"))
        assertEquals(listOf("All"), places(tab("Media", key(music)), music, tabBar = false).of(music, "All"))
    }

    @Test
    fun `a folder in a folder is told by its path`() {
        val retro = folder("Retro")
        val games = folder("Games", key(retro))
        assertEquals(listOf("Games"), places(tab("Media"), games, retro).of(retro, "All"))
        val deep = places(tab("Play", key(games)), games, retro)
        assertEquals(listOf("Play › Games"), deep.of(retro, "All"))
        assertEquals(InAll.LeftOut("Games"), deep.inAll(key(retro)))
    }

    @Test
    fun `a folder on no tab shows nowhere while All shows none`() {
        val music = folder("Music")
        assertEquals(emptyList<String>(), places(tab("Media"), music, allHidesFolders = true).of(music, "All"))
        assertEquals(emptyList<String>(), places(tab("Media"), music, allHidden = true).of(music, "All"))
    }

    @Test
    fun `folders in each other are still answered`() {
        val one = folder("One", TabFolders.keyOf("Two"))
        val two = folder("Two", TabFolders.keyOf("One"))
        assertEquals(listOf("Two"), places(tab("Media"), one, two).of(one, "All"))
    }
}
