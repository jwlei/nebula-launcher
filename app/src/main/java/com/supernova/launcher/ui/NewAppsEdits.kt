package com.supernova.launcher.ui

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LaunchableApp
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.NewApps

// Nebula: what the drawer's New tab lists, and the edits of it (NewApps).
// Work apps are on the Work tab while there is one, as everywhere else.
internal fun LauncherViewModel.newApps(): List<LaunchableApp> {
    val keys = state.value.newApps
    if (keys.isEmpty()) return emptyList()
    val placed = NewApps.placed(drawerGroups(), allTabHidden())
    val work = workTabActive()
    return visibleApps().filter { app ->
        val key = hiddenKey(app)
        key in keys && key !in placed && !(work && app.work)
    }
}

internal fun LauncherViewModel.allTabHidden(): Boolean =
    DrawerTabSet.hidesAll(state.value.prefs, drawerTabGroups().isNotEmpty())

// What New apps go to offers and which of it is in force. An option is what is
// stored (DrawerExtras.newAppsTo). With All hidden, All is no option.
internal class NewAppsPick(
    private val prefs: LauncherPrefs,
    private val tabs: Map<String, String>,
    private val text: (Int) -> String
) {
    val options: List<String> =
        listOfNotNull(NewApps.DEFAULT.takeUnless { DrawerTabSet.hidesAll(prefs, tabs.isNotEmpty()) }) +
            NewApps.NEW_TAB + tabs.keys

    val current: String = DrawerExtras.of(prefs).newAppsTo.takeIf { it in options }
        ?: options.first()

    fun label(option: String): String = when (option) {
        NewApps.DEFAULT -> DrawerTabSet.allName(prefs, text)
        NewApps.NEW_TAB -> text(R.string.new_apps_tab_option)
        else -> tabs.getValue(option)
    }

    companion object {
        fun of(
            context: Context,
            viewModel: LauncherViewModel,
            prefs: LauncherPrefs = viewModel.state.value.prefs
        ) = NewAppsPick(prefs, viewModel.drawerTabGroups().associate { it.id to it.name }, context::getString)

        // From the New tab's menu, where there is no settings row.
        fun show(context: Context, viewModel: LauncherViewModel) {
            val pick = of(context, viewModel)
            val look = PickerLook.of(context, viewModel.state.value.prefs)
            PickSheet(look, context.getString(R.string.new_apps_to), pick.options.map(pick::label))
                .one(pick.options.indexOf(pick.current)) { at ->
                    viewModel.editDrawerExtras { copy(newAppsTo = pick.options[at]) }
                }
        }
    }
}
