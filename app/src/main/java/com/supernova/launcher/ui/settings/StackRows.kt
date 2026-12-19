package com.supernova.launcher.ui.settings

import com.supernova.launcher.R
import com.supernova.launcher.data.StackStyle
import com.supernova.launcher.data.WidgetStacks

// Nebula: a Widget stack's rows on the page of the widget it shows: which
// way it turns, its dots, its turning by itself, its background and its
// padding. Kept on the stack's item, which the home screen draws again.
internal class StackRows(private val held: HeldWidget, private val rows: HeldRows) {

    private fun style(): StackStyle = held.item()?.let(WidgetStacks::style) ?: StackStyle()

    private fun set(next: StackStyle) = held.viewModel.setStackStyle(held.target.itemId, next)

    fun reset() {
        if (shown()) set(StackStyle())
    }

    private fun shown(): Boolean = held.item()?.let(WidgetStacks::isStack) == true

    // Shown while it is a stack, which the layout says once it is read.
    fun rows(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.widget_stack_title),
        rows.choice(R.string.stack_swipe, SWIPES, { style().vertical }) { set(style().copy(vertical = it)) },
        rows.choice(R.string.stack_indicator, INDICATORS, { style().indicator }) {
            set(style().copy(indicator = it))
        },
        rows.choiceText(
            R.string.stack_auto_turn, StackStyle.AUTO_TURN_CHOICES, ::turnLabel, { style().autoTurnSeconds }
        ) { set(style().copy(autoTurnSeconds = it)) },
        rows.slider(R.string.stack_background, BACKGROUNDS, { style().backgroundAlpha }, rows::percent) {
            set(style().copy(backgroundAlpha = it))
        },
        rows.slider(R.string.stack_padding, 0..StackStyle.MAX_PADDING_DP, { style().paddingDp }, rows::dp) {
            set(style().copy(paddingDp = it))
        }
    ).onEach { row -> row.hiddenWhen { notStack.takeUnless { shown() } } }

    private fun turnLabel(seconds: Int): String = if (seconds == 0) {
        held.context.getString(R.string.stack_auto_turn_off)
    } else {
        held.context.getString(R.string.stack_auto_turn_s, seconds)
    }

    private val notStack = SettingItem.HiddenBy(R.string.widget_stack_title, SettingItem.HiddenBy.Needs.OTHER)

    private companion object {
        const val ALPHA_STEP = 5
        val BACKGROUNDS = 0..StackStyle.MAX_ALPHA step ALPHA_STEP
        val SWIPES = listOf(false to R.string.stack_swipe_sideways, true to R.string.stack_swipe_up_down)
        val INDICATORS = listOf(
            StackStyle.Indicator.DOTS to R.string.stack_indicator_foot,
            StackStyle.Indicator.DOTS_TOP to R.string.stack_indicator_top,
            StackStyle.Indicator.NONE to R.string.stack_indicator_none
        )
    }
}
