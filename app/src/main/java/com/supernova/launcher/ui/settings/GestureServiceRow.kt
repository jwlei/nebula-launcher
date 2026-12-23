package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.SupernovaAccessibilityService
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.gesture.GestureDefaults
import com.supernova.launcher.gesture.HomeButtonAction
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.ui.ActionNeeds
import com.supernova.launcher.ui.PermissionPrompts

// Nebula: the Gestures page's warning while a gesture is set to something
// only the accessibility service can do and the service is off. It names the
// gestures, which may be far down the page.
internal object GestureServiceRow {

    fun of(context: Context, explain: () -> Unit): SettingItem.Row = SettingItem.Row(
        R.string.gestures_need_accessibility,
        subtitle = { prefs ->
            val names = waiting(HomeScreens.onHome(prefs)).joinToString { context.getString(it) }
            context.getString(R.string.gestures_waiting_on_service, names)
        },
        onClick = explain,
        look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true),
        visibleIf = {
            PermissionPrompts.gesturesNeedAccessibility(HomeScreens.onHome(it)) &&
                !SupernovaAccessibilityService.isEnabled(context)
        }
    ).apply { describedBy(R.string.gestures_need_accessibility_summary) }

    // The gestures set to such an action, by name, and the Home button last.
    // prefs: as the home screen has them.
    fun waiting(prefs: LauncherPrefs): List<Int> {
        val gestures = GestureDefaults.decode(prefs.gestureBindings)
            .filterValues { ActionNeeds.service(it.action, prefs) }.keys.map { EnumLabels.of(it) }
        val home = HomeButtonAction.effective(prefs.homeButtonAction).action
        return gestures + listOfNotNull(R.string.group_home_button.takeIf { ActionNeeds.service(home, prefs) })
    }
}
