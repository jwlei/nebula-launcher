package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.modes.EditAction
import com.supernova.launcher.modes.EditBar
import com.supernova.launcher.modes.HomeScreens
import com.supernova.launcher.modes.PreviewsOpen
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.editHomeScreens

// Nebula: edit mode's page under Home screen (#11): its bar of buttons, with
// or without their names and in what order, whether the title and Done show
// (#14), and what the page overview, its All pages, opens as. All kept in HomeScreens, as LauncherPrefs has no room.
internal class EditModePage(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val rows: SettingsCatalogue.Rows
) {

    fun section(): SettingsSection = SettingsSection(
        TITLE,
        listOf(
            SettingItem.Preview(PreviewKind.EDIT),
            SettingItem.Header(R.string.edit_buttons),
            labels(),
            order(),
            title(),
            SettingItem.Header(R.string.page_overview),
            overview()
        )
    )

    // Its row among the pages under Home screen (SubPageLinks), which says how
    // the buttons are now.
    fun link(actions: SettingsCatalogue.Actions): SettingItem = SettingItem.SectionLink(
        TITLE,
        icon = R.drawable.ic_menu_edit,
        subtitle = {
            context.getString(
                if (EditBar.of(it).labels) R.string.edit_buttons_labelled else R.string.edit_buttons_plain
            )
        },
        onClick = { actions.openSection(TITLE) }
    )

    private fun labels(): SettingItem = SettingItem.Toggle(
        R.string.edit_labels,
        get = { EditBar.of(it).labels },
        set = { on -> edit { copy(labels = on) } },
        subtitle = R.string.edit_labels_summary
    ).searchableBy(R.string.edit_mode_keywords)

    private fun order(): SettingItem = SettingItem.Row(
        R.string.edit_order,
        subtitle = { prefs -> EditBar.of(prefs).actions.joinToString { context.getString(it.label) } },
        onClick = { EditOrderSheet.show(context, viewModel) }
    ).searchableBy(R.string.edit_mode_keywords)
        .resettable(RowReset.of<List<EditAction>>({ EditBar.of(it).actions }) { edit { withOrder(it) } })

    private fun title(): SettingItem = SettingItem.Toggle(
        R.string.edit_title,
        get = { EditBar.of(it).title },
        set = { on -> edit { copy(title = on) } },
        subtitle = R.string.edit_title_summary
    ).searchableBy(R.string.edit_mode_keywords)

    // Found by both names it had while it was a switch among the page settings.
    private fun overview(): SettingItem = rows.choice(
        R.string.previews_open, PreviewsOpen.entries, { HomeScreens.of(it).previewsOpen }, { it.label }
    ) { open -> viewModel.editHomeScreens { HomeScreens.withPreviewsOpen(it, open) } }
        .searchableBy(R.string.action_desktop_previews).searchableBy(R.string.previews_remember)

    private fun edit(change: EditBar.() -> EditBar) = viewModel.editHomeScreens { EditBar.edited(it, change) }

    companion object {
        val TITLE = R.string.edit_mode
    }
}
