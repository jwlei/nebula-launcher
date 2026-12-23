package com.supernova.launcher.widget.own

import android.os.BatteryManager
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class BatteryLevelTest {

    private fun charging(status: Int, plugged: Boolean = true, percent: Int = 40) =
        BatteryWidgetProvider.Level.charging(status, plugged, percent)

    // As soon as the phone says it charges, not once the level has risen.
    @Test
    fun `charges when the phone says so`() {
        assertTrue(charging(BatteryManager.BATTERY_STATUS_CHARGING))
        assertTrue(charging(BatteryManager.BATTERY_STATUS_FULL, percent = 99))
    }

    // Plugged in to something that gives it nothing, or held at 80%.
    @Test
    fun `plugged in alone is not charging`() {
        assertFalse(charging(BatteryManager.BATTERY_STATUS_NOT_CHARGING, percent = 80))
        assertFalse(charging(BatteryManager.BATTERY_STATUS_UNKNOWN))
    }

    @Test
    fun `a full battery on the charger counts whatever its status`() {
        assertTrue(charging(BatteryManager.BATTERY_STATUS_NOT_CHARGING, percent = 100))
    }

    @Test
    fun `off the charger nothing charges`() {
        assertFalse(charging(BatteryManager.BATTERY_STATUS_FULL, plugged = false, percent = 100))
        assertFalse(charging(BatteryManager.BATTERY_STATUS_DISCHARGING, plugged = false))
    }
}
