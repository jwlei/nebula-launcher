package com.jwlei.nebula.ui.backdrop

import kotlin.test.Test
import kotlin.test.assertEquals

class CaptureMethodTest {

    // The service off is no reason to leave a pick: Settings says what it needs.
    @Test
    fun aPickStands() {
        CaptureMethod.choices.forEach { pick ->
            listOf(true, false).forEach { on -> assertEquals(pick, pick.inForce(serviceOn = on)) }
        }
    }

    @Test
    fun aPhoneSetUpBeforeKeepsTheServiceWhileItIsOn() {
        assertEquals(CaptureMethod.SERVICE, CaptureMethod.UNPICKED.inForce(serviceOn = true))
        assertEquals(CaptureMethod.SCREEN, CaptureMethod.UNPICKED.inForce(serviceOn = false))
    }
}
