package com.supernova.launcher.onboarding

import android.content.Context
import android.view.View
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ActivityOnboardingBinding
import com.supernova.launcher.ui.SpokenRole

// Nebula: the wizard for a screen reader. Its buttons are texts drawn as
// buttons, its progress is a bar of drawn segments, and the steps' own
// controls lie under the welcome page, where they were read out first.
internal object OnboardingSpeech {

    fun buttons(binding: ActivityOnboardingBinding) {
        val welcome = binding.onboardingWelcome
        listOf(
            welcome.welcomeGetStarted, welcome.welcomeImport, welcome.welcomePrivacy,
            binding.onboardingSkip, binding.onboardingNext
        ).forEach(SpokenRole::button)
    }

    // A density tile's name, which stands in for what is in it: its grid
    // goes into it, "Roomy, 4 × 5", or the grid is never said.
    fun grid(context: Context, label: Int, cols: Int, rows: Int): String = context.getString(
        R.string.a11y_named, context.getString(label), context.getString(R.string.onboarding_grid_size, cols, rows)
    )

    // A step shown: on the welcome page the steps' Previous, Skip and Next
    // are out of sight and out of reach; on a step, where it is in words,
    // and a screen reader goes on from its title rather than from Next.
    // steps: the bar's parts. The last page has none of its own, and is said
    // as the bar shows it there: full.
    fun step(binding: ActivityOnboardingBinding, step: Int, steps: Int) {
        val welcome = step == 0
        binding.onboardingFlow.importantForAccessibility =
            if (welcome) View.IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS else View.IMPORTANT_FOR_ACCESSIBILITY_AUTO
        if (welcome) return
        binding.onboardingProgress.contentDescription =
            binding.root.context.getString(R.string.a11y_step_of, step.coerceAtMost(steps), steps)
        SpokenRole.readFrom(binding.onboardingTitle)
    }
}
