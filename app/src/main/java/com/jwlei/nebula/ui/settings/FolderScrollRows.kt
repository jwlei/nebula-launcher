package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.ui.FolderHint
import com.jwlei.nebula.ui.FolderScroll
import com.jwlei.nebula.ui.FolderScrollHint
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.editDrawerExtras

// Nebula: how an open folder moves when it holds more than it shows, on the
// Folders page: Folder scrolling (it scrolls, or turns pages) with its
// Direction under it, then Scroll hint with its Hint style. Pages and
// scrolling each keep a hint style of their own (DrawerExtras).
internal object FolderScrollRows {

    fun page(viewModel: LauncherViewModel, rows: SettingsCatalogue.Rows): List<SettingItem> {
        fun now() = viewModel.state.value.prefs.folders.folderScroll
        return listOf(
            rows.choice(
                R.string.folder_scroll, listOf(false, true), { it.folders.folderScroll.paged }, ::kind
            ) { paged -> viewModel.set(Pref.folderScroll, now().with(paged = paged)) },
            rows.choice(
                R.string.color_gradient_direction, listOf(true, false),
                { it.folders.folderScroll.vertical }, ::direction
            ) { vertical -> viewModel.set(Pref.folderScroll, now().with(vertical = vertical)) }.nested(),
            SettingItem.Toggle(
                R.string.widget_folder_hint,
                get = { DrawerExtras.of(it).folderScrollHint },
                set = { on -> viewModel.editDrawerExtras { copy(folderScrollHint = on) } }
            ),
            // The style of the way the folders move now.
            rows.choice(
                R.string.menu_hint_look, FolderHint.entries, { style(it, it.folders.folderScroll) },
                { EnumLabels.of(it) }
            ) { setStyle(viewModel, now(), it) }.hiddenWhen {
                needsOn(R.string.widget_folder_hint, !DrawerExtras.of(it).folderScrollHint)
            }.nested()
        )
    }

    // Under the Folder scrolling a folder has of its own: the hint style of
    // that way, which the Folders page has no row for while its folders move
    // the other. It is one for every folder that moves so, not this folder's:
    // the row names the way with it, "Pages · Dots".
    fun ownHint(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows,
        own: () -> FolderScroll?
    ): SettingItem {
        fun way(prefs: LauncherPrefs) = own() ?: prefs.folders.folderScroll
        return rows.choice(
            R.string.menu_hint_look, FolderHint.entries, { style(it, way(it)) }, { EnumLabels.of(it) },
            subtitle = {
                context.getString(kind(way(it).paged)) + context.getString(R.string.separator) +
                    context.getString(EnumLabels.of(style(it, way(it))))
            }
        ) { setStyle(viewModel, way(viewModel.state.value.prefs), it) }.hiddenWhen {
            dependsOn(R.string.folder_scroll, own() == null) ?: needsOn(
                R.string.widget_folder_hint, !DrawerExtras.of(it).folderScrollHint, R.string.settings_section_folders
            )
        }.nested()
    }

    private fun style(prefs: LauncherPrefs, way: FolderScroll): FolderHint =
        FolderScrollHint.style(DrawerExtras.of(prefs), way.paged)

    private fun setStyle(viewModel: LauncherViewModel, way: FolderScroll, picked: FolderHint) =
        viewModel.editDrawerExtras { FolderScrollHint.withStyle(this, way.paged, picked) }

    fun kind(paged: Boolean): Int = if (paged) R.string.group_pages else R.string.list_scrolling

    fun direction(vertical: Boolean): Int =
        if (vertical) R.string.folder_scroll_vertical else R.string.folder_direction_horizontal

    // All of it in a row's value: "Scrolling · Vertical".
    fun name(context: Context, scroll: FolderScroll): String =
        context.getString(kind(scroll.paged)) + context.getString(R.string.separator) +
            context.getString(direction(scroll.vertical))
}
