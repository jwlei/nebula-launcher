package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the icons an app made private leaves on the home screen, removed
// and put back (PrivateCopies, ItemChange).
class PrivateCopiesTest {

    private val key = "0/org.chat/org.chat.Main"

    private fun icon(
        id: String,
        pkg: String,
        container: ContainerType = ContainerType.WORKSPACE,
        x: Int = 0,
        rank: Int = 0
    ) = LauncherItem(
        id = id, itemType = ItemType.APP, container = container, cellX = x, rank = rank,
        packageName = pkg, className = "$pkg.Main"
    )

    // An activity, a legacy shortcut or a launcher action: only an intent.
    private fun intentIcon(id: String, x: Int, uri: String) =
        LauncherItem(id = id, itemType = ItemType.SHORTCUT, cellX = x, cellY = 1, label = id, intentUri = uri)

    private fun ids(key: String, ownSerial: Long = OWN) = PrivateCopies.ids(model, key, ownSerial)

    private val model = LauncherModel(
        items = listOf(
            icon("page", "org.chat", x = 0),
            icon("dock", "org.chat", ContainerType.DOCK, rank = 1),
            LauncherItem(id = "f", itemType = ItemType.FOLDER, cellX = 1, label = "Talk"),
            icon("inFolder", "org.chat", ContainerType.FOLDER, rank = 0).copy(folderId = "f"),
            icon("beside", "org.mail", ContainerType.FOLDER, rank = 1).copy(folderId = "f"),
            icon("shortcut", "org.chat", x = 2).copy(itemType = ItemType.SHORTCUT),
            icon("work", "org.chat", x = 3).copy(userSerial = 10L),
            icon("lite", "org.chat.lite", x = 4),
            intentIcon("activity", 0, "intent:#Intent;launchFlags=0x10000000;component=org.chat/.Settings;end"),
            intentIcon("legacy", 1, "intent://room/7#Intent;scheme=chat;package=org.chat;end"),
            intentIcon("mail", 2, "intent:#Intent;component=org.mail/.Compose;end"),
            intentIcon("link", 3, "https://org.chat/help"),
            intentIcon("action", 4, "supernova://action/OPEN_DRAWER"),
            LauncherItem(
                id = "widget", itemType = ItemType.WIDGET, cellY = 2, spanX = 2, widgetProvider = "org.chat/.Widget"
            )
        )
    )

    @Test
    fun itsIconsAndShortcutsAreFoundWhereverTheyAre() {
        assertEquals(listOf("page", "dock", "inFolder", "shortcut", "activity", "legacy"), ids(key))
    }

    // One private entry stands for the whole app, whichever entry an icon has.
    @Test
    fun aSecondEntryOfTheAppCounts() {
        assertEquals(ids(key), ids("0/org.chat/org.chat.Second"))
    }

    @Test
    fun anAppWithNoIconsHasNone() {
        assertEquals(emptyList<String>(), ids("0/org.bank/org.bank.Main"))
    }

    // An intent names no profile: it opens in the one the launcher runs in.
    @Test
    fun anIntentIsTheLaunchersOwnProfiles() {
        assertEquals(listOf("work"), ids("10/org.chat/org.chat.Main"))
        assertEquals(listOf("work", "activity", "legacy"), ids("10/org.chat/org.chat.Main", ownSerial = 10L))
    }

    @Test
    fun removedTheyGoAndAFolderLeftWithOneAppGivesWay() {
        val left = PrivateCopies.removed(model, key, OWN)
        val stay = setOf("beside", "work", "lite", "mail", "link", "action", "widget")
        assertEquals(stay, left.items.map { it.id }.toSet())
        assertEquals(ContainerType.WORKSPACE, left.items.first { it.id == "beside" }.container)
    }

    @Test
    fun undoPutsAllOfThemBackAsTheyWere() {
        val left = PrivateCopies.removed(model, key, OWN)
        val back = ItemChange.between(model, left).undone(left, cols = 5, rows = 5, dockSlots = 5)
        assertEquals(model.items.toSet(), back.items.toSet())
    }

    // Both of a folder's apps are the private one: the folder goes too, and
    // comes back with them.
    @Test
    fun aFolderOfNothingElseGoesAndComesBack() {
        val both = LauncherModel(
            items = listOf(
                LauncherItem(id = "f", itemType = ItemType.FOLDER, label = "Chats"),
                icon("a", "org.chat", ContainerType.FOLDER, rank = 0).copy(folderId = "f"),
                icon("b", "org.chat", ContainerType.FOLDER, rank = 1).copy(folderId = "f", itemType = ItemType.SHORTCUT)
            )
        )
        val left = PrivateCopies.removed(both, key, OWN)
        assertTrue(left.items.isEmpty())
        val back = ItemChange.between(both, left).undone(left, cols = 5, rows = 5, dockSlots = 5)
        assertEquals(both.items.toSet(), back.items.toSet())
    }

    private companion object {
        const val OWN = 0L
    }
}
