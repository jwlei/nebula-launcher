package com.supernova.launcher.widget.own

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.os.Build
import android.os.Process
import com.supernova.launcher.runLogged
import java.time.Instant
import java.time.ZoneId

// Nebula: today's time in each app, for the Screen time widget, counted from
// the phone's own record of which app was in front when (usage access).
// Nothing is kept: it is read again each time the widget is drawn.
object ScreenTime {

    // An app came to the front (shown) or left it; screenOff ends whatever
    // was in front, for a record that never says the app left.
    data class Use(val packageName: String, val atMs: Long, val kind: Kind)

    enum class Kind { SHOWN, LEFT, SCREEN_OFF }

    // Each app's time in front between from and to, most first. An app in
    // front before `from` counts from there; one still in front, up to `to`.
    fun totals(uses: List<Use>, fromMs: Long, toMs: Long, skip: Set<String> = emptySet()): List<Pair<String, Long>> {
        val tally = Tally(fromMs)
        uses.sortedBy { it.atMs }.forEach { use ->
            val at = use.atMs.coerceIn(fromMs, toMs)
            when (use.kind) {
                Kind.SHOWN -> tally.shown(use.packageName, at)
                Kind.LEFT -> tally.left(use.packageName, at)
                Kind.SCREEN_OFF -> tally.closeAll(at)
            }
        }
        tally.closeAll(toMs)
        return tally.total.filter { it.key !in skip && it.value >= MIN_SHOWN_MS }
            .toList().sortedWith(compareByDescending<Pair<String, Long>> { it.second }.thenBy { it.first })
    }

    // The count as the record is read: which apps are in front, since when.
    private class Tally(private val fromMs: Long) {
        val total = HashMap<String, Long>()
        private val shownAt = HashMap<String, Long>()

        // The apps the record has a start for: a first "left" with none
        // before it was in front since before the day began.
        private val begun = HashSet<String>()

        // An app's screens in front at once: its next is shown as, or just
        // before, the one it replaces leaves.
        private val screens = HashMap<String, Int>()

        fun shown(app: String, at: Long) {
            begun += app
            shownAt.putIfAbsent(app, at)
            screens[app] = (screens[app] ?: 0) + 1
        }

        fun left(app: String, at: Long) {
            if (begun.add(app)) shown(app, fromMs)
            val still = (screens[app] ?: 0) - 1
            if (still > 0) screens[app] = still else close(app, at)
        }

        fun closeAll(at: Long) = shownAt.keys.toList().forEach { close(it, at) }

        private fun close(app: String, at: Long) {
            val start = shownAt.remove(app) ?: return
            screens.remove(app)
            total[app] = (total[app] ?: 0L) + (at - start).coerceAtLeast(0L)
        }
    }

    fun granted(context: Context): Boolean {
        val ops = context.getSystemService(AppOpsManager::class.java) ?: return false
        val op = AppOpsManager.OPSTR_GET_USAGE_STATS
        val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ops.unsafeCheckOpNoThrow(op, Process.myUid(), context.packageName)
        } else {
            // Android 9 has only this one.
            @Suppress("DEPRECATION")
            ops.checkOpNoThrow(op, Process.myUid(), context.packageName)
        }
        return mode == AppOpsManager.MODE_ALLOWED
    }

    // Since midnight, without Nebula itself: the home screen is no app's time.
    fun today(context: Context, now: Long = System.currentTimeMillis()): List<Pair<String, Long>> {
        val zone = ZoneId.systemDefault()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        val midnight = today.atStartOfDay(zone).toInstant().toEpochMilli()
        val uses = runLogged("read app usage for the widget") { read(context, midnight, now) }.getOrNull().orEmpty()
        return totals(uses, midnight, now, skip = setOf(context.packageName))
    }

    private fun read(context: Context, fromMs: Long, toMs: Long): List<Use> {
        val events = context.getSystemService(UsageStatsManager::class.java)?.queryEvents(fromMs, toMs)
        val event = UsageEvents.Event()
        return buildList {
            while (events?.getNextEvent(event) == true) {
                val kind = when (event.eventType) {
                    UsageEvents.Event.ACTIVITY_RESUMED -> Kind.SHOWN
                    UsageEvents.Event.ACTIVITY_PAUSED -> Kind.LEFT
                    UsageEvents.Event.SCREEN_NON_INTERACTIVE, UsageEvents.Event.DEVICE_SHUTDOWN -> Kind.SCREEN_OFF
                    else -> null
                }
                if (kind != null) add(Use(event.packageName.orEmpty(), event.timeStamp, kind))
            }
        }
    }

    // Hours and minutes of a time, whole minutes.
    fun hoursAndMinutes(ms: Long): Pair<Int, Int> {
        val minutes = (ms / MINUTE_MS).toInt()
        return minutes / MINUTES_PER_HOUR to minutes % MINUTES_PER_HOUR
    }

    private const val MINUTE_MS = 60_000L
    private const val MINUTES_PER_HOUR = 60
    // A glimpse on the way past is no use of an app.
    private const val MIN_SHOWN_MS = 1_000L
}
