package com.supernova.launcher.onboarding

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.widget.TextView
import androidx.core.view.isVisible
import com.supernova.launcher.HomeRole
import com.supernova.launcher.R

// Nebula: the last step's ask to be the home app, and what the step says
// about it. A no used to end the first run without a word, on a home screen
// that Home then left for the old launcher. Now the run stays on its last
// step and says so; the button asks again, and "Try it without" under it is
// the way on. Android stops showing its question after two noes, so the
// second ask opens its list of home apps, which always opens. Android 9 has
// no question at all, only its Default apps page, so the step says which row
// to tap there before the first ask.
internal class HomeAsk {

    var declined = false
        private set

    private var note: TextView? = null

    fun request(context: Context): Intent? =
        if (declined) HomeRole.homeSettingsIntent() else HomeRole.requestIntent(context)

    // The answer came back to the run that asked. True for a no, which the
    // step's line then tells of.
    fun wasDeclined(context: Context): Boolean {
        declined = HomeRole.isNeeded(context)
        note?.let(::show)
        return declined
    }

    // The step's line, made with the step.
    fun bind(view: TextView) {
        note = view
        // A no changes the line and where the button leads: said as it changes.
        view.accessibilityLiveRegion = android.view.View.ACCESSIBILITY_LIVE_REGION_POLITE
        show(view)
    }

    private fun show(view: TextView) {
        val app = view.context.applicationInfo.loadLabel(view.context.packageManager)
        val lines = lines(declined, Build.VERSION.SDK_INT < Build.VERSION_CODES.Q)
        view.text = lines.joinToString(" ") { view.context.getString(it, app) }
        view.isVisible = lines.isNotEmpty()
    }

    fun save(out: Bundle) = out.putBoolean(KEY_DECLINED, declined)

    fun restore(saved: Bundle?) {
        declined = saved?.getBoolean(KEY_DECLINED, false) ?: false
    }

    companion object {
        private const val KEY_DECLINED = "home_declined"

        // What the line says: that the answer was no, then where the button
        // leads when that is not Android's own question.
        fun lines(declined: Boolean, noQuestion: Boolean): List<Int> = listOfNotNull(
            R.string.onboarding_home_declined.takeIf { declined },
            when {
                noQuestion -> R.string.onboarding_home_hint_default_apps
                declined -> R.string.onboarding_home_hint_list
                else -> null
            }
        )
    }
}
