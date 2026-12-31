package com.jwlei.nebula.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.jwlei.nebula.R
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.ui.LabelContext
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.backdrop.BackdropStrength
import com.jwlei.nebula.ui.theme.MaterialOverrides
import com.jwlei.nebula.ui.theme.MaterialSurfaces
import com.jwlei.nebula.ui.theme.StyleConfig
import com.jwlei.nebula.ui.theme.SurfaceGroup
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.ThemeDefaults
import com.jwlei.nebula.ui.theme.ThemedColors
import com.jwlei.nebula.ui.theme.shownAs
import com.jwlei.nebula.ui.theme.withSameAs

// The rows for a surface's colours on its own page: (Nebula) whether it has
// a style of its own or follows its kind's general one, and its Colors row.
// Following, the rows stay, greyed, showing the style followed: the first
// says which switch frees them, and a tap on any leads there (ownOnly). Its
// row on the Theme page is ThemeCards'.
object SurfaceRows {

    // First in the surface's Appearance group: the colour sheet (surface,
    // text, accent, opacity).
    fun colors(
        context: Context,
        actions: SettingsCatalogue.Actions,
        surface: SurfaceId,
        @StringRes title: Int = R.string.surface_colors
    ): SettingItem = SettingItem.StyleTarget(
        title, surface, { actions.openStylePicker(surface) },
        subtitle = { prefs ->
            when {
                !isOwn(prefs, surface) ->
                    context.getString(R.string.surface_own_needed, context.getString(ownTitle(surface)))
                SameLook.of(prefs, surface) != null -> SameLook.text(context, prefs, surface)
                // The home screen's tint is no kind's, and keeps its colour.
                MaterialSurfaces.on(prefs) && surface != SurfaceId.HOME ->
                    context.getString(materialNote(prefs, surface, ThemedColors.isNight(context)))
                // The home screen's sheet has no text to color.
                surface == SurfaceId.HOME -> context.getString(R.string.surface_colors_about_home)
                else -> context.getString(R.string.surface_colors_about)
            }
        }
    ).findsInSheet(surface).ownOnly(surface).waitsOn(SameAsTitles.of(surface)) {
        // Glass is the surface's own whichever look it has, and only this
        // row's sheet turns it off.
        SameLook.of(it, surface) != null && !SheetGlass.isDrawn(it, surface)
    }

    // Whose colours it has while Material You is on.
    @StringRes
    private fun materialNote(prefs: LauncherPrefs, surface: SurfaceId, night: Boolean): Int =
        if (MaterialOverrides.has(StyleConfig.decode(prefs.colors.styleConfig), surface, night)) {
            R.string.material_colors_yours
        } else {
            R.string.material_colors_row
        }

    // Nebula: first on a surface's page, and never greyed out, whatever else
    // is off (but for the List's backgrounds, and Search by index's buttons,
    // which only wear it filled). Off, the surface is drawn with its kind's
    // general style, set on the Theme page, or as the surface it follows
    // (Search by index, the App drawer), set on that one's.
    fun own(context: Context, viewModel: LauncherViewModel, surface: SurfaceId): SettingItem {
        val followed = requireNotNull(followedLabel(surface)) { "$surface follows nothing" }
        val off = if (surface.follows == null) {
            context.getString(R.string.surface_own_style_off, context.getString(followed))
        } else {
            context.getString(R.string.general_follows, context.getString(followed))
        }
        return SettingItem.Toggle(
            ownTitle(surface),
            get = { isOwn(it, surface) },
            set = { on -> if (on) setHere(viewModel, surface) else switchedOff(viewModel, surface) },
            subtitleText = { prefs ->
                val used = SameLook.text(context, prefs, surface) ?: context.getString(R.string.surface_own_style_used)
                if (isOwn(prefs, surface)) used else off
            }
        ).apply {
            reset?.let { whole ->
                resettable(RowReset(whole.differs, ThemeDefaults::onto, whole.apply))
            }
        }
    }

    // What the surface follows while Custom style is off: the surface it
    // follows (the App drawer), else its kind's general style (Panels).
    @StringRes
    fun followedLabel(surface: SurfaceId): Int? =
        surface.follows?.let { EnumLabels.of(it) }
            ?: SurfaceGroup.of(surface)?.let { EnumLabels.of(it) }

    // Under Custom style: its own style, or another surface's look, which it
    // then follows (StyleConfig.sameAs), picked on a page of previews.
    // title: the row's own, named after what it sets, which the settings
    // search tells apart by it (SameAsTitles).
    fun sameAs(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        @StringRes title: Int = SameAsTitles.of(surface)
    ): SettingItem = SettingItem.Row(
        title,
        subtitle = { prefs ->
            val config = StyleConfig.decode(prefs.colors.styleConfig)
            // Nebula: greyed while Custom style is off, it says what is
            // followed then, as the switch over it does (A9-U10).
            val followed = followedLabel(surface)?.takeUnless { config.isOwn(surface) }
            val shown = config.shownAs(surface)?.let { EnumLabels.of(it) }
            context.getString(followed ?: shown ?: R.string.own_style_switch)
        },
        onClick = {
            SameAsSheet(context, viewModel.state.value.prefs, surface).show { target ->
                viewModel.editStyle { withSameAs(surface, target) }
            }
        }
    ).resettable(
        RowReset.of({ StyleConfig.decode(it.colors.styleConfig).sameAs[surface] }) { target ->
            viewModel.editStyle { withSameAs(surface, target) }
        }
    ).ownOnly(surface)

    // Its own style: the one it had when it was switched off, else started
    // from what is drawn now (OverrideStart).
    private fun setHere(viewModel: LauncherViewModel, surface: SurfaceId) {
        viewModel.setAll(OverrideStart.surface(viewModel.state.value.prefs, surface).writes)
    }

    // Its own style stays stored, the surface picked for it (Same look as)
    // too, and it is marked kept: on again, it wears them (OverrideStart).
    private fun switchedOff(viewModel: LauncherViewModel, surface: SurfaceId) =
        viewModel.editStyle { withOwn(surface, false).copy(kept = kept + surface) }

    // The switch, as the rows waiting on it name it.
    @StringRes
    fun ownTitle(surface: SurfaceId): Int = when (surface) {
        // Three on one page, told apart by name.
        SurfaceId.LETTERS -> R.string.list_letters_own_style
        SurfaceId.LIST_PANEL -> R.string.list_panel_own_style
        SurfaceId.LIST_APPS -> R.string.list_container_own_style
        // Beside the panel's own, on Search by index.
        SurfaceId.INDEX_TILE -> R.string.index_tiles_own_style
        // On the Feed page, whose background is not theirs.
        SurfaceId.CARDS -> R.string.cards_own_style
        else -> if (surface.follows == null) R.string.own_style_switch else R.string.surface_own_drawer
    }

    fun isOwn(prefs: LauncherPrefs, surface: SurfaceId): Boolean =
        StyleConfig.decode(prefs.colors.styleConfig).isOwn(surface)

    // Under a switch that sets a size or the labels here in place of Icons
    // and labels' own: which of the two holds, as Custom style says it. The
    // results of a search follow the app drawer's labels, whatever those are.
    fun followsIcons(context: Context, own: Boolean, labels: LabelContext? = null): String {
        val followed =
            if (labels == LabelContext.SEARCH) R.string.settings_section_drawer else R.string.settings_section_icons
        return if (own) {
            context.getString(R.string.surface_own_style_on)
        } else {
            context.getString(R.string.general_follows, context.getString(followed))
        }
    }
}

// Nebula: a row that sets the surface's own style: greyed while it follows
// another (SurfaceRows.own), when there is nothing of its own to reset.
fun SettingItem.ownOnly(surface: SurfaceId): SettingItem = apply {
    waitsOn(SurfaceRows.ownTitle(surface)) { !SurfaceRows.isOwn(it, surface) }
    reset?.let { whole ->
        resettable(
            RowReset(
                differs = { now, then -> SurfaceRows.isOwn(now, surface) && whole.differs(now, then) },
                default = ThemeDefaults::onto,
                apply = whole.apply
            )
        )
    }

}
