package com.supernova.launcher.ui

import com.supernova.launcher.data.AppStamps
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PackageRescansTest {

    private val phone = mutableMapOf("0/mail" to "1", "0/maps" to "1")
    private fun rescans(home: Boolean = true) = PackageRescans(home) { serial, name -> phone["$serial/$name"] }
    private fun PackageRescans.scan() = scanned(phone.toMap())

    @Test
    fun `an app that switched a part of itself on or off is no news`() {
        val rescans = rescans().apply { scan() }
        assertNull(rescans.updated(0L, listOf("mail")))
        phone["0/mail"] = "2"
        assertEquals(listOf("mail"), rescans.updated(0L, listOf("mail", "maps")))
        // Said twice before the list is read, and once more after it.
        assertNull(rescans.updated(0L, listOf("mail")))
        assertNull(rescans.scan())
        assertNull(rescans.updated(0L, listOf("mail")))
    }

    @Test
    fun `before the list was read, and with no app named, all is news`() {
        val rescans = rescans()
        assertEquals(listOf("mail"), rescans.updated(0L, listOf("mail")))
        rescans.scan()
        assertEquals(emptyList<String>(), rescans.updated(0L, emptyList()))
    }

    @Test
    fun `out of sight the changes wait, and are caught up on together`() {
        val rescans = rescans().apply { scan() }
        assertNull(rescans.shown(false))
        phone["0/mail"] = "2"
        assertNull(rescans.updated(0L, listOf("mail")))
        assertNull(rescans.updated(0L, listOf("maps")))
        val waited = rescans.shown(true)!!
        assertEquals(listOf("mail"), rescans.redraws(waited))
        assertNull(rescans.shown(true))
    }

    @Test
    fun `a scan ahead of the phone's word finds the update, and a new app has no old icon`() {
        val rescans = rescans().apply { scan() }
        phone["0/mail"] = "2"
        phone["0/new"] = "1"
        assertEquals(listOf("mail"), rescans.scan())
        assertNull(rescans.updated(0L, listOf("mail")))
        // Updated again before the scan that follows the first report.
        phone["0/mail"] = "3"
        assertEquals(listOf("mail"), rescans.updated(0L, listOf("mail")))
        phone["0/mail"] = "4"
        assertEquals(listOf("mail"), rescans.scan())
    }

    @Test
    fun `what a scan finds out of sight waits too`() {
        val rescans = rescans().apply { scan() }
        rescans.shown(false)
        phone["0/mail"] = "2"
        rescans.updated(0L, listOf("mail"))
        assertNull(rescans.scan())
        assertEquals(listOf("mail"), rescans.redraws(rescans.shown(true)!!))
    }

    @Test
    fun `only the home screen reads the list out of sight`() {
        val home = rescans(home = true).apply { shown(false) }
        val settings = rescans(home = false)
        assertTrue(settings.mayScan())
        settings.shown(false)
        assertTrue(home.mayScan())
        assertFalse(settings.mayScan())
        val waited = settings.shown(true)!!
        assertTrue(waited.scan)
        assertNull(settings.redraws(waited))
        assertTrue(settings.mayScan())
    }

    @Test
    fun `a stamp moves with an update and with the activities, in any order`() {
        val two = listOf("A" to "x", "B" to "x")
        assertEquals(AppStamps.of(1L, two), AppStamps.of(1L, two.reversed()))
        assertTrue(AppStamps.of(1L, two) != AppStamps.of(2L, two))
        assertTrue(AppStamps.of(1L, two) != AppStamps.of(1L, two.take(1)))
        assertNull(AppStamps.of(0L, emptyList()))
    }
}
