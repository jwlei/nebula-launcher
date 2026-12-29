package com.jwlei.nebula.widget

import android.app.PendingIntent
import android.content.IntentSender
import android.os.Build
import android.os.Parcel
import android.view.View
import android.widget.Toast
import com.jwlei.nebula.R
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.ui.OpenDialogs
import com.jwlei.nebula.ui.PackageLock
import com.jwlei.nebula.ui.PillToast

// Nebula: a private app's widget opens the app after the phone's lock, as
// its icon does, in the profile the widget is from. What the widget shows
// stays as it is, and so do its buttons that open no screen (play, a tick).
internal object WidgetTapLock {

    // True when it took over: the lock is asked for, and `start` runs after
    // it. Its failure is caught here then (the app may have withdrawn the tap
    // while the prompt was up); before it, the framework catches it.
    fun guard(widget: View?, sender: IntentSender, start: () -> Unit): Boolean {
        val activity = widget?.let(::activityAround)
        if (activity == null || !mayOpenScreen(sender)) return false
        val open = {
            runLogged("open a private app from its widget", start).onFailure {
                PillToast.makeText(activity, R.string.action_app_unavailable, Toast.LENGTH_SHORT).show()
            }
            Unit
        }
        return PackageLock.guardPackage(activity, sender.creatorPackage, open, user = sender.creatorUserHandle)
    }

    // The launcher around the widget, for the prompt to stand on. Read from
    // the views it sits in, as its own context is never an activity
    // (WidgetController.createWidgetHostView).
    private fun activityAround(widget: View) =
        generateSequence(widget) { it.parent as? View }.firstNotNullOfOrNull { OpenDialogs.ownerOf(it.context) }

    // An IntentSender doesn't say what it starts; the PendingIntent it came
    // from does, on Android 12 and later, and both parcel as the same one
    // binder. Not known, it counts as a screen: asked once too often, never
    // once too few.
    private fun mayOpenScreen(sender: IntentSender): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return true
        return runCatching {
            val tap = pendingOf(sender)
            tap == null || !(tap.isBroadcast || tap.isService || tap.isForegroundService)
        }.getOrDefault(true)
    }

    private fun pendingOf(sender: IntentSender): PendingIntent? {
        val parcel = Parcel.obtain()
        return try {
            IntentSender.writeIntentSenderOrNullToParcel(sender, parcel)
            parcel.setDataPosition(0)
            PendingIntent.readPendingIntentOrNullFromParcel(parcel)
        } finally {
            parcel.recycle()
        }
    }
}
