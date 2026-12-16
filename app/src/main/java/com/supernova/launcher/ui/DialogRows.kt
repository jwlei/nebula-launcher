package com.supernova.launcher.ui

import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.setPadding
import com.google.android.material.chip.Chip
import com.google.android.material.chip.ChipGroup
import com.supernova.launcher.databinding.ItemSettingSliderBinding

// A stepped slider: its title, range, step and how a value reads.
class SliderSpec(val title: Int, val range: IntRange, val step: Int, val format: (Int) -> String)

// Nebula: the rows of a widget's settings (WidgetOptionsScreen): chips for a
// choice, a switch, a stepped slider. Each row calls back on every change;
// the screen decides what Save keeps.
class DialogRows(private val activity: AppCompatActivity) {

    // The rows, for the screen to put where they scroll.
    val column = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(activity.dp(SIDE_DP), 0, activity.dp(SIDE_DP), activity.dp(SIDE_DP))
    }

    // A heading and one chip per choice, one of them always picked. Each
    // choice is its value and the label's string (label turns it to text).
    fun <T> addChoice(
        title: Int,
        choices: List<Pair<T, Int>>,
        current: T,
        label: (Int) -> String = { activity.getString(it) },
        onPick: (T) -> Unit
    ) {
        addHeading(title)
        val group = ChipGroup(activity).apply {
            isSingleSelection = true
            isSelectionRequired = true
        }
        choices.forEach { (value, text) ->
            group.addView(Chip(activity).apply {
                this.text = label(text)
                isCheckable = true
                isChecked = value == current
                setOnClickListener { if (isChecked) onPick(value) }
            })
        }
        column.addView(group)
    }

    // SwitchCompat, as the rest of the app: the launcher's theme is Material
    // Components, and Material 3's MaterialSwitch throws on being built in it.
    fun addSwitch(title: Int, current: Boolean, onChange: (Boolean) -> Unit) {
        column.addView(SwitchCompat(activity).apply {
            setText(title)
            isChecked = current
            setOnCheckedChangeListener { _, checked -> onChange(checked) }
        })
    }

    // A section's title, larger than a row's, with room above it.
    fun addSection(title: CharSequence) {
        column.addView(TextView(activity).apply {
            text = title
            setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Headline6)
            setPadding(0, activity.dp(SECTION_GAP_DP), 0, 0)
        })
    }

    // Any view of the setting's own (a colour picker), full width.
    fun addView(view: android.view.View) = column.addView(view)

    // A settings slider over its range, in steps, with its value and steppers.
    // label: the row's title in place of the spec's. Returns the way to set
    // its value from outside, without a call back (another target's value).
    fun addSlider(
        spec: SliderSpec,
        current: Int,
        label: CharSequence? = null,
        onChange: (Int) -> Unit
    ): (Int) -> Unit {
        val range = spec.range
        val step = spec.step
        val row = ItemSettingSliderBinding.inflate(activity.layoutInflater, column, false)
        var value = current
        fun render() {
            row.settingValue.text = spec.format(value)
            row.settingSeek.progress = (value - range.first) / step
        }
        row.settingTitle.text = label ?: activity.getString(spec.title)
        row.settingSeek.max = (range.last - range.first) / step
        row.settingSeek.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, progress: Int, fromUser: Boolean) {
                if (!fromUser) return
                value = range.first + progress * step
                render()
                onChange(value)
            }

            override fun onStartTrackingTouch(bar: SeekBar) = Unit

            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
        fun nudge(delta: Int): Boolean {
            val target = (value + delta * step).coerceIn(range)
            if (target == value) return false
            value = target
            render()
            onChange(value)
            return true
        }
        Steppers.hold(row.stepDown, { nudge(-1) })
        Steppers.hold(row.stepUp, { nudge(1) })
        render()
        column.addView(row.root)
        return { next ->
            value = next.coerceIn(range)
            render()
        }
    }

    private fun addHeading(title: Int) {
        column.addView(TextView(activity).apply {
            setText(title)
            setTextAppearance(com.google.android.material.R.style.TextAppearance_MaterialComponents_Subtitle2)
            setPadding(0, activity.dp(GAP_DP), 0, 0)
        })
    }

    private companion object {
        const val SIDE_DP = 20
        const val GAP_DP = 12
        const val SECTION_GAP_DP = 20
    }
}
