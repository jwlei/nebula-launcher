package com.supernova.launcher.widget

import com.supernova.launcher.widget.ClockLayouts.Kind
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue

// The sizes of Nebula's own widgets on its home screen, which tells them
// their whole box.
class HostedBoxTest {

    // Android's default widget padding on a phone, both sides together.
    private val padding = 16

    @Test
    fun theRoomIsTakenOffWhatTheHomeScreenTells() {
        assertEquals(54, HostedBox.inside(70, padding))
        assertEquals(1, HostedBox.inside(10, padding))
        // Another launcher's number stays, and none told is none.
        assertEquals(70, HostedBox.inside(70, 0))
        assertNull(HostedBox.inside(0, padding))
    }

    // The time (no font padding) and the date under it (with), in
    // widget_clock's 8 dp of padding at the top and bottom.
    private fun tall(sizes: ClockLayouts.Sizes) = sizes.timeDp * 1.17f + sizes.dateDp * 1.33f + 16

    @Test
    fun aStackedClockOneRowTallIsNotCutOff() {
        fun sizes(heightDp: Int) = ClockLayouts.sizes(Kind.STACKED, 350, heightDp, ClockStyle.FIT_SIZE)
        assertTrue(tall(sizes(HostedBox.inside(70, padding)!!)) <= 70)
        // Worked out for the whole box, it was.
        assertTrue(tall(sizes(70)) > 70)
    }
}
