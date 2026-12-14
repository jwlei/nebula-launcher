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
    fun own(context: Context, viewModel: LauncherViewModel, surface: SurfaceId): SettingItem {
        val followed = surface.follows
        val on = if (followed == null) R.string.surface_own_style_on else R.string.surface_own_drawer_on
        val off = if (followed == null) {
            val group = requireNotNull(SurfaceGroup.of(surface)) { "$surface follows nothing" }
            context.getString(R.string.surface_own_style_off, context.getString(EnumLabels.of(group)))
        } else {
            context.getString(R.string.general_follows, context.getString(EnumLabels.of(followed)))
        }
        return SettingItem.Toggle(
            ownTitle(surface),
            get = { isOwn(it, surface) },
            set = { on -> viewModel.setAll(switched(viewModel.state.value.prefs, surface, on)) },
            subtitleText = { prefs -> if (isOwn(prefs, surface)) context.getString(on) else off }
        ).apply {
            reset?.let { whole ->
                val default = { now: LauncherPrefs, fresh: LauncherPrefs ->
                    val own = ThemeDefaults.isOwn(StyleConfig.decode(now.styleConfig), surface)
                    fresh.copy(styleConfig = StyleConfig.EMPTY.withOwn(surface, own).encode())
                }
                resettable(RowReset(whole.differs, default, whole.apply))
            }
        }
    }

    // Switched on for the first time, a surface starts as it was drawn: in
    // the style it followed (StyleConfig.withOwn) and, where its blur is a
    // pref of its own, with that style's blur.
    fun switched(prefs: LauncherPrefs, surface: SurfaceId, on: Boolean): List<PrefWrite<*>> {
        val config = StyleConfig.decode(prefs.styleConfig)
        val starts = on && !config.isOwn(surface) && surface !in config.surfaces
        val blur = BackdropStrength.pref(surface)?.takeIf { starts }
        return listOfNotNull(
            PrefWrite(Pref.styleConfig, config.withOwn(surface, on).encode()),
            blur?.let { PrefWrite(it, BackdropStrength.of(prefs, surface)) }
        )
    }

    // The switch, as the rows waiting on it name it.
    @StringRes
    fun ownTitle(surface: SurfaceId): Int = when (surface) {
        // Three on one page, told apart by name.
        SurfaceId.LETTERS -> R.string.list_letters_own
        SurfaceId.LIST_PANEL -> R.string.list_panel_own
        SurfaceId.LIST_APPS -> R.string.list_container_own
        else -> if (surface.follows == null) R.string.surface_own_style else R.string.surface_own_drawer
    }

    fun isOwn(prefs: LauncherPrefs, surface: SurfaceId): Boolean = StyleConfig.decode(prefs.styleConfig).isOwn(surface)
}

// Nebula: a row that sets the surface's own style: greyed while it follows
// another (SurfaceRows.own), when there is nothing of its own to reset.
fun SettingItem.ownOnly(surface: SurfaceId): SettingItem = apply {
    waitsOn(SurfaceRows.ownTitle(surface)) { !SurfaceRows.isOwn(it, surface) }
    reset?.let { whole ->
        resettable(
            RowReset(
                differs = { now, then -> SurfaceRows.isOwn(now, surface) && whole.differs(now, then) },
                default = { now, fresh -> ThemeDefaults.onto(fresh, now, surface) },
                apply = whole.apply
            )
        )
    }
}
