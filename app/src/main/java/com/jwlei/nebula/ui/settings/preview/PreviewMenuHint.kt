package com.jwlei.nebula.ui.settings.preview

import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.MenuHintLook

// Nebula: whether the long-press menu's preview has less room than its rows
// take. All of them show, until its Scroll hint or the hint's style is
// changed: a menu with nothing past its edge has no hint to show. The next
// other change brings the rest of the rows back. And which of the page's rows
// changed the menu's look, for the page to have the preview open.
internal class PreviewMenuHint {

    private var last: LauncherPrefs? = null

    var shown = false
        private set

    // The title of the row changed just now, 0 for none that shows in the
    // preview alone.
    var changedRow = 0
        private set

    // Menu animation is the row changed last, on this visit to the page.
    var animates = false
        private set

    // Show locked actions was changed just now: the menu is shown as it is while
    // locked, until settle.
    var locked = false
        private set

    fun settle() {
        locked = false
    }

    // prefs: what the preview is to draw now, null for another page's.
    fun follow(prefs: LauncherPrefs?) {
        val before = last
        last = prefs
        changedRow = if (before == null || prefs == null) 0 else {
            looks.firstOrNull { (_, look) -> look(before) != look(prefs) }?.first ?: 0
        }
        when {
            before == null || prefs == null -> {
                shown = false
                animates = false
                locked = false
            }
            before != prefs -> {
                shown = MenuHintLook.of(before) != MenuHintLook.of(prefs)
                animates = changedRow == R.string.menu_animation
                locked = changedRow == R.string.popup_locked_rows
            }
        }
    }

    private companion object {
        val looks = listOf<Pair<Int, (LauncherPrefs) -> Any>>(
            R.string.popup_locked_rows to { it.menu.lockedLook },
            R.string.menu_hint to { DrawerExtras.of(it).menuScrollHint },
            R.string.menu_hint_look to { DrawerExtras.of(it).menuHintLook },
            R.string.menu_animation to { DrawerExtras.of(it).menuAnimation },
            R.string.popup_shape to { it.menu.popupStyle },
            R.string.popup_arrow to { DrawerExtras.of(it).menuArrow },
            R.string.menu_context_at to { DrawerExtras.of(it).menuContextAt },
            R.string.menu_context_divider to { DrawerExtras.of(it).menuContextDivider },
            R.string.popup_group_shortcuts to { it.menu.popupGroupShortcuts },
            R.string.popup_card_bg to { it.menu.popupCardBg },
            R.string.popup_action_icons to { it.menu.popupActionIcons }
        )
    }
}
