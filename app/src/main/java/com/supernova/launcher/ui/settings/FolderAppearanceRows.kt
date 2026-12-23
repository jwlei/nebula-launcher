package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.FolderLook
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.ui.FolderLooks
import com.supernova.launcher.ui.FolderOwnStyle
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.inMode
import kotlin.math.roundToInt

// Nebula (F2): one folder's colours, corner radius, border and border
// colour, each its own or the Folders page's. Kept in its own style (FolderLook.style,
// drawn by FolderOwnStyle).
internal class FolderAppearanceRows(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val target: FolderTarget,
    private val rows: FolderStyleRows,
    private val actions: SettingsCatalogue.Actions
) {
    private val dp: (Int) -> String = { context.getString(R.string.padding_dp_value, it) }

    // Its corner, saying so while this folder opens with square ones. Not
    // greyed: an Open folder widget of it is as round as this all the same.
    private val radius = FolderStyleRows.Own(FolderStyleLenses.radius.get, FolderStyleLenses.radius.put).noted {
        context.getString(R.string.folder_corner_square)
            .takeIf { _ -> FolderLooks.opening(it, rows.look()).fillsScreen }
    }

    // Nebula: in the order and with the rows of the Folders page's
    // Appearance (SurfaceTemplate): the colour row with its strip, the
    // corner, then the Border switch with its Thickness and colour under it.
    fun rows(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_appearance),
        rows.owned(
            SettingItem.StyleTarget(
                R.string.surface_colors, SurfaceId.FOLDER, ::editColors,
                subtitle = {
                    val own = rows.look().style?.let(FolderOwnStyle::hasColors) == true
                    context.getString(if (own) R.string.folder_style_custom else R.string.folder_look_follow)
                }
            ),
            FolderStyleLenses.colors
        ),
        rows.slider(R.string.style_corner_radius, 0..RADIUS_MAX, radius, ::pageRadius, dp)
    ) + border()

    // Its width is one value, 0 for none (FolderStyleLenses.border): the
    // switch turns it on at Thin, or off, and Thickness picks it while on.
    private fun border(): List<SettingItem> {
        val width = FolderStyleLenses.border { viewModel.state.value.prefs }
        val pageWidth: (LauncherPrefs) -> Int = { pageStyle(it).borderWidth ?: 0 }
        val on = FolderStyleRows.Own<Boolean>({ look -> width.get(look)?.let { it > 0 } }) { look, shown ->
            val drawn = when (shown) {
                null -> null
                false -> 0
                true -> width.get(look)?.takeIf { it > 0 } ?: SurfaceBorder.THIN_DP
            }
            width.put(look, drawn)
        }
        val thickness = FolderStyleRows.Own<Int>({ look -> width.get(look)?.takeIf { it > 0 } }, width.put)
        val noBorder: (LauncherPrefs) -> SettingItem.HiddenBy? = { prefs ->
            SettingItem.HiddenBy(R.string.surface_border, SettingItem.HiddenBy.Needs.ON)
                .takeIf { drawnOutline(prefs).widthDp == 0 }
        }
        return listOf(
            rows.toggle(R.string.surface_border, on) { pageWidth(it) > 0 },
            rows.choice(R.string.border_thickness, BorderSettings.WIDTHS, ::borderName, thickness) {
                borderName(pageWidth(it))
            }.hiddenWhen(noBorder).nested(),
            borderColorRow().nested()
        )
    }

    // The colour of its border, its own or the Folders page's, with Copy
    // from; shown while this folder has a line round it.
    private fun borderColorRow(): SettingItem = rows.owned(
        SettingItem.Row(
            R.string.surface_border_color,
            subtitle = { prefs ->
                val own = FolderStyleLenses.borderColor.get(rows.look())
                if (own != null) {
                    SettingsCatalogue.colorLabel(context, own, drawnOutline(prefs).color)
                } else {
                    // As the Folders page's own Border color row reads it.
                    val page = BorderSettings.styleOf(prefs, SurfaceId.FOLDER, null)
                        .inMode(ThemedColors.isNight(context)).borderColor.orEmpty()
                    context.getString(
                        R.string.folder_style_follow_value,
                        SettingsCatalogue.colorLabel(context, page, drawnOutline(prefs).color)
                    )
                }
            },
            onClick = ::editBorderColor,
            look = SettingItem.RowLook(swatch = { drawnOutline(it).color })
        ).hiddenWhen { prefs ->
            val outline = drawnOutline(prefs)
            SettingItem.HiddenBy(R.string.surface_border, SettingItem.HiddenBy.Needs.ON)
                .takeIf { outline.widthDp == 0 || outline.fades }
        },
        FolderStyleLenses.borderColor
    )

    // The colour sheet on this folder's border; Default follows the page.
    // One Undo for the whole sheet: it writes on every move.
    private fun editBorderColor() {
        val pageColor = drawnOutline(prefs(), FolderStyleLenses.borderColor.put(rows.look(), null)).color
        val pick = ColorPick(
            R.string.surface_border_color, FolderStyleLenses.borderColor.get(rows.look()).orEmpty(), pageColor
        )
        val offers = BorderCopy.offers(context, prefs())
        if (offers.isNotEmpty()) {
            pick.copyFrom = ColorPick.CopyFrom { put -> actions.pickChoice(BorderCopy.choice(context, offers, put)) }
        }
        var undoOffered = false
        actions.pickColor(pick) { hex ->
            val next = FolderStyleLenses.borderColor.put(rows.look(), hex.ifEmpty { null })
            if (next != rows.look()) {
                if (undoOffered) target.write(viewModel, next) else rows.write(next)
                undoOffered = true
            }
        }
    }

    // The line this folder is drawn with, or would be with look.
    private fun drawnOutline(prefs: LauncherPrefs, look: FolderLook = rows.look()): SurfaceBorder.Outline =
        Styles.resolve(context, FolderOwnStyle.prefs(prefs, look)).of(SurfaceId.FOLDER).outline

    // The colour sheet, on this folder as it draws; only the colours it
    // picks are the folder's, not its shape or border.
    private fun editColors() {
        val own = rows.look().style?.takeIf(FolderOwnStyle::hasColors)
        StylePickerSheet.show(
            context, viewModel, SurfaceId.FOLDER,
            edited = StylePickerSheet.OwnStyle(
                target.name(viewModel).orEmpty(), own?.let { FolderOwnStyle.over(pageStyle(prefs()), it) },
                // Nebula: this folder in the sheet's preview, the picks on
                // it, as its page's preview draws it (FolderStylePage.shown).
                preview = StylePickerSheet.ItemPreview(
                    shown = { prefs, picked ->
                        val look = picked?.let { FolderStyleLenses.withColors(rows.look(), it) } ?: rows.look()
                        FolderLooks.prefs(prefs, look)
                    },
                    folder = { com.supernova.launcher.ui.settings.preview.ShownFolder.of(context, viewModel, target) }
                )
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
        // Unset, the stock card's corner (bg_folder), which the window draws.
        const val RADIUS_DEFAULT = com.supernova.launcher.ui.FolderPopup.DEFAULT_WINDOW_RADIUS_DP
    }
}
