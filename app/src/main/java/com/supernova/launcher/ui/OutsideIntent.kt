package com.supernova.launcher.ui

import android.content.Intent
import android.os.Bundle
import com.supernova.launcher.Diagnostics

// Nebula: the intent of an activity other apps can start, made safe to read.
// Each of those calls this first (ExportedActivitiesTest checks), whether it
// reads extras itself or not: before Android 13, Android looks for one of its
// own in the intent when the activity finishes.
//
// An extra can be an object of a class Nebula doesn't have. Before Android 13
// the first look at any extra unpacks them all, and throws on that one. From
// Android 13 each object stays packed until something asks for it by its key:
// only a read of an object still needs its own guard (PinRequestActivity), as
// a String or a yes/no asked for there comes back empty.
//
// So the extras are unpacked here and not read one by one, which would build
// every object a stranger sent, and open the Bundle a swipe Home brings
// before AppReturn does.
object OutsideIntent {

    // One that can't be unpacked takes the rest with it: which of them came
    // before it is chance. The intent stays the same one, with its action,
    // data and flags.
    @Suppress("TooGenericExceptionCaught")
    fun unpack(intent: Intent) {
        try {
            // Any name will do: looking for it is what unpacks them.
            intent.hasExtra("")
        } catch (failure: RuntimeException) {
            Diagnostics.caught("unpack another app's extras", failure)
            intent.replaceExtras(Bundle())
        }
    }
}
