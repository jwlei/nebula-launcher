package com.jwlei.nebula.ui.settings

import android.Manifest
import java.io.File
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element

// Nebula: the Permissions page lists every permission the user can give and
// take back. Checked against the manifest, so that a new one can't leave the
// page looking complete when it is not.
class LabsPermissionTest {

    private val main = listOf(File("src/main"), File("app/src/main")).first { it.isDirectory }

    @Test
    fun `every permission in the manifest that is the user's to give has its row`() {
        val declared = declaredPermissions()
        assertTrue("no permissions read from the manifest", Manifest.permission.READ_CONTACTS in declared)
        val listed = LabsPermission.entries.flatMap { it.runtime.toList() } + ON_A_ROW_OF_ITS_OWN.keys
        assertEquals(
            "add it to LabsPermission, or here to those that come with the install",
            emptyList<String>(),
            declared - listed.toSet() - WITH_THE_INSTALL
        )
    }

    @Test
    fun `the page lists no permission the manifest doesn't declare`() {
        val listed = LabsPermission.entries.flatMap { it.runtime.toList() } + ON_A_ROW_OF_ITS_OWN.keys
        assertEquals(emptyList<String>(), listed - declaredPermissions().toSet())
    }

    private fun declaredPermissions(): List<String> {
        val nodes = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(File(main, "AndroidManifest.xml"))
            .getElementsByTagName("uses-permission")
        return (0 until nodes.length).map { (nodes.item(it) as Element).getAttribute("android:name") }
    }

    private companion object {
        // Rows whose permission isn't in their runtime list: one granted on a
        // system screen, and one that is a permission only from Android 13,
        // which a unit test is not on.
        val ON_A_ROW_OF_ITS_OWN = mapOf(
            Manifest.permission.PACKAGE_USAGE_STATS to LabsPermission.USAGE_ACCESS,
            Manifest.permission.POST_NOTIFICATIONS to LabsPermission.POST_NOTIFICATIONS
        )

        // Given as the app is installed, or with the home app role: Android
        // has no switch for these.
        val WITH_THE_INSTALL = setOf(
            Manifest.permission.EXPAND_STATUS_BAR,
            Manifest.permission.QUERY_ALL_PACKAGES,
            Manifest.permission.ACCESS_HIDDEN_PROFILES,
            Manifest.permission.KILL_BACKGROUND_PROCESSES,
            Manifest.permission.SET_WALLPAPER,
            Manifest.permission.REQUEST_DELETE_PACKAGES,
            Manifest.permission.USE_BIOMETRIC,
            Manifest.permission.SET_ALARM,
            // The screen capture's service; Android asks before each capture itself.
            Manifest.permission.FOREGROUND_SERVICE,
            Manifest.permission.FOREGROUND_SERVICE_MEDIA_PROJECTION
        )
    }
}
