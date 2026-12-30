package com.jwlei.nebula.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.widget.Toast
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.jwlei.nebula.R

// A search bar's Google Lens button. Lens is a part of the Google app, which
// closes it again at once unless it is started for a result: that is how it
// learns who asked. It gives no reason when it won't open, so an answer that
// comes straight back is read as a no, and the next way in is tried
// (LensAnswers).
object LensSearch {

    private val answers = LensAnswers()
    private var door = 0
    private var openedAt = 0L

    // Whether the launcher has been out of sight since: something was drawn
    // over all of it, which a way in that won't open never gets to.
    private var covered = false
    private val coverWatch = LifecycleEventObserver { _, event ->
        if (event == Lifecycle.Event.ON_STOP) covered = true
    }

    fun start(context: Context) {
        val activity = PackageLock.activityOf(context) ?: return
        // The Google app may be a private one.
        val first = doors(activity).firstOrNull()
        if (first == null || !PackageLock.guardStart(activity, first) { open(activity, 0) }) open(activity, 0)
    }

    // The launcher's onActivityResult. True when the answer was Lens's.
    fun answered(activity: Activity, requestCode: Int): Boolean {
        if (requestCode != REQUEST) return false
        val openForMs = SystemClock.elapsedRealtime() - openedAt
        if (answers.refused(door, openForMs, covered)) open(activity, door + 1)
        return true
    }

    private fun open(activity: Activity, from: Int) {
        val doors = doors(activity)
        (activity as? LifecycleOwner)?.lifecycle?.addObserver(coverWatch)
        covered = false
        openedAt = SystemClock.elapsedRealtime()
        door = (from until doors.size).firstOrNull { at ->
            runCatching { activity.startActivityForResult(doors[at], REQUEST) }.isSuccess
        } ?: return PillToast.makeText(activity, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
    }

    // The Google app's way in for other apps, its link for web pages, then
    // the Lens app some phones have. That one's own flags would open it apart
    // from the launcher, which counts as an answer at once.
    private fun doors(context: Context): List<Intent> = listOfNotNull(
        Intent(Intent.ACTION_VIEW, "google://lens".toUri()).setPackage(GOOGLE_APP),
        Intent(Intent.ACTION_VIEW, "googleapp://lens".toUri()).setPackage(GOOGLE_APP),
        context.packageManager.getLaunchIntentForPackage(LENS_APP)?.setFlags(0)
    )

    private const val GOOGLE_APP = "com.google.android.googlequicksearchbox"
    private const val LENS_APP = "com.google.ar.lens"

    // Below the numbers registerForActivityResult hands out (from 0x10000).
    private const val REQUEST = 0x1E5
}

// Whether an answer was a no or somebody going back, which look the same: both
// come with nothing. A way in that has once stayed open is no longer doubted,
// for as long as the launcher runs, so a quick Back from it opens no other.
internal class LensAnswers {

    private val opens = mutableSetOf<Int>()

    // covered: whether the launcher went out of sight behind it.
    fun refused(door: Int, openForMs: Long, covered: Boolean): Boolean {
        if (openForMs >= if (covered) REFUSED_WITHIN_MS else SURELY_OPEN_MS) opens += door
        return door !in opens && !covered && openForMs < REFUSED_WITHIN_MS
    }

    private companion object {
        const val REFUSED_WITHIN_MS = 1000L

        // Not seen to cover the launcher, it may only have been slow to say no.
        const val SURELY_OPEN_MS = 5000L
    }
}
