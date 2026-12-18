package com.supernova.launcher.onboarding

// Nebula: a first run left part way (Home pressed over it, the screen gone)
// comes back on the step it was left on, not on Welcome over a home screen
// half set up. The step is kept on this device (StoreKeys.onboardingStep)
// until the first run finishes, and the home screen hands it to the run it
// opens as EXTRA_STEP. A Quick start never keeps or reads it.
internal object OnboardingResume {

    const val EXTRA_STEP = "first_run_step"

    // The step a run opens on when it has no saved state of its own: the one
    // handed to a first run, while it is a step at all; else the first.
    fun openingStep(handed: Int, rerun: Boolean, steps: IntRange): Int =
        if (!rerun && handed in steps) handed else steps.first

    // A Quick start left without Done after a choice was tapped: the choices
    // stay, and the person is told the setup from before is in Automatic
    // backups, which the run wrote as it opened.
    fun tellsOfBackup(rerun: Boolean, changed: Boolean, done: Boolean): Boolean = rerun && changed && !done
}
