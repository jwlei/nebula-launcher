package com.supernova.launcher.ui

import android.view.View
import android.widget.TextView
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.databinding.DialogDesktopGridBinding

// Nebula: what a screen reader hears from a minus and a plus. On their own
// they read as just "Decrease" and "Increase", with nothing to say what they
// change, and the value they moved went unspoken.
object StepperSpeech {

    // Named from their row: "Decrease Columns", "Increase Columns".
    fun name(down: View, up: View, @StringRes row: Int) = name(down, up, down.context.getString(row))

    fun name(down: View, up: View, row: CharSequence) {
        down.contentDescription = down.context.getString(R.string.a11y_decrease, row)
        up.contentDescription = up.context.getString(R.string.a11y_increase, row)
    }

    // The value beside a pair with no bar: a polite live region, so its new
    // text is read out after each step.
    fun live(value: TextView) {
        value.accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
    }

    // The grid dialog's two counts, its rows and its columns.
    fun grid(binding: DialogDesktopGridBinding) {
        name(binding.rowsDown, binding.rowsUp, R.string.grid_rows)
        name(binding.colsDown, binding.colsUp, R.string.grid_cols)
        live(binding.rowsValue)
        live(binding.colsValue)
    }

    // Sets a live value only when it changed: a live region can be announced
    // on any set, and a refresh that rewrites every value of a dialog would
    // read them all out after one step.
    fun show(value: TextView, text: CharSequence) {
        if (value.text.toString() != text.toString()) value.text = text
    }

    // A pair beside a bar. The bar reads out its own value when it is the
    // one moved, so a live value would be spoken twice; the value rides on
    // the buttons instead, as their state, which a screen reader reads out
    // when it changes on the button it is on.
    fun state(down: View, up: View, value: CharSequence) {
        ViewCompat.setStateDescription(down, value)
        ViewCompat.setStateDescription(up, value)
    }
}
