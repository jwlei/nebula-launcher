package com.supernova.launcher.ui

import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DrawerClosingTest {

    private val room = DrawerRoom().apply {
        width = 400f
        height = 800f
        corner = 28f
        dock.set(12f, 700f, 388f, 780f, 26f)
    }

    // An open drawer, the home screen gone behind it.
    private fun open(change: DrawerPose.() -> Unit = {}) = DrawerPose().apply {
        window.whole(room)
        home.alpha = 0f
        home.y = -30f
        change()
    }

    private fun leaving(closing: DrawerClosing, q: Float, from: DrawerPose = open()) =
        DrawerPose().also { DrawerLeaving.at(closing, from, q, room, it) }

    private fun DrawerWindow.bounds() = listOf(left, top, right, bottom, radius)

    private fun DrawerHomeLook.all() = listOf(alpha, x + 0f, y + 0f, scale)

    @Test
    fun `the names and times stay, and new closings go at the end`() {
        assertEquals(listOf("SAME", "DROP_AWAY", "INTO_DOCK", "FADE_OUT"), DrawerClosing.entries.map { it.name })
        assertEquals(listOf(0L, 160L, 200L, 120L), DrawerClosing.entries.map { it.ms })
    }

    @Test
    fun `a name from a newer version reads as the opening's own`() {
        val json = Json { ignoreUnknownKeys = true }
        assertEquals(DrawerClosing.SAME, json.decodeFromString<DrawerClosing>("\"UP_AND_AWAY\""))
        for (closing in DrawerClosing.entries) {
            assertEquals(closing, json.decodeFromString<DrawerClosing>("\"${closing.name}\""))
        }
        assertEquals(DrawerClosing.SAME, DrawerExtras().drawerClosing)
    }

    @Test
    fun `it plays after every opening but None, which closes at once`() {
        for (opening in DrawerTransition.entries) {
            val offered = opening != DrawerTransition.NONE
            assertEquals(offered, DrawerClosing.offered(LauncherPrefs(drawerTransition = opening)))
            for (closing in DrawerClosing.entries) {
                assertEquals(if (offered) closing else DrawerClosing.SAME, closing.after(opening))
            }
        }
    }

    @Test
    fun `each starts from the picture it was given and ends with the drawer gone and home in place`() {
        val closings = DrawerClosing.entries - DrawerClosing.SAME
        val half = open {
            y = 300f
            alpha = 0.8f
            home.alpha = 0.5f
            home.y = -15f
        }
        for (closing in closings) {
            val start = leaving(closing, 0f, half)
            assertEquals(closing.name, listOf(300f, 0.8f, 1f), start.run { listOf(y, alpha, content) })
            assertEquals(closing.name, half.home.all(), start.home.all())
            for (from in listOf(open(), half)) {
                val end = leaving(closing, 1f, from)
                assertEquals(closing.name, 0f, end.alpha, 0f)
                assertEquals(closing.name, listOf(1f, 0f, 0f, 1f), end.home.all())
            }
        }
    }

    @Test
    fun `Drop away sinks 120 dp and is gone by seven tenths, home growing from 97 percent`() {
        val half = leaving(DrawerClosing.DROP_AWAY, 0.5f)
        assertEquals(60f, half.y, 0f)
        assertEquals(1f - 0.5f / 0.7f, half.alpha, 0.001f)
        assertEquals(0f, leaving(DrawerClosing.DROP_AWAY, 0.7f).alpha, 0.001f)
        assertEquals(listOf(0.5f, 0f, 0f, 0.985f), half.home.all())
        assertFalse(half.window.on)
        // Let go of half-way down: it sinks on from there.
        assertEquals(360f, leaving(DrawerClosing.DROP_AWAY, 0.5f, open { y = 300f }).y, 0f)
    }

    @Test
    fun `Into the dock closes to the dock's bounds and corners, the contents gone first`() {
        assertEquals(listOf(0f, 0f, 400f, 800f, 28f), leaving(DrawerClosing.INTO_DOCK, 0f).window.bounds())
        val half = leaving(DrawerClosing.INTO_DOCK, 0.5f)
        assertEquals(listOf(6f, 350f, 394f, 790f, 27f), half.window.bounds())
        assertEquals(listOf(1f, 0f, 0f), half.run { listOf(alpha, content, field) })
        assertEquals((0.5f - 0.4f) / 0.6f, half.home.alpha, 0.001f)
        assertEquals(0f, leaving(DrawerClosing.INTO_DOCK, 0.4f).home.alpha, 0f)
        val end = leaving(DrawerClosing.INTO_DOCK, 1f, open { y = 300f })
        assertEquals(room.dock.bounds(), end.window.bounds())
        assertEquals(0f, end.y, 0f)
    }

    @Test
    fun `Fade out only fades`() {
        val half = leaving(DrawerClosing.FADE_OUT, 0.5f)
        assertEquals(listOf(0f, 0.5f, 1f), half.run { listOf(y, alpha, content) })
        assertEquals(listOf(0.5f, 0f, 0f, 1f), half.home.all())
    }

    @Test
    fun `an open in the middle brings it back from there to the open drawer`() {
        val caught = leaving(DrawerClosing.INTO_DOCK, 0.5f)
        val under = DrawerPose().also { DrawerMotion.opening(DrawerTransition.SLIDE_UP, 1f, room, it) }
        val out = DrawerPose()
        DrawerLeaving.back(caught, under, 0f, room, out)
        assertEquals(caught.window.bounds(), out.window.bounds())
        assertEquals(caught.home.all(), out.home.all())
        assertTrue(out.window.on)
        DrawerLeaving.back(caught, under, 1f, room, out)
        assertEquals(listOf(0f, 1f, 1f, 1f), out.run { listOf(y, alpha, content, field) })
        assertFalse(out.window.on)
        assertEquals(under.home.all(), out.home.all())
    }

    @Test
    fun `a run counts from the progress it began at`() {
        val run = DrawerRun {}
        run.from.set(open { y = 400f })
        val out = DrawerPose()
        run.leave(DrawerClosing.DROP_AWAY, 0.5f)
        run.draw(DrawerTransition.SLIDE_UP, 0.25f, room, out)
        assertEquals(460f, out.y, 0f)
        assertTrue(run.leaving)
        run.from.set(out)
        run.back(0.25f)
        run.draw(DrawerTransition.SLIDE_UP, 0.625f, room, out)
        assertEquals(230f, out.y, 0f)
        assertFalse(run.over(0.625f))
        assertTrue(run.over(1f))
    }
}
