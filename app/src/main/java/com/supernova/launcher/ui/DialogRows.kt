package com.supernova.launcher.ui

import android.widget.LinearLayout
import android.widget.ScrollView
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

// Nebula: the rows of a settings dialog that previews as it changes (Stack
// settings, Clock style): chips for a choice, a switch, a stepped slider.
// Each row calls back on every change; the dialog decides what Save keeps.
class DialogRows(private val activity: AppCompatActivity) {

    private val column = LinearLayout(activity).apply {
        orientation = LinearLayout.VERTICAL
        setPadding(activity.dp(SIDE_DP))
    }

    // What goes in the dialog: the rows, scrolling when they don't fit.
    val view: ScrollView = ScrollView(activity).apply { addView(column) }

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

    // A settings slider over its range, in steps, with its value and steppers.
    fun addSlider(spec: SliderSpec, current: Int, onChange: (Int) -> Unit) {
        val range = spec.range
        val step = spec.step
        val row = ItemSettingSliderBinding.inflate(activity.layoutInflater, column, false)
        var value = current
        fun render() {
            row.settingValue.text = spec.format(value)
            row.settingSeek.progress = (value - range.first) / step
        }
        row.settingTitle.setText(spec.title)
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
    }
}
