package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.Styles
import com.supernova.launcher.ui.theme.SurfaceId
import kotlin.math.roundToInt

// Every surface's background opacity, one value per surface whether a page's
// slider or the Style sheet sets it. Values here are percents, as both
// sliders show them.
//
// Where it is kept differs: the Dock's and the App drawer's in their page's
// "Background opacity" pref, the home search bar's in its bar settings
// (which draw it), every other surface's in its style (style.alpha). For the
// first three, a style.alpha the sheet stored before overrode the page's
// slider for good, so it is cleared as either is moved.
object SurfaceOpacity {

    // Kept outside the style.
    fun handles(id: SurfaceId): Boolean = id in OWN_PREF

    // The surfaces with an opacity at all: the Settings pages are solid,
    // with no wallpaper behind them.
    val SURFACES: Set<SurfaceId> = SurfaceId.entries.toSet() - SurfaceId.SETTINGS

    // What is drawn, for a surface kept outside the style: an alpha the
    // sheet stored before, else the pref.
    fun effective(prefs: LauncherPrefs, id: SurfaceId): Int =
        ((StyleConfig.decode(prefs.styleConfig).styleFor(id).alpha ?: pref(prefs, id)) * PERCENT).roundToInt()

    // What is drawn, for any surface: a style's surface without an alpha
    // of its own draws its default colour's (the home screen clear, the
    // drawer's field a faint tint).
    fun percent(context: Context, prefs: LauncherPrefs, id: SurfaceId): Int =
        if (handles(id)) {
            effective(prefs, id)
        } else {
            StyleConfig.decode(prefs.styleConfig).styleFor(id).alpha?.let { (it * PERCENT).roundToInt() }
                ?: ((Styles.resolve(context, prefs).of(id).surface ushr ALPHA_SHIFT) * PERCENT / ALPHA_MAX).roundToInt()
        }

    // At 100%: nothing behind the surface shows through.
    fun isOpaque(prefs: LauncherPrefs, id: SurfaceId): Boolean = effective(prefs, id) >= PERCENT

    // From a page's slider.
    fun set(viewModel: LauncherViewModel, id: SurfaceId, percent: Int) {
        val prefs = viewModel.state.value.prefs
        if (!handles(id)) {
            viewModel.set(Pref.styleConfig, withAlpha(prefs, id, percent / PERCENT))
            return
        }
        setPref(viewModel, id, percent)
        if (StyleConfig.decode(prefs.styleConfig).styleFor(id).alpha != null) {
            viewModel.set(Pref.styleConfig, withAlpha(prefs, id, null))
        }
    }

    // The sheet clears style.alpha itself, in the config it is editing.
    fun setPref(viewModel: LauncherViewModel, id: SurfaceId, percent: Int) {
        val value = percent / PERCENT
        when (id) {
            SurfaceId.DOCK -> viewModel.set(Pref.dockBgOpacity, value)
            SurfaceId.DRAWER -> viewModel.set(Pref.drawerBgOpacity, value)
            SurfaceId.SEARCH_BAR -> viewModel.set(
                Pref.searchBarConfig,
                SearchBarPrefs.withDesktopBar(viewModel.state.value.prefs) { it.copy(alpha = value) }.searchBarConfig
            )
            else -> Unit
        }
    }

    // A slider position drawn before it is written: a page's live preview,
    // the sheet's strip.
    fun preview(prefs: LauncherPrefs, id: SurfaceId, percent: Int): LauncherPrefs {
        val value = percent / PERCENT
        if (!handles(id)) return prefs.copy(styleConfig = withAlpha(prefs, id, value))
        val cleared = prefs.copy(styleConfig = withAlpha(prefs, id, null))
        return when (id) {
            SurfaceId.DOCK -> cleared.copy(dockBgOpacity = value)
            SurfaceId.DRAWER -> cleared.copy(drawerBgOpacity = value)
            SurfaceId.SEARCH_BAR -> SearchBarPrefs.withDesktopBar(cleared) { it.copy(alpha = value) }
            else -> prefs
        }
    }

    // A page's Background opacity slider for any surface, in fives as the
    // Dock's and the drawer's have always been.
    fun slider(
        context: Context,
        viewModel: LauncherViewModel,
        id: SurfaceId,
        title: Int = R.string.drawer_bg_opacity
    ): SettingItem.Slider = SettingItem.Slider(
        title,
        min = 0, max = PERCENT.toInt(),
        step = STEP,
        get = { percent(context, it, id) },
        set = { set(viewModel, id, it) },
        display = { context.getString(R.string.opacity_percent, it) },
        preview = { p, v -> preview(p, id, v) }
    )

    private fun pref(prefs: LauncherPrefs, id: SurfaceId): Float = when (id) {
        SurfaceId.DRAWER -> prefs.drawerBgOpacity
        SurfaceId.SEARCH_BAR -> SearchBarPrefs.desktopBar(prefs).alpha.coerceIn(0f, 1f)
        else -> prefs.dockBgOpacity
    }

    private fun withAlpha(prefs: LauncherPrefs, id: SurfaceId, alpha: Float?): String {
        val config = StyleConfig.decode(prefs.styleConfig)
        return config.with(id, config.styleFor(id).copy(alpha = alpha)).encode()
    }

    private val OWN_PREF = setOf(SurfaceId.DOCK, SurfaceId.DRAWER, SurfaceId.SEARCH_BAR)
    private const val PERCENT = 100f
    private const val STEP = 5
    private const val ALPHA_SHIFT = 24
    private const val ALPHA_MAX = 255f
}
