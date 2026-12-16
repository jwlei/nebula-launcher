package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderOwnStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Nebula (F2): one folder's colours, corner radius and border, each its
// own or the Folders page's. Kept in its own style (FolderLook.style,
// drawn by FolderOwnStyle).
internal class FolderAppearanceRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val target: FolderTarget,
    private val rows: FolderStyleRows
) {
    private val dp: (Int) -> String = { context.getString(R.string.padding_dp_value, it) }

    fun rows(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_appearance),
        rows.owned(
            SettingItem.Row(
                R.string.surface_colors,
                subtitle = {
                    val own = rows.look().style?.let(FolderOwnStyle::hasColors) == true
                    context.getString(if (own) R.string.folder_style_custom else R.string.folder_look_follow)
                },
                onClick = ::editColors
            ),
            FolderStyleLenses.colors
        ),
        rows.slider(R.string.folder_window_radius, 0..RADIUS_MAX step 2, FolderStyleLenses.radius, ::pageRadius, dp),
        rows.choice(
            R.string.surface_border, listOf(0) + BorderSettings.WIDTHS, ::borderName,
            FolderStyleLenses.border { viewModel.state.value.prefs }
        ) { borderName(pageStyle(it).borderWidth ?: 0) }
    )

    // The colour sheet, on this folder as it draws; only the colours it
    // picks are the folder's, not its shape or border.
    private fun editColors() {
        val own = rows.look().style?.takeIf(FolderOwnStyle::hasColors)
        StylePickerSheet.show(
            context, viewModel, SurfaceId.FOLDER,
            edited = StylePickerSheet.OwnStyle(
                target.name(viewModel).orEmpty(), own?.let { FolderOwnStyle.over(pageStyle(prefs()), it) }
            ) { picked -> rows.write(FolderStyleLenses.withColors(rows.look(), picked)) }
        )
    }

    private fun prefs(): LauncherPrefs = viewModel.state.value.prefs

    private fun pageStyle(prefs: LauncherPrefs) = StyleConfig.decode(prefs.styleConfig).effective(SurfaceId.FOLDER)

    // As the Folders page's own corner radius row reads it.
    private fun pageRadius(prefs: LauncherPrefs): Int =
        StyleConfig.decode(prefs.styleConfig).styleFor(SurfaceId.FOLDER).cornerRadii?.firstOrNull()?.roundToInt()
            ?: RADIUS_DEFAULT

    private fun borderName(width: Int): String = BorderSettings.WIDTHS.indexOf(width).takeIf { it >= 0 }
        ?.let { context.getString(BorderSettings.WIDTH_LABELS[it]) } ?: context.getString(R.string.mode_off)

    private companion object {
        const val RADIUS_MAX = 32
        const val RADIUS_DEFAULT = 24
    }
}
