package com.supernova.launcher.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.supernova.launcher.R
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.UnlockLasts
import com.supernova.launcher.runLogged
import com.supernova.launcher.ui.AppLock
import com.supernova.launcher.ui.LauncherViewModel

// Nebula: the apps kept out of sight, on one page in two cards that stay
// apart: hidden apps, which only leave the lists, and private apps, which
// sit behind the phone's lock (AppLock). Linked from App drawer and Search.
class HiddenAppsPage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions,
    private val indexApps: IndexAppsRows
) {

    fun section(): SettingsSection = SettingsSection(
        R.string.hidden_private_apps,
        hidden() + private() + listOfNotNull(privateSpaceNote())
    )

    // Its link on App drawer and Search: how many of each.
    fun link(): SettingItem = SettingItem.SectionLink(
        R.string.hidden_private_apps,
        icon = R.drawable.ic_settings_private,
        subtitle = { summary() },
        onClick = { actions.openSection(R.string.hidden_private_apps) }
    )

    fun summary(): CharSequence {
        val hidden = viewModel.state.value.apps.count(viewModel::isAppHidden)
        val private = viewModel.lockedAppsForCard().size
        return context.getString(R.string.hidden_private_count, hidden, private)
    }

    private fun hidden(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.hidden_apps),
        SettingItem.Row(
            R.string.choose_hidden_apps,
            subtitle = { _ ->
                val count = viewModel.state.value.apps.count(viewModel::isAppHidden)
                if (count == 0) {
                    context.getString(R.string.option_none)
                } else {
                    context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                }
            },
            onClick = actions.editHiddenApps
        ).searchableBy(R.string.hidden_apps),
        SettingItem.Toggle(
            R.string.hidden_apps_in_search,
            get = { it.searchHiddenApps },
            set = { viewModel.set(Pref.searchHiddenApps, it) },
            subtitle = R.string.search_hidden_apps_summary
        ).searchableBy(R.string.search_hidden_apps),
        indexApps.alwaysHidden(),
        note(R.string.hidden_apps_note)
    )

    private fun private(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.locked_apps),
        SettingItem.Row(
            R.string.no_screen_lock,
            subtitle = { context.getString(R.string.locked_apps_no_screen_lock) },
            onClick = {
                runLogged("open security settings") { context.startActivity(Intent(Settings.ACTION_SECURITY_SETTINGS)) }
            },
            visibleIf = { !AppLock.hasScreenLock(context) },
            look = SettingItem.RowLook(icon = R.drawable.ic_settings_warn, warn = true)
        ),
        SettingItem.Row(
            R.string.choose_private_apps,
            subtitle = { _ ->
                val count = viewModel.lockedAppsForCard().size
                if (count == 0) {
                    context.getString(R.string.option_none)
                } else {
                    context.resources.getQuantityString(R.plurals.custom_icon_apps, count, count)
                }
            },
            onClick = actions.editLockedApps
        ).searchableBy(R.string.locked_apps),
        SettingItem.Toggle(
            R.string.private_apps_in_search,
            get = { it.privateAppsInSearch },
            set = { viewModel.set(Pref.privateAppsInSearch, it) },
            subtitle = R.string.private_apps_in_search_summary
        ),
        SettingsCatalogue.Rows(context, viewModel, actions).choice(
            R.string.unlock_lasts, UnlockLasts.entries, { it.unlockLasts }, ::label
        ) { viewModel.set(Pref.unlockLasts, it) },
        note(R.string.private_apps_note)
    )

    // Android's own private space is another thing, with a lock of its own.
    private fun privateSpaceNote(): SettingItem? =
        note(R.string.private_space_note).takeIf { viewModel.appCatalog().hasPrivateSpace() }?.leadingCard()

    private fun note(text: Int): SettingItem = SettingItem.Row(
        0,
        onClick = {},
        titleText = context.getString(text),
        look = SettingItem.RowLook(role = SettingItem.RowRole.NOTICE, end = 0)
    )

    private fun label(lasts: UnlockLasts): Int = when (lasts) {
        UnlockLasts.LEAVE_HOME -> R.string.unlock_lasts_leave_home
        UnlockLasts.MINUTE -> R.string.unlock_lasts_minute
        UnlockLasts.FIVE_MINUTES -> R.string.unlock_lasts_five_minutes
        UnlockLasts.EVERY_TIME -> R.string.unlock_lasts_every_time
    }
}
