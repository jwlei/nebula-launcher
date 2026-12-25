package com.supernova.launcher.ui

// Nebula: an app that waits for an animation to end before it is started. It
// is started once at most, and never after it was called off.
internal class PendingLaunch {
    private var over = false

    fun callOff() {
        over = true
    }

    // Whether to start the app now.
    fun take(): Boolean = !over.also { over = true }
}
