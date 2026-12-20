package com.supernova.launcher.modes

import com.supernova.launcher.data.LauncherModel
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.SearchBarConfig
import com.supernova.launcher.ui.SearchBarPlacement
import com.supernova.launcher.ui.isShown

// Nebula: the home search bar placed freely is two things kept in step: its
// setting (the bar's placement WIDGET, in the settings) and its piece (an
// item of the home screen, HomePiece.BAR). The setting leads: a placement
// picked in Settings puts the piece on the page or takes it off, and a
// layout that came in whole without the piece (an import, a screen started
// over) gets it. The piece leads only where it was taken off the page, or
// put back, by hand: that turns the bar off, or on. A step lands a state or
// two later, and asked for twice does nothing the second time.
object BarPieceSync {

    // wants: the setting has a shown bar free on the home screen.
    // has: the home screen that shows holds its piece.
    data class Seen(val wants: Boolean, val has: Boolean) {
        val agreed: Boolean get() = wants == has
    }

    enum class Step {
        NONE,
        // The setting led: the piece goes on the page, or comes off it.
        ADD_PIECE,
        REMOVE_PIECE,
        // The piece led: the bar is turned off, or set free and on.
        BAR_OFF,
        BAR_FREE
    }

    // The bar is the grid home screen's: a style with its own search has none.
    fun seen(prefs: LauncherPrefs, model: LauncherModel): Seen? {
        if (HomeScreens.mode(prefs) != LauncherMode.GRID) return null
        val bar = SearchBarConfig.decode(prefs.searchBarConfig).desktop
        val free = SearchBarPlacement.fromName(bar.placement) == SearchBarPlacement.WIDGET
        return Seen(wants = bar.isShown && free, has = model.items.any { it.homePiece == HomePiece.BAR })
    }

    // byHand: where the piece was just put by hand (true on the page, false
    // off it), until the setting has followed; null when it wasn't.
    fun next(now: Seen, byHand: Boolean?): Step = when {
        now.agreed -> Step.NONE
        byHand == now.has -> if (now.has) Step.BAR_FREE else Step.BAR_OFF
        now.wants -> Step.ADD_PIECE
        else -> Step.REMOVE_PIECE
    }

    // The setting has followed the hand: nothing is left of it to lead.
    fun settled(now: Seen, byHand: Boolean?): Boolean = now.agreed && byHand == now.has
}
