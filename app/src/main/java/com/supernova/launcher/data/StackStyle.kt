package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: a Widget stack's look and layout (LauncherItem.stackStyle), set in
// its hold menu's Stack settings and drawn by ui/WidgetStackView.
@Serializable
data class StackStyle(
    // Which way a swipe turns it.
    val vertical: Boolean = false,
    val indicator: Indicator = Indicator.DOTS,
    // A panel behind the widgets, in the widgets' panel colour; 0 is none.
    val backgroundAlpha: Int = 0,
    // Room between the stack's edge and its widgets, in dp.
    val paddingDp: Int = 0,
    // Turns to the next widget by itself this often while in view; 0 is off.
    val autoTurnSeconds: Int = 0
) {
    enum class Indicator { DOTS, DOTS_TOP, NONE }

    // Out-of-range values (an edited backup) come back inside the ranges.
    fun bounded(): StackStyle = copy(
        backgroundAlpha = backgroundAlpha.coerceIn(0, MAX_ALPHA),
        paddingDp = paddingDp.coerceIn(0, MAX_PADDING_DP),
        autoTurnSeconds = autoTurnSeconds.takeIf { it in AUTO_TURN_CHOICES } ?: 0
    )

    companion object {
        const val MAX_ALPHA = 100
        const val MAX_PADDING_DP = 24
        val AUTO_TURN_CHOICES = listOf(0, 5, 10, 30, 60)
    }
}

// Nebula: per-widget content zoom (LauncherItem.widgetScale).
object WidgetScale {
    const val MIN = 50
    const val MAX = 200
    const val STEP = 5
    const val NONE = 100

    fun percent(item: LauncherItem): Int = item.widgetScale ?: NONE

    // Snapped to the step, inside the range; 100 is stored as null.
    fun stored(percent: Int?): Int? =
        percent?.let { (it / STEP * STEP).coerceIn(MIN, MAX) }?.takeIf { it != NONE }
}
