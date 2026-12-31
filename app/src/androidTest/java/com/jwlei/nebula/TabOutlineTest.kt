package com.jwlei.nebula

import android.graphics.Color
import androidx.core.graphics.drawable.toBitmap
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.jwlei.nebula.ui.TabPill
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

// Nebula: the ring round the drawer's selected tab, in the colour the tab bar
// tints it.
@RunWith(AndroidJUnit4::class)
class TabOutlineTest {

    @Test
    fun itIsARingWithNothingInIt() {
        val ring = TabPill.outline(density = 2f).apply { setTint(ACCENT) }
        val shown = ring.toBitmap(width = 200, height = 96)
        assertEquals("in the middle", Color.TRANSPARENT, shown.getPixel(100, 48))
        // The pill is 12 px inside the height, its edge 3 px thick.
        assertEquals("at the top edge", ACCENT, shown.getPixel(100, 13))
    }

    private companion object {
        const val ACCENT = 0xFF2E8BFF.toInt()
    }
}
