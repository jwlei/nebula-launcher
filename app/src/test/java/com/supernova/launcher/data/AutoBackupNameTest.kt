package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class AutoBackupNameTest {

    @Test
    fun `the time is read past the id that follows it`() {
        assertEquals(
            1_765_700_000_000,
            AutoBackupName.time("layout-1765700000000-3f2a9c1e-0b7d-4c55-9e21-aa10bb20cc30.json")
        )
    }

    @Test
    fun `an older name without an id has its time too`() {
        assertEquals(1_765_700_000_000, AutoBackupName.time("layout-1765700000000.json"))
    }

    @Test
    fun `another file has no time`() {
        assertNull(AutoBackupName.time("unreadable_model.json"))
    }
}
