package com.supernova.launcher.ui.settings

import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.PartWrite
import com.supernova.launcher.data.Pref
import com.supernova.launcher.data.PrefSpec
import com.supernova.launcher.data.PrefWrite
import com.supernova.launcher.ui.IndexApps
import com.supernova.launcher.ui.LabelContext
import com.supernova.launcher.ui.LabelOverride
import com.supernova.launcher.ui.backdrop.BackdropStrength
import com.supernova.launcher.ui.theme.StyleConfig
import com.supernova.launcher.ui.theme.SurfaceId
import com.supernova.launcher.ui.theme.SurfaceSpacing
import com.supernova.launcher.ui.theme.startedFresh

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
        val fresh = config.startedFresh(surface)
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

    private fun freshWrites(prefs: LauncherPrefs, surface: SurfaceId): List<PrefWrite<*>> = listOfNotNull(
        PrefWrite(Pref.styleConfig, StyleConfig.decode(prefs.styleConfig).startedFresh(surface).encode()),
        BackdropStrength.pref(surface)?.let { PrefWrite(it, BackdropStrength.of(prefs, surface)) }
    )

    // A page's labels: the ones it had (stored, switched off), else from
    // the ones they inherit.
    fun labels(prefs: LauncherPrefs, context: LabelContext): Switch {
        return Switch(
            listOf(
                PartWrite.labels(prefs) {
                    // The results of a search were the app drawer's so far.
                    val was = if (context == LabelContext.SEARCH) of(LabelContext.DRAWER) else LabelOverride()
                    val inherited = LabelOverride(
                        was.size ?: prefs.labelSize, was.font ?: prefs.labelFont.name,
                        was.shadow ?: prefs.labelShadow, was.singleLine ?: prefs.labelSingleLine,
                        was.shadowColor ?: prefs.labelShadowColor, was.shadowStrength ?: prefs.labelShadowStrength,
                        was.evenRows
                    )
                    val kept = stored(context)
                    with(context, if (kept.isEmpty()) inherited else kept.copy(off = false))
                }
            )
        )
    }

    // Search by index's own layout: the one it had, else from the drawer's.
    fun index(prefs: LauncherPrefs): Switch = Switch(IndexAppItems.writes(IndexApps.withOwn(prefs, on = true)))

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

    // A Match icon size switch; off, the page's own size starts as scale says.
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
