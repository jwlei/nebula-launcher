package com.supernova.launcher.feed

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import com.supernova.launcher.runLogged
import com.supernova.launcher.widget.CalendarEvents
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

// Upcoming-events card: CalendarContract.Instances now -> +7d, top 5. Behind
// the READ_CALENDAR runtime permission; without it the card renders an
// in-card grant state (NeedsPermission) instead of silently vanishing. A
// ContentObserver refreshes the list while shown; everything unregisters on
// hidden.
class CalendarCardSource(
    private val context: Context,
    private val scope: CoroutineScope
) : CardSource<CalendarCardSource.CalendarState> {

    sealed class CalendarState {
        object NeedsPermission : CalendarState()
        data class Events(val events: List<CalendarEvents.Event>) : CalendarState()
    }

    override val state = MutableStateFlow<CalendarState?>(null)

    private var shown = false
    private var observerRegistered = false
    private var queryJob: Job? = null

    private val observer = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) = requery()
    }

    private fun granted(): Boolean =
        context.checkSelfPermission(Manifest.permission.READ_CALENDAR) ==
            PackageManager.PERMISSION_GRANTED

    override fun onShown() {
        if (shown) return
        shown = true
        if (!granted()) {
            state.value = CalendarState.NeedsPermission
            return
        }
        runLogged("watch calendar") {
            context.contentResolver.registerContentObserver(
                CalendarContract.Instances.CONTENT_URI, true, observer
            )
            observerRegistered = true
        }
        requery()
    }

    override fun onHidden() {
        if (!shown) return
        shown = false
        queryJob?.cancel()
        queryJob = null
        if (observerRegistered) {
            observerRegistered = false
            runCatching { context.contentResolver.unregisterContentObserver(observer) }
        }
        state.value = null
    }

    // Nebula: the home screen away with the feed open, and back: the events are
    // read again then, and the same ones are no news.
    fun pause() {
        if (!observerRegistered) return
        observerRegistered = false
        runCatching { context.contentResolver.unregisterContentObserver(observer) }
    }

    fun resume() {
        if (shown && !observerRegistered && granted()) refresh()
    }

    // Re-check after an in-card grant: the permission result arrives while
    // the feed is still open, so shown-state must be able to upgrade itself.
    fun refresh() {
        if (!shown) return
        if (!granted()) {
            state.value = CalendarState.NeedsPermission
            return
        }
        if (!observerRegistered) {
            runLogged("watch calendar") {
                context.contentResolver.registerContentObserver(
                    CalendarContract.Instances.CONTENT_URI, true, observer
                )
                observerRegistered = true
            }
        }
        requery()
    }

    private fun requery() {
        if (!shown) return
        queryJob?.cancel()
        queryJob = scope.launch {
            val events = withContext(Dispatchers.IO) { queryUpcoming() }
            if (shown) state.value = CalendarState.Events(events)
        }
    }

    // Nebula: read as the Calendar widget's are, an event's end included,
    // which opening the right one of a repeating event takes.
    private fun queryUpcoming(): List<CalendarEvents.Event> = CalendarEvents.upcoming(context).take(MAX_EVENTS)

    private companion object {
        const val MAX_EVENTS = 5
    }
}
