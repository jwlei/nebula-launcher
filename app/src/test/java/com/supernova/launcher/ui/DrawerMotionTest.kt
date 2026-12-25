package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test

class DrawerMotionTest {

    private val room = DrawerRoom().apply {
        width = 400f
        height = 800f
    }

    private fun opening(transition: DrawerTransition, p: Float) =
        DrawerPose().also { DrawerMotion.opening(transition, p, room, it) }

    @Test
    fun `every opening ends with the sheet in place and the home screen gone`() {
        for (transition in DrawerTransition.entries) {
            val open = opening(transition, 1f)
            assertEquals(transition.name, listOf(0f, 0f, 1f, 1f, 1f), open.run { listOf(x, y, alpha, scale, content) })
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
}
