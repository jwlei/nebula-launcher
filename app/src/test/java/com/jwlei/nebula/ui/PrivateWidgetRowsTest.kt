package com.jwlei.nebula.ui

import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.PrivacyPrefs
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals

// Nebula: the widget picker names no private app while it is locked
// (WidgetPickerGroups.withoutLocked). A row's key is its package, with the
// profile's serial in front for a work profile's copy.
class PrivateWidgetRowsTest {

    private val rows = listOf("org.chat", "org.chat.lite", "10/org.chat", "org.bank", "10/org.bank").map { key ->
        WidgetPickerGroup(key, key, icon = null, widgetCount = 1, shortcutCount = 1) {
            WidgetPickerContents(emptyList(), emptyList())
        }
    }

    private fun shown(prefs: LauncherPrefs?, ownSerial: Long = 0L) =
        WidgetPickerGroups.withoutLocked(rows, prefs, ownSerial).map { it.key }

    @BeforeTest
    fun lock() = AppLock.relock()

    @Test
    fun aPrivateAppsRowIsLeftOutInItsOwnProfileOnly() {
        val prefs = LauncherPrefs(
            privacy = PrivacyPrefs(lockedApps = setOf("0/org.chat/org.chat.Main", "10/org.bank/org.bank.Home"))
        )
        assertEquals(listOf("org.chat.lite", "10/org.chat", "org.bank"), shown(prefs))
    }

    // The launcher may itself run in a profile that isn't the first.
    @Test
    fun aRowWithNoSerialIsTheLaunchersOwnProfiles() {
        val prefs = LauncherPrefs(privacy = PrivacyPrefs(lockedApps = setOf("11/org.chat/org.chat.Main")))
        assertEquals(listOf("org.chat.lite", "10/org.chat", "org.bank", "10/org.bank"), shown(prefs, ownSerial = 11L))
        assertEquals(rows.map { it.key }, shown(prefs))
    }

    @Test
    fun everyRowShowsWithNoPrivateApps() {
        assertEquals(rows.map { it.key }, shown(LauncherPrefs()))
        assertEquals(rows.map { it.key }, shown(null))
    }
}
