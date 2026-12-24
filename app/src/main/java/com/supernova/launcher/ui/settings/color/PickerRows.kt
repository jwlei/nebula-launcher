package com.supernova.launcher.ui.settings.color

import android.content.Context
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.view.ViewCompat
import com.supernova.launcher.R
import com.supernova.launcher.ui.StepperSpeech
import com.supernova.launcher.ui.Steppers
import com.supernova.launcher.ui.TouchRoom
import com.supernova.launcher.ui.dp
import com.supernova.launcher.ui.settings.SliderCommit
import com.supernova.launcher.ui.textSizeOf

// Nebula: the colour pickers' labelled bars, one look for all of them
// (Opacity, Blur, a Blur panel's corners and margins): the name and its
// value on a line, the value at the end, over the bar between a minus and
// a plus, as a settings page's sliders are.
object PickerRows {

    const val STEPPER_DP = 40
    private const val GAP_DP = 12
    private const val STEPPER_PAD_DP = 10

    // The name and value line. value is kept by the caller to update.
    fun heading(context: Context, @StringRes title: Int, value: TextView): View = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        addView(
            TextView(context).apply {
                setText(title)
                setTextColor(context.getColor(R.color.textPrimary))
                textSizeOf(R.dimen.text_body)
            },
            LinearLayout.LayoutParams(0, WRAP, 1f)
        )
        value.setTextColor(context.getColor(R.color.textSecondary))
        value.textSizeOf(R.dimen.text_secondary)
        addView(value, LinearLayout.LayoutParams(WRAP, WRAP))
    }

    fun stepper(context: Context, @DrawableRes icon: Int, @StringRes description: Int): ImageButton =
        ImageButton(context).apply {
            setBackgroundResource(R.drawable.bg_step_circle)
            setImageResource(icon)
            // Nebula: the glyph's colour as a tint, so a sheet whose page it
            // doesn't read on swaps it as it does the text (SettingsInk).
            imageTintList = android.content.res.ColorStateList.valueOf(context.getColor(R.color.textPrimary))
            scaleType = ImageView.ScaleType.FIT_CENTER
            val pad = context.dp(STEPPER_PAD_DP)
            setPadding(pad, pad, pad, pad)
            contentDescription = context.getString(description)
        }

    fun bar(context: Context, down: View, bar: View, up: View): LinearLayout = LinearLayout(context).apply {
        gravity = Gravity.CENTER_VERTICAL
        val size = context.dp(STEPPER_DP)
        addView(down, LinearLayout.LayoutParams(size, size))
        addView(bar, LinearLayout.LayoutParams(0, WRAP, 1f))
        addView(up, LinearLayout.LayoutParams(size, size))
    }

    class Range(@StringRes val title: Int, val max: Int, val start: Int)

    // A whole row on a SeekBar: label shows a value, move hears each one
    // (live while the finger or a held stepper is still on it). A screen
    // reader hears the value as label shows it, and a change made without a
    // finger (a screen reader, a key) is saved once the bar rests.
    fun seek(context: Context, range: Range, label: (Int) -> String, move: (value: Int, live: Boolean) -> Unit): Seek {
        val title = range.title
        val start = range.start
        val value = TextView(context)
        val seek = SeekBar(context).apply {
            max = range.max
            progress = start
            contentDescription = context.getString(title)
        }
        val down = stepper(context, R.drawable.ic_step_minus, R.string.stepper_decrease)
        val up = stepper(context, R.drawable.ic_step_plus, R.string.stepper_increase)
        StepperSpeech.name(down, up, title)
        val spoken = { progress: Int ->
            val text = label(progress)
            ViewCompat.setStateDescription(seek, text)
            StepperSpeech.state(down, up, text)
        }
        val moved = { live: Boolean ->
            value.text = label(seek.progress)
            move(seek.progress, live)
        }
        var tracking = false
        seek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                spoken(progress)
                if (!fromUser) return
                moved(true)
                // No finger on it, so no release to save on.
                if (!tracking) SliderCommit.later(bar) { moved(false) }
            }

            override fun onStartTrackingTouch(bar: SeekBar) {
                tracking = true
            }

            override fun onStopTrackingTouch(bar: SeekBar) {
                tracking = false
                moved(false)
            }
        })
        Steppers.bar(down, seek, -1, settle = { moved(false) }) { moved(true) }
        Steppers.bar(up, seek, 1, settle = { moved(false) }) { moved(true) }
        value.text = label(start)
        spoken(start)
        val row = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            addView(heading(context, title, value))
            addView(
                bar(context, down, seek, up),
                LinearLayout.LayoutParams(MATCH, WRAP).apply { topMargin = context.dp(GAP_DP) / 2 }
            )
        }
        // The steppers take a touch a little around them too, short of the bar.
        TouchRoom.attach(row, others = { listOf(seek) }) { listOf(down, up) }
        return Seek(row, seek, value, label)
    }

    // A seek row, and what moves it from outside.
    class Seek(
        val view: LinearLayout,
        val bar: SeekBar,
        private val value: TextView,
        private val label: (Int) -> String
    ) {
        fun show(progress: Int) {
            bar.progress = progress
            value.text = label(progress)
        }

        // A line under the bar, null for none.
        fun note(@StringRes text: Int?) {
            if (text != null) view.addView(noteLine(view.context, text))
        }
    }

    fun noteLine(context: Context, @StringRes text: Int): TextView = TextView(context).apply {
        setText(text)
        setTextColor(context.getColor(R.color.textSecondary))
        textSizeOf(R.dimen.text_secondary)
    }

    private const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    private const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
}
