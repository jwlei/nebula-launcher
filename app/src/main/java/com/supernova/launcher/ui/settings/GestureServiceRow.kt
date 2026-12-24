package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.Gesture
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.ActionNeeds

// Nebula: the Gestures page's warning while a gesture is set to something
// only the accessibility service can do and the service is off. It names the
// gestures, which may be far down the page.
internal object GestureServiceRow {

    // pages: how many home pages there are now (FeedSwipe).
    fun of(context: Context, pages: () -> Int, explain: () -> Unit): SettingItem.Row {
        val taken = listOf(Gesture.SWIPE_LEFT, Gesture.SWIPE_RIGHT)
            .associateWith { FeedSwipe.reason(context, it, pages) }
        fun names(prefs: LauncherPrefs): List<Int> =
            waiting(HomeScreens.onHome(prefs)) { gesture -> taken[gesture]?.invoke(prefs) != null }
        return SettingItem.Row(
            R.string.gestures_need_accessibility,
            subtitle = { prefs ->
                val names = names(prefs).joinToString { context.getString(it) }
                context.getString(R.string.gestures_waiting_on_service, names)
            },
            onClick = explain,
            look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
            visibleIf = { names(it).isNotEmpty() && !SupernovaAccessibilityService.isEnabled(context) }
        ).apply { describedBy(R.string.gestures_need_accessibility_summary) }
    }

    // The gestures set to such an action, named as their rows are, and the
    // Home button last. prefs: as the home screen has them. taken: a swipe
    // that never runs its action, its row greyed (FeedSwipe).
    fun waiting(prefs: LauncherPrefs, taken: (Gesture) -> Boolean = { false }): List<Int> {
        val gestures = GestureDefaults.decode(prefs.gestureBindings)
            .filterValues { ActionNeeds.service(it.action, prefs) }.keys
            .filterNot(taken).map { GestureTitles.of(it) }
        val home = HomeButtonAction.effective(prefs.homeButtonAction).action
        return gestures + listOfNotNull(R.string.group_home_button.takeIf { ActionNeeds.service(home, prefs) })
    }
}
