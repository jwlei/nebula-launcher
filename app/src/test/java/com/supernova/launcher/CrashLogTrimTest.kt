package com.supernova.launcher

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

// Nebula: the crash log past its size keeps its newer half, from an entry's
// first line (SupernovaApp.trimmedCrashLog).
class CrashLogTrimTest {

    private fun crash(n: Int) = "\n${SupernovaApp.CRASH_ENTRY}crash $n ===\nat some.Frame\n"

    @Test
    fun theNewerHalfIsKeptFromACrashesFirstLine() {
        val log = (1..10).joinToString("") { crash(it) }
        val kept = SupernovaApp.trimmedCrashLog(log)
        assertTrue(kept.startsWith("\n${SupernovaApp.CRASH_ENTRY}"))
        assertTrue(log.endsWith(kept))
        assertTrue(kept.length <= (log.length + 1) / 2)
        assertTrue(kept.contains("crash 10"))
    }

    @Test
    fun withNoCrashInItTheHalfStartsAtACaughtFailure() {
        val caught = "\n${Diagnostics.CAUGHT_ENTRY}now caught: a bind\nat some.Frame\n"
        val kept = SupernovaApp.trimmedCrashLog(crash(1) + caught.repeat(6))
        assertTrue(kept.startsWith("\n${Diagnostics.CAUGHT_ENTRY}"))
    }

    @Test
    fun oneEntryLongerThanTheLogsHalfGoesWhole() {
        assertEquals("", SupernovaApp.trimmedCrashLog(crash(1) + "at some.Frame\n".repeat(50)))
    }
}
