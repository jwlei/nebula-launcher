package com.supernova.launcher.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SwitchTrackTest {

    // Black and graphite: its accent on its black page, the text near white.
    private val graphite = 0xFF9E9E9E.toInt()
    private val blackPage = 0xFF0F0F0F.toInt()
    private val lightText = 0xFFE3E3E3.toInt()

    // AppCompat's Off track: the text at 30%.
    private fun offOf(text: Int): Int = (0x4C shl 24) or (text and 0xFFFFFF)

    private fun track(accent: Int, alpha: Float, page: Int): Int =
        ContrastRatio.over(((alpha * 255).toInt() shl 24) or (accent and 0xFFFFFF), page)

    @Test
    fun aGreyAccentOnBlackGetsAnOnTrackThatReadsAndOutshinesOff() {
        val off = offOf(lightText)
        val alpha = SwitchTrack.onAlpha(graphite, blackPage, off)
        val on = ContrastRatio.of(track(graphite, alpha, blackPage), blackPage)
        val offContrast = ContrastRatio.of(ContrastRatio.over(off, blackPage), blackPage)
        assertTrue("on $on", on >= SwitchTrack.MIN_CONTRAST)
        assertTrue("on $on, off $offContrast", on >= offContrast + SwitchTrack.CLEAR_OF_OFF)
        assertTrue("brighter than off", ContrastRatio.luminance(track(graphite, alpha, blackPage)) >
            ContrastRatio.luminance(ContrastRatio.over(off, blackPage)))
    }

    @Test
    fun theOnTrackIsNeverFainterThanAppCompats() {
        // A strong blue on white, which stands out at little opacity.
        val alpha = SwitchTrack.onAlpha(0xFF0B57D0.toInt(), 0xFFFFFFFF.toInt(), offOf(0xFF11161D.toInt()))
        assertTrue("alpha $alpha", alpha >= 0.3f)
    }

    @Test
    fun anAccentThatCannotStandOutIsUsedWhole() {
        // The page's own colour: no share of it reads.
        assertEquals(1f, SwitchTrack.onAlpha(blackPage, blackPage, offOf(lightText)))
    }

    @Test
    fun onBlackTheOffThumbIsDimmerThanTheOnThumb() {
        val card = 0xFF272727.toInt()
        val thumb = SwitchTrack.offThumb(0xFFECECEC.toInt(), graphite, card)
        assertTrue("opaque", thumb ushr 24 == 0xFF)
        val offStands = ContrastRatio.of(thumb, card)
        val onStands = ContrastRatio.of(graphite, card)
        assertTrue("off $offStands, on $onStands", offStands <= 1 + (onStands - 1) * SwitchTrack.OFF_SHARE)
        assertTrue("dimmer", ContrastRatio.luminance(thumb) < ContrastRatio.luminance(graphite))
        // Still a thumb, not the card.
        assertTrue("off $offStands", offStands > 1.5)
    }

    @Test
    fun onALightPageAppCompatsOffThumbStays() {
        val normal = 0xFFF1F1F1.toInt()
        assertEquals(normal, SwitchTrack.offThumb(normal, 0xFF0B57D0.toInt(), 0xFFFFFFFF.toInt()))
    }
}
