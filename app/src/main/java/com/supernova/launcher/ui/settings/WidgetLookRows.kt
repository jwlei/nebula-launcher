package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.ui.settings.StylePickerSheet.OwnStyle.Slots
import com.supernova.launcher.ui.theme.HexColor
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.BorderType
import com.supernova.launcher.ui.theme.SurfaceBorder
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceStyle
import com.supernova.launcher.widget.LookColors
import com.supernova.launcher.widget.LookSource
import com.supernova.launcher.widget.WidgetBorder

// Nebula: one widget's own look on its page, in a surface page's order:
// where its colours come from (Colors from, in place of Custom style), then
// Appearance: its colours through the Style sheet every surface uses, its
// corner radius and its border (WidgetBorder), each as drawn.
internal class WidgetLookRows(
    private val held: HeldWidget,
    private val rows: HeldRows,
    private val actions: SettingsCatalogue.Actions
) {
    private val context: Context get() = held.context

    // Its folder's card first, for a Folder widget: what it wears until it
    // is changed.
    private val sources = if (held.folder) listOf(FOLDER) + SOURCES else SOURCES

    fun rows(): List<SettingItem> = listOf(
        // Away from the folder's card, it starts from the look it wore: what
        // is stored of it may be nothing at all, which would leave it clear.
        rows.choice(R.string.widget_look_colors_from, sources, { held.look().source }) { source ->
            held.edit { (if (it.source == LookSource.FOLDER) held.worn() else it).from(source) }
        },
        SettingItem.Header(R.string.group_appearance),
        colors(),
        rows.slider(
            R.string.style_corner_radius, 0..SurfaceTemplate.CORNER_MAX, { held.worn().cornerDp },
            HeldRows.Shown(rows::dp, live = true) { prefs, dp -> prefs.copy(widgetCornerRadius = dp) }
        ) { dp -> held.edit { it.copy(cornerDp = dp, cornerFollows = false) } }
    ) + border()

    // The colours as drawn: its own, or where they come from, which a pick
    // on the sheet makes its own (LookColors.picked).
    private fun colors(): SettingItem = SettingItem.Row(
        R.string.surface_colors,
        subtitle = {
            val source = held.look().source
            if (source == LookSource.OWN) ownColors() else context.getString(R.string.widget_look_from, name(source))
        },
        onClick = ::editColors,
        look = SettingItem.RowLook(swatch = { HexColor.parse(held.worn().color) })
    )

    private fun ownColors(): String {
        val look = held.look()
        return if (look.gradient) {
            context.getString(R.string.clock_gradient)
        } else {
            SettingsCatalogue.colorLabel(context, look.color, 0)
        }
    }

    private fun editColors() {
        val opened = LookColors.style(held.worn())
        val slots = if (held.panel) Slots.SURFACE else Slots.SURFACE_TEXT
        val title = held.name() ?: context.getString(R.string.widget)
        // Each save takes what moved since the last one, so a colour moved
        // back is put back too.
        var last = opened
        fun put(picked: SurfaceStyle, live: Boolean) {
            val next = LookColors.picked(held.look(), held.worn(), last, picked, drawn(picked))
            if (live) held.live { held.write(next) } else held.write(next)
            last = picked
        }
        StylePickerSheet.show(
            context, held.viewModel, SurfaceId.WIDGETS,
            edited = StylePickerSheet.OwnStyle(
                title, opened, slots,
                // Nebula: this widget in the sheet's preview, as its page's
                // preview draws it; its sample, where it can't be shown,
                // wears the picks.
                preview = StylePickerSheet.ItemPreview(
                    shown = { prefs, picked -> held.shown(picked?.let { styled(prefs, it) } ?: prefs) },
                    widget = held.shownWidget()
                ),
                // A colour, an opacity or a blur still under the finger.
                shown = { picked -> put(picked, live = true) }
            ) { picked -> put(picked, live = false) }
        )
    }

    // The picks as the sheet's strip draws them: the Widgets surface with
    // them for its own style, through Material You as the sheet's are.
    private fun drawn(picked: SurfaceStyle): LookColors.Drawn {
        val resolved = Styles.resolve(context, styled(held.prefs(), picked)).of(SurfaceId.WIDGETS)
        return LookColors.Drawn(resolved.surface, resolved.text)
    }

    // On or off, its type (a line, or Faded blur), its thickness and its
    // colour, as a surface's; while it wears the Widgets look or its
    // folder's card and has none of its own, it says so.
    private fun border(): List<SettingItem> = listOf(
        SettingItem.Toggle(
            R.string.surface_border,
            get = { outline().widthDp > 0 },
            set = { on -> held.edit { WidgetBorder.switched(it, held.followedOutline(), on) } },
            subtitleText = {
                val look = held.look()
                context.getString(R.string.widget_look_from, name(look.source))
                    .takeIf { look.source.bordered && look.borderWidth == null }
            }
        ),
        rows.choice(R.string.border_type, TYPES, { outline().type }) { type ->
            held.edit { it.copy(borderType = type.name) }
        }.hiddenWhen { needsBorder() ?: fadeNeedsBlur(held.worn(), outline()) }.nested(),
        rows.choiceText(
            R.string.border_thickness, BorderSettings.WIDTHS,
            { context.getString(BorderSettings.WIDTH_LABELS[BorderSettings.WIDTHS.indexOf(it)]) },
            { outline().widthDp.coerceIn(BorderSettings.WIDTHS.first(), BorderSettings.WIDTHS.last()) }
        ) { width -> held.edit { it.copy(borderWidth = width) } }.hiddenWhen { needsBorder() }.nested(),
        SettingItem.Row(
            R.string.surface_border_color,
            subtitle = { SettingsCatalogue.colorLabel(context, held.look().borderColor.orEmpty(), outline().color) },
            onClick = {
                val pick = ColorPick(R.string.surface_border_color, held.look().borderColor.orEmpty(), followedColor())
                actions.pickColor(pick) { hex -> held.edit { it.copy(borderColor = hex.ifEmpty { null }) } }
            },
            look = SettingItem.RowLook(swatch = { outline().color })
        ).hiddenWhen {
            // A fade has no colour.
            needsBorder() ?: SettingItem.HiddenBy(R.string.border_type, SettingItem.HiddenBy.Needs.OTHER)
                .takeIf { outline().fades }
        }.nested()
    )

    private fun outline(): SurfaceBorder.Outline = WidgetBorder.outline(held.worn(), held.followedOutline())

    // The colour Default gives it: the followed border's, or its text's, faint.
    private fun followedColor(): Int =
        WidgetBorder.outline(held.worn().copy(borderColor = null), held.followedOutline()).color

    private fun needsBorder(): SettingItem.HiddenBy? =
        SettingItem.HiddenBy(R.string.surface_border, SettingItem.HiddenBy.Needs.ON).takeIf { outline().widthDp == 0 }

    private fun name(source: LookSource): String =
        context.getString((SOURCES + FOLDER).first { it.first == source }.second)

    companion object {
        val TYPES = listOf(
            BorderType.LINE to R.string.border_type_line,
            BorderType.FADE to R.string.border_type_fade
        )

        // Colors from: the look's own, the theme's Widgets look, or
        // Material's tones of the system's or the wallpaper's colours.
        val SOURCES = listOf(
            LookSource.OWN to R.string.widget_look_own_color,
            LookSource.THEME to R.string.widget_look_theme,
            LookSource.SYSTEM to R.string.palette_system,
            LookSource.WALLPAPER to R.string.palette_wallpaper
        )

        // And a Folder widget's own.
        val FOLDER = LookSource.FOLDER to R.string.widget_look_folder
    }
}

// Nebula: prefs with a widget's colour picks as the Widgets surface's own
// style, through Material You as the sheet's are.
private fun styled(
    prefs: com.supernova.launcher.data.LauncherPrefs,
    picked: SurfaceStyle
): com.supernova.launcher.data.LauncherPrefs {
    val config = StyleConfig.decode(prefs.styleConfig)
    val styled = MaterialOverrides.withEdited(config.withOwn(SurfaceId.WIDGETS, true), SurfaceId.WIDGETS, picked)
    return prefs.copy(styleConfig = styled.encode())
}

// Nebula: a fade is offered where there is blur to fade; one already picked
// stays there to be changed (as BorderTypeRow).
private fun fadeNeedsBlur(
    worn: com.supernova.launcher.widget.BlurPanelConfig,
    outline: SurfaceBorder.Outline
): SettingItem.HiddenBy? =
    SettingItem.HiddenBy(R.string.surface_colors, SettingItem.HiddenBy.Needs.OTHER)
        .takeIf { worn.blur == 0 && !outline.fades }
