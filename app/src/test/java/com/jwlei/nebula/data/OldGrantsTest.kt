package com.jwlei.nebula.data

import org.junit.Assert.assertEquals
import org.junit.Test

// What Android's own lists tell of Nebula from before its classes were renamed.
class OldGrantsTest {

    private val own = "com.jwlei.nebula"
    private val oldService = "$own/com.supernova.launcher.SupernovaAccessibilityService"
    private val oldListener = "$own/com.supernova.launcher.notification.SupernovaNotificationListener"
    private val other = "a.b/a.b.Service"

    @Test
    fun `an old name in a list tells of that access`() {
        assertEquals(setOf(OldGrants.ACCESSIBILITY), OldGrants.among("$other:$oldService", other, own))
        assertEquals(setOf(OldGrants.NOTIFICATIONS), OldGrants.among(null, "$oldListener:$other", own))
        assertEquals(
            setOf(OldGrants.ACCESSIBILITY, OldGrants.NOTIFICATIONS), OldGrants.among(oldService, oldListener, own)
        )
    }

    @Test
    fun `an empty list, today's names and other apps tell of none`() {
        assertEquals(emptySet<String>(), OldGrants.among(null, "", own))
        val today = "$own/$own.NebulaAccessibilityService"
        assertEquals(emptySet<String>(), OldGrants.among(today, other, own))
        // The official app beside Nebula, and a debug build beside the release.
        val official = "com.supernova.launcher/com.supernova.launcher.SupernovaAccessibilityService"
        assertEquals(emptySet<String>(), OldGrants.among("$official:$oldService", official, "$own.debug"))
    }
}
