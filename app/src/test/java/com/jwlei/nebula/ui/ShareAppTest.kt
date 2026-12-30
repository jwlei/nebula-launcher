package com.jwlei.nebula.ui

import kotlin.test.Test
import kotlin.test.assertEquals

// Where the link of a shared app goes, and which apps split screen can open.
class ShareAppTest {

    private val own = "com.jwlei.nebula"

    @Test
    fun theLinkIsToTheStoreTheAppCameFrom() {
        assertEquals(
            "https://f-droid.org/packages/org.example", ShareApp.link("org.example", "org.fdroid.fdroid", own)
        )
        listOf("com.android.vending", null).forEach { installer ->
            assertEquals(
                "https://play.google.com/store/apps/details?id=org.example",
                ShareApp.link("org.example", installer, own)
            )
        }
    }

    @Test
    fun nebulaIsSharedByItsOwnPage() {
        assertEquals("https://github.com/jwlei/nebula-launcher", ShareApp.link(own, null, own))
    }

    @Test
    fun splitScreenIsForOtherAppsOfTheSameProfile() {
        assertEquals(true, SplitScreen.canOpen(0, "org.example", ownSerial = 0, ownPackage = own))
        assertEquals(false, SplitScreen.canOpen(10, "org.example", ownSerial = 0, ownPackage = own))
        assertEquals(false, SplitScreen.canOpen(0, own, ownSerial = 0, ownPackage = own))
    }
}
