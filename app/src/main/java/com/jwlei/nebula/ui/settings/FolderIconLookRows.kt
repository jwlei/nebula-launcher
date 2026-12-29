package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.FolderArrangement
import com.jwlei.nebula.data.IconShape
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefWrite
import com.jwlei.nebula.ui.FolderAppSize
import com.jwlei.nebula.ui.FolderIconDrawable
import com.jwlei.nebula.ui.FolderPlate
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.MaterialOverrides

// Nebula: Folder icon appearance, the first row of the Folders page's Folder
// icon group, as a fold: how a folder's icon looks, its layout first, then
// the size of its apps and what is behind them: the background, its shape,
// outline and colour. Those four were a sheet of their own with a Save
// button; here each is a row that takes effect as it is set, with the page's
// preview over them.
internal object FolderIconLookRows {

    fun fold(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows,
        pickChoice: (Choice) -> Unit
    ): List<SettingItem> = SettingsFold.of(
        R.string.folder_icon_appearance,
        summary = { FolderIconRows.name(context, FolderArrangement.of(it)) },
        rows = listOf(
            FolderIconRows.page(context, viewModel, pickChoice),
            FolderAppSizeRow.row(context, viewModel),
            FolderPlateRow.row(viewModel)
        ) + background(context, viewModel, rows)
    )

    // Nested under the background's switch, which folds them away: off, they
    // are not there, and switching it on opens them (SettingsAdapter's
    // openRevealed). A style with no background has none to shape or colour.
    private fun background(
        context: Context,
        viewModel: LauncherViewModel,
        rows: SettingsCatalogue.Rows
    ): List<SettingItem> = listOf(
        rows.choiceText(
            R.string.folder_icon_shape, SHAPES, { it.folders.folderIconShape }, { shapeName(context, it) }
        ) { viewModel.set(Pref.folderIconShape, it) },
        SettingItem.Toggle(
            R.string.folder_icon_outline,
            get = { it.folders.folderIconOutline },
            set = { viewModel.set(Pref.folderIconOutline, it) }
        ),
        SettingItem.Toggle(
            R.string.folder_match_window_color,
            get = { it.folders.folderMatchWindowColor },
            set = { viewModel.set(Pref.folderMatchWindowColor, it) },
            subtitle = R.string.folder_match_window_color_summary
        ),
        // The background's own colour only counts while it doesn't match.
        rows.color(
            R.string.folder_plate_color, MaterialOverrides::folderIcon,
            subtitle = {
                SettingsCatalogue.colorLabel(
                    context, MaterialOverrides.folderIcon(it), FolderIconDrawable.DEFAULT_PLATE_COLOR
                )
            },
            default = FolderIconDrawable.DEFAULT_PLATE_COLOR
        ) { color -> viewModel.setAll(colorWrites(viewModel.state.value.prefs, color)) }
            .hiddenWhen { needsOff(R.string.folder_match_window_color, it.folders.folderMatchWindowColor) }
    ).map { row ->
        row.hiddenWhen { dependsOn(R.string.folder_icon_apps, FolderAppSize.plateless(it)) }
            .hiddenWhen { needsOn(R.string.folder_icon_plate, !FolderPlate.shown(it, null)) }
            .nested()
    }

    // Kept as the folder icon's own colour, or over Material You.
    internal fun colorWrites(prefs: LauncherPrefs, color: String): List<PrefWrite<*>> {
        val picked = MaterialOverrides.withFolderIcon(prefs, color)
        return listOf(
            PrefWrite(Pref.folderPlateColor, picked.folders.folderPlateColor),
            PrefWrite(Pref.styleConfig, picked.colors.styleConfig)
        )
    }

    // "" is the icons' own shape.
    private val SHAPES = listOf("") + IconShape.entries.filter { it != IconShape.SYSTEM }.map { it.name }

    private fun shapeName(context: Context, stored: String): String =
        if (stored.isEmpty()) {
            context.getString(R.string.folder_shape_match_icons)
        } else {
            context.getString(EnumLabels.of(IconShape.fromName(stored)))
        }
}
