package com.jwlei.nebula.ui.settings

import android.content.Context
import com.jwlei.nebula.R
import com.jwlei.nebula.data.DrawerDock
import com.jwlei.nebula.data.DrawerExtras
import com.jwlei.nebula.data.LauncherPrefs
import com.jwlei.nebula.data.Pref
import com.jwlei.nebula.data.withPerTab
import com.jwlei.nebula.ui.DrawerDockTabs
import com.jwlei.nebula.ui.DrawerTabSet
import com.jwlei.nebula.ui.LauncherViewModel
import com.jwlei.nebula.ui.dp
import com.jwlei.nebula.ui.editDrawerDock
import com.jwlei.nebula.ui.theme.Spacing
import com.jwlei.nebula.ui.theme.SurfaceId
import com.jwlei.nebula.ui.theme.SurfaceRoom

// Nebula: the drawer dock's own page, a level below the App drawer's as
// Search by index's is: on or off, one for every tab or each its own, and the
// home dock's options for it, on the rows every surface page has
// (SurfaceTemplate). Its colours are the drawer's until its own.
internal class DrawerDockSettings(
    private val context: Context,
    private val viewModel: LauncherViewModel,
    private val template: SurfaceTemplate,
    private val sizes: BarSizeRows,
    private val tabBarMoves: (LauncherPrefs) -> Boolean,
    private val editEntries: () -> Unit
) {
    private val off: (LauncherPrefs) -> Boolean = { !dock(it).enabled }
    private val noBackground: (LauncherPrefs) -> SettingItem.HiddenBy? = {
        needsOn(R.string.dock_bg_style, !dock(it).background)
    }

    // overlap: Let icons and widgets overlap, on the Home screen page (SeeAlso).
    // below: Space below dock, on the App drawer page (DrawerRoomRows).
    fun section(borderColor: BorderSettings.ColorRow, overlap: SettingItem, below: SettingItem) = SettingsSection(
        R.string.drawer_dock,
        listOf(
            SettingItem.Preview(PreviewKind.DRAWER),
            toggle(R.string.drawer_dock_show, { it.enabled }, R.string.drawer_dock_note) { copy(enabled = it) },
            entries().waitsOn(R.string.drawer_dock_show, off),
            perTab().waitsOn(R.string.drawer_dock_show, off),
            overlap.waitsOn(R.string.drawer_dock_show, off)
        ) + (rows(borderColor) + below.nested() + others()).map { it.waitsOn(R.string.drawer_dock_show, off) }
    )

    // Says too when the tab bar goes up and down with it, while it does.
    private fun perTab(): SettingItem = SettingItem.Toggle(
        R.string.drawer_dock_per_tab,
        get = { dock(it).perTab },
        set = { on -> viewModel.editDrawerDock { withPerTab(on, DrawerDockTabs.of(viewModel)) } },
        subtitle = R.string.drawer_dock_per_tab_summary,
        subtitleText = { prefs ->
            listOf(R.string.drawer_dock_per_tab_summary, R.string.arrangement_tabs_move)
                .takeIf { tabBarMoves(prefs) }?.joinToString("\n") { context.getString(it) }
        }
    )

    // What is in the dock, or in the All tab's with one per tab: that tab has
    // no page of its own to fill it on. While it is hidden too, every dock
    // there is belongs to a tab with a page.
    private fun entries(): SettingItem = SettingItem.Row(
        R.string.drawer_dock_entries,
        subtitle = { prefs ->
            val count = dock(prefs).entriesFor(null).count { !DrawerDock.isGap(it) }
            if (count == 0) {
                context.getString(R.string.drawer_dock_entries_none)
            } else {
                context.resources.getQuantityString(R.plurals.drawer_dock_entries_count, count, count)
            }
        },
        onClick = editEntries
    ).searchableBy(R.string.drawer_dock_add).blockedWhen { prefs ->
        val allHidden = DrawerTabSet.hidesAll(prefs, viewModel.drawerTabGroups().isNotEmpty())
        R.string.drawer_dock_entries_on_tabs.takeIf { dock(prefs).perTab && allHidden }
    }

    // The template's rows, the background's switch first in Appearance: its
    // corner and border are drawn with no background too, round the same
    // shape, its padding and its shadow are the background's.
    private fun rows(borderColor: BorderSettings.ColorRow): List<SettingItem> =
        listOf(
            SettingItem.Header(R.string.group_appearance),
            toggle(R.string.dock_bg_style, { it.background }) { copy(background = it) }
        ) + template.whose(SurfaceId.DRAWER_DOCK) +
            template.look(SurfaceId.DRAWER_DOCK, borderColor, own) +
            template.shadow.rows(SurfaceId.DRAWER_DOCK, borderColor, noBackground) +
            BarSizeRows.group(sizes.drawerDockWidth, sizes.drawerDockHeight) +
            template.room(SurfaceId.DRAWER_DOCK, own).map {
                if (it.title in PADDING_ENDS) BarSizeRows.followsDrawerDock(it)
                if (it.title in PADDINGS) it.hiddenWhen(noBackground) else it
            }

    private fun others(): List<SettingItem> = listOf(
        SettingItem.Header(R.string.group_icons_labels),
        SettingItem.Slider(
            R.string.drawer_dock_icon_scale,
            min = SCALE_MIN, max = SCALE_MAX,
            get = { dock(it).iconScale },
            set = { v -> viewModel.editDrawerDock { copy(iconScale = v) } },
            display = { context.getString(R.string.opacity_percent, it) },
            preview = { prefs, v -> prefs.withDrawerDock { copy(iconScale = v) } }
        ),
        // Drawn with the drawer's own labels only (DrawerController.dockCells).
        toggle(R.string.dock_labels, { it.labels }) { copy(labels = it) }.blockedWhen { prefs ->
            R.string.needs_drawer_labels.takeIf { !prefs.drawer.drawerLabels }
        }
    )

    // What is the drawer dock's own on the template: its corner, ending at
    // Full, the pill (H1), and its room, each side its old pref's until set
    // (DrawerDockSpacing.unset): padding below 0 brings the panel in over
    // its icons, at its ends only that way.
    private val own = SurfaceTemplate.Own(
        corner = SettingItem.Slider(
            R.string.style_corner_radius, min = 0, max = RADIUS_FULL,
            get = { corner(dock(it)) },
            set = { v -> viewModel.editDrawerDock { withCorner(v) } },
            display = { fullOrDp(context, it, RADIUS_FULL) },
            preview = { prefs, v -> prefs.withDrawerDock { withCorner(v) } }
        ).searchableBy(R.string.dock_corner_keywords),
        room = { DrawerDockSpacing.unset(dock(it)) },
        // Its shadow placed by rows, to wait on the background; its sides are
        // its Width (BarSizeRows), its bottom margin the drawer's Spacing's.
        parts = SurfaceTemplate.Part.ALL - SurfaceTemplate.Part.SHADOW - SurfaceTemplate.Part.MARGIN_SIDE -
            SurfaceTemplate.Part.MARGIN_BOTTOM,
        limits = DrawerDockSpacing.LIMITS
    )

    private fun toggle(
        title: Int,
        get: (DrawerDock) -> Boolean,
        subtitle: Int = 0,
        change: DrawerDock.(Boolean) -> DrawerDock
    ): SettingItem = SettingItem.Toggle(
        title,
        get = { get(dock(it)) },
        set = { on -> viewModel.editDrawerDock { change(on) } },
        subtitle = subtitle
    )

    private fun dock(prefs: LauncherPrefs): DrawerDock = DrawerExtras.of(prefs).dock

    // The one bar's value: Full for a pill, else its radius.
    private fun corner(dock: DrawerDock): Int = DrawerDockCorner.of(dock)

    private fun DrawerDock.withCorner(dp: Int): DrawerDock = DrawerDockCorner.with(this, dp)

    // The prefs with the dock changed, for the preview while a bar moves.
    private fun LauncherPrefs.withDrawerDock(change: DrawerDock.() -> DrawerDock): LauncherPrefs =
        DrawerExtras.with(this) { copy(dock = dock.change()) }

    internal companion object {
        // The padding rows, greyed with no background to pad.
        private val PADDINGS = SurfaceTemplate.Part.titles(SurfaceTemplate.Part.PADDINGS)

        // Those its Height moves.
        private val PADDING_ENDS = PADDINGS - SurfaceTemplate.Part.PADDING_SIDE.title

        const val RADIUS_MAX = 24

        // The bar's end, Full: the pill, past any radius it keeps.
        const val RADIUS_FULL = RADIUS_MAX + 1
        const val ROOM_MAX = 32
        const val SCALE_MIN = 50
        const val SCALE_MAX = 150
    }
}

// Nebula: the drawer dock's room as drawn, kept to what its bars offer:
// below 0 the panel comes in over its icons (DrawerDockRow.place). Each side
// is its template row's (SurfaceTemplate, StyleConfig.spacing) once set,
// else the dock's own pref, which set top and bottom alike before.
internal object DrawerDockSpacing {
    // At the ends, past a wide column's empty room to the icon.
    const val SIDE_MIN = -32

    private val PADDING = Pref.PADDING_MIN..DrawerDockSettings.ROOM_MAX
    private val SIDE = SIDE_MIN..0
    private val MARGIN = 0..DrawerDockSettings.ROOM_MAX

    val LIMITS = mapOf(
        SurfaceTemplate.Part.PADDING_TOP to PADDING, SurfaceTemplate.Part.PADDING_BOTTOM to PADDING,
        SurfaceTemplate.Part.PADDING_SIDE to SIDE, SurfaceTemplate.Part.MARGIN_TOP to MARGIN,
        SurfaceTemplate.Part.MARGIN_BOTTOM to MARGIN
    )

    fun vertical(dock: DrawerDock): Int = dock.paddingDp.coerceIn(PADDING)

    fun side(dock: DrawerDock): Int = dock.paddingSideDp.coerceIn(SIDE)

    // What each side reads while its row is unset: the dock's own prefs.
    fun unset(dock: DrawerDock) = Spacing(
        marginTop = dock.marginVDp, marginBottom = dock.marginVDp, marginSide = dock.marginHDp,
        paddingTop = dock.paddingDp, paddingBottom = dock.paddingDp, paddingSide = dock.paddingSideDp
    )

    // The room drawn: padding kept to its bars, the margins as stored, as
    // they were before they could be set apart.
    fun room(prefs: LauncherPrefs, dock: DrawerDock = DrawerExtras.of(prefs).dock): SurfaceRoom =
        SurfaceRoom.of(prefs, SurfaceId.DRAWER_DOCK, unset(dock)).let {
            it.copy(
                paddingTop = it.paddingTop.coerceIn(PADDING),
                paddingBottom = it.paddingBottom.coerceIn(PADDING),
                paddingSide = it.paddingSide.coerceIn(SIDE)
            )
        }

    // The room over and under the panel the list leaves, in px.
    fun around(context: android.content.Context, room: SurfaceRoom): Int =
        context.dp(room.marginTop) + context.dp(room.marginBottom)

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
