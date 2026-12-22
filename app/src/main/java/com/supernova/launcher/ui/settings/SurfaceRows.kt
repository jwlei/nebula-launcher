package com.supernova.launcher.ui.settings

import android.content.Context
import androidx.annotation.StringRes
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.MaterialOverrides
import com.supernova.launcher.ui.theme.MaterialSurfaces
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceGroup
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.ThemeDefaults
import com.supernova.launcher.ui.theme.ThemedColors
import com.supernova.launcher.ui.theme.shownAs
import com.supernova.launcher.ui.theme.withSameAs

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
    ).ownOnly(surface).waitsOn(SameAsTitles.of(surface)) {
        // Glass is the surface's own whichever look it has, and only this
        // row's sheet turns it off.
        SameLook.of(it, surface) != null && !SheetGlass.isDrawn(it, surface)
    }

    // Whose colours it has while Material You is on.
    @StringRes
    private fun materialNote(prefs: LauncherPrefs, surface: SurfaceId, night: Boolean): Int =
        if (MaterialOverrides.has(StyleConfig.decode(prefs.styleConfig), surface, night)) {
            R.string.material_colors_yours
        } else {
            R.string.material_colors_row
        }

    // Nebula: first on a surface's page, and never greyed out, whatever else
    // is off (but for the List's backgrounds, and Search by index's buttons,
    // which only wear it filled). On, the page sets the surface's own style;
    // off, it is drawn with its kind's general one, set on the Theme page, or as the surface it follows (Search by
    // index, the App drawer), set on that one's.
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
            val config = StyleConfig.decode(prefs.styleConfig)
            // Nebula: greyed while Custom style is off, it says what is
            // followed then, as the switch over it does (A9-U10).
            val followed = followedLabel(surface)?.takeUnless { config.isOwn(surface) }
            val shown = config.shownAs(surface)?.let { EnumLabels.of(it) }
            context.getString(followed ?: shown ?: R.string.surface_same_as_none)
        },
        onClick = {
            SameAsSheet(context, viewModel.state.value.prefs, surface).show { target ->
                val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
                viewModel.setAll(listOf(PrefWrite(Pref.styleConfig, config.withSameAs(surface, target).encode())))
            }
        }
    ).ownOnly(surface)

    // Its own style: the one it had when it was switched off, else started
    // from what is drawn now (OverrideStart).
    private fun setHere(viewModel: LauncherViewModel, surface: SurfaceId) {
        viewModel.setAll(OverrideStart.surface(viewModel.state.value.prefs, surface).writes)
    }

    // Off, it is drawn with the style it follows again. Its own stays
    // stored, the surface picked for it (Same look as) too, and it is
    // marked kept: on again, it wears them again (OverrideStart).
    private fun switchedOff(viewModel: LauncherViewModel, surface: SurfaceId) {
        val config = StyleConfig.decode(viewModel.state.value.prefs.styleConfig)
        val off = config.withOwn(surface, false).copy(kept = config.kept + surface)
        viewModel.setAll(listOf(PrefWrite(Pref.styleConfig, off.encode())))
    }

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

    fun isOwn(prefs: LauncherPrefs, surface: SurfaceId): Boolean = StyleConfig.decode(prefs.styleConfig).isOwn(surface)

    // Under a switch that sets a size or the labels here in place of Icons
    // and labels' own: which of the two holds, as Custom style says it.
    fun followsIcons(context: Context, own: Boolean): String =
        if (own) {
            context.getString(R.string.surface_own_style_on)
        } else {
            context.getString(R.string.general_follows, context.getString(R.string.settings_section_icons))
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
