package com.supernova.launcher.ui.theme

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime

// When Night mode's Auto is dark today: from sunset to sunrise where the phone
// is, estimated from the time zone: its main city where the zone is known
// (ZONE_PLACES), which puts sunset within minutes across the zone's middle,
// else the zone's offset and a latitude of 30 degrees.
object NightWindow {

    sealed interface Tonight {
        // Minutes since midnight; dark from sunset, past midnight, to sunrise.
        data class Window(val sunset: Int, val sunrise: Int) : Tonight

        // No sunset or no sunrise today (polar day or night).
        data class AllDay(val dark: Boolean) : Tonight
    }

    private class Cached(val date: LocalDate, val zone: ZoneId, val tonight: Tonight)

    @Volatile
    private var cached: Cached? = null

    // Called on every settings emission, so a day's answer is kept until the
    // date or the time zone changes.
    fun today(now: ZonedDateTime = ZonedDateTime.now()): Tonight {
        val date = now.toLocalDate()
        cached?.let { if (it.date == date && it.zone == now.zone) return it.tonight }
        val place = estimate(now.zone)
        val day = SolarTimes.of(date, place.first, place.second, now.zone)
        val tonight = if (day == null) {
            Tonight.AllDay(SolarTimes.polarNight(date, place.first))
        } else {
            Tonight.Window(day.sunset, day.sunrise)
        }
        cached = Cached(date, now.zone, tonight)
        return tonight
    }

    // Nebula: the zone's own city where it is one of ZONE_PLACES: latitude
    // moves sunset by hours in the north (Oslo in December: 15:15, not the
    // 17:00 that 30 degrees gives). Else the zone's standard offset gives the
    // longitude, 15 degrees an hour, and the latitude is 30 degrees in the
    // zone's hemisphere, near where most people live: it gets the seasons the
    // right way round.
    fun estimate(zone: ZoneId): Pair<Double, Double> {
        ZONE_PLACES[zone.id]?.let { return it }
        val offsetHours = zone.rules.getStandardOffset(Instant.now()).totalSeconds / 3600.0
        val south = SOUTHERN_ZONES.any { zone.id.startsWith(it) }
        return (if (south) -ESTIMATE_LATITUDE else ESTIMATE_LATITUDE) to offsetHours * 15.0
    }

    private const val ESTIMATE_LATITUDE = 30.0

    // Zones well south of the equator, by prefix; everything else counts as
    // north. Near the equator the seasons barely move sunset either way.
    private val SOUTHERN_ZONES = listOf(
        "Australia/", "Antarctica/", "Pacific/Auckland", "Pacific/Chatham", "Pacific/Fiji",
        "Pacific/Tongatapu", "Pacific/Noumea", "Pacific/Tahiti",
        "America/Argentina", "America/Buenos_Aires", "America/Sao_Paulo", "America/Santiago",
        "America/Montevideo", "America/Asuncion", "America/La_Paz", "America/Punta_Arenas",
        "America/Campo_Grande", "America/Cuiaba",
        "Africa/Johannesburg", "Africa/Maputo", "Africa/Harare", "Africa/Lusaka", "Africa/Windhoek",
        "Africa/Gaborone", "Africa/Maseru", "Africa/Mbabane", "Africa/Blantyre",
        "Indian/Mauritius", "Indian/Reunion", "Indian/Antananarivo"
    )

    // Latitude and longitude of each zone's own city, for the zones where
    // most phones are and those far from 30 degrees, where the fallback is
    // furthest off.
    @Suppress("MagicNumber")
    private val ZONE_PLACES: Map<String, Pair<Double, Double>> = mapOf(
        // Europe
        "Europe/Oslo" to (59.91 to 10.75), "Arctic/Longyearbyen" to (78.22 to 15.65),
        "Europe/Stockholm" to (59.33 to 18.07), "Europe/Copenhagen" to (55.68 to 12.57),
        "Europe/Helsinki" to (60.17 to 24.94), "Atlantic/Reykjavik" to (64.15 to -21.94),
        "Atlantic/Faroe" to (62.01 to -6.77), "Europe/Tallinn" to (59.44 to 24.75),
        "Europe/Riga" to (56.95 to 24.11), "Europe/Vilnius" to (54.69 to 25.28),
        "Europe/London" to (51.51 to -0.13), "Europe/Dublin" to (53.35 to -6.26),
        "Europe/Amsterdam" to (52.37 to 4.90), "Europe/Brussels" to (50.85 to 4.35),
        "Europe/Luxembourg" to (49.61 to 6.13), "Europe/Paris" to (48.86 to 2.35),
        "Europe/Berlin" to (52.52 to 13.40), "Europe/Zurich" to (47.38 to 8.54),
        "Europe/Vienna" to (48.21 to 16.37), "Europe/Prague" to (50.08 to 14.44),
        "Europe/Warsaw" to (52.23 to 21.01), "Europe/Budapest" to (47.50 to 19.04),
        "Europe/Bratislava" to (48.15 to 17.11), "Europe/Ljubljana" to (46.06 to 14.51),
        "Europe/Zagreb" to (45.81 to 15.98), "Europe/Belgrade" to (44.79 to 20.45),
        "Europe/Bucharest" to (44.43 to 26.10), "Europe/Sofia" to (42.70 to 23.32),
        "Europe/Athens" to (37.98 to 23.73), "Europe/Istanbul" to (41.01 to 28.98),
        "Europe/Rome" to (41.90 to 12.50), "Europe/Madrid" to (40.42 to -3.70),
        "Europe/Lisbon" to (38.72 to -9.14), "Europe/Kiev" to (50.45 to 30.52),
        "Europe/Kyiv" to (50.45 to 30.52), "Europe/Minsk" to (53.90 to 27.57),
        "Europe/Moscow" to (55.76 to 37.62),
        // North America
        "America/New_York" to (40.71 to -74.01), "America/Toronto" to (43.65 to -79.38),
        "America/Chicago" to (41.88 to -87.63), "America/Denver" to (39.74 to -104.99),
        "America/Phoenix" to (33.45 to -112.07), "America/Los_Angeles" to (34.05 to -118.24),
        "America/Vancouver" to (49.28 to -123.12), "America/Edmonton" to (53.55 to -113.49),
        "America/Winnipeg" to (49.90 to -97.14), "America/Halifax" to (44.65 to -63.57),
        "America/St_Johns" to (47.56 to -52.71), "America/Anchorage" to (61.22 to -149.90),
        "America/Mexico_City" to (19.43 to -99.13), "Pacific/Honolulu" to (21.31 to -157.86),
        // South America
        "America/Sao_Paulo" to (-23.55 to -46.63), "America/Argentina/Buenos_Aires" to (-34.60 to -58.38),
        "America/Santiago" to (-33.45 to -70.67), "America/Bogota" to (4.71 to -74.07),
        "America/Lima" to (-12.05 to -77.04),
        // Asia
        "Asia/Kolkata" to (22.57 to 88.36), "Asia/Tokyo" to (35.68 to 139.69),
        "Asia/Seoul" to (37.57 to 126.98), "Asia/Shanghai" to (31.23 to 121.47),
        "Asia/Hong_Kong" to (22.32 to 114.17), "Asia/Singapore" to (1.35 to 103.82),
        "Asia/Bangkok" to (13.76 to 100.50), "Asia/Jakarta" to (-6.21 to 106.85),
        "Asia/Manila" to (14.60 to 120.98), "Asia/Dubai" to (25.20 to 55.27),
        "Asia/Karachi" to (24.86 to 67.01), "Asia/Tehran" to (35.69 to 51.39),
        "Asia/Jerusalem" to (31.77 to 35.21),
        // Oceania and Africa
        "Australia/Sydney" to (-33.87 to 151.21), "Australia/Melbourne" to (-37.81 to 144.96),
        "Australia/Brisbane" to (-27.47 to 153.03), "Australia/Perth" to (-31.95 to 115.86),
        "Pacific/Auckland" to (-36.85 to 174.76), "Africa/Johannesburg" to (-26.20 to 28.05),
        "Africa/Cairo" to (30.04 to 31.24), "Africa/Lagos" to (6.52 to 3.38),
        "Africa/Nairobi" to (-1.29 to 36.82)
    )
}
