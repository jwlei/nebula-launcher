package com.supernova.launcher.gesture

import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.w3c.dom.Element

class ExternalActionsTest {

    @Test
    fun `open search action opens search`() {
        assertEquals(
            GestureBinding(GestureAction.OPEN_SEARCH),
            ExternalActions.binding("com.jwlei.nebula.action.OPEN_SEARCH", null)
        )
    }

    @Test
    fun `a query opens search with it`() {
        assertEquals(
            GestureBinding(GestureAction.SEARCH_QUERY, "weather"),
            ExternalActions.binding(ExternalActions.intentAction(GestureAction.OPEN_SEARCH), "weather")
        )
    }

    @Test
    fun `a blank query opens empty search`() {
        assertEquals(
            GestureBinding(GestureAction.OPEN_SEARCH),
            ExternalActions.binding(ExternalActions.intentAction(GestureAction.OPEN_SEARCH), "  ")
        )
    }

    @Test
    fun `the query only applies to search`() {
        assertEquals(
            GestureBinding(GestureAction.OPEN_DRAWER),
            ExternalActions.binding(ExternalActions.intentAction(GestureAction.OPEN_DRAWER), "weather")
        )
    }

    @Test
    fun `only the drawer's own actions keep an open drawer`() {
        assertEquals(
            listOf(GestureAction.INDEX_SEARCH, GestureAction.OPEN_DRAWER),
            ExternalActions.offered.filter { ExternalActions.opensInDrawer(GestureBinding(it)) }
        )
    }

    @Test
    fun `home and launcher intents are not external actions`() {
        assertNull(ExternalActions.binding("android.intent.action.MAIN", null))
        assertNull(ExternalActions.binding(null, null))
    }

    // The whole list by name: it is what every app on the phone can start
    // (and Jump to page, ActionShortcut.external), so one more is a choice
    // made here, not something that comes along.
    @Test
    fun `other apps can start these and nothing more`() {
        assertEquals(
            listOf(
                GestureAction.OPEN_SEARCH, GestureAction.INDEX_SEARCH, GestureAction.OPEN_DRAWER,
                GestureAction.OPEN_FEED, GestureAction.EXPAND_NOTIFICATIONS, GestureAction.QUICK_SETTINGS,
                GestureAction.RECENTS, GestureAction.DEFAULT_PAGE, GestureAction.DESKTOP_PREVIEWS,
                GestureAction.OPEN_SETTINGS
            ),
            ExternalActions.offered
        )
    }

    @Test
    fun `actions outside the offered set are refused`() {
        // Any app can send these: locking the screen or launching an app by
        // name must not be reachable this way.
        assertNull(ExternalActions.binding(ExternalActions.intentAction(GestureAction.LOCK_SCREEN), null))
        assertNull(ExternalActions.binding(ExternalActions.intentAction(GestureAction.LAUNCH_APP), null))
        assertNull(ExternalActions.binding(ExternalActions.PREFIX + "open_search", null))
    }

    @Test
    fun `the manifest declares exactly the offered actions`() {
        val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }
        val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
            .newDocumentBuilder().parse(File(main, "AndroidManifest.xml"))
        val actions = doc.getElementsByTagName("action")
        val declared = (0 until actions.length)
            .map { (actions.item(it) as Element).getAttributeNS(ANDROID_NS, "name") }
            .filter { it.startsWith(ExternalActions.PREFIX) }
            .sorted()
        assertEquals(ExternalActions.offered.map(ExternalActions::intentAction).sorted(), declared)
    }

    @Test
    fun `app shortcuts offer exactly the offered actions, in main and debug`() {
        val src = listOf(File("src"), File("app/src")).first { it.isDirectory }
        for (sourceSet in listOf("main", "debug")) {
            val doc = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
                .newDocumentBuilder().parse(File(src, "$sourceSet/res/xml/shortcuts.xml"))
            val intents = doc.getElementsByTagName("intent")
            val declared = (0 until intents.length)
                .map { (intents.item(it) as Element).getAttributeNS(ANDROID_NS, "action") }
            assertEquals(sourceSet, ExternalActions.offered.map(ExternalActions::intentAction), declared)
        }
    }

    private companion object {
        const val ANDROID_NS = "http://schemas.android.com/apk/res/android"
    }
}
