package com.jwlei.nebula.ui

import android.app.Activity
import android.app.Application
import com.jwlei.nebula.ActivityEvents

// Nebula: tells when the user has gone on to something that isn't Nebula, an
// app, a notification, App info or the recent apps, however they went there:
// none of its screens is left on show. Between two of its own, the home screen
// and Settings say, the next one starts before the last one stops.
internal object NebulaLeft {

    private val shown = ScreensShown()
    private val told = LinkedHashSet<() -> Unit>()

    fun watch(app: Application) = app.registerActivityLifecycleCallbacks(object : ActivityEvents() {
        override fun onActivityStarted(activity: Activity) = shown.started()

        override fun onActivityStopped(activity: Activity) {
            if (shown.stopped(remade = activity.isChangingConfigurations)) told.toList().forEach { it() }
        }
    })

    fun tell(listener: () -> Unit) {
        told += listener
    }

    fun forget(listener: () -> Unit) {
        told -= listener
    }
}

// How many of Nebula's screens are on show. Pure, for tests.
internal class ScreensShown {
    private var count = 0

    fun started() {
        count++
    }

    // True when that was the last one; not one that is made anew in its place.
    fun stopped(remade: Boolean): Boolean {
        count--
        return count == 0 && !remade
    }
}
