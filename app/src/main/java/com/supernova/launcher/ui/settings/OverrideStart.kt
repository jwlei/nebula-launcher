package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelConfig
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing

// Nebula: a switch that gives a page settings of its own (Custom style,
// Customize labels, Same layout as the app drawer off, Match icon size off).
// On again after it was switched off, it has the settings it had then, with
// no bar: the row's reset starts it over. With nothing of its own from
// before, it starts from what is drawn now, so turning it on changes nothing
// in sight.
object OverrideStart {

    class Switch(val writes: List<PrefWrite<*>>)

    // A surface's own style. Kept (StyleConfig.kept: switched off by hand):
    // that style again, with the surface picked for it. Else from the one
    // it follows, and its blur too where that is a pref of its own.
    fun surface(prefs: LauncherPrefs, surface: SurfaceId): Switch {
        val config = StyleConfig.decode(prefs.styleConfig)
        val fresh = freshSurface(config, surface)
        val blur = BackdropStrength.pref(surface)
        val writes = freshWrites(prefs, surface)
        val kept = config.withOwn(surface, true)
        val same = kept.styleFor(surface) == fresh.styleFor(surface) && kept.over[surface] == fresh.over[surface] &&
            kept.sameAs[surface] == null &&
            blur?.let { BackdropStrength.own(prefs, surface) == BackdropStrength.of(prefs, surface) } != false
        // A style stored but never switched off by hand (a preset's, or
        // from before kept was marked) is started over like none.
        if (same || surface !in config.kept) return Switch(writes)
        return Switch(listOf(PrefWrite(Pref.styleConfig, kept.copy(kept = config.kept - surface).encode())))
    }

    // From the style it follows, as prefs draw it: no surface picked for
    // it, and nothing kept any more.
    private fun freshSurface(config: StyleConfig, surface: SurfaceId): StyleConfig =
        config.withOwn(surface, true, fresh = true).let {
            it.copy(sameAs = it.sameAs - surface, kept = it.kept - surface)
        }

    private fun freshWrites(prefs: LauncherPrefs, surface: SurfaceId): List<PrefWrite<*>> = listOfNotNull(
        PrefWrite(Pref.styleConfig, freshSurface(StyleConfig.decode(prefs.styleConfig), surface).encode()),
        BackdropStrength.pref(surface)?.let { PrefWrite(it, BackdropStrength.of(prefs, surface)) }
    )

    // A page's labels: the ones it had (stored, switched off), else from
    // the ones they inherit.
    fun labels(prefs: LauncherPrefs, context: LabelContext): Switch {
        val config = LabelConfig.decode(prefs.labelConfig)
        val kept = config.stored(context)
        val inherited = LabelOverride(prefs.labelSize, prefs.labelFont.name, prefs.labelShadow, prefs.labelSingleLine)
        val on = if (kept.isEmpty()) inherited else kept.copy(off = false)
        return Switch(listOf(PrefWrite(Pref.labelConfig, config.with(context, on).encode())))
    }

    // Search by index's own layout: the one it had, else from the drawer's.
    fun index(prefs: LauncherPrefs): Switch {
        // withOwn starts it from the drawer's only where it has none kept.
        val on = IndexApps.withOwn(prefs, on = true)
        return Switch(listOf(PrefWrite(Pref.styleConfig, on.styleConfig), PrefWrite(Pref.labelConfig, on.labelConfig)))
    }

    // The pages whose icon size can match the home screen's.
    enum class Scale(
        val matches: PrefSpec<Boolean>,
        val scale: PrefSpec<Float>,
        val own: (LauncherPrefs) -> Float
    ) {
        DOCK(Pref.dockMatchDesktop, Pref.dockIconScale, { it.dockIconScale }),
        DRAWER(Pref.drawerMatchDesktop, Pref.drawerIconScale, { it.drawerIconScale }),
        FOLDER(Pref.folderMatchDesktop, Pref.folderIconScale, { it.folderIconScale })
    }

    // A Match icon size switch: off, the page has the size it had, else its
    // own starts at the home screen's.
    fun matchScale(
        viewModel: com.supernova.launcher.ui.LauncherViewModel,
        page: Scale,
        match: Boolean
    ) {
        if (match) {
            viewModel.set(page.matches, true)
        } else {
            viewModel.setAll(scale(viewModel.state.value.prefs, page).writes)
        }
    }

    // A page's icon size apart from the home screen's: the size it was set
    // to, else from the home screen's. A size still at the pref's default
    // was never set, so it is not gone back to.
    fun scale(prefs: LauncherPrefs, page: Scale): Switch {
        val kept = page.own(prefs)
        val set = kept != prefs.iconScale && kept != page.own(LauncherPrefs())
        if (!set) return Switch(listOf(PrefWrite(page.matches, false), PrefWrite(page.scale, prefs.iconScale)))
        return Switch(listOf(PrefWrite(page.matches, false)))
    }
}
