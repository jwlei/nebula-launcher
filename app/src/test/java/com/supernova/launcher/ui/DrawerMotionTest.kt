package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class DrawerMotionTest {

    private val room = DrawerRoom().apply {
        width = 400f
        height = 800f
        startX = 200f
        startY = 600f
    }

    private fun opening(transition: DrawerTransition, p: Float) =
        DrawerPose().also { DrawerMotion.opening(transition, p, room, it) }

    @Test
    fun `every opening ends with the sheet in place and the home screen gone`() {
        for (transition in DrawerTransition.entries) {
            val open = opening(transition, 1f)
            assertEquals(transition.name, listOf(0f, 0f, 1f, 1f, 1f), open.run { listOf(x, y, alpha, scale, content) })
            assertFalse(transition.name, open.window.on)
            assertEquals(transition.name, listOf(0f, 0f), open.home.run { listOf(alpha, y + 0f) })
        }
    }

    @Test
    fun `every opening starts from a home screen at rest`() {
        for (transition in DrawerTransition.entries) {
            assertEquals(transition.name, listOf(1f, 0f), opening(transition, 0f).home.run { listOf(alpha, y + 0f) })
        }
    }

    @Test
    fun `Rows rise's sheet moves as Slide up's does`() {
        for (step in 0..10) {
            val rows = opening(DrawerTransition.ROWS_RISE, step / 10f)
            val slide = opening(DrawerTransition.SLIDE_UP, step / 10f)
            assertEquals(slide.y, rows.y, 0f)
            assertEquals(slide.content, rows.content, 0f)
        }
        assertEquals(600f, opening(DrawerTransition.ROWS_RISE, 0.25f).y, 0.01f)
    }

    @Test
    fun `Zoom and Fade stay in place`() {
        val zoom = opening(DrawerTransition.ZOOM, 0.5f)
        assertEquals(listOf(0f, 0.5f, 1.5f), listOf(zoom.y, zoom.alpha, zoom.scale))
        val fade = opening(DrawerTransition.FADE, 0.5f)
        assertEquals(listOf(0f, 0.5f, 1f), listOf(fade.y, fade.alpha, fade.scale))
    }

    @Test
    fun `Circle grows round where the swipe began, to the farthest corner`() {
        assertEquals(hypot(200f, 600f), DrawerMotion.reach(room), 0.01f)
        val half = opening(DrawerTransition.CIRCLE, 0.5f)
        assertTrue(half.window.on)
        assertEquals(hypot(200f, 600f) / 2f, half.window.radius, 0.01f)
        assertEquals(200f, (half.window.left + half.window.right) / 2f, 0.01f)
        assertEquals(600f, (half.window.top + half.window.bottom) / 2f, 0.01f)
        assertEquals(0f, opening(DrawerTransition.CIRCLE, 0f).window.radius, 0f)
        room.startX = 40f
        assertEquals(hypot(360f, 600f), DrawerMotion.reach(room), 0.01f)
    }

    @Test
    fun `Circle leaves the sheet and the home screen where they are`() {
        val half = opening(DrawerTransition.CIRCLE, 0.2f)
        assertEquals(listOf(0f, 1f, 1f, 1f), listOf(half.y, half.alpha, half.scale, half.content))
        assertEquals(0f, half.home.y, 0f)
        assertEquals(DrawerOpenCurve.homeAlpha(0.2f), half.home.alpha, 0f)
    }
}
