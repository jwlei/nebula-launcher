package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.PrefSpec
import com.jwlei.nebula.data.withFolders
import com.jwlei.nebula.ui.FolderLooks
import com.jwlei.nebula.ui.FolderSpacing
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Nebula: what the open folder's window has of its own on the template
// (SurfaceTemplate): its corner, kept in its style whether it has its own or
// not; its padding in from the card's edge, each side the old margin pref's
// until set (FolderSpacing.unset); and the gap between its icons, in the same
// fold. It has no margins, as it opens by its icon or centred.
internal class FolderWindowRows(private val context: Context, private val viewModel: LauncherViewModel) {

    // Nebula: named as every surface page's corner; its old name still finds it.
    val corner: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius,
        min = 0, max = RADIUS_MAX,
        get = { cornerOf(it) },
        set = { v -> viewModel.set(Pref.styleConfig, withCorner(viewModel.state.value.prefs, v).colors.styleConfig) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = ::withCorner,
        // Said, not greyed: the private apps' card and an Open folder widget
        // are as round as this whichever way folders open.
        note = { prefs ->
            context.getString(R.string.folder_corner_square).takeIf { FolderLooks.page(prefs).fillsScreen }
        }
    ).searchableBy(R.string.folder_window_radius)

    val own = SurfaceTemplate.Own(
        corner = corner,
        room = FolderSpacing::unset,
        parts = SurfaceTemplate.Part.PADDINGS.toSet(),
        limits = SurfaceTemplate.Part.PADDINGS.associateWith { 0..FolderSpacing.MARGIN_MAX },
        roomRows = listOf(
            SettingsFold.label(R.string.dock_spacing_icons),
            // Below 0 draws the card in closer to the icons.
            gap(R.string.folder_gap_side, { it.folders.folderPaddingH }, Pref.folderPaddingH) { p, v ->
                p.withFolders { copy(folderPaddingH = v) }
            },
            gap(R.string.folder_gap_ends, { it.folders.folderPaddingV }, Pref.folderPaddingV) { p, v ->
                p.withFolders { copy(folderPaddingV = v) }
            }
        )
    )

    private fun withCorner(prefs: LauncherPrefs, dp: Int): LauncherPrefs =
        SurfaceTemplate.withCorner(prefs, SurfaceId.FOLDER, dp)

    private fun gap(
        title: Int,
        get: (LauncherPrefs) -> Int,
        pref: PrefSpec<Int>,
        with: (LauncherPrefs, Int) -> LauncherPrefs
    ): SettingItem = SettingItem.Slider(
        title,
        min = Pref.PADDING_MIN, max = GAP_MAX,
        get = get,
        set = { viewModel.set(pref, it) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = with
    )

    companion object {
        const val RADIUS_MAX = 32
        private const val GAP_MAX = 48

        // Unset, the stock card's corner (bg_folder), which the window draws.
        fun cornerOf(prefs: LauncherPrefs): Int =
            StyleConfig.decode(
                prefs.colors.styleConfig
            ).styleFor(SurfaceId.FOLDER).cornerRadii?.firstOrNull()?.roundToInt()
                ?: com.jwlei.nebula.ui.FolderPopup.DEFAULT_WINDOW_RADIUS_DP
    }
}
