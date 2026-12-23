package com.supernova.launcher.widget

import com.supernova.launcher.widget.own.BatteryWidgetProvider
import com.supernova.launcher.widget.own.GlanceWidgetProvider
import com.supernova.launcher.widget.own.MediaWidgetProvider
import com.supernova.launcher.widget.own.PhotoWidgetProvider
import com.supernova.launcher.widget.own.ScreenTimeWidgetProvider
import org.junit.Assert.assertEquals
import org.junit.Test

// What a widget's text colour goes on, and how it lies over the text's own.
class LookTextTest {

    private fun of(provider: Class<*>) = LookText.of("$PACKAGE/${provider.name}", PACKAGE)

    @Test
    fun nebulasWidgetsWithWordsTakeItOnThoseAlone() {
        val worded = listOf(
            MediaWidgetProvider::class.java, BatteryWidgetProvider::class.java, GlanceWidgetProvider::class.java,
            ScreenTimeWidgetProvider::class.java, CalendarWidgetProvider::class.java
        )
        worded.forEach { assertEquals(it.name, LookText.OWN, of(it)) }
    }

    @Test
    fun aClockAndAnOpenFolderWearTheTextOfTheirLook() {
        val worn = listOf(
            ClockWidgetProvider::class.java, ClockLineWidgetProvider::class.java, FolderWidgetProvider::class.java
        )
        worn.forEach { assertEquals(it.name, LookText.WORN, of(it)) }
    }

    // No words of its own to reach: a photo, another app's widget (one of
    // the same class name too), and one whose app is gone.
    @Test
    fun anythingElseIsTinted() {
        assertEquals(LookText.TINT, of(PhotoWidgetProvider::class.java))
        assertEquals(LookText.TINT, LookText.of("com.other/com.other.Weather", PACKAGE))
        assertEquals(LookText.TINT, LookText.of("com.other/${MediaWidgetProvider::class.java.name}", PACKAGE))
        assertEquals(LookText.TINT, LookText.of(null, PACKAGE))
    }

    // As strong as the pick's opacity, and as see-through as the text was:
    // what the tint from before made of the text.
    @Test
    fun thePickedColourLiesOverTheTextsOwn() {
        assertEquals(0xFF204060.toInt(), LookInk.over(0xFFFFFFFF.toInt(), 0xFF204060.toInt()))
        assertEquals(0xB3204060.toInt(), LookInk.over(0xB3FFFFFF.toInt(), 0xFF204060.toInt()))
        assertEquals(0xFFFFFFFF.toInt(), LookInk.over(0xFFFFFFFF.toInt(), 0x00204060))
        // 0x33 is a fifth: 255 down to 0 stops at 204.
        assertEquals(0xFFCCCCCC.toInt(), LookInk.over(0xFFFFFFFF.toInt(), 0x33000000))
    }

    private companion object {
        const val PACKAGE = "com.jwlei.nebula"
    }
}
