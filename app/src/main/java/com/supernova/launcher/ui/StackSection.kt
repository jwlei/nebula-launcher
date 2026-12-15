package com.supernova.launcher.ui

import androidx.appcompat.app.AppCompatActivity
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.StackStyle
import com.supernova.launcher.data.WidgetStacks

// Nebula: a Widget stack's section of its Style screen: its look and layout.
// Each change shows on the stack at once, and so in the screen's preview;
// Save keeps it, Default saves the defaults, and Back puts the stack back.
class StackSection(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val widgets: WidgetController,
    private val item: LauncherItem,
    private val stack: WidgetStackView
) : StyleSection {

    private val original: StackStyle = WidgetStacks.style(item)
    private var style: StackStyle = original

    override val title: CharSequence = activity.getString(R.string.widget_stack_title)

    private fun preview() = widgets.styleStack(stack, style)

    override fun addRows(rows: DialogRows) = addTo(rows, ::preview)

    override fun save() = viewModel.setStackStyle(item.id, style)

    override fun reset() {
        widgets.styleStack(stack, StackStyle())
        viewModel.setStackStyle(item.id, StackStyle())
    }

    override fun cancel() = widgets.styleStack(stack, original)

    // One row per setting, each previewing its change on the stack.
    private fun addTo(column: DialogRows, preview: () -> Unit) {
        column.addChoice(
            R.string.stack_swipe,
            listOf(false to R.string.stack_swipe_sideways, true to R.string.stack_swipe_up_down),
            style.vertical
        ) { style = style.copy(vertical = it); preview() }
        column.addChoice(
            R.string.stack_indicator,
            listOf(
                StackStyle.Indicator.DOTS to R.string.stack_indicator_foot,
                StackStyle.Indicator.DOTS_TOP to R.string.stack_indicator_top,
                StackStyle.Indicator.NONE to R.string.stack_indicator_none
            ),
            style.indicator
        ) { style = style.copy(indicator = it); preview() }
        column.addChoice(
            R.string.stack_auto_turn,
            StackStyle.AUTO_TURN_CHOICES.map { it to it },
            style.autoTurnSeconds,
            label = { seconds ->
                if (seconds == 0) {
                    activity.getString(R.string.stack_auto_turn_off)
                } else {
                    activity.getString(R.string.stack_auto_turn_s, seconds)
                }
            }
        ) { style = style.copy(autoTurnSeconds = it); preview() }
        val percent = { value: Int -> activity.getString(R.string.opacity_percent, value) }
        column.addSlider(
            SliderSpec(R.string.stack_background, 0..StackStyle.MAX_ALPHA, ALPHA_STEP, percent),
            style.backgroundAlpha
        ) { style = style.copy(backgroundAlpha = it); preview() }
        column.addSlider(
            SliderSpec(R.string.stack_padding, 0..StackStyle.MAX_PADDING_DP, 1) {
                activity.getString(R.string.padding_dp_value, it)
            },
            style.paddingDp
        ) { style = style.copy(paddingDp = it); preview() }
    }

    private companion object {
        const val ALPHA_STEP = 5
    }
}
