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
                // The home screen's tint is no kind's, and keeps its colour.
                MaterialSurfaces.on(prefs) && surface != SurfaceId.HOME ->
                    context.getString(materialNote(prefs, surface, ThemedColors.isNight(context)))
                else -> null
            }
        }
    ).ownOnly(surface)

    // Whose colours it has while Material You is on.
    @StringRes
    private fun materialNote(prefs: LauncherPrefs, surface: SurfaceId, night: Boolean): Int =
        if (MaterialOverrides.has(StyleConfig.decode(prefs.styleConfig), surface, night)) {
            R.string.material_colors_yours
        } else {
            R.string.material_colors_row
        }

    // Nebula: first on a surface's page, and never greyed out, whatever else
    // is off. On, the page sets the surface's own style; off, it is drawn with its kind's general
    // one, set on the Theme page, or as the surface it follows (Search by
    // index, the App drawer), set on that one's.
    fun own(
        context: Context,
        viewModel: LauncherViewModel,
        surface: SurfaceId,
        offerUndo: ((LauncherPrefs) -> List<PrefWrite<*>>) -> Unit = {}
    ): SettingItem {
        val followed = surface.follows
        val on = R.string.surface_own_style_on
        val off = if (followed == null) {
            val group = requireNotNull(SurfaceGroup.of(surface)) { "$surface follows nothing" }
            context.getString(R.string.surface_own_style_off, context.getString(EnumLabels.of(group)))
        } else {
            context.getString(R.string.general_follows, context.getString(EnumLabels.of(followed)))
        }
        return SettingItem.Toggle(
            ownTitle(surface),
            get = { isOwn(it, surface) },
            set = { on ->
                val prefs = viewModel.state.value.prefs
                if (on) {
                    val start = OverrideStart.surface(prefs, surface)
                    viewModel.setAll(start.writes)
                    start.undo?.let(offerUndo)
                } else {
                    viewModel.setAll(switchedOff(prefs, surface))
                }
            },
            subtitleText = { prefs -> if (isOwn(prefs, surface)) context.getString(on) else off }
        ).apply {
            reset?.let { whole ->
                resettable(RowReset(whole.differs, ThemeDefaults::onto, whole.apply))
            }
        }
    }

    // Off, it is drawn with the style it follows again; its own stays
    // stored, for Undo to offer once it is on again (OverrideStart).
    private fun switchedOff(prefs: LauncherPrefs, surface: SurfaceId): List<PrefWrite<*>> =
        listOf(PrefWrite(Pref.styleConfig, StyleConfig.decode(prefs.styleConfig).withOwn(surface, false).encode()))

    // The switch, as the rows waiting on it name it.
    @StringRes
    fun ownTitle(surface: SurfaceId): Int = when (surface) {
        // Three on one page, told apart by name.
        SurfaceId.LETTERS -> R.string.list_letters_own_style
        SurfaceId.LIST_PANEL -> R.string.list_panel_own_style
        SurfaceId.LIST_APPS -> R.string.list_container_own_style
        else -> if (surface.follows == null) R.string.own_style_switch else R.string.surface_own_drawer
    }

    fun isOwn(prefs: LauncherPrefs, surface: SurfaceId): Boolean = StyleConfig.decode(prefs.styleConfig).isOwn(surface)

    // Under a switch that sets a size or the labels here in place of Icons
    // and labels' own: which of the two holds, as Own style says it.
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
