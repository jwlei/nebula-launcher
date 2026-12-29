package com.jwlei.nebula.ui

import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import org.junit.Assert.assertEquals
import org.junit.Test

class EdgeShadeTest {

    @Test
    fun `the switch as it was stored darkens both edges or none`() {
        assertEquals(EdgeShade.NONE, EdgeShade.of(LauncherPrefs()))
        assertEquals(EdgeShade.BOTH, EdgeShade.of(LauncherPrefs(showScrims = true)))
    }

    @Test
    fun `one edge alone is kept with the switch on`() {
        listOf(EdgeShade.TOP, EdgeShade.BOTTOM).forEach { pick ->
            val on = DrawerExtras.with(LauncherPrefs(showScrims = true)) { copy(edgeShade = pick) }
            assertEquals(pick, EdgeShade.of(on))
            assertEquals(EdgeShade.NONE, EdgeShade.of(on.copy(showScrims = false)))
        }
    }
}
