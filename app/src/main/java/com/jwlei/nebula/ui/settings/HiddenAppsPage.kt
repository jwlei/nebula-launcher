package com.jwlei.nebula.ui.settings

import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.jwlei.nebula.R
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.UnlockLasts
import com.jwlei.nebula.runLogged
import com.jwlei.nebula.ui.AppLock
import com.jwlei.nebula.ui.LauncherViewModel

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
            get = { it.search.searchHiddenApps },
            set = { viewModel.set(Pref.searchHiddenApps, it) },
            subtitle = R.string.search_hidden_apps_summary
        ).searchableBy(R.string.search_hidden_apps),
        // Never greyed by the switch over it: Search by index goes by it too.
        SettingItem.Toggle(
            R.string.search_hidden_badge,
            get = { it.search.searchHiddenBadge },
            set = { viewModel.set(Pref.searchHiddenBadge, it) },
            subtitle = R.string.search_hidden_badge_summary
        ).nested(),
        indexApps.alwaysHidden(),
        noticeRow(context.getString(R.string.hidden_apps_note))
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
            get = { it.privacy.privateAppsInSearch },
            set = { viewModel.set(Pref.privateAppsInSearch, it) },
            subtitle = R.string.private_apps_in_search_summary
        ),
        SettingsCatalogue.Rows(context, viewModel, actions).choice(
            R.string.unlock_lasts, UnlockLasts.entries, { it.privacy.unlockLasts }, ::label
        ) { viewModel.set(Pref.unlockLasts, it) },
        noticeRow(context.getString(R.string.private_apps_note))
    )

    // Android's own private space is another thing, with a lock of its own.
    private fun privateSpaceNote(): SettingItem? =
        noticeRow(context.getString(R.string.private_space_note))
            .takeIf { viewModel.appCatalog().hasPrivateSpace() }?.leadingCard()

    private fun label(lasts: UnlockLasts): Int = when (lasts) {
        UnlockLasts.LEAVE_HOME -> R.string.unlock_lasts_leave_home
        UnlockLasts.MINUTE -> R.string.unlock_lasts_minute
        UnlockLasts.FIVE_MINUTES -> R.string.unlock_lasts_five_minutes
        UnlockLasts.EVERY_TIME -> R.string.unlock_lasts_every_time
    }
}
