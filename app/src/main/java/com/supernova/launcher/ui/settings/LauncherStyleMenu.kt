package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.modes.HomePieceLabels
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.LauncherMode
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.PickerLook
import com.supernova.launcher.ui.settings.SettingItem.HiddenBy

// The row only while one of these styles is on the home screen. Otherwise
// search leads to what brings it back: the menu that picks the style, or
// Labs while that is off.
internal fun SettingItem.shownFor(vararg modes: LauncherMode): SettingItem =
    hiddenWhen { prefs -> styleMissing(prefs, modes.toSet()) }

internal fun styleMissing(prefs: LauncherPrefs, modes: Set<LauncherMode>): HiddenBy? = when {
    HomeScreens.mode(prefs) in modes -> null
    HomeScreens.of(prefs).experimental ->
        HiddenBy(R.string.launcher_style, HiddenBy.Needs.OTHER, HiddenBy.MAIN_LIST)
    else -> HiddenBy(R.string.launcher_styles_use, HiddenBy.Needs.ON, R.string.labs)
}

// Nebula: Launcher style on Settings' main list: the menu that picks the home
// screen, under Default launcher, and the card of the one picked. The rows
// follow the style on their own, so the list is built once for all of them.
class LauncherStyleMenu(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {

    fun picker(): SettingItem = SettingItem.SectionLink(
        R.string.launcher_style,
        icon = R.drawable.ic_settings_style,
        subtitle = ::styleName,
        onClick = ::pick,
        visibleIf = { HomeScreens.of(it).experimental },
        end = R.drawable.ic_chevron_down
    )

    fun card(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.mode_list),
        link(
            R.string.home_list_settings, R.drawable.ic_settings_style,
            R.string.home_list_settings_summary, page = R.string.home_list
        ).shownFor(LauncherMode.LIST),
        link(
            HomeListPage.BACKGROUNDS, R.drawable.ic_settings_style,
            R.string.list_page_backgrounds_summary, page = HomeListPage.BACKGROUNDS
        ).shownFor(LauncherMode.LIST),
        link(
            HomeListPage.LETTERS, R.drawable.ic_settings_search,
            R.string.list_page_letters_summary, page = HomeListPage.LETTERS
        ).shownFor(LauncherMode.LIST),
        link(
            HomeListPage.BEHAVIOR, R.drawable.ic_settings_gestures,
            R.string.list_page_behavior_summary, page = HomeListPage.BEHAVIOR
        ).shownFor(LauncherMode.LIST),
        SettingItem.Header(R.string.mode_index),
        link(
            R.string.mode_index_settings, R.drawable.ic_settings_search,
            R.string.mode_index_settings_summary, page = R.string.action_index_search
        ).shownFor(LauncherMode.INDEX)
    )

    // The main list's link to a page every style shares, but for the Dock's:
    // only while the style's home screen has a dock.
    fun fitted(link: SettingItem.SectionLink): SettingItem =
        if (link.title == R.string.settings_section_dock) {
            link.hiddenWhen { prefs ->
                styleMissing(prefs, setOf(LauncherMode.GRID)).takeUnless { HomeScreens.onHome(prefs).dockEnabled }
            }
        } else {
            link
        }

    // The menu is on no page the search index reads, so the search is given
    // the words it goes by, the styles' names too; null while it isn't offered.
    fun searchName(): String? = (
        listOf(context.getString(R.string.launcher_style)) + styleNames() +
            context.getString(R.string.launcher_styles_keywords)
        ).joinToString(" ").takeIf { HomeScreens.of(viewModel.state.value.prefs).experimental }

    fun searchHit(open: () -> Unit): SettingItem.Row = SettingItem.Row(
        R.string.launcher_style, subtitle = ::styleName, onClick = open,
        titleText = context.getString(R.string.launcher_style)
    )

    // Each style with what it is under its name: three bare words said little.
    private fun pick() {
        val prefs = viewModel.state.value.prefs
        val current = LauncherMode.entries.indexOf(HomeScreens.of(prefs).mode)
        val muted = PickerLook.of(context, prefs).muted
        val labels = LauncherMode.entries.zip(styleNames()) { mode, name ->
            NotedOption.of(name, context.getString(HomePieceLabels.note(mode)), muted)
        }
        actions.pickChoice(
            Choice(
                R.string.launcher_style, labels, current,
                { viewModel.setLauncherMode(true, LauncherMode.entries[it]) }
            )
        )
    }

    private fun styleName(prefs: LauncherPrefs): String =
        context.getString(HomePieceLabels.of(HomeScreens.of(prefs).mode))

    private fun styleNames(): List<String> = LauncherMode.entries.map { context.getString(HomePieceLabels.of(it)) }

    private fun link(title: Int, icon: Int, summary: Int, page: Int): SettingItem = SettingItem.SectionLink(
        title, icon, subtitle = { context.getString(summary) }, onClick = { actions.openSection(page) }
    )

    companion object {
        // A style's own pages: opened from its card, not listed as the other
        // sections are.
        val PAGES = setOf(
            R.string.home_list, HomeListPage.BACKGROUNDS, HomeListPage.LETTERS, HomeListPage.BEHAVIOR
        )
    }
}
