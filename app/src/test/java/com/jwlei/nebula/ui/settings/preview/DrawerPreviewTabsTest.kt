package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.data.DrawerGroup
import com.jwlei.nebula.ui.DrawerDockTabs
import com.jwlei.nebula.ui.DrawerTabSlot
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// Which tab the whole drawer in small shows.
class DrawerPreviewTabsTest {

    private fun group(id: String) = DrawerTabSlot.Group(DrawerGroup(name = id, members = emptySet(), id = id))
    private val slots = listOf(DrawerTabSlot.All, group("main"), group("games"), DrawerTabSlot.Work)
    private val tabs = DrawerPreviewTabs()

    @Test
    fun `it opens on the drawer's own first tab`() {
        assertEquals(1, tabs.shownAt(slots, opensOn = "main"))
        assertEquals(0, tabs.shownAt(slots, opensOn = ""))
    }

    @Test
    fun `a tapped tab stays the one shown, All too`() {
        tabs.pick("games")
        assertEquals(2, tabs.shownAt(slots, opensOn = "main"))
        tabs.pick(null)
        assertEquals(0, tabs.shownAt(slots, opensOn = "main"))
    }

    @Test
    fun `a tapped tab that is gone gives way to the first one`() {
        tabs.pick("old")
        assertEquals(1, tabs.shownAt(slots, opensOn = "main"))
    }

    @Test
    fun `a tab's key is the one its dock goes by`() {
        assertEquals("games", DrawerPreviewTabs.keyOf(slots[2]))
        assertEquals(DrawerDockTabs.WORK, DrawerPreviewTabs.keyOf(DrawerTabSlot.Work))
        assertNull(DrawerPreviewTabs.keyOf(DrawerTabSlot.All))
        assertNull(DrawerPreviewTabs.keyOf(null))
    }
}
