package com.supernova.launcher.ui

import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.widget.SwitchCompat
import androidx.core.view.ViewCompat
import androidx.core.view.setPadding
import com.supernova.launcher.R
import com.supernova.launcher.databinding.ItemSettingGroupRowBinding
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

    // A row with its title and the picked choice, a tap away from a menu of
    // them all (ChoiceMenu, as Settings' rows). Each choice is its value and
    // the label's string (label turns it to text).
    fun <T> addChoice(
        title: Int,
        choices: List<Pair<T, Int>>,
        current: T,
        label: (Int) -> String = { activity.getString(it) },
        onPick: (T) -> Unit
    ) {
        val row = ItemSettingGroupRowBinding.inflate(activity.layoutInflater, column, false)
        val labels = choices.map { (_, text) -> label(text) }
        var picked = choices.indexOfFirst { it.first == current }.coerceAtLeast(0)
        row.groupRowIcon.visibility = android.view.View.GONE
        row.settingTitle.setText(title)
        row.groupRowValue.visibility = android.view.View.VISIBLE
        row.groupRowValue.text = labels.getOrNull(picked)
        row.groupRowChevron.setImageResource(R.drawable.ic_chevron_down)
        row.root.setOnClickListener { anchor ->
            ChoiceMenu.show(anchor, 0f, menuSurface(), labels, picked, alignToAnchorEnd = true) { index ->
                if (index == picked) return@show
                picked = index
                row.groupRowValue.text = labels[index]
                onPick(choices[index].first)
            }
        }
        column.addView(row.root)
    }

    // The menu in the card's colours, which are the theme's here.
    private fun menuSurface() = com.supernova.launcher.ui.theme.ResolvedSurface(
        activity.getColor(R.color.surface),
        activity.getColor(R.color.settingsText),
        com.supernova.launcher.ui.theme.CustomAccent.of(column),
        cornerRadiiDp = null
    )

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
            val shown = spec.format(value)
            row.settingValue.text = shown
            row.settingSeek.progress = (value - range.first) / step
            // Read out as the row shows it, not as a percent of the bar.
            ViewCompat.setStateDescription(row.settingSeek, shown)
            StepperSpeech.state(row.stepDown, row.stepUp, shown)
        }
        val title = label ?: activity.getString(spec.title)
        row.settingTitle.text = title
        row.settingSeek.contentDescription = title
        StepperSpeech.name(row.stepDown, row.stepUp, title)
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
        // The steppers take a touch a little around them too, short of the bar.
        TouchRoom.attach(row.root, others = { listOf(row.settingSeek) }) { listOf(row.stepDown, row.stepUp) }
        render()
        column.addView(row.root)
        return { next ->
            value = next.coerceIn(range)
            render()
        }
    }

    private companion object {
        const val SIDE_DP = 20
        const val SECTION_GAP_DP = 20
    }
}
