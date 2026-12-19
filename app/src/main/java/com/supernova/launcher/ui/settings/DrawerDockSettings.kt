package com.supernova.launcher.ui.settings

import android.content.Context
import com.supernova.launcher.R
import com.supernova.launcher.data.DrawerDock
import com.supernova.launcher.data.DrawerExtras
import com.supernova.launcher.data.LauncherPrefs
import com.supernova.launcher.data.Pref
import com.supernova.launcher.ui.LauncherViewModel
import com.supernova.launcher.ui.theme.SurfaceId

// Nebula: the drawer dock's own page, a level below the App drawer's as
// Search by index's is: on or off, one for every tab or each its own, and the
// home dock's options for it. Its colours are the drawer's until its own.
class DrawerDockSettings(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val actions: SettingsCatalogue.Actions
) {
    private val off: (LauncherPrefs) -> Boolean = { !dock(it).enabled }
    private val noBackground: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        SettingItem.HiddenBy(R.string.dock_bg_style, SettingItem.HiddenBy.Needs.ON).takeIf { _ -> !dock(it).background }
    }

    fun section(borderColor: BorderSettings.ColorRow) = SettingsSection(
        R.string.drawer_dock,
        listOf(
            SettingItem.Preview(PreviewKind.DRAWER),
            toggle(R.string.drawer_dock_show, { it.enabled }, R.string.drawer_dock_summary) { copy(enabled = it) },
            toggle(R.string.drawer_dock_per_tab, { it.perTab }, R.string.drawer_dock_per_tab_summary) {
                copy(perTab = it)
            }.waitsOn(R.string.drawer_dock_show, off),
            SurfaceRows.own(context, viewModel, SurfaceId.DRAWER_DOCK, actions),
            SurfaceRows.sameAs(context, viewModel, SurfaceId.DRAWER_DOCK),
            SettingItem.Header(R.string.group_appearance),
            SurfaceRows.colors(context, actions, SurfaceId.DRAWER_DOCK),
            toggle(R.string.dock_bg_style, { it.background }) { copy(background = it) },
            // Nebula (H1): one Corner radius, ending at Full, the pill.
            SettingItem.Slider(
                R.string.style_corner_radius, min = 0, max = RADIUS_FULL,
                get = { corner(dock(it)) },
                set = { v -> write { withCorner(v) } },
                display = { v ->
                    if (v >= RADIUS_FULL) context.getString(R.string.dock_corner_full)
                    else context.getString(R.string.padding_dp_value, v)
                },
                preview = { prefs, v -> prefs.withDock { withCorner(v) } }
            ).searchableBy(R.string.dock_corner_keywords).nested(),
            // Its border shows with no background too, round the same shape.
            BorderSettings.toggle(viewModel, SurfaceId.DRAWER_DOCK).ownOnly(SurfaceId.DRAWER_DOCK).nested(),
            BorderSettings.thickness(context, viewModel, SurfaceId.DRAWER_DOCK, actions.pickChoice)
                .ownOnly(SurfaceId.DRAWER_DOCK).nested(),
            BorderSettings.sides(context, viewModel, SurfaceId.DRAWER_DOCK, actions.pickChoice)
                .ownOnly(SurfaceId.DRAWER_DOCK).nested(),
            BorderSettings.color(context, viewModel, SurfaceId.DRAWER_DOCK, row = borderColor)
                .ownOnly(SurfaceId.DRAWER_DOCK).nested(),
            SettingItem.Header(R.string.group_layout),
            // Nebula (I1): its room, folded; the padding is the background's.
            SettingsFold.head(R.string.padding_margins) {
                val dock = dock(it)
                SettingsFold.named(context, R.string.padding to dock.paddingDp) + " · " +
                    SettingsFold.named(context, R.string.spacing_side to dock.paddingSideDp) + " · " +
                    SettingsFold.pair(context, R.string.widget_margin, dock.marginHDp, dock.marginVDp)
            },
            slider(R.string.drawer_dock_padding, ROOM_MAX, { it.paddingDp }, Pref.PADDING_MIN) { copy(paddingDp = it) }
                .hiddenWhen(noBackground).nested(),
            slider(R.string.drawer_dock_padding_side, 0, { it.paddingSideDp }, DrawerDockSpacing.SIDE_MIN) {
                copy(paddingSideDp = it)
            }.hiddenWhen(noBackground).nested(),
            slider(R.string.drawer_dock_margin_h, ROOM_MAX, { it.marginHDp }) { copy(marginHDp = it) }.nested(),
            slider(R.string.drawer_dock_margin_v, ROOM_MAX, { it.marginVDp }) { copy(marginVDp = it) }.nested(),
            SettingItem.Slider(
                R.string.drawer_dock_icon_scale,
                min = SCALE_MIN, max = SCALE_MAX,
                get = { dock(it).iconScale },
                set = { v -> write { copy(iconScale = v) } },
                display = { context.getString(R.string.opacity_percent, it) },
                preview = { prefs, v -> prefs.withDock { copy(iconScale = v) } }
            ),
            toggle(R.string.dock_labels, { it.labels }) { copy(labels = it) }
        ).map { if (it.title == R.string.drawer_dock_show) it else it.waitsOn(R.string.drawer_dock_show, off) }
    )

    private fun toggle(
        title: Int,
        get: (DrawerDock) -> Boolean,
        subtitle: Int = 0,
        change: DrawerDock.(Boolean) -> DrawerDock
    ): SettingItem = SettingItem.Toggle(
        title,
        get = { get(dock(it)) },
        set = { on -> write { change(on) } },
        subtitle = subtitle
    )

    // Padding goes below 0, to bring the panel in over its icons; margins
    // start at 0.
    private fun slider(
        title: Int,
        max: Int,
        get: (DrawerDock) -> Int,
        min: Int = 0,
        change: DrawerDock.(Int) -> DrawerDock
    ) =
        SettingItem.Slider(
            title, min = min, max = max,
            get = { get(dock(it)) },
            set = { v -> write { change(v) } },
            display = { context.getString(R.string.padding_dp_value, it) },
            preview = { prefs, v -> prefs.withDock { change(v) } }
        )

    private fun dock(prefs: LauncherPrefs): DrawerDock = DrawerExtras.of(prefs).dock

    // The one bar's value: Full for a pill, else its radius.
    private fun corner(dock: DrawerDock): Int = DrawerDockCorner.of(dock)

    private fun DrawerDock.withCorner(dp: Int): DrawerDock = DrawerDockCorner.with(this, dp)

    // The prefs with the dock changed, for the preview while a bar moves.
    private fun LauncherPrefs.withDock(change: DrawerDock.() -> DrawerDock): LauncherPrefs {
        val extras = DrawerExtras.of(this)
        return copy(drawerExtras = extras.copy(dock = extras.dock.change()).encode())
    }

    private fun write(change: DrawerDock.() -> DrawerDock) {
        val extras = DrawerExtras.of(viewModel.state.value.prefs)
        viewModel.set(Pref.drawerExtras, extras.copy(dock = extras.dock.change()).encode())
    }

    internal companion object {
        const val RADIUS_MAX = 24

        // The bar's end, Full: the pill, past any radius it keeps.
        const val RADIUS_FULL = RADIUS_MAX + 1
        const val ROOM_MAX = 32
        const val SCALE_MIN = 50
        const val SCALE_MAX = 150
    }
}

// Nebula: the drawer dock's padding as drawn, kept to what its bars offer:
// below 0 the panel comes in over its icons (DrawerDockRow.place).
internal object DrawerDockSpacing {
    // At the ends, past a wide column's empty room to the icon.
    const val SIDE_MIN = -32

    fun vertical(dock: DrawerDock): Int = dock.paddingDp.coerceIn(Pref.PADDING_MIN, DrawerDockSettings.ROOM_MAX)

    fun side(dock: DrawerDock): Int = dock.paddingSideDp.coerceIn(SIDE_MIN, 0)

    // The panel's height with what its icons reach past it, so the list
    // still stops above them.
    fun extent(panel: android.view.View): Int =
        panel.measuredHeight - panel.paddingTop.coerceAtMost(0) - panel.paddingBottom.coerceAtMost(0)
}

// Nebula (H1): the drawer dock's one Corner radius: Full is the pill,
// anything less a radius, as the home dock's (DockPill.cornerDp).
internal object DrawerDockCorner {
    fun of(dock: DrawerDock): Int =
        if (dock.pill) DrawerDockSettings.RADIUS_FULL else dock.radiusDp.coerceIn(0, DrawerDockSettings.RADIUS_MAX)

    fun with(dock: DrawerDock, dp: Int): DrawerDock =
        if (dp >= DrawerDockSettings.RADIUS_FULL) dock.copy(pill = true) else dock.copy(pill = false, radiusDp = dp)
}
