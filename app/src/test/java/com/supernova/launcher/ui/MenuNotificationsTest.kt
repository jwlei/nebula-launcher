package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerShortcuts
import com.supernova.launcher.data.ItemType
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.notification.NotificationPreview
import com.supernova.launcher.notification.SupernovaNotificationListener
import com.supernova.launcher.ui.MenuNotifications.Source
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull

class MenuNotificationsTest {

    private val chat = Source("chat", 0)
    private val mail = Source("mail", 0)
    private val workMail = Source("mail", 10)

    private fun note(key: String, at: Long, shortcut: String? = null) =
        NotificationPreview(key, title = key, text = "", contentIntent = null, postTime = at, shortcutId = shortcut)

    private val posted = mapOf(
        "0/chat" to listOf(note("ann", 50, "ann"), note("bob", 20, "bob")),
        "0/mail" to listOf(note("offer", 40), note("bill", 10)),
        "10/mail" to listOf(note("report", 30))
    )

    // As SupernovaNotificationListener.previewsFor answers.
    private fun previews(source: Source) = posted["${source.userSerial}/${source.packageName}"].orEmpty()
        .filter { source.shortcutId == null || it.shortcutId == source.shortcutId }

    private fun keys(vararg sources: Source, hidden: (Source) -> Boolean = { false }) =
        MenuNotifications.newestFirst(sources.toList(), hidden, ::previews).map { it.preview.key }

    @Test
    fun allTheAppsInTheFolderNewestFirst() {
        assertEquals(listOf("ann", "offer", "report", "bob", "bill"), keys(mail, workMail, chat))
        assertEquals(listOf("offer", "bill"), keys(mail, Source("none", 0)))
        assertEquals(emptyList(), keys())
    }

    @Test
    fun eachSaysWhichAppItIsFrom() {
        val waiting = MenuNotifications.newestFirst(listOf(mail, workMail, chat), { false }, ::previews)
        assertEquals(listOf(chat, mail, workMail, chat, mail), waiting.map { it.source })
    }

    // The menu shows the first few, and a cleared one's place goes to the next.
    @Test
    fun theMenuTakesTheNewestAndRefillsWithTheNext() {
        val all = keys(mail, chat)
        val shown = all.take(SupernovaNotificationListener.PREVIEWS_SHOWN)
        assertEquals(listOf("ann", "offer"), shown)
        assertEquals("bob", all.first { it !in shown })
    }

    @Test
    fun aLockedAppIsLeftOutAndNotAsked() {
        val asked = mutableListOf<Source>()
        val waiting = MenuNotifications.newestFirst(listOf(mail, chat, workMail), { it == chat }) {
            asked += it
            previews(it)
        }
        assertEquals(listOf("offer", "report", "bill"), waiting.map { it.preview.key })
        assertFalse(chat in asked)
    }

    @Test
    fun anAppTwiceOrWithItsShortcutListsEachOnce() {
        val ann = Source("chat", 0, "ann")
        assertEquals(listOf("ann", "bob"), keys(chat, chat, ann))
        assertEquals(listOf("ann"), keys(ann))
    }

    @Test
    fun whatAnItemIsFrom() {
        val item = LauncherItem("1", ItemType.APP, label = "Mail", packageName = "mail", userSerial = 10)
        assertEquals(workMail, Source.of(item))
        assertEquals(Source("mail", 10, "new"), Source.of(item.copy(itemType = ItemType.SHORTCUT, shortcutId = "new")))
        assertNull(Source.of(LauncherItem(id = "2", itemType = ItemType.FOLDER, label = "Folder")))
        val app = LaunchableApp(packageName = "chat", className = "Main", label = "Chat", userSerial = 0)
        assertEquals(chat, Source.of(app))
        assertEquals(Source("chat", 0, "ann"), Source.of(app.copy(className = DrawerShortcuts.classOf("ann"))))
    }
}
