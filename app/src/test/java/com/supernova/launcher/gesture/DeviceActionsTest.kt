package com.supernova.launcher.gesture

import org.junit.Assert.assertTrue
import org.junit.Test

class DeviceActionsTest {

    @Test
    fun `every device action can be picked for a gesture and placed on the home screen`() {
        DeviceActions.actions.forEach {
            assertTrue("$it in the gesture picker", it in GestureDefaults.pickerActions)
            assertTrue("$it as a home icon", it in ActionShortcut.choices)
            assertTrue("$it needs no target", !it.needsPayload)
        }
    }

    @Test
    fun `the home button never offers what needs the accessibility service`() {
        DeviceActions.needAccessibility.forEach { assertTrue("$it", it !in HomeButtonAction.choices) }
    }

    @Test
    fun `no other app can start a device action`() {
        DeviceActions.actions.forEach { assertTrue("$it", it !in ExternalActions.offered) }
    }

    @Test
    fun `a device action survives the gesture store`() {
        DeviceActions.actions.forEach {
            val stored = GestureDefaults.encode(Gesture.DOUBLE_TAP, GestureBinding(it))
            assertTrue(GestureDefaults.decode(setOf(stored))[Gesture.DOUBLE_TAP]?.action == it)
        }
    }
}
