package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

class AllListTest {

    private val stores = folder("Stores", "play", "droidify")
    private val games = folder("Games", "chess")

    private fun folder(name: String, vararg members: String, keep: Boolean = false) =
        DrawerGroup(name, members.toSet(), type = DrawerGroupType.FOLDER, keepInMain = keep)

    private fun tab(name: String, vararg members: String, keep: Boolean = true) =
        DrawerGroup(name, members.toSet(), type = DrawerGroupType.TAB, keepInMain = keep)

    private fun left(tabs: Boolean, vararg groups: DrawerGroup, byAll: Boolean = false) =
        AllList.leftToFolders(groups.toList(), tabs) { AllList.hides(it, tabs, byAll) }

    @Test
    fun `beside tabs All has every app, in a folder on a tab or on All itself`() {
        val main = tab("Main", "mail", TabFolders.keyOf(stores.id))
        assertEquals(emptySet<String>(), left(tabs = true, main, stores, games))
    }

    @Test
    fun `beside tabs a folder set to hide its apps from All takes those inside it too`() {
        val outer = folder("Outer", "hidden", TabFolders.keyOf(games.id)).copy(hideInAll = true)
        val main = tab("Main", "mail", TabFolders.keyOf(outer.id))
        val off = left(tabs = true, main, outer, games, stores)
        assertEquals(setOf("hidden", "chess", TabFolders.keyOf(games.id)), off)
    }

    @Test
    fun `All's switch leaves out the apps in folders, but for a folder set otherwise`() {
        val main = tab("Main", "mail", TabFolders.keyOf(stores.id))
        assertEquals(setOf("play", "droidify", "chess"), left(tabs = true, main, stores, games, byAll = true))
        val shown = games.copy(hideInAll = false)
        assertEquals(setOf("play", "droidify"), left(tabs = true, main, stores, shown, byAll = true))
        // It is about folders: a tab's own apps stay, and with no tabs it says nothing.
        assertEquals(setOf("chess"), left(tabs = false, stores.copy(keepInMain = true), games, byAll = true))
    }

    @Test
    fun `with no tabs a folder has its apps to itself`() {
        assertEquals(setOf("play", "droidify", "chess"), left(tabs = false, stores, games))
    }

    @Test
    fun `with no tabs a folder set to keep them leaves its apps in the list`() {
        assertEquals(setOf("chess"), left(tabs = false, stores.copy(keepInMain = true), games))
    }

    @Test
    fun `a tab that keeps its apps to itself keeps those in its folders too`() {
        val inner = folder("Inner", "secret")
        val outer = folder("Outer", "hidden", TabFolders.keyOf(inner.id))
        val alone = tab("Alone", "mail", TabFolders.keyOf(outer.id), keep = false)
        val off = left(tabs = true, alone, outer, inner, stores)
        assertEquals(setOf("hidden", "secret", TabFolders.keyOf(inner.id)), off)
    }

    @Test
    fun `a folder is on a tab through the folders around it`() {
        val inner = folder("Inner", "chess")
        val outer = folder("Outer", TabFolders.keyOf(inner.id))
        val main = tab("Main", TabFolders.keyOf(outer.id))
        assertEquals(true, FolderPlaces.onTab(inner, listOf(main, outer, inner)))
        assertEquals(false, FolderPlaces.onTab(inner, listOf(tab("Main", "mail"), outer, inner)))
    }

    @Test
    fun `folders holding each other are on no tab`() {
        val one = folder("One", TabFolders.keyOf(games.id))
        val two = games.copy(members = setOf(TabFolders.keyOf(one.id)))
        assertEquals(false, FolderPlaces.onTab(one, listOf(one, two)))
    }
}
