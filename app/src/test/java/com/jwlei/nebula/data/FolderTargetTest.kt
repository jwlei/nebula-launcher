package com.jwlei.nebula.data

import com.jwlei.nebula.gesture.ActionShortcut
import com.jwlei.nebula.gesture.Gesture
import com.jwlei.nebula.gesture.GestureAction
import com.jwlei.nebula.gesture.GestureBinding
import com.jwlei.nebula.gesture.GestureDefaults
import com.jwlei.nebula.modes.LauncherMode
import com.jwlei.nebula.modes.StyleGestures
import com.jwlei.nebula.ui.FolderMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// The folder Choose a folder to open was given: found again, and its new name
// followed.
class FolderTargetTest {

    private fun folder(id: String, name: String) =
        LauncherItem(id = id, itemType = ItemType.FOLDER, label = name)

    private fun binding(target: FolderTarget, label: String) =
        GestureBinding(GestureAction.OPEN_CHOSEN_FOLDER, target.encode(), label)

    private fun uri(target: FolderTarget) = ActionShortcut.encode(GestureAction.OPEN_CHOSEN_FOLDER, target.encode())

    @Test
    fun aTargetReadsBackWhateverTheIdHolds() {
        listOf(home, drawer, FolderTarget(true, "home: 50% ~work|a")).forEach { target ->
            assertEquals(target, FolderTarget.decode(target.encode()))
            val bound = binding(target, "Open it")
            assertEquals(bound, GestureDefaults.decodeBinding(GestureDefaults.encodeBinding(bound)))
        }
        listOf(null, "", "home:", "games", "3").forEach { assertNull(FolderTarget.decode(it)) }
    }

    @Test
    fun aFolderIsFoundWhereItIsAndAGoneOneIsNot() {
        val games = folder("a", "Games")
        val model = LauncherModel(items = listOf(folder("b", "Work"), games))
        val group = DrawerGroup("Games", emptySet(), type = DrawerGroupType.FOLDER, id = "a")
        assertEquals(games, home.homeFolder(model))
        assertNull(home.drawerFolder(listOf(group)))
        assertEquals(group, FolderTarget(true, "a").drawerFolder(listOf(group)))
        assertNull(FolderTarget(true, "a").homeFolder(model))
        assertNull(home.homeFolder(LauncherModel(items = listOf(folder("b", "Work")))))
    }

    @Test
    fun anotherHomeScreenOpensItsFolderOfThatName() {
        val waiting = mapOf(LauncherMode.LIST.name to HomeLayout(items = listOf(folder("a", "Games"))))
        val own = folder("c", "Games")
        assertEquals(own, home.homeFolder(LauncherModel(items = listOf(folder("b", "Work"), own), layouts = waiting)))
        assertNull(home.homeFolder(LauncherModel(items = listOf(folder("b", "Work")), layouts = waiting)))
    }

    @Test
    fun aRenamedFolderIsFollowedButNotANameGivenByHand() {
        val rename = FolderRename(home, "Open Games", "Open Play")
        fun icon(target: FolderTarget, label: String) =
            LauncherItem(id = label, itemType = ItemType.SHORTCUT, intentUri = uri(target), label = label)
        val swiped = LauncherItem(id = "s", itemType = ItemType.APP, label = "App")
        val before = listOf(
            icon(home, "Open Games"), icon(home, "Mine"), icon(FolderTarget(true, "a"), "Open Games"),
            swiped.withGesture(IconGesture.UP, uri(home), "Open Games")
        )
        val after = rename.on(LauncherModel(items = before)).items
        assertEquals(listOf("Open Play", "Mine", "Open Games"), after.take(3).map { it.label })
        assertEquals("Open Play", after.last().gestureLabel(IconGesture.UP))
        assertEquals(before.map { it.intentUri }, after.map { it.intentUri })
    }

    @Test
    fun soIsWhatTheGesturesOfEveryStyleAreCalled() {
        val stored = setOf(GestureDefaults.encode(Gesture.PINCH_OUT, binding(home, "Open Games")))
        val shared = LauncherPrefs(gestures = GesturePrefs(gestureBindings = stored))
        val prefs = StyleGestures.withHome(
            StyleGestures.withOwn(shared, LauncherMode.LIST, own = true), LauncherMode.LIST, binding(home, "Open Games")
        )
        val after = FolderRename(home, "Open Games", "Open Play").everywhere(prefs)
        val renamed = binding(home, "Open Play")
        assertEquals(renamed, GestureDefaults.decode(after.gestures.gestureBindings)[Gesture.PINCH_OUT])
        assertEquals(renamed, StyleGestures.bindings(after, LauncherMode.LIST)[Gesture.PINCH_OUT])
        assertEquals(renamed, StyleGestures.home(after, LauncherMode.LIST))
    }

    // With no icon to be beside, a card goes to the middle; a folder with a
    // place of its own, or the whole screen, keeps it.
    @Test
    fun onlyACardMovesToTheMiddle() {
        val middle = FolderLook(open = FolderOpen.STATIC, grow = FolderGrow.CENTER)
        assertEquals(middle, FolderLook().withoutIcon(FolderMode.WINDOW))
        assertEquals(middle, FolderLook(open = FolderOpen.WINDOW).withoutIcon(FolderMode.IMMERSIVE))
        assertEquals(FolderLook(), FolderLook().withoutIcon(FolderMode.IMMERSIVE))
        listOf(FolderOpen.FULL_SCREEN, FolderOpen.IMMERSIVE, FolderOpen.STATIC).forEach {
            val look = FolderLook(open = it, grow = FolderGrow.TOP)
            assertEquals(look, look.withoutIcon(FolderMode.WINDOW))
        }
    }

    private companion object {
        val home = FolderTarget(inDrawer = false, "a")
        val drawer = FolderTarget(inDrawer = true, "Work: 9-5")
    }
}
