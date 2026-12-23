package com.supernova.launcher.ui

import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.gesture.ServiceState
import com.supernova.launcher.gesture.ServiceStep

// Nebula: runs the actions only the accessibility service can take: Recent
// apps, Quick settings, lock screen, power menu, screenshot. One asked for
// while the service is still connecting waits here (ServiceStep says when),
// and is dropped when the home screen leaves the front, Home is pressed or
// another action is asked for, so it never comes out of nowhere.
// Main thread only.
internal object ServiceActions {

    // Ends the wait under way and lets go of its activity; null with none.
    private var endWait: (() -> Unit)? = null

    private val leaving = setOf(Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP, Lifecycle.Event.ON_DESTROY)

    // act: the action itself, false when it did not happen.
    fun run(activity: ComponentActivity, act: () -> Boolean) {
        callOff()
        take(activity, connectedOr(ServiceState.MISSING), act)
    }

    fun callOff() {
        endWait?.invoke()
    }

    private fun take(activity: ComponentActivity, service: ServiceState, act: () -> Boolean) {
        when (ServiceStep.next(SupernovaAccessibilityService.isEnabled(activity), service)) {
            ServiceStep.RUN -> if (!act()) take(activity, ServiceState.REFUSED, act)
            ServiceStep.WAIT -> await(activity, act)
            ServiceStep.EXPLAIN -> PermissionPrompts.explainAccessibility(activity)
            ServiceStep.SAY_FAILED ->
                Toast.makeText(activity, R.string.service_action_failed, Toast.LENGTH_LONG).show()
        }
    }

    private fun connectedOr(otherwise: ServiceState): ServiceState =
        if (SupernovaAccessibilityService.service() != null) ServiceState.CONNECTED else otherwise

    // Until the service connects or the time is up, whichever is first.
    private fun await(activity: ComponentActivity, act: () -> Boolean) {
        val timer = Handler(Looper.getMainLooper())
        val goOn = {
            callOff()
            take(activity, connectedOr(ServiceState.NEVER_CAME), act)
        }
        // A Home press on the home screen pauses it too.
        val left = LifecycleEventObserver { _, event -> if (event in leaving) callOff() }
        endWait = {
            endWait = null
            timer.removeCallbacksAndMessages(null)
            SupernovaAccessibilityService.onConnected = null
            activity.lifecycle.removeObserver(left)
        }
        SupernovaAccessibilityService.onConnected = goOn
        activity.lifecycle.addObserver(left)
        timer.postDelayed(goOn, ServiceStep.WAIT_MS)
    }
}
