package com.jwlei.nebula.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

// What a Home press does to an open folder.
class FolderBehindLaunchTest {

    private val card = Any()
    private val folder = FolderBehindLaunch<Any>(settleMs = 300)

    @Test
    fun `Home from the app opened from a folder comes back to the open folder`() {
        folder.launched(card)

        assertTrue(folder.staysOpen(card, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `Home on the launcher closes the folder come back to`() {
        folder.launched(card)
        folder.resumed(now = 5_000)

        assertFalse(folder.staysOpen(card, fromAnotherApp = false, now = 6_000))
    }

    @Test
    fun `the further home intents of a swipe from the recents leave it open`() {
        folder.launched(card)
        folder.resumed(now = 5_000)
        assertTrue(folder.staysOpen(card, fromAnotherApp = false, now = 5_050))

        // Each resumes the launcher once more, which starts no new wait.
        folder.resumed(now = 5_060)
        assertFalse(folder.staysOpen(card, fromAnotherApp = false, now = 5_350))
    }

    @Test
    fun `Home closes a folder no app was opened from`() {
        assertFalse(folder.staysOpen(card, fromAnotherApp = false, now = 5_000))
        assertFalse(folder.staysOpen(card, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `with Close after launching on there is no folder left to keep`() {
        folder.launched(null)

        assertFalse(folder.staysOpen(null, fromAnotherApp = true, now = 5_000))
        assertFalse(folder.staysOpen(card, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `another folder opened since is closed`() {
        folder.launched(card)

        assertFalse(folder.staysOpen(Any(), fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `a second app opened from the folder come back to keeps it again`() {
        folder.launched(card)
        folder.resumed(now = 5_000)
        folder.launched(card)

        assertTrue(folder.staysOpen(card, fromAnotherApp = true, now = 60_000))
    }

    // Home, as the launcher asks it: the folder stays, and the drawer with it.
    private fun homeKeeps(open: Any?, fromAnotherApp: Boolean, now: Long): Pair<Boolean, Boolean> {
        val kept = folder.staysOpen(open, fromAnotherApp, now)
        return kept to (kept && folder.holdsDrawer(open))
    }

    @Test
    fun `a folder kept open in the drawer keeps the drawer, and the next Home closes both`() {
        folder.openedInDrawer(card)
        folder.launched(card)
        assertEquals(true to true, homeKeeps(card, fromAnotherApp = true, now = 5_000))

        folder.resumed(now = 5_000)
        assertEquals(false to false, homeKeeps(card, fromAnotherApp = false, now = 6_000))
    }

    @Test
    fun `an app reached another way than from the drawer's folder has Home close both`() {
        folder.openedInDrawer(card)

        assertEquals(false to false, homeKeeps(card, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `a drawer folder that closed as it launched leaves the drawer to its own setting`() {
        folder.openedInDrawer(card)
        folder.launched(null)

        assertFalse(folder.holdsDrawer(null))
        assertEquals(false to false, homeKeeps(null, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `a home screen folder never keeps the drawer, one opened after a drawer folder included`() {
        folder.openedInDrawer(Any())
        folder.launched(card)

        assertFalse(folder.holdsDrawer(card))
        assertEquals(true to false, homeKeeps(card, fromAnotherApp = true, now = 5_000))
    }

    @Test
    fun `Home on the launcher closes it when the launch put nothing in front`() {
        folder.launched(card)

        assertFalse(folder.staysOpen(card, fromAnotherApp = false, now = 5_000))
    }
}
