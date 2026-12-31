package com.jwlei.nebula.ui

import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.gesture.GestureAction

// Nebula: the action picker's groups, each with its actions in the order every
// picker lists them (a gesture's, the Home button's, an icon's), whatever
// order its own list has.
internal enum class ActionGroup(@StringRes val title: Int, val actions: List<GestureAction>) {
    HOME(
        R.string.settings_section_home,
        listOf(
            // A folder's own swipe: its first app or the folder, right under Nothing.
            GestureAction.LAUNCH_FOLDER_ITEM,
            GestureAction.OPEN_FOLDER,
            // An icon's menu, or edit mode from the home screen.
            GestureAction.LONG_PRESS,
            GestureAction.OPEN_DRAWER,
            GestureAction.OPEN_SEARCH,
            GestureAction.INDEX_SEARCH,
            GestureAction.VOICE_SEARCH,
            GestureAction.OPEN_FEED,
            GestureAction.DEFAULT_PAGE,
            GestureAction.JUMP_TO_PAGE,
            GestureAction.OPEN_CHOSEN_FOLDER,
            GestureAction.DESKTOP_PREVIEWS,
            GestureAction.TOGGLE_DOCK,
            GestureAction.EXPAND_DOCK,
            GestureAction.TOGGLE_STATUS_BAR,
            GestureAction.LOCKED_APPS,
            GestureAction.PRIVATE_SPACE,
            GestureAction.OPEN_SETTINGS
        )
    ),
    PHONE(
        R.string.action_group_phone,
        listOf(
            GestureAction.EXPAND_NOTIFICATIONS,
            GestureAction.QUICK_SETTINGS,
            GestureAction.RECENTS,
            GestureAction.LOCK_SCREEN,
            GestureAction.POWER_MENU,
            GestureAction.SCREENSHOT,
            GestureAction.FLASHLIGHT,
            GestureAction.OPEN_CAMERA,
            GestureAction.SHOW_ALARMS,
            GestureAction.ASSISTANT
        )
    ),
    SOUND(
        R.string.action_group_sound,
        listOf(
            GestureAction.MEDIA_PLAY_PAUSE,
            GestureAction.MEDIA_NEXT,
            GestureAction.MEDIA_PREVIOUS,
            GestureAction.VOLUME_PANEL
        )
    );

    companion object {
        // The groups that have any of offered, each with those it has.
        fun of(offered: List<GestureAction>): List<Pair<ActionGroup, List<GestureAction>>> =
            entries.map { it to it.actions.filter(offered::contains) }.filter { it.second.isNotEmpty() }
    }
}
