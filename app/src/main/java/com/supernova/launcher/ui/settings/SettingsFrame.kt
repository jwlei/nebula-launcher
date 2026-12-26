package com.supernova.launcher.ui.settings

import android.view.View
import android.view.Window
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.isVisible
import androidx.core.view.updatePadding
import com.supernova.launcher.databinding.ActivitySettingsBinding
import com.supernova.launcher.ui.theme.ContrastRatio

// Nebula: the settings screen between the system's bars, with its tab bar at
// the foot (SettingsTabBar). The tabs belong to the two main lists; a section
// page gives their room to its list, and Back leads to them (#283).
internal class SettingsFrame(
    private val window: Window,
    private val binding: ActivitySettingsBinding,
    // The room beside the content's column on a wide screen.
    private val gutter: (Insets) -> Int
) {
    private val tabs = binding.settingsTabs

    // The side insets go on these, not on the root, so the tab bar's own
    // background still reaches the window's edges past a landscape cutout.
    // Each one's design padding is kept: insets come again on every change,
    // and a padding set is absolute.
    private val columns = listOf(
        binding.settingsToolbar, binding.whatsNewBox, binding.rootTitle, binding.previewFrame, binding.rootSearch,
        binding.settingsRecycler, binding.tabPreview, binding.groupsPane
    ).map(::Padded)
    private val bar = Padded(tabs)

    private class Padded(val view: View) {
        val left = view.paddingLeft
        val right = view.paddingRight
        val bottom = view.paddingBottom
    }

    private var pageColor = 0

    init {
        // The keyboard's room is counted from the tab bar, whose height can
        // land after the insets that ask for it.
        tabs.addOnLayoutChangeListener { _, _, top, _, bottom, _, oldTop, _, oldBottom ->
            if (bottom - top != oldBottom - oldTop) ViewCompat.requestApplyInsets(binding.root)
        }
    }

    // What an Undo bar sits above: the tabs, while they show.
    val undoAnchor: View?
        get() = tabs.takeIf { it.isVisible }

    fun fit(insets: WindowInsetsCompat) {
        val bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
        // The 3-button bar's height, and 0 for a gesture handle, which taps
        // pass through.
        val buttons = insets.getInsets(WindowInsetsCompat.Type.tappableElement()).bottom
        val room = NavRoom.of(bars.bottom, buttons, tabsShown = tabs.isVisible)
        // The status bar's is the root's: the main lists hide the toolbar,
        // and their title would ride up under the clock.
        binding.root.updatePadding(top = bars.top, bottom = room.screen)
        val column = gutter(bars)
        for (part in columns) {
            part.view.updatePadding(left = part.left + bars.left + column, right = part.right + bars.right + column)
        }
        bar.view.updatePadding(
            left = bar.left + bars.left, right = bar.right + bars.right, bottom = bar.bottom + room.tabs
        )
        // The keyboard covers the list rather than resize the window: its last
        // rows, a search's results, scroll up above it.
        val keyboard = insets.getInsets(WindowInsetsCompat.Type.ime()).bottom
        val listEnd = room.listEnd(keyboard, tabBar = if (tabs.isVisible) tabs.height else 0)
        for (part in columns) {
            when (part.view) {
                binding.settingsRecycler -> part.view.updatePadding(bottom = part.bottom + listEnd)
                binding.groupsPane -> part.view.updatePadding(bottom = part.bottom + room.lists)
            }
        }
    }

    fun showTabs(shown: Boolean) {
        if (tabs.isVisible == shown) return
        tabs.isVisible = shown
        ViewCompat.requestApplyInsets(binding.root)
        readNavButtons()
    }

    fun wear(page: Int, text: Int, card: Int) {
        pageColor = page
        tabs.wear(page, text, card)
        readNavButtons()
    }

    // The navigation buttons read against what they sit on: the tab bar on
    // the two main lists, the page on a section (#364).
    private fun readNavButtons() {
        val under = if (tabs.isVisible) tabs.plate else pageColor
        WindowCompat.getInsetsController(window, binding.root).isAppearanceLightNavigationBars =
            ContrastRatio.isLight(under)
    }
}

// Who keeps clear of the navigation bar at the screen's foot, in px. The tab
// bar takes it where it shows. A section page has none: navigation buttons
// get a strip of their own under the page, so rows never scroll behind them
// (#322); a gesture handle has the rows run under it, and the lists only keep
// their last row clear of it.
internal data class NavRoom(val screen: Int, val tabs: Int, val lists: Int) {

    // What the list keeps clear at its end with the keyboard up: as much of
    // it as reaches over the list, past the strip and the tab bar (its height,
    // 0 where it is gone) under it.
    fun listEnd(keyboard: Int, tabBar: Int): Int = maxOf(lists, keyboard - screen - tabBar)

    companion object {
        // buttons: the part of the bar that taps don't pass through.
        fun of(bar: Int, buttons: Int, tabsShown: Boolean): NavRoom {
            if (tabsShown) return NavRoom(screen = 0, tabs = bar, lists = 0)
            val strip = buttons.coerceAtMost(bar)
            return NavRoom(screen = strip, tabs = 0, lists = bar - strip)
        }
    }
}
