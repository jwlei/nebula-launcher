package com.supernova.launcher.ui

import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.widget.FolderWidgetSettings.Kind
import com.supernova.launcher.widget.FolderWidgetSettings.Source
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// A Folder widget's own folder (FolderWidgetContents.own): its apps as they
// were picked, for as long as the drawer shows them.
class FolderWidgetContentTest {

    private fun app(name: String, hideLabel: Boolean = false) =
        LaunchableApp("com.$name", "com.$name.Main", name, hideLabel = hideLabel)

    private fun keyOf(app: LaunchableApp) = "${app.userSerial}/${app.packageName}/${app.className}"

    private fun shown(source: Source, vararg visible: LaunchableApp) =
        FolderWidgetContents.own(source, visible.toList(), ::keyOf)

    private val work = Source(
        Kind.OWN, name = "Work", apps = listOf("0/com.mail/com.mail.Main", "0/com.chat/com.chat.Main")
    )

    @Test
    fun itsAppsAreInTheOrderTheyWerePicked() {
        val content = shown(work, app("chat"), app("maps"), app("mail"))
        assertEquals("Work", content.title)
        assertEquals(listOf("mail", "chat"), content.items.map { it.label })
        assertEquals(work.apps, content.items.map { it.id })
    }

    // Hidden, made private or uninstalled: the drawer no longer lists it.
    @Test
    fun anAppTheDrawerDoesNotShowIsLeftOut() {
        assertEquals(listOf("chat"), shown(work, app("chat")).items.map { it.label })
        val none = shown(work)
        assertTrue(none.items.isEmpty())
        assertEquals(FolderWidgetContent.State.SHOWN, none.state)
    }

    @Test
    fun aHiddenLabelStaysHidden() {
        val items = shown(work, app("mail", hideLabel = true), app("chat")).items
        assertEquals(true, items[0].appEdit?.hideLabel)
        assertNull(items[1].appEdit)
    }
}
