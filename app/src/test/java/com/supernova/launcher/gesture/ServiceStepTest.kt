package com.supernova.launcher.gesture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class ServiceStepTest {

    @Test
    fun `a connected service runs the action`() {
        assertEquals(ServiceStep.RUN, ServiceStep.next(enabled = true, service = ServiceState.CONNECTED))
    }

    @Test
    fun `one that is off is asked for at once`() {
        assertEquals(ServiceStep.EXPLAIN, ServiceStep.next(enabled = false, service = ServiceState.MISSING))
    }

    @Test
    fun `one that is on but not connected yet is waited for`() {
        assertEquals(ServiceStep.WAIT, ServiceStep.next(enabled = true, service = ServiceState.MISSING))
    }

    @Test
    fun `the wait is not started over`() {
        assertEquals(ServiceStep.SAY_FAILED, ServiceStep.next(enabled = true, service = ServiceState.NEVER_CAME))
    }

    @Test
    fun `a refused action is not tried again`() {
        assertEquals(ServiceStep.SAY_FAILED, ServiceStep.next(enabled = true, service = ServiceState.REFUSED))
    }

    @Test
    fun `one switched off meanwhile is asked for`() {
        assertEquals(ServiceStep.EXPLAIN, ServiceStep.next(enabled = false, service = ServiceState.NEVER_CAME))
        assertEquals(ServiceStep.EXPLAIN, ServiceStep.next(enabled = false, service = ServiceState.REFUSED))
    }

    @Test
    fun `the user is never asked to turn on what is on`() {
        val steps = ServiceState.entries.map { ServiceStep.next(enabled = true, service = it) }
        assertFalse(ServiceStep.EXPLAIN in steps)
    }
}
