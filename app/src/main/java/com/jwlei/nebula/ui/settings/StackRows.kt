package com.jwlei.nebula.ui.settings

import com.jwlei.nebula.R
import com.jwlei.nebula.data.StackStyle
import com.jwlei.nebula.data.WidgetStacks
import com.jwlei.nebula.ui.StackOrderSheet

// Nebula: a Widget stack's rows on the page of the widget it shows: which
// way it turns, its dots, its turning by itself, its background and its
// padding. Kept on the stack's item, which the home screen draws again.
internal class StackRows(private val held: HeldWidget, private val rows: HeldRows) {

    private fun style(): StackStyle = held.item()?.let(WidgetStacks::style) ?: StackStyle()

    private fun set(next: StackStyle) = held.viewModel.setStackStyle(held.target.itemId, next)

    fun reset() {
        if (held.stacked()) set(StackStyle())
    }

    // Shown while it is a stack, which the layout says once it is read.
    fun rows(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.widget_stack_all),
        SettingItem.Row(R.string.stack_order, onClick = ::order).blockedWhen(held.locked),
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
    ).onEach { row ->
        // A stack placed with one widget so far has no order yet.
        val least = if (row.title == R.string.stack_order) 2 else 1
        row.hiddenWhen { dependsOn(R.string.widget_stack_all, !held.stacked() || count() < least) }
    }

    private fun count(): Int = held.item()?.let(WidgetStacks::of).orEmpty().size

    private fun order() {
        held.item()?.let { StackOrderSheet(held.context, held.viewModel, it).show() }
    }

    private fun turnLabel(seconds: Int): String = if (seconds == 0) {
        held.context.getString(R.string.stack_auto_turn_off)
    } else {
        held.context.getString(R.string.stack_auto_turn_s, seconds)
    }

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
