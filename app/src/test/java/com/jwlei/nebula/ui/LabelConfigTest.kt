package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LabelPrefs
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LabelConfigTest {

    @Test
    fun emptyEncodesToBlankAndDecodesBack() {
        assertEquals("", LabelConfig().encode())
        assertEquals(LabelConfig.EMPTY, LabelConfig.decode(""))
        assertTrue(LabelConfig.decode("").of(LabelContext.DOCK).isEmpty())
    }

    @Test
    fun roundTripsEveryField() {
        val config = LabelConfig()
            .with(LabelContext.DOCK, LabelOverride(size = 10, font = "SERIF"))
            .with(LabelContext.DRAWER, LabelOverride(shadow = true))
            .with(LabelContext.FOLDER, LabelOverride(singleLine = false))
        val decoded = LabelConfig.decode(config.encode())
        assertEquals(config, decoded)
        assertEquals(10, decoded.of(LabelContext.DOCK).size)
        assertEquals("SERIF", decoded.of(LabelContext.DOCK).font)
        assertEquals(true, decoded.of(LabelContext.DRAWER).shadow)
        assertEquals(false, decoded.of(LabelContext.FOLDER).singleLine)
    }

    @Test
    fun theHomeScreenCanHaveItsOwn() {
        val own = LauncherPrefs(
            labels = LabelPrefs(
                labelSize = 12,
                labelConfig = LabelConfig().with(LabelContext.DESKTOP, LabelOverride(size = 18)).encode()
            )
        )
        val config = LabelConfig.decode(own.labels.labelConfig)
        assertEquals(18, config.of(LabelContext.DESKTOP).size)
        // The others stay on the default.
        assertTrue(config.of(LabelContext.DOCK).isEmpty())
        // Icons and labels' preview shows the default it sets.
        assertEquals("", LabelConfig.defaultsOnHome(own).labels.labelConfig)
    }

    @Test
    fun clearingTheLastOverrideEncodesBlankAgain() {
        val config = LabelConfig()
            .with(LabelContext.FOLDER, LabelOverride(size = 14))
            .with(LabelContext.FOLDER, LabelOverride())
        assertEquals("", config.encode())
    }

    @Test
    fun switchedOffKeepsValuesButDrawsLikeTheDesktop() {
        val config = LabelConfig()
            .with(LabelContext.DOCK, LabelOverride(size = 12, shadow = true, off = true))
        val back = LabelConfig.decode(config.encode())
        assertTrue(back.of(LabelContext.DOCK).isEmpty())
        assertEquals(12, back.stored(LabelContext.DOCK).size)
        val on = back.with(LabelContext.DOCK, back.stored(LabelContext.DOCK).copy(off = false))
        assertEquals(12, on.of(LabelContext.DOCK).size)
    }

    @Test
    fun garbageAndUnknownKeysDecodeSafely() {
        assertEquals(LabelConfig.EMPTY, LabelConfig.decode("not json"))
        val decoded = LabelConfig.decode("""{"dock":{"size":11,"future":"x"},"future":{}}""")
        assertEquals(11, decoded.of(LabelContext.DOCK).size)
    }
}
