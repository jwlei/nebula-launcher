package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.DrawerStyle
import com.jwlei.nebula.ui.IndexApps
import kotlin.math.roundToInt

// Nebula: a fold on Icons and labels: the pages whose labels and icons those rows
// are about: whether each shows labels, whether they go by the rows here, and
// an icon size of its own. A tap leads to the page's switch for its labels,
// which stays the one place to turn them on or off.
internal class EachPageRows(private val context: Context, private val actions: SettingsCatalogue.Actions) {

    // labels: null where the page can't be without them. size: its own icon
    // size in percent, null while it follows.
    class Page(
        @StringRes val title: Int,
        @DrawableRes val icon: Int,
        @StringRes val switch: Int,
        val labels: (LauncherPrefs) -> Boolean,
        val size: (LauncherPrefs) -> Int?
    )

    fun rows(): List<SettingItem> = SettingsFold.of(
        R.string.on_each_page, summary = { context.getString(R.string.on_each_page_summary) }, rows = links()
    )

    private fun links(): List<SettingItem> = PAGES.map { page ->
        SettingItem.SectionLink(
            page.title, icon = page.icon,
            subtitle = { prefs ->
                val size = page.size(prefs)?.let { context.getString(R.string.icons_link_state, it) }
                listOfNotNull(context.getString(state(page, prefs)), size)
                    .joinToString(context.getString(R.string.separator))
            },
            onClick = { actions.openRow(page.title, page.switch) }
        ).apply { elsewhere = true }
    }

    companion object {
        private const val WHOLE = 100f

        private fun percent(scale: Float): Int = (scale * WHOLE).roundToInt()

        val PAGES = listOf(
            Page(
                R.string.settings_section_home, R.drawable.ic_settings_home, R.string.home_labels,
                { it.labels.showLabels }, { null }
            ),
            Page(
                R.string.settings_section_dock, R.drawable.ic_settings_dock, R.string.dock_labels,
                { it.dock.dockLabels }, { percent(it.dock.dockIconScale).takeUnless { _ -> it.dock.dockMatchDesktop } }
            ),
            Page(
                R.string.settings_section_drawer, R.drawable.ic_settings_drawer, R.string.drawer_labels,
                { it.drawer.drawerLabels || it.drawer.drawerStyle == DrawerStyle.VERTICAL_LIST },
                { percent(it.drawer.drawerIconScale).takeUnless { _ -> it.drawer.drawerMatchDesktop } }
            ),
            Page(
                R.string.settings_section_folders, R.drawable.ic_settings_folders, R.string.folder_labels,
                { it.folders.folderLabels },
                { percent(it.folders.folderIconScale).takeUnless { _ -> it.folders.folderMatchDesktop } }
            ),
            Page(
                R.string.action_index_search, R.drawable.ic_index, R.string.index_apps_match,
                { prefs ->
                    val own = IndexApps.of(prefs)
                    if (own == null) prefs.drawer.drawerLabels else own.labels || own.style == DrawerStyle.VERTICAL_LIST
                },
                { IndexApps.of(it)?.iconSize }
            ),
            // Its results: the app drawer's labels until it has Custom labels.
            Page(
                R.string.settings_section_search, R.drawable.ic_settings_search, R.string.labels_own,
                { true }, { null }
            )
        )

        @StringRes
        fun state(page: Page, prefs: LauncherPrefs): Int = when {
            !page.labels(prefs) -> R.string.page_labels_off
            page.title in ownLabelPages(prefs) -> R.string.page_labels_own
            else -> R.string.page_labels_here
        }
    }
}
