package com.supernova.launcher.ui

import android.os.SystemClock
import android.view.View
import android.view.inputmethod.InputMethodManager

// Nebula: asks for the keyboard on the search window's field until the input
// method takes the request. One ask, a frame after the focus, was dropped when
// search was opened right as the launcher came back from an app: the window
// had no focus yet, so the field was not the one being served, and the window
// stood open and focused with no keyboard (Supernova #705). The drawer's field
// has its own, older retry (DrawerController.showKeyboard).
internal class KeyboardAsk(private val field: View, private val wanted: () -> Boolean) {

    enum class Step { STOP, WAIT, ASK }

    private var triesLeft = 0
    private var deadline = 0L
    private val attempt = Runnable { attempt() }

    fun start() {
        cancel()
        triesLeft = TRIES
        deadline = SystemClock.uptimeMillis() + FOCUS_WAIT_MS
        field.post(attempt)
    }

    fun cancel() {
        triesLeft = 0
        field.removeCallbacks(attempt)
    }

    private fun attempt() {
        val imm = field.context.getSystemService(InputMethodManager::class.java)
        val step = step(
            wanted = imm != null && wanted() && field.hasFocus(),
            windowFocused = field.hasWindowFocus(),
            triesLeft = triesLeft,
            pastDeadline = SystemClock.uptimeMillis() > deadline
        )
        when (step) {
            Step.STOP -> triesLeft = 0
            Step.WAIT -> field.postDelayed(attempt, RETRY_MS)
            Step.ASK -> {
                triesLeft--
                val last = triesLeft == 0
                // An explicit request, as a tap on the field makes. The last
                // try asks whatever isActive says, for a phone that never
                // reports the field as served.
                val shown = (imm!!.isActive(field) || last) && imm.showSoftInput(field, 0)
                if (!shown && !last) field.postDelayed(attempt, RETRY_MS)
            }
        }
    }

    companion object {
        const val TRIES = 10
        const val RETRY_MS = 50L
        const val FOCUS_WAIT_MS = 1500L

        // What one attempt does. Waiting for the window's focus spends no
        // try, as how long that takes is the phone's business, but it ends
        // at the deadline.
        fun step(wanted: Boolean, windowFocused: Boolean, triesLeft: Int, pastDeadline: Boolean): Step = when {
            !wanted || triesLeft <= 0 -> Step.STOP
            windowFocused -> Step.ASK
            pastDeadline -> Step.STOP
            else -> Step.WAIT
        }
    }
}
