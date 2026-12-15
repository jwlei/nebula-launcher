package com.supernova.launcher.widget

import com.supernova.launcher.ui.theme.GradientPick
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

// A widget's look (WidgetLooks) is a BlurPanelConfig with padding and a
// content tint and blur: Blur panels stored before those fields still read.
class WidgetLookTest {

    private val json = Json { ignoreUnknownKeys = true }

    @Test
    fun aPanelStoredBeforeLooksReadsWithNoContentLook() {
        val old = json.decodeFromString<BlurPanelConfig>(
            """{"color":"#33FFFFFF","blur":40,"cornerDp":12,"marginXDp":4,"marginYDp":8}"""
        )
        assertEquals(40, old.blur)
        assertEquals(0, old.paddingDp)
        assertNull(old.contentColor)
        assertEquals(0, old.contentBlur)
    }

    @Test
    fun aClocksGradientTextIsKept() {
        val pick = GradientPick(2, light = 60, flip = true)
        val look = BlurPanelConfig(contentColor = "#CCFFFFFF", contentGradient = pick)
        val back = json.decodeFromString<BlurPanelConfig>(json.encodeToString(BlurPanelConfig.serializer(), look))
        assertEquals(look.contentGradient, back.contentGradient)
    }

    @Test
    fun aLookIsBroughtInsideItsRanges() {
        val wild = BlurPanelConfig(blur = 500, cornerDp = -3, paddingDp = 999, contentBlur = -1).bounded()
        assertEquals(BlurPanelConfig.BLUR_MAX, wild.blur)
        assertEquals(0, wild.cornerDp)
        assertEquals(BlurPanelConfig.PADDING_MAX_DP, wild.paddingDp)
        assertEquals(0, wild.contentBlur)
    }

    @Test
    fun aNewLookStartsClearWithTheWidgetsCorners() {
        val plain = BlurPanelConfig.plain(cornerDp = 18)
        assertEquals(0, plain.blur)
        assertEquals(18, plain.cornerDp)
        assertEquals("#00000000", plain.color)
    }
}
