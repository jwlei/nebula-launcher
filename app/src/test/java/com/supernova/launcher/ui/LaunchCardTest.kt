package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

// Icon to card and Rising card: where the card and its icon are on the way,
// and that the app behind it is started once.
class LaunchCardTest {

    private val icon = CardSpot(left = 100f, top = 1000f, width = 160f, height = 160f, grown = 320f)

    private fun LaunchCard.at(q: Float) =
        CardPlace().also { place(q, icon, width = 1080f, height = 2400f, round = 90f, out = it) }

    private fun CardPlace.rect() = listOf(left, top, right, bottom)

    @Test
    fun `the new choices are after the ones older builds know`() {
        val names = LaunchAnimation.entries.map { it.name }

        assertEquals(
            listOf(
                "SYSTEM", "CIRCLE", "ADAPTIVE_ICON", "REVEAL", "SLIDE_UP", "ZOOM", "BLINK", "SLIDE_LEFT", "ICON_CARD",
                "RISING_CARD", "NEIGHBOURS_PART"
            ),
            names
        )
        for (animation in LaunchAnimation.entries) assertEquals(animation, LaunchAnimation.fromName(animation.name))
        assertEquals(LaunchAnimation.ADAPTIVE_ICON, LaunchAnimation.fromName("CONFETTI"))
    }

    @Test
    fun `only the two have a card`() {
        assertEquals(LaunchCard.GROWS, LaunchCard.of(LaunchAnimation.ICON_CARD))
        assertEquals(LaunchCard.RISES, LaunchCard.of(LaunchAnimation.RISING_CARD))
        val others = LaunchAnimation.entries - LaunchAnimation.ICON_CARD - LaunchAnimation.RISING_CARD
        for (style in others) assertNull(style.name, LaunchCard.of(style))
    }

    @Test
    fun `the growing card starts as the icon and ends as the screen`() {
        val start = LaunchCard.GROWS.at(0f)
        assertEquals(listOf(100f, 1000f, 260f, 1160f), start.rect())
        assertEquals(160f * 17 / 54, start.corner, 0.01f)
        assertEquals(180f, start.iconX, 0.01f)
        assertEquals(1080f, start.iconY, 0.01f)
        // The icon at the size it had.
        assertEquals(160f, start.iconScale * icon.grown, 0.01f)

        val end = LaunchCard.GROWS.at(1f)
        assertEquals(listOf(0f, 0f, 1080f, 2400f), end.rect())
        assertEquals(0f, end.corner, 0f)
        assertEquals(540f, end.iconX, 0.01f)
        assertEquals(1200f, end.iconY, 0.01f)
        assertEquals(1f, end.iconScale, 0f)
    }

    @Test
    fun `the growing card is halfway in all of it at half`() {
        val half = LaunchCard.GROWS.at(0.5f)
        assertEquals(listOf(50f, 500f, 670f, 1780f), half.rect())
        assertEquals(360f, half.iconX, 0.01f)
        assertEquals(0.75f, half.iconScale, 0.01f)
    }

    @Test
    fun `the rising card comes whole from under the screen, its icon in its middle`() {
        val start = LaunchCard.RISES.at(0f)
        assertEquals(listOf(0f, 2400f, 1080f, 4800f), start.rect())
        assertEquals(90f, start.corner, 0f)

        val half = LaunchCard.RISES.at(0.5f)
        assertEquals(listOf(0f, 1200f, 1080f, 3600f), half.rect())
        assertEquals(45f, half.corner, 0f)
        assertEquals(2400f, half.iconY, 0f)
        assertEquals(1f, half.iconScale, 0f)

        val end = LaunchCard.RISES.at(1f)
        assertEquals(listOf(0f, 0f, 1080f, 2400f), end.rect())
        assertEquals(0f, end.corner, 0f)
        assertEquals(1200f, end.iconY, 0f)
    }

    @Test
    fun `a waiting app is started once, and never after it was called off`() {
        val filled = PendingLaunch()
        assertTrue(filled.take())
        assertFalse(filled.take())

        val left = PendingLaunch()
        left.callOff()
        assertFalse(left.take())
    }
}
