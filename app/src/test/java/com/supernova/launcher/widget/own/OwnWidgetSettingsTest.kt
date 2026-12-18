package com.supernova.launcher.widget.own

import kotlin.test.Test
import kotlin.test.assertEquals

class OwnWidgetSettingsTest {

    @Test
    fun settingsComeBackAsSaved() {
        val media = MediaSettings(panel = false, art = MediaSettings.Art.BACKGROUND, skip = false)
        assertEquals(media, OwnSettings.media.decode(OwnSettings.media.encode(media)))
        val photo = PhotoSettings(PhotoSettings.Shape.CIRCLE, PhotoSettings.Every.DAY, PhotoSettings.Tap.CHOOSE, 4)
        assertEquals(photo, OwnSettings.photo.decode(OwnSettings.photo.encode(photo)))
    }

    // None stored, another kind's, a later build's, or nonsense from a backup.
    @Test
    fun whatCannotBeReadIsTheDefault() {
        assertEquals(BatterySettings(), OwnSettings.battery.decode(null))
        assertEquals(BatterySettings(), OwnSettings.battery.decode("not json"))
        assertEquals(BatterySettings(), OwnSettings.battery.decode("""{"style":"HOLOGRAM"}"""))
        assertEquals(BatterySettings(panel = false), OwnSettings.battery.decode("""{"panel":false,"later":1}"""))
    }

    @Test
    fun numbersOutOfRangeAreBroughtBack() {
        assertEquals(ScreenTimeSettings.MAX_APPS, OwnSettings.screenTime.decode("""{"apps":99}""").apps)
        assertEquals(0, OwnSettings.screenTime.decode("""{"apps":-3}""").apps)
        assertEquals(0, OwnSettings.photo.decode("""{"skipped":-8}""").skipped)
    }
}
