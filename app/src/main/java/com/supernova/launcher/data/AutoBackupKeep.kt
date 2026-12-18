package com.supernova.launcher.data

import java.time.Instant
import java.time.ZoneId

// Nebula: which automatic backups are kept. The five newest, so the last
// few changes can be undone, plus the oldest of each of the last seven
// days, so a burst of snapshots in one afternoon (a run of preset picks)
// can't push out how the home screen looked that morning or the day
// before. The rest are deleted as a new one is written.
object AutoBackupKeep {

    const val NEWEST = 5
    const val DAYS = 7L

    // The names to delete, of `names` (the backups there are, `written`
    // among them). Newest by name, as the list shows them; the one just
    // written always counts among the newest, whatever its time says (a
    // clock set back names it older than the rest). A name with no time
    // in it counts for the newest only, never for a day.
    fun deleted(names: List<String>, written: String, now: Long, zone: ZoneId): Set<String> {
        val newest = (listOf(written) + names.filter { it != written }.sortedDescending()).take(NEWEST)
        val today = day(now, zone)
        val firsts = names
            .mapNotNull { name -> AutoBackupName.time(name)?.let { name to it } }
            .filter { (_, time) -> day(time, zone) in today.minusDays(DAYS - 1)..today }
            .groupBy { (_, time) -> day(time, zone) }
            .values.map { sameDay -> sameDay.minBy { it.second }.first }
        return names.toSet() - newest.toSet() - firsts.toSet()
    }

    private fun day(time: Long, zone: ZoneId) = Instant.ofEpochMilli(time).atZone(zone).toLocalDate()
}
