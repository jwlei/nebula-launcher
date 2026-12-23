package com.supernova.launcher.gesture

// Nebula: where the accessibility service stands when an action needs it.
internal enum class ServiceState {
    CONNECTED,

    // Not there, and not waited for.
    MISSING,

    // Waited for, and it did not come.
    NEVER_CAME,

    // It was there, and Android turned the action down.
    REFUSED
}

// Nebula: what to do about an action only the accessibility service can take
// (ui/ServiceActions). Switched on is not the same as connected: Android
// connects the service a moment after the launcher's process starts (a boot,
// an update, another app's action). The user is only asked to turn on what
// is off.
internal enum class ServiceStep {
    RUN,
    WAIT,
    EXPLAIN,
    SAY_FAILED;

    companion object {
        // Long enough for a launcher that is just starting, short enough that
        // the action still answers the gesture that asked for it.
        const val WAIT_MS = 2_500L

        fun next(enabled: Boolean, service: ServiceState): ServiceStep = when {
            service == ServiceState.CONNECTED -> RUN
            !enabled -> EXPLAIN
            service == ServiceState.MISSING -> WAIT
            else -> SAY_FAILED
        }
    }
}
