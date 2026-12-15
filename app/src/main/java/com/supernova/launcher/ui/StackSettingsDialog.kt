package com.supernova.launcher.ui

import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.dialog.MaterialAlertDialogBuilder
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.StackStyle
import com.supernova.launcher.data.WidgetStacks

// Nebula: a Widget stack's look and layout, from its hold menu. Each change
// shows on the stack at once; Save keeps it, Default saves the defaults, and
// Cancel puts the stack back as it was.
class StackSettingsDialog(
    private val activity: AppCompatActivity,
    private val viewModel: LauncherViewModel,
    private val widgets: WidgetController
) {
    private var style = StackStyle()

    fun show(item: LauncherItem) {
        val stack = widgets.stackView(item) ?: return
        val original = WidgetStacks.style(item)
        style = original
        fun preview() = widgets.styleStack(stack, style)

        val column = rows { preview() }

        var committed = false
        MaterialAlertDialogBuilder(activity)
            .setTitle(R.string.stack_settings)
            .setView(column.view)
            .setPositiveButton(R.string.save) { _, _ ->
                committed = true
                viewModel.setStackStyle(item.id, style)
            }
            .setNeutralButton(R.string.option_default) { _, _ ->
                committed = true
                widgets.styleStack(stack, StackStyle())
                viewModel.setStackStyle(item.id, StackStyle())
            }
            .setNegativeButton(R.string.cancel, null)
            .setOnDismissListener { if (!committed) widgets.styleStack(stack, original) }
            .showTracked()
            .window?.let { widgets.placeBeside(it, stack) }
    }

    // One row per setting, each previewing its change on the stack.
    private fun rows(preview: () -> Unit): DialogRows {
        val column = DialogRows(activity)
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
        return column
    }

    private companion object {
        const val ALPHA_STEP = 5
    }
}
