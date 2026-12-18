package com.supernova.launcher.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test
import java.time.ZoneId
import java.time.ZonedDateTime

// Nebula: automatic backups kept are the five newest, plus the oldest of
// each of the last seven days (AutoBackupKeep).
class AutoBackupKeepTest {

    private val zone = ZoneId.of("Europe/Oslo")
    private val now = ZonedDateTime.of(2026, 12, 18, 18, 0, 0, 0, zone).toInstant().toEpochMilli()

    private fun at(daysAgo: Long, hour: Int, minute: Int = 0): String {
        val time = ZonedDateTime.of(2026, 12, 18, hour, minute, 0, 0, zone).minusDays(daysAgo)
        return "layout-${time.toInstant().toEpochMilli()}-id_opened_12.json"
    }

    @Test
    fun fewerThanFiveAreAllKept() {
        val names = listOf(at(0, 9), at(1, 9), at(20, 9))
        assertEquals(emptySet<String>(), AutoBackupKeep.deleted(names, names.first(), now, zone))
    }

    @Test
    fun aBurstOfTenInOneHourKeepsTheFiveNewestAndTheDaysOldest() {
        val names = (0 until 10).map { at(0, 15, minute = it * 5) }
        val deleted = AutoBackupKeep.deleted(names, names.last(), now, zone)
        assertEquals(4, deleted.size)
        assertFalse(names.first() in deleted)
        names.takeLast(AutoBackupKeep.NEWEST).forEach { assertFalse(it in deleted) }
    }

    @Test
    fun theOldestOfEachOfTheLastSevenDaysIsKept() {
        val newest = (0 until 5).map { at(0, 12, minute = it) }
        val days = (1L..6L).flatMap { listOf(at(it, 8), at(it, 20)) }
        val deleted = AutoBackupKeep.deleted(newest + days, newest.last(), now, zone)
        assertEquals((1L..6L).map { at(it, 20) }.toSet(), deleted)
    }

    @Test
    fun filesOlderThanSevenDaysBeyondTheFiveNewestAreDeleted() {
        val newest = (0 until 5).map { at(0, 12, minute = it) }
        val old = listOf(at(7, 9), at(30, 9))
        assertEquals(old.toSet(), AutoBackupKeep.deleted(newest + old, newest.last(), now, zone))
    }

    // Too long to be a time: it sorts by name after today's, as before.
    private val timeless = "layout-100000000000000000000.json"

    @Test
    fun aNameWithNoTimeAmongTheFiveNewestIsKept() {
        val dated = (0 until 3).map { at(0, 12, minute = it) }
        assertEquals(emptySet<String>(), AutoBackupKeep.deleted(dated + timeless, dated.last(), now, zone))
    }

    @Test
    fun aNameWithNoTimeBeyondTheFiveNewestIsDeletedNotKeptForADay() {
        val dated = (0 until 5).map { at(0, 12, minute = it) }
        assertEquals(setOf(timeless), AutoBackupKeep.deleted(dated + timeless, dated.last(), now, zone))
    }

    @Test
    fun theOneJustWrittenIsKeptWhateverItsTime() {
        val newer = (0 until 6).map { at(0, 12, minute = it) }
        val written = at(40, 9)
        assertFalse(written in AutoBackupKeep.deleted(newer + written, written, now, zone))
    }
}
