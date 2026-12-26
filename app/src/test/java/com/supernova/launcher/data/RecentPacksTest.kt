package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecentPacksTest {

    @Test
    fun thePackPickedFromLastComesFirstAndOnce() {
        val stored = listOf("a", "b", "a").fold(null as String?) { kept, pack -> RecentPacks.noted(kept, pack) }
        assertEquals(listOf("a", "b"), RecentPacks.decode(stored))
        assertEquals(emptyList<String>(), RecentPacks.decode(null))
    }

    // The last used, then the one applied to every icon, then the others.
    @Test
    fun theAppliedPackIsSecondOnTheLine() {
        val installed = listOf("a", "b", "c", "worn")
        assertEquals(listOf("a", "worn", "b"), RecentPacks.line(listOf("a", "b", "gone"), "worn", installed))
        assertEquals(listOf("worn"), RecentPacks.line(emptyList(), "worn", installed))
        assertEquals(listOf("a", "b"), RecentPacks.line(listOf("a", "b"), "", installed))
    }

    // A pack is read once for every installed app, and again for one that was
    // not installed then or once the pack is updated.
    @Test
    fun aPacksIconsAreReadOnceForTheInstalledApps() {
        var reads = 0
        val matches = PackMatches { setOf("app", "other") }
        fun ask(app: String) = matches.entries("pack", app) {
            reads++
            mapOf(app to listOf("$app/Main" to "icon"))
        }
        assertEquals(listOf("app/Main" to "icon"), ask("app"))
        assertTrue(ask("other").isEmpty())
        assertEquals(1, reads)
        ask("new")
        assertEquals(2, reads)
        matches.forget("pack")
        ask("app")
        assertEquals(3, reads)
    }

    @Test
    fun transparentIsNoAppsIconAndNoPack() {
        assertTrue(BlankIcon.isBlank(BlankIcon.PACK))
        assertFalse(BlankIcon.isBlank(AppIconSource.PACK))
        assertFalse(BlankIcon.isBlank(null))
    }
}
