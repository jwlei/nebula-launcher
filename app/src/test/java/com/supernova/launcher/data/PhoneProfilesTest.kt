package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Test

// Which profile here a number in a backup means. A number is given out by
// each phone on its own, so the one a work profile had on the old phone can
// be a guest's or the private space's on this one.
class PhoneProfilesTest {

    // Besides the user itself, number 0. [others]: users of the phone that
    // are no profile of this user's, as a guest is.
    private fun phone(
        work: Set<Long> = emptySet(),
        privateSpace: Long? = null,
        others: Set<Long> = emptySet()
    ): PhoneProfiles {
        val mine = setOf(0L) + work + setOfNotNull(privateSpace)
        return PhoneProfiles(mine, work) { it in mine + others }
    }

    private fun PhoneProfiles.all(named: Set<Long>?, vararg stored: Long) = stored.map { serialFor(it, named) }

    @Test
    fun `the same phone's backup comes back as it was, the private space's items too`() {
        val same = phone(work = setOf(10L), privateSpace = 11L, others = setOf(12L))
        assertEquals(listOf(0L, 10L, 11L), same.all(setOf(10L), 0L, 10L, 11L))
        assertEquals(listOf(0L, 10L, 11L), same.all(null, 0L, 10L, 11L))
    }

    @Test
    fun `another phone's work profile is the one here`() {
        assertEquals(listOf(0L, 12L), phone(work = setOf(12L)).all(setOf(10L), 0L, 10L))
        assertEquals(listOf(0L, 12L), phone(work = setOf(12L)).all(null, 0L, 10L))
    }

    @Test
    fun `its number is the private space's here`() {
        val here = phone(work = setOf(11L), privateSpace = 10L)
        assertEquals(11L, here.serialFor(10L, setOf(10L)))
        // An older backup doesn't say, and it may be this phone's own.
        assertEquals(10L, here.serialFor(10L, null))
    }

    @Test
    fun `its number is a guest's here`() {
        val here = phone(work = setOf(12L), others = setOf(10L))
        assertEquals(12L, here.serialFor(10L, setOf(10L)))
        assertEquals(12L, here.serialFor(10L, null))
    }

    @Test
    fun `with no work profile here, its apps are nobody's`() {
        assertEquals(10L, phone().serialFor(10L, setOf(10L)))
        assertEquals(PhoneProfiles.NOWHERE, phone(privateSpace = 10L).serialFor(10L, setOf(10L)))
        assertEquals(PhoneProfiles.NOWHERE, phone(others = setOf(10L)).serialFor(10L, setOf(10L)))
        assertEquals(PhoneProfiles.NOWHERE, phone(others = setOf(10L)).serialFor(10L, null))
    }

    @Test
    fun `with two work profiles here, neither is guessed at`() {
        val here = phone(work = setOf(12L, 13L), others = setOf(10L))
        assertEquals(PhoneProfiles.NOWHERE, here.serialFor(10L, setOf(10L)))
        assertEquals(9L, here.serialFor(9L, null))
        // One of them is the backup's own, so the other is the one it lacks.
        assertEquals(listOf(12L, 13L), here.all(setOf(10L, 12L), 12L, 10L))
    }

    @Test
    fun `a number the backup doesn't call a work profile's stays`() {
        assertEquals(11L, phone(work = setOf(12L)).serialFor(11L, setOf(10L)))
        assertEquals(11L, phone(work = setOf(12L)).serialFor(11L, emptySet()))
    }
}
