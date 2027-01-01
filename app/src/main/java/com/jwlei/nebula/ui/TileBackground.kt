package com.jwlei.nebula.ui

import android.graphics.drawable.GradientDrawable
import android.view.View
import android.widget.TextView
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherItem
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.isLargeIcon
import com.jwlei.nebula.data.withColors
import com.jwlei.nebula.databinding.SheetAppEditBinding
import com.jwlei.nebula.ui.backdrop.Backdrop
import com.jwlei.nebula.ui.backdrop.BackdropDrawable
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.settings.StylePickerSheet
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceStyle
import com.jwlei.nebula.ui.theme.Styles
import com.jwlei.nebula.ui.theme.SurfaceBorder
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.WidgetRoom
import kotlin.math.max

// Nebula: the plate under an icon or a folder larger than one cell
// (LauncherItem.tileBackground, #19), in the widgets' look and margins, so a
// tile and a widget side by side are of a kind; or in colours, an opacity and
// a blur of its own (LauncherItem.tileStyle), over that look's shape and
// border.
object TileBackground {

    fun shown(item: LauncherItem): Boolean = item.tileBackground && item.isLargeIcon

    // The prefs a plate with colours of its own is drawn by: they carry them
    // as the Widgets style, as a folder's do its own (FolderOwnStyle.prefs).
    fun prefs(prefs: LauncherPrefs, own: SurfaceStyle?): LauncherPrefs {
        own ?: return prefs
        val config = StyleConfig.decode(prefs.colors.styleConfig).withOwn(SurfaceId.WIDGETS, true, fresh = true)
        val merged = FolderOwnStyle.withColors(config.styleFor(SurfaceId.WIDGETS), own)
        return prefs.withColors {
            copy(styleConfig = MaterialOverrides.withEdited(config, SurfaceId.WIDGETS, merged).encode())
        }
    }

    // What the Style sheet opens on for a plate that has its own.
    fun over(prefs: LauncherPrefs, own: SurfaceStyle): SurfaceStyle =
        FolderOwnStyle.withColors(StyleConfig.decode(prefs.colors.styleConfig).effective(SurfaceId.WIDGETS), own)

    // Only what the sheet picks is the plate's; null when that is nothing,
    // or no more than the Widgets look has (the sheet's Default leaves a
    // blur of none), which the plate then goes on following.
    fun picked(prefs: LauncherPrefs, style: SurfaceStyle): SurfaceStyle? {
        val own = FolderOwnStyle.colorsOf(style)
        val look = FolderOwnStyle.colorsOf(StyleConfig.decode(prefs.colors.styleConfig).effective(SurfaceId.WIDGETS))
        val colors = own.copy(blur = null)
        val asLook = colors.isEmpty() || colors == look.copy(blur = null)
        val blurAsLook = own.blur == null || own.blur == BackdropStrength.of(prefs, SurfaceId.WIDGETS)
        return own.takeUnless { asLook && blurAsLook }
    }

    fun dress(tile: View, label: TextView, prefs: LauncherPrefs, own: SurfaceStyle? = null) {
        val look = Styles.resolve(tile.context, prefs(prefs, own)).of(SurfaceId.WIDGETS)
        val density = tile.resources.displayMetrics.density
        tile.background = GradientDrawable().apply {
            setColor(look.surface)
            val corners = look.cornerRadiiDp
            if (corners != null) {
                cornerRadii = FloatArray(corners.size) { corners[it] * density }
            } else {
                cornerRadius = max(
                    prefs.widgets.widgetCornerRadius * density,
                    tile.resources.getDimension(R.dimen.widget_corner_radius)
                )
            }
        }
        Backdrop.apply(tile, SurfaceId.WIDGETS)
        blur(tile, own?.blur)
        SurfaceBorder.apply(tile.background, look, density)
        val inside = tile.context.dp(INSIDE_DP)
        tile.setPadding(inside, inside, inside, inside)
        // On its own plate the name is no longer on the wallpaper.
        label.setTextColor(look.text)
        label.setShadowLayer(0f, 0f, 0f, 0)
    }

    // Its own blur, also where the Widgets look has none and so gave it no
    // blurred backdrop; null puts the shared one back.
    private fun blur(tile: View, own: Int?) {
        val plain = (tile.background as? GradientDrawable)?.takeIf { it.javaClass == GradientDrawable::class.java }
        if ((own ?: 0) > 0 && Backdrop.supported() && plain != null) {
            tile.background = BackdropDrawable.from(plain, SurfaceId.WIDGETS)
        }
        (tile.background as? BackdropDrawable)?.strength = own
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
// than one cell, and under it the plate's colours: the Widgets look until
// some are picked on the Style sheet every surface uses, and Reset back to
// it. Stored as it is picked.
class TileBackgroundRow(private val item: LauncherItem, private val viewModel: LauncherViewModel) {
    private var binding: SheetAppEditBinding? = null
    private var style: SurfaceStyle? = item.tileStyle
    private var stored = item.tileBackground to item.tileStyle

    fun bind(binding: SheetAppEditBinding) {
        this.binding = binding
        binding.tileBackgroundRow.visibility = View.VISIBLE
        binding.tileBackgroundSwitch.isChecked = item.tileBackground
        binding.tileBackgroundSwitch.setOnCheckedChangeListener { _, _ -> changed() }
        binding.tileBackgroundRow.setOnClickListener { binding.tileBackgroundSwitch.toggle() }
        binding.tileColorsRow.setOnClickListener { pick(binding) }
        binding.tileColorsReset.setOnClickListener {
            style = null
            changed()
        }
        show()
    }

    private fun show() {
        val binding = binding ?: return
        binding.tileColorsRow.visibility = if (binding.tileBackgroundSwitch.isChecked) View.VISIBLE else View.GONE
        binding.tileColorsValue.setText(
            if (style == null) R.string.widget_look_theme else R.string.widget_look_own_color
        )
        binding.tileColorsReset.visibility = if (style == null) View.GONE else View.VISIBLE
    }

    private fun pick(binding: SheetAppEditBinding) {
        val prefs = viewModel.state.value.prefs
        StylePickerSheet.show(
            binding.root.context, viewModel, SurfaceId.WIDGETS,
            edited = StylePickerSheet.OwnStyle(
                item.label, style?.let { TileBackground.over(prefs, it) }, StylePickerSheet.OwnStyle.Slots.SURFACE_TEXT
            ) { picked ->
                style = TileBackground.picked(prefs, picked)
                changed()
            }
        )
    }

    private fun changed() {
        show()
        val now = (binding ?: return).tileBackgroundSwitch.isChecked to style
        if (now == stored) return
        stored = now
        viewModel.setTileBackground(item.id, now.first, now.second)
    }

    companion object {
        fun of(item: LauncherItem, viewModel: LauncherViewModel): TileBackgroundRow? =
            if (item.isLargeIcon) TileBackgroundRow(item, viewModel) else null
    }
}
