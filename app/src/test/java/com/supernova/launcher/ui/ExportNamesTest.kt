package com.supernova.launcher.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.util.Calendar
import java.util.GregorianCalendar

class ExportNamesTest {

    private val at = GregorianCalendar(2026, Calendar.DECEMBER, 14, 19, 5, 42).time

    @Test
    fun `a backup is named for Nebula, its version and when`() {
        assertEquals("Nebula_0.3.5.37-dev_2026-12-14_19-05-42.json", ExportNames.backup("0.3.5.37-dev", at))
    }

    @Test
    fun `an automatic backup's copy is named for when it was taken`() {
        assertEquals("Nebula-auto_2026-12-14_19-05-42.json", ExportNames.automatic(at))
    }

    @Test
    fun `an unknown version is left out`() {
        assertEquals("Nebula_2026-12-14_19-05-42.json", ExportNames.backup("", at))
    }
}
