package com.jwlei.nebula.ui.settings

import android.view.View
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.updatePadding
import com.jwlei.nebula.databinding.ActivitySettingsBinding

// Nebula: the settings screen between the system's bars and over the keyboard.
internal class SettingsFrame(
    private val binding: ActivitySettingsBinding,
    // The room beside the content's column on a wide screen.
    private val gutter: (Insets) -> Int
) {
    // The side insets go on these, not on the root. Each one's design padding
    // is kept: insets come again on every change, and a padding set is absolute.
    private val columns = listOf(
        binding.settingsToolbar, binding.settingsTabs, binding.previewFrame, binding.rootSearch,
        binding.settingsRecycler, binding.tabPreview, binding.groupsPane, binding.smartPane
    ).map(::Padded)

    private class Padded(val view: View) {
        val left = view.paddingLeft
        val right = view.paddingRight
        val bottom = view.paddingBottom
    }

    fun fit(insets: WindowInsetsCompat) {
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        // The 3-button bar's height, and 0 for a gesture handle, which taps
        // pass through.
        val buttons = insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom
        val room = NavRoom.of(bars.bottom, buttons)
        // The status bar's is the root's: the main lists hide the toolbar,
        // and their titles would ride up under the clock.
        binding.root.updatePadding(top = bars.top, bottom = room.screen)
        val column = gutter(bars)
        for (part in columns) {
            part.view.updatePadding(left = part.left + bars.left + column, right = part.right + bars.right + column)
        }
        // The keyboard covers the list rather than resize the window: its last
        // rows, a search's results, scroll up above it.
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        for (part in columns) {
            when (part.view) {
                binding.settingsRecycler -> part.view.updatePadding(bottom = part.bottom + room.listEnd(keyboard))
                binding.groupsPane, binding.smartPane -> part.view.updatePadding(bottom = part.bottom + room.lists)
            }
        }
    }
}

// Who keeps clear of the navigation bar at the screen's foot, in px.
// Navigation buttons get a strip of their own under the page, so rows never
// scroll behind them (#322); a gesture handle has the rows run under it, and
// the lists only keep their last row clear of it.
internal data class NavRoom(val screen: Int, val lists: Int) {

    // What the list keeps clear at its end with the keyboard up: as much of
    // it as reaches over the list, past the strip under it.
    fun listEnd(keyboard: Int): Int = maxOf(lists, keyboard - screen)

    companion object {
        // buttons: the part of the bar that taps don't pass through.
        fun of(bar: Int, buttons: Int): NavRoom {
            val strip = buttons.coerceAtMost(bar)
            return NavRoom(screen = strip, lists = bar - strip)
        }
    }
}
