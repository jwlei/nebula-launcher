package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.ui.FolderSpacing
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Nebula: what the open folder's window has of its own on the template
// (SurfaceTemplate): its corner, kept in its style whether it has its own
// or not, as before; its padding in from the card's edge, each side the old
// margin pref's until set (FolderSpacing.unset); and the gap between its
// icons, in the same fold. It has no margins: it opens by its icon or
// centred, not at a set distance from the screen's edges.
internal class FolderWindowRows(private val context: Context, private val viewModel: LauncherViewModel) {

    // Nebula: named as every surface page's corner; its old name still finds it.
    val corner: SettingItem = SettingItem.Slider(
        R.string.style_corner_radius,
        min = 0, max = RADIUS_MAX,
        get = {
            StyleConfig.decode(it.styleConfig).styleFor(SurfaceId.FOLDER).cornerRadii?.firstOrNull()?.roundToInt()
                ?: RADIUS_DEFAULT
        },
        set = { v -> viewModel.set(Pref.styleConfig, withCorner(viewModel.state.value.prefs, v).styleConfig) },
        display = { context.getString(R.string.padding_dp_value, it) },
        preview = ::withCorner
    ).searchableBy(R.string.folder_window_radius)

    val own = SurfaceTemplate.Own(
        corner = corner,
        room = FolderSpacing::unset,
        parts = SurfaceTemplate.Part.PADDINGS.toSet(),
        limits = SurfaceTemplate.Part.PADDINGS.associateWith { 0..FolderSpacing.MARGIN_MAX },
        roomRows = listOf(
            SettingsFold.label(R.string.dock_spacing_icons),
            // Below 0 draws the card in closer to the icons.
            gap(R.string.drawer_padding_h, { it.folderPaddingH }, Pref.folderPaddingH) { p, v ->
                p.copy(folderPaddingH = v)
            },
            gap(R.string.drawer_padding_v, { it.folderPaddingV }, Pref.folderPaddingV) { p, v ->
                p.copy(folderPaddingV = v)
            }
        )
    )

    private fun withCorner(prefs: LauncherPrefs, dp: Int): LauncherPrefs {
        val config = StyleConfig.decode(prefs.styleConfig)
        val style = config.styleFor(SurfaceId.FOLDER).copy(cornerRadii = List(CORNERS) { dp.toFloat() })
        return prefs.copy(styleConfig = config.with(SurfaceId.FOLDER, style).encode())
    }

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

    private companion object {
        const val RADIUS_MAX = 32
        // Unset, the stock card's corner (bg_folder), which the window draws.
        const val RADIUS_DEFAULT = com.supernova.launcher.ui.FolderPopup.DEFAULT_WINDOW_RADIUS_DP
        const val GAP_MAX = 48
        const val CORNERS = 4
    }
}
