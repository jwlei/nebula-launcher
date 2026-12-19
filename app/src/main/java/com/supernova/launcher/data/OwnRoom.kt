package com.supernova.launcher.data

import kotlinx.serialization.Serializable

// Nebula: one widget's own room, in dp, above it, below it and at its sides:
// its margin out from it in its cells (LauncherItem.widgetMargins) or its
// padding in from its edges to what it shows (BlurPanelConfig.padding).
// Each side left null is the Widgets surface's (ui/theme/WidgetRoom).
@Serializable
data class OwnRoom(val top: Int? = null, val bottom: Int? = null, val side: Int? = null) {

    fun isEmpty(): Boolean = top == null && bottom == null && side == null

    // None set is none at all, stored as null.
    fun orNull(): OwnRoom? = takeUnless { it.isEmpty() }

    fun bounded(min: Int, max: Int): OwnRoom =
        OwnRoom(top?.coerceIn(min, max), bottom?.coerceIn(min, max), side?.coerceIn(min, max))

    companion object {
        // One amount for every side, as a widget's Margin and a look's
        // padding were before the sides came apart; null for none.
        fun all(dp: Int?): OwnRoom? = dp?.let { OwnRoom(it, it, it) }
    }
}

// Nebula: a widget's own margins: its sides as set, else the one Margin it
// had from before on all three; null follows the Widgets surface.
val LauncherItem.ownMargins: OwnRoom?
    get() = widgetMargins ?: OwnRoom.all(widgetPadding)
