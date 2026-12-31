package com.jwlei.nebula.ui.backdrop

// Nebula: how far a capture of the screen has come (ScreenCapture): the user
// is asked, the service that Android wants for it starts, and it runs until it
// is stopped. The start takes a moment, in which the user may leave: a capture
// that comes then is not used. Nor may the service be stopped in that moment,
// as Android ends an app whose foreground service goes before it has shown its
// notification: stop() only calls the capture off then. Pure, for tests.
internal class CaptureSteps {

    private enum class Step { OFF, ASKING, STARTING, CALLED_OFF, RUNNING }

    private var step = Step.OFF

    val running: Boolean get() = step == Step.RUNNING

    // Whether to ask: once, until there is an answer.
    fun ask(): Boolean {
        if (step != Step.OFF) return false
        step = Step.ASKING
        return true
    }

    // A new try, by hand or for a new wallpaper: an ask closed by a Home press
    // never answered.
    fun forgetAsk() {
        if (step == Step.ASKING) step = Step.OFF
    }

    fun declined() {
        step = Step.OFF
    }

    fun allowed() {
        step = Step.STARTING
    }

    // The service has answered: whether its capture is to be used. One that
    // isn't still has to be stopped, if it was given at all.
    fun started(given: Boolean, inFront: Boolean): Boolean {
        val wanted = step == Step.STARTING && given && inFront
        step = if (given) Step.RUNNING else Step.OFF
        return wanted
    }

    // Whether there is a capture to end now, and its service with it.
    fun stop(): Boolean {
        val was = step
        step = when (was) {
            Step.RUNNING -> Step.OFF
            Step.STARTING -> Step.CALLED_OFF
            else -> was
        }
        return was == Step.RUNNING
    }
}
