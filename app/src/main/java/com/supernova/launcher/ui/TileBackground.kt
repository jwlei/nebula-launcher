package com.supernova.launcher.ui

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherItem
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.isLargeIcon
import com.supernova.launcher.databinding.SheetAppEditBinding
import com.supernova.launcher.ui.backdrop.Backdrop
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.WidgetRoom
import kotlin.math.max

// Nebula: the plate under an icon or a folder larger than one cell
// (LauncherItem.tileBackground, #19), in the widgets' look and margins, so a
// tile and a widget side by side are of a kind.
object TileBackground {

    fun shown(item: LauncherItem): Boolean = item.tileBackground && item.isLargeIcon

    fun dress(tile: View, label: TextView, prefs: LauncherPrefs) {
        val look = Styles.resolve(tile.context, prefs).of(SurfaceId.WIDGETS)
        val density = tile.resources.displayMetrics.density
        tile.background = GradientDrawable().apply {
            setColor(look.surface)
            val corners = look.cornerRadiiDp
            if (corners != null) {
                cornerRadii = FloatArray(corners.size) { corners[it] * density }
            } else {
                cornerRadius = max(
                    prefs.widgetCornerRadius * density, tile.resources.getDimension(R.dimen.widget_corner_radius)
                )
            }
        }
        Backdrop.apply(tile, SurfaceId.WIDGETS)
        SurfaceBorder.apply(tile.background, look, density)
        val inside = tile.context.dp(INSIDE_DP)
        tile.setPadding(inside, inside, inside, inside)
        // On its own plate the name is no longer on the wallpaper.
        label.setTextColor(look.text)
        label.setShadowLayer(0f, 0f, 0f, 0)
    }

    // The widgets' margins, and never none: two plates side by side, or one
    // at the edge of the screen, would run together.
    fun margin(tile: WorkspaceCanvas.WidgetParams, prefs: LauncherPrefs, density: Float) {
        val room = WidgetRoom.margin(prefs)
        fun px(dp: Int) = (dp.coerceAtLeast(LEAST_GAP_DP) * density).toInt()
        tile.room(px(room.side), px(room.top), px(room.bottom))
    }

    private const val LEAST_GAP_DP = 4

    // From the plate's edge to what is on it.
    private const val INSIDE_DP = 12
}

// Nebula: Tile background in the Edit sheets, of a home screen item larger
// than one cell; saved with the sheet's Save.
class TileBackgroundRow(private val on: Boolean, private val save: (Boolean) -> Unit) {
    private var binding: SheetAppEditBinding? = null

    fun bind(binding: SheetAppEditBinding) {
        this.binding = binding
        binding.tileBackgroundRow.visibility = View.VISIBLE
        binding.tileBackgroundSwitch.isChecked = on
        binding.tileBackgroundRow.setOnClickListener { binding.tileBackgroundSwitch.toggle() }
    }

    fun commit() {
        binding?.tileBackgroundSwitch?.isChecked?.takeIf { it != on }?.let(save)
    }

    companion object {
        fun of(item: LauncherItem, viewModel: LauncherViewModel): TileBackgroundRow? =
            if (!item.isLargeIcon) null
            else TileBackgroundRow(item.tileBackground) { viewModel.setTileBackground(item.id, it) }
    }
}
