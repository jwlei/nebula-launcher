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

// Nebula: a switch that gives a page settings of its own (Override theme,
// Customize labels, Same layout as the app drawer off, Match icon size off)
// starts them from what is drawn now, so turning it on changes nothing in
// sight. What it kept from an earlier time on is dropped, but the bar shown
// after offers it back (undo, null when nothing was kept apart from it).
object OverrideStart {

    class Switch(
        val writes: List<PrefWrite<*>>,
        val undo: ((LauncherPrefs) -> List<PrefWrite<*>>)?
    )

    // A surface's own style, from the one it follows, and its blur too where
    // that is a pref of its own.
    fun surface(prefs: LauncherPrefs, surface: SurfaceId): Switch {
        val config = StyleConfig.decode(prefs.styleConfig)
        val fresh = config.withOwn(surface, true, fresh = true)
        val blur = BackdropStrength.pref(surface)
        val writes = listOfNotNull(
            PrefWrite(Pref.styleConfig, fresh.encode()),
            blur?.let { PrefWrite(it, BackdropStrength.of(prefs, surface)) }
        )
        val kept = config.withOwn(surface, true)
        if (kept.styleFor(surface) == fresh.styleFor(surface) && kept.over[surface] == fresh.over[surface] &&
            blur?.let { BackdropStrength.own(prefs, surface) == BackdropStrength.of(prefs, surface) } != false
        ) {
            return Switch(writes, null)
        }
        val keptBlur = blur?.let { it to BackdropStrength.own(prefs, surface) }
        return Switch(writes) { now ->
            val current = StyleConfig.decode(now.styleConfig)
            val back = current.with(surface, kept.styleFor(surface)).copy(
                over = kept.over[surface]?.let { current.over + (surface to it) } ?: (current.over - surface)
            )
            listOfNotNull(
                PrefWrite(Pref.styleConfig, back.encode()),
                keptBlur?.let { (spec, value) -> PrefWrite(spec, value) }
            )
        }
    }

    // A page's labels, from the ones they inherit.
    fun labels(prefs: LauncherPrefs, context: LabelContext): Switch {
        val config = LabelConfig.decode(prefs.labelConfig)
        val kept = config.stored(context)
        val fresh = LabelOverride(prefs.labelSize, prefs.labelFont.name, prefs.labelShadow, prefs.labelSingleLine)
        val writes = listOf(PrefWrite(Pref.labelConfig, config.with(context, fresh).encode()))
        if (kept.isEmpty() || kept.copy(off = false) == fresh) return Switch(writes, null)
        return Switch(writes) { now ->
            val current = LabelConfig.decode(now.labelConfig)
            listOf(PrefWrite(Pref.labelConfig, current.with(context, kept.copy(off = false)).encode()))
        }
    }

    // Search by index's own layout, from the drawer's.
    fun index(prefs: LauncherPrefs): Switch {
        val fresh = IndexApps.withOwn(prefs, on = true, fresh = true)
        val writes = listOf(
            PrefWrite(Pref.styleConfig, fresh.styleConfig),
            PrefWrite(Pref.labelConfig, fresh.labelConfig)
        )
        val keptApps = SurfaceSpacing.of(prefs, SurfaceId.INDEX).apps
        if (keptApps == null || keptApps.copy(own = true) == SurfaceSpacing.of(fresh, SurfaceId.INDEX).apps) {
            return Switch(writes, null)
        }
        val keptLabels = LabelConfig.decode(prefs.labelConfig).stored(LabelContext.INDEX)
        return Switch(writes) { now ->
            val back = SurfaceSpacing.with(now, SurfaceId.INDEX) { it.copy(apps = keptApps.copy(own = true)) }
            val labels = LabelConfig.decode(now.labelConfig).with(LabelContext.INDEX, keptLabels)
            listOf(PrefWrite(Pref.styleConfig, back.styleConfig), PrefWrite(Pref.labelConfig, labels.encode()))
        }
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

    // A Match icon size switch: off, the page's own size starts at the home
    // screen's.
    fun matchScale(
        viewModel: com.supernova.launcher.ui.LauncherViewModel,
        offerUndo: ((LauncherPrefs) -> List<PrefWrite<*>>) -> Unit,
        page: Scale,
        match: Boolean
    ) {
        if (match) {
            viewModel.set(page.matches, true)
        } else {
            val start = scale(viewModel.state.value.prefs, page)
            viewModel.setAll(start.writes)
            start.undo?.let(offerUndo)
        }
    }

    // A page's icon size apart from the home screen's, from that size.
    fun scale(prefs: LauncherPrefs, page: Scale): Switch {
        val kept = page.own(prefs)
        val writes = listOf(PrefWrite(page.matches, false), PrefWrite(page.scale, prefs.iconScale))
        if (kept == prefs.iconScale) return Switch(writes, null)
        return Switch(writes) { listOf(PrefWrite(page.scale, kept)) }
    }
}
